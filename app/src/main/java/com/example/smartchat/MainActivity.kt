package com.example.smartchat

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.smartchat.data.repository.PresenceManager
import com.example.smartchat.ui.navigation.Routes
import com.example.smartchat.ui.navigation.SmartChatNavGraph
import com.example.smartchat.ui.root.RootViewModel
import com.example.smartchat.ui.theme.SmartChatTheme
import com.example.smartchat.util.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var presence: PresenceManager
    private var pendingConversation by mutableStateOf<String?>(null)
    private val notificationPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        if (Build.VERSION.SDK_INT >= 33) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        enableEdgeToEdge()
        setContent { SmartChatAppRoot(pendingConversation = pendingConversation, onConsumed = { pendingConversation = null }) }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); handleIntent(intent) }
    private fun handleIntent(intent: Intent?) {
        pendingConversation = intent?.getStringExtra(NotificationHelper.EXTRA_CONVERSATION_ID)
            ?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{1,128}")) }
    }
    override fun onStart() { super.onStart(); presence.setForeground(true) }
    override fun onStop() { presence.setForeground(false); super.onStop() }
}

@Composable
private fun SmartChatAppRoot(
    pendingConversation: String?,
    onConsumed: () -> Unit,
    rootViewModel: RootViewModel = hiltViewModel()
) {
    val loggedIn by rootViewModel.isLoggedIn.collectAsStateWithLifecycle(initialValue = null)
    val darkMode by rootViewModel.darkMode.collectAsStateWithLifecycle(initialValue = null)
    SmartChatTheme(darkTheme = darkMode ?: androidx.compose.foundation.isSystemInDarkTheme()) {
        Surface(modifier = Modifier.fillMaxSize()) {
            if (loggedIn == null) {
                androidx.compose.material3.CircularProgressIndicator()
            } else key(loggedIn) {
                val navController = rememberNavController()
                SmartChatNavGraph(navController, if (loggedIn == true) Routes.CONVERSATIONS else Routes.LOGIN)
                LaunchedEffect(pendingConversation, loggedIn) {
                    if (loggedIn == true && pendingConversation != null) {
                        navController.navigate(Routes.chat(pendingConversation, "Chat")) { launchSingleTop = true }
                        onConsumed()
                    }
                }
            }
        }
    }
}
