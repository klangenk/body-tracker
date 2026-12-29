package com.bodytracker.ui.camera

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume

@Composable
fun CameraScreen(onSave: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember { PreviewView(context) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    var isCapturing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val cameraProvider = context.getCameraProvider()
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageCapture
            )
        } catch (e: Exception) {
            // Back camera not available — fall back to front camera
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    preview,
                    imageCapture
                )
            } catch (ex: Exception) {
                ex.printStackTrace()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Camera preview
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Body silhouette overlay
        BodySilhouetteOverlay()

        // Back button
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(8.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.4f))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White
            )
        }

        // Save button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 40.dp)
        ) {
            if (isCapturing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(72.dp),
                    color = Color.White
                )
            } else {
                Button(
                    onClick = {
                        if (!isCapturing) {
                            isCapturing = true
                            capturePhoto(context, imageCapture,
                                onSuccess = { path ->
                                    isCapturing = false
                                    onSave(path)
                                },
                                onError = { isCapturing = false }
                            )
                        }
                    },
                    modifier = Modifier.padding(horizontal = 32.dp).fillMaxWidth().height(60.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save", fontSize = 18.sp)
                }
            }
        }
    }
}

private fun capturePhoto(
    context: Context,
    imageCapture: ImageCapture,
    onSuccess: (String) -> Unit,
    onError: () -> Unit
) {
    val photosDir = context.filesDir.resolve("photos").also { it.mkdirs() }
    val photoFile = File(photosDir, "photo_${System.currentTimeMillis()}.jpg")
    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                onSuccess(photoFile.absolutePath)
            }

            override fun onError(exception: ImageCaptureException) {
                exception.printStackTrace()
                onError()
            }
        }
    )
}

private suspend fun Context.getCameraProvider(): ProcessCameraProvider =
    suspendCancellableCoroutine { cont ->
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener(
            { cont.resume(future.get()) },
            ContextCompat.getMainExecutor(this)
        )
    }

@Composable
private fun BodySilhouetteOverlay() {
    val overlayColor = Color.White.copy(alpha = 0.4f)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val strokeStyle = Stroke(
            width = 2.5f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // Head (oval at top-center)
        val headRadiusX = w * 0.135f
        val headRadiusY = w * 0.18f
        val headCy = h * 0.29f
        drawOval(
            color = overlayColor,
            topLeft = androidx.compose.ui.geometry.Offset(cx - headRadiusX, headCy - headRadiusY),
            size = androidx.compose.ui.geometry.Size(headRadiusX * 2, headRadiusY * 2),
            style = strokeStyle
        )

        // Body path
        val neckY = headCy + headRadiusY
        val shoulderY = h * 0.41f
        val shoulderW = w * 0.33f
        val waistY = h * 0.67f
        val waistW = w * 0.209f
        val hipY = h * 0.74f
        val hipW = w * 0.275f
        val kneeY = h * 0.91f
        val kneeW = w * 0.11f
        val ankleY = h * 1.07f
        val ankleW = w * 0.088f
        val footY = h * 1.10f
        val footW = w * 0.11f

        // Left side
        val leftPath = Path().apply {
            moveTo(cx, neckY)
            // neck to shoulder
            cubicTo(cx, shoulderY * 0.85f, cx - shoulderW * 0.5f, shoulderY * 0.9f, cx - shoulderW, shoulderY)
            // shoulder to waist
            cubicTo(cx - shoulderW * 1.02f, shoulderY + (waistY - shoulderY) * 0.3f, cx - waistW * 1.1f, waistY * 0.9f, cx - waistW, waistY)
            // waist to hip
            cubicTo(cx - waistW * 1.0f, waistY + (hipY - waistY) * 0.3f, cx - hipW * 1.05f, hipY * 0.97f, cx - hipW, hipY)
            // hip to knee
            cubicTo(cx - hipW * 0.95f, hipY + (kneeY - hipY) * 0.3f, cx - kneeW * 1.3f, kneeY * 0.97f, cx - kneeW, kneeY)
            // knee to ankle
            cubicTo(cx - kneeW * 0.95f, kneeY + (ankleY - kneeY) * 0.3f, cx - ankleW * 1.2f, ankleY * 0.98f, cx - ankleW, ankleY)
            // ankle to foot
            lineTo(cx - footW, footY)
        }
        drawPath(leftPath, overlayColor, style = strokeStyle)

        // Right side (mirrored)
        val rightPath = Path().apply {
            moveTo(cx, neckY)
            cubicTo(cx, shoulderY * 0.85f, cx + shoulderW * 0.5f, shoulderY * 0.9f, cx + shoulderW, shoulderY)
            cubicTo(cx + shoulderW * 1.02f, shoulderY + (waistY - shoulderY) * 0.3f, cx + waistW * 1.1f, waistY * 0.9f, cx + waistW, waistY)
            cubicTo(cx + waistW * 1.0f, waistY + (hipY - waistY) * 0.3f, cx + hipW * 1.05f, hipY * 0.97f, cx + hipW, hipY)
            cubicTo(cx + hipW * 0.95f, hipY + (kneeY - hipY) * 0.3f, cx + kneeW * 1.3f, kneeY * 0.97f, cx + kneeW, kneeY)
            cubicTo(cx + kneeW * 0.95f, kneeY + (ankleY - kneeY) * 0.3f, cx + ankleW * 1.2f, ankleY * 0.98f, cx + ankleW, ankleY)
            lineTo(cx + footW, footY)
        }
        drawPath(rightPath, overlayColor, style = strokeStyle)
    }
}
