package com.example.smartchat

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.smartchat.ui.navigation.Routes
import com.example.smartchat.ui.navigation.SmartChatNavGraph
import com.example.smartchat.ui.root.RootViewModel
import com.example.smartchat.ui.theme.SmartChatTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlin.text.Typography.dagger

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* no-op; user may deny */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        enableEdgeToEdge()
        setContent {
            SmartChatTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SmartChatAppRoot()
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun SmartChatAppRoot(
    rootViewModel: RootViewModel = hiltViewModel()
) {
    val isLoggedIn by rootViewModel.isLoggedIn.collectAsStateWithLifecycle(initialValue = false)
    val navController = rememberNavController()
    val startDestination = if (isLoggedIn) Routes.CONVERSATIONS else Routes.LOGIN

    SmartChatNavGraph(
        navController = navController,
        startDestination = startDestination
    )
}
