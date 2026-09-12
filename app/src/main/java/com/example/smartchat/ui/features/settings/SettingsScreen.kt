package com.example.smartchat.ui.features.settings

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = androidx.hilt.navigation.compose.hiltViewModel()
) {
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle(initialValue = true)
    val darkModeEnabled by viewModel.darkMode.collectAsStateWithLifecycle(initialValue = null)
    var showPrivacy by remember { mutableStateOf(false) }
    if (showPrivacy) androidx.compose.material3.AlertDialog(
        onDismissRequest = { showPrivacy = false }, title = { Text("Privacy") },
        text = { Text("Messages and profiles are stored in Firebase and cached on this device. Smart Reply sends up to four recent text messages to the configured Gemini service. Chats are not end-to-end encrypted. Profile names are discoverable by signed-in users. Signing out clears the local Room cache.") },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { showPrivacy = false }) { Text("Close") } }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            SettingsCategory(title = "Appearance")
            SettingsToggleItem(
                title = "Dark Mode",
                subtitle = "Use dark theme across the app",
                icon = Icons.Default.Palette,
                checked = darkModeEnabled ?: androidx.compose.foundation.isSystemInDarkTheme(),
                onCheckedChange = viewModel::setDarkMode
            )
            
            HorizontalDivider()
            
            SettingsCategory(title = "Notifications")
            SettingsToggleItem(
                title = "Push Notifications",
                subtitle = "Receive alerts for new messages",
                icon = Icons.Default.Notifications,
                checked = notificationsEnabled,
                onCheckedChange = viewModel::setNotificationsEnabled
            )

            HorizontalDivider()

            SettingsCategory(title = "Privacy & Security")
            SettingsClickableItem(
                title = "Privacy Policy",
                subtitle = "Read our terms and privacy policy",
                icon = Icons.Default.Security,
                onClick = { showPrivacy = true }
            )
        }
    }
}

@Composable
fun SettingsCategory(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
fun SettingsToggleItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    )
}

@Composable
fun SettingsClickableItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = { Icon(icon, contentDescription = null) },
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp)
    )
}
