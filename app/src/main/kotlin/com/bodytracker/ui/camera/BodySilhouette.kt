package com.bodytracker.ui.camera

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import kotlin.math.min

// The figure is drawn on a 1000 x 2050 canvas, about the shape of the preview on a phone.
// Head and waist sit where photos have always been aligned: moving them would make
// new photos no longer line up with older ones.
private const val DESIGN_WIDTH = 1000f
private const val DESIGN_HEIGHT = 2050f

/** Right half of the body from the crown to the crotch; x = 0 is the centre line. */
private const val HALF_BODY =
    "M0,415 " +
    "C80,415 132,480 134,572 C136,640 116,694 82,730 " +          // head
    "C74,739 72,752 73,782 C75,826 132,846 200,862 " +            // neck
    "C284,881 334,920 344,1002 C352,1080 356,1130 368,1200 " +    // shoulder, upper arm
    "C378,1270 398,1330 410,1400 C424,1480 430,1560 440,1640 " +  // forearm
    "C446,1684 460,1720 456,1770 C452,1810 436,1836 420,1836 " +  // hand
    "C402,1836 394,1800 392,1765 C390,1730 394,1690 390,1650 " +
    "C382,1570 350,1480 334,1410 C318,1340 296,1250 262,1110 " +  // inside of the arm
    "C258,1094 246,1094 244,1112 C240,1205 208,1290 208,1373 " +  // armpit, waist
    "C208,1450 258,1520 266,1620 C274,1740 262,1900 236,2080 " +  // hip, thigh
    "L70,2080 C50,1980 28,1880 14,1800 C10,1788 4,1786 0,1786"    // inside of the leg

private fun halfBody(size: Size, mirrored: Boolean): Path {
    val scale = min(size.width / DESIGN_WIDTH, size.height / DESIGN_HEIGHT)
    val matrix = Matrix().apply {
        translate(size.width / 2f, (size.height - DESIGN_HEIGHT * scale) / 2f)
        scale(if (mirrored) -scale else scale, scale)
    }
    return PathParser().parsePathString(HALF_BODY).toPath().apply { transform(matrix) }
}

/** Body outline to stand in; everything around it is dimmed. */
@Composable
internal fun BodySilhouetteOverlay(modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val right = halfBody(size, mirrored = false)
            val left = halfBody(size, mirrored = true)

            // One path for both halves, so they don't overlap visibly where they meet
            val outline = Path().apply {
                addPath(right)
                addPath(left)
            }
            val body = Path.combine(PathOperation.Union, right, left)
            val surroundings = Path.combine(
                PathOperation.Difference,
                Path().apply { addRect(Rect(0f, 0f, size.width, size.height)) },
                body
            )

            // Fades out above the save button instead of running behind it
            val fade = Brush.verticalGradient(
                0.84f to Color.White.copy(alpha = 0.9f),
                0.9f to Color.Transparent
            )
            val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

            onDrawBehind {
                drawPath(surroundings, Color.Black.copy(alpha = 0.4f))
                drawPath(outline, fade, style = stroke)
            }
        }
    )
}
