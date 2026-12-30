package com.bodytracker.ui.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bodytracker.R
import com.bodytracker.data.WeightEntry
import com.bodytracker.ui.common.BigReadout
import com.bodytracker.ui.common.ScreenTitle
import com.bodytracker.ui.common.formatChange
import com.bodytracker.ui.common.formatDate
import com.bodytracker.ui.common.formatNumber
import kotlinx.coroutines.delay

private const val WEIGHT_MIN  = 30f
private const val WEIGHT_MAX  = 250f

@Composable
fun HomeScreen(
    navController: NavController,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
) {
    val context = LocalContext.current
    val weightKg by viewModel.weightKg.collectAsState()
    val latestEntry by viewModel.latestEntry.collectAsState()
    val hasCamera = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) navController.navigate("camera") }

    fun onNextClick() {
        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        if (ok) navController.navigate("camera") else permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScreenTitle(stringResource(R.string.weight), Modifier.weight(1f))
                IconButton(
                    onClick = { navController.navigate("settings") },
                    modifier = Modifier.offset(x = 12.dp)  // icon, not touch area, on the margin
                ) {
                    Icon(
                        Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.settings),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BigReadout(formatNumber(weightKg), stringResource(R.string.unit_kg))
                Spacer(Modifier.height(4.dp))
                Text(
                    text = comparisonText(weightKg, latestEntry),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(36.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    StepButton(
                        icon               = Icons.Default.Remove,
                        contentDescription = stringResource(R.string.decrease),
                        enabled            = weightKg > WEIGHT_MIN,
                        onAction           = viewModel::decrementWeight
                    )
                    StepButton(
                        icon               = Icons.Default.Add,
                        contentDescription = stringResource(R.string.increase),
                        enabled            = weightKg < WEIGHT_MAX,
                        onAction           = viewModel::incrementWeight
                    )
                }
            }

            Column(
                modifier = Modifier.padding(top = 24.dp, bottom = if (hasCamera) 8.dp else 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = if (hasCamera) ::onNextClick else viewModel::saveEntry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    if (hasCamera) {
                        Text(stringResource(R.string.next), style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(stringResource(R.string.save), style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (hasCamera) {
                    TextButton(onClick = viewModel::saveEntry, modifier = Modifier.padding(top = 4.dp)) {
                        Text(stringResource(R.string.save_without_photo))
                    }
                }
            }
        }
    }
}

@Composable
private fun comparisonText(weightKg: Float, latest: WeightEntry?): String {
    if (latest == null) return stringResource(R.string.first_entry)
    val change = formatChange(from = latest.weightKg, to = weightKg, unit = stringResource(R.string.unit_kg))
        ?: return stringResource(R.string.same_as_on, formatDate(latest.timestamp))
    return stringResource(R.string.change_since, change, formatDate(latest.timestamp))
}

/**
 * A circular icon button that fires [onAction] on press, then auto-repeats
 * after a short delay while the finger is held down.
 */
@Composable
private fun StepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onAction: () -> Unit
) {
    val currentOnAction by rememberUpdatedState(onAction)
    val currentEnabled by rememberUpdatedState(enabled)
    var held by remember { mutableStateOf(false) }

    LaunchedEffect(held) {
        if (held) {
            delay(350)               // pause before auto-repeat
            while (held) {
                currentOnAction()
                delay(80)            // repeat interval
            }
        }
    }

    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        when {
            !enabled -> colors.surfaceVariant
            held -> colors.primary
            else -> colors.primaryContainer
        },
        label = "stepContainer"
    )
    val iconColor by animateColorAsState(
        when {
            !enabled -> colors.onSurface.copy(alpha = 0.38f)
            held -> colors.onPrimary
            else -> colors.onPrimaryContainer
        },
        label = "stepIcon"
    )

    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(containerColor)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (!enabled) disabled()
                onClick { if (currentEnabled) currentOnAction(); currentEnabled }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        if (currentEnabled) {
                            currentOnAction()
                            held = true
                            tryAwaitRelease()
                            held = false
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(28.dp),
            tint = iconColor
        )
    }
}
