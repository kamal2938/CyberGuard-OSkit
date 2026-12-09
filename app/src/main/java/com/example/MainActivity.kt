package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.InAppUpdateManager
import com.example.ui.CyberGuardRootScreen
import com.example.ui.CyberGuardViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private var pendingIntentState by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        InAppUpdateManager.ensureNotificationChannel(applicationContext)
        pendingIntentState = intent

        setContent {
            MyApplicationTheme {
                val viewModel: CyberGuardViewModel = viewModel(
                    factory = CyberGuardViewModel.Factory(applicationContext)
                )
                val latestIntent = pendingIntentState
                LaunchedEffect(latestIntent) {
                    if (latestIntent != null) {
                        viewModel.handleNotificationLaunchIntent(latestIntent)
                        pendingIntentState = null
                    }
                }
                CyberGuardRootScreen(
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingIntentState = intent
    }
}
