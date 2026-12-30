package com.bodytracker.ui.photos

import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.exifinterface.media.ExifInterface
import com.bodytracker.R
import com.bodytracker.data.WeightEntry
import com.bodytracker.ui.common.EmptyState
import com.bodytracker.ui.common.LightSystemBarIcons
import com.bodytracker.ui.common.ScreenTitle
import com.bodytracker.ui.common.formatDate
import com.bodytracker.ui.common.formatDateTime
import com.bodytracker.ui.common.formatDayMonth
import com.bodytracker.ui.common.formatValue
import com.bodytracker.ui.home.HomeViewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads a photo upright. With [minSize] it is decoded at the smallest power-of-two
 * reduction that still covers that size, instead of at full resolution.
 */
private suspend fun loadBitmap(path: String, minSize: IntSize? = null): ImageBitmap? = withContext(Dispatchers.IO) {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, options)
    if (options.outWidth <= 0) return@withContext null  // missing or unreadable file

    val exif = ExifInterface(path)
    val orientation = exif.getAttributeInt(
        ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
    )
    options.inJustDecodeBounds = false
    if (minSize != null) {
        val swapped = orientation in ExifInterface.ORIENTATION_TRANSPOSE..ExifInterface.ORIENTATION_ROTATE_270
        val width = if (swapped) options.outHeight else options.outWidth
        val height = if (swapped) options.outWidth else options.outHeight
        options.inSampleSize = sampleSize(width, height, minSize)
    }
    val raw = BitmapFactory.decodeFile(path, options) ?: return@withContext null

    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.preScale(-1f, 1f) }
        ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f); matrix.preScale(-1f, 1f) }
    }
    val rotated = android.graphics.Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    if (rotated !== raw) raw.recycle()
    rotated.asImageBitmap()
}

private fun sampleSize(width: Int, height: Int, minSize: IntSize): Int {
    var sample = 1
    while (width / (sample * 2) >= minSize.width && height / (sample * 2) >= minSize.height) sample *= 2
    return sample
}

@Composable
fun PhotoGridScreen(
    viewModel: HomeViewModel,
    onOpenPhoto: (WeightEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val entries by viewModel.entries.collectAsState()
    val photoEntries = remember(entries) {
        // A backup brings the entries back, but not their photos
        entries.filter { entry -> entry.photoPath?.let { File(it).exists() } == true }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenTitle(stringResource(R.string.photos), Modifier.padding(horizontal = 24.dp))

        if (photoEntries.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.PhotoLibrary,
                title = stringResource(R.string.no_photos_title),
                text = stringResource(R.string.no_photos_text)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(photoEntries, key = { it.id }) { entry ->
                    GridImage(
                        entry = entry,
                        onClick = { onOpenPhoto(entry) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GridImage(entry: WeightEntry, onClick: () -> Unit) {
    val path = entry.photoPath ?: return
    var bitmap by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    var tileSize by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(path, tileSize) {
        if (tileSize != IntSize.Zero) bitmap = loadBitmap(path, tileSize)
    }

    Box(
        modifier = Modifier
            .aspectRatio(3f / 4f)
            .onSizeChanged { tileSize = it }
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = stringResource(R.string.photo_from, formatDate(entry.timestamp)),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Text(
            text = formatDayMonth(entry.timestamp),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))
                )
                .padding(start = 8.dp, end = 8.dp, top = 20.dp, bottom = 6.dp)
        )
    }
}

@Composable
fun PhotoViewerScreen(viewModel: HomeViewModel, entryId: Long, onClose: () -> Unit) {
    LightSystemBarIcons()

    val entries by viewModel.entries.collectAsState()
    val entry = entries.find { it.id == entryId }
    val path = entry?.photoPath
    if (path == null) {
        Box(Modifier.fillMaxSize().background(Color.Black))
        return
    }

    var bitmap by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path) { bitmap = loadBitmap(path) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 5f)
                    offset = if (scale == 1f) Offset.Zero
                    else Offset(
                        x = offset.x + pan.x,
                        y = offset.y + pan.y
                    )
                }
            }
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent))
                )
                .statusBarsPadding()
                .padding(start = 24.dp, end = 12.dp, top = 8.dp, bottom = 24.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    formatValue(entry.weightKg, stringResource(R.string.unit_kg)),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    formatDateTime(entry.timestamp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close), tint = Color.White)
            }
        }
    }
}
