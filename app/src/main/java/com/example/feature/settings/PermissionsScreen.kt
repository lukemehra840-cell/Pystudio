package com.example.feature.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassCard

@Composable
fun PermissionsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current
    val context = LocalContext.current

    fun checkNotificationsGranted(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    var notificationsGranted by remember { mutableStateOf(checkNotificationsGranted()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
        statusMessage = if (granted) {
            "Notification permission granted for Classroom updates."
        } else {
            "Notifications remain disabled. You can still view announcements inside the in-app Inbox."
        }
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .padding(horizontal = 16.dp)
                .testTag("permissions_screen")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("App Permissions", style = MaterialTheme.typography.titleMedium, color = tokens.strongText, fontWeight = FontWeight.Bold)
                    Text("Least-privilege Android security controls", style = MaterialTheme.typography.labelSmall, color = tokens.subtleText)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(top = 4.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = accent)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Classroom & Study Notifications", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                                    Text(
                                        text = if (notificationsGranted) "Status: Allowed" else "Status: Not Granted (Optional)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (notificationsGranted) syntax.terminalSuccess else tokens.subtleText
                                    )
                                }
                            }
                            Text(
                                text = "Used optionally to alert you about new classroom assignments, teacher replies, or marks. All core IDE and learning features work without this permission.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText
                            )
                            if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                Button(
                                    onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                                    modifier = Modifier.testTag("request_notifications_btn")
                                ) {
                                    Text("Allow Notifications")
                                }
                            }
                            statusMessage?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = accent)
                            }
                        }
                    }
                }

                item {
                    LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Storage, contentDescription = null, tint = syntax.terminalSuccess)
                                Text("Storage & Files (Zero Broad Permission)", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                            }
                            Text(
                                text = "PyStudio uses Android Storage Access Framework (SAF) and app-private workspace storage. It never requests broad READ_EXTERNAL_STORAGE or MANAGE_EXTERNAL_STORAGE permissions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText
                            )
                        }
                    }
                }

                item {
                    LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = syntax.terminalSuccess)
                                Text("Privacy Guarantee", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                            }
                            Text(
                                text = "Camera, Microphone, Contacts, SMS, and Location permissions are NOT declared or requested. Code runs locally offline; cloud classroom features use administrator-issued User ID authentication.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText
                            )
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("open_android_settings_btn")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null)
                        Spacer(Modifier.height(0.dp))
                        Text("  Open Android System App Settings")
                    }
                }
            }
        }
    }
}
