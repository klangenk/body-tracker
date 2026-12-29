package com.bodytracker.ui.common

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat

/** For screens that are black in both themes: light system bar icons while they are open. */
@Composable
fun LightSystemBarIcons() {
    val window = (LocalContext.current as? Activity)?.window ?: return
    DisposableEffect(window) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val statusBefore = controller.isAppearanceLightStatusBars
        val navigationBefore = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        onDispose {
            controller.isAppearanceLightStatusBars = statusBefore
            controller.isAppearanceLightNavigationBars = navigationBefore
        }
    }
}
