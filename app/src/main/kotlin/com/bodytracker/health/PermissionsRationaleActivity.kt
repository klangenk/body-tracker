package com.bodytracker.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bodytracker.ui.common.ScreenTitle
import com.bodytracker.ui.theme.BodyTrackerTheme

/** Opened by Health Connect when the user asks why the app wants access; required for permissions. */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BodyTrackerTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        Modifier
                            .verticalScroll(rememberScrollState())
                            .safeDrawingPadding()
                            .padding(horizontal = 24.dp)
                    ) {
                        ScreenTitle("Your health data")
                        Text(
                            "Body Tracker copies the weights you enter, with date and time, to Health " +
                                "Connect. Apps you allow there, such as Google Health, can then read them.\n\n" +
                                "Body Tracker doesn't read anything from Health Connect. Your photos " +
                                "are never shared and stay in the app.\n\n" +
                                "You can stop this at any time in the settings of Body Tracker or in " +
                                "Health Connect. Weights already copied can be deleted in Health Connect.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
    }
}
