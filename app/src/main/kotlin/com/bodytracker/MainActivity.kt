package com.bodytracker

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.bodytracker.navigation.AppNavigation
import com.bodytracker.ui.theme.BodyTrackerTheme

/** AppCompat provides the language setting on Android 12 and lower. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BodyTrackerTheme {
                AppNavigation()
            }
        }
    }
}
