package com.example.feature.servers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.ProjectEntity
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.glass.LiquidGlassCard
import com.example.core.glass.LiquidGlassPill
import com.example.core.server.HttpRequestLog
import com.example.core.server.LocalServerState
import kotlinx.coroutines.delay

@Composable
fun ServerManagerScreen(
    serverState: LocalServerState,
    activeProject: ProjectEntity?,
    onStartServer: (port: Int, liveReload: Boolean, spaFallback: Boolean, allowLan: Boolean) -> Unit,
    onStopServer: () -> Unit,
    onClearLogs: () -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onBack: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val clipboard = LocalClipboardManager.current

    var portText by remember(serverState.port) { mutableStateOf(serverState.port.toString()) }
    var liveReload by remember(serverState.liveReloadEnabled) { mutableStateOf(serverState.liveReloadEnabled) }
    var spaFallback by remember(serverState.spaFallback) { mutableStateOf(serverState.spaFallback) }
    var allowLan by remember(serverState.allowLanAccess) { mutableStateOf(serverState.allowLanAccess) }
    var showLanWarning by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf(false) }
    var uptimeSec by remember { mutableLongStateOf(0L) }

    LaunchedEffect(serverState.isRunning, serverState.startedAtMs) {
        while (serverState.isRunning && serverState.startedAtMs > 0L) {
            uptimeSec = ((System.currentTimeMillis() - serverState.startedAtMs) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
        if (!serverState.isRunning) uptimeSec = 0L
    }

    LaunchedEffect(copiedNotice) {
        if (copiedNotice) {
            delay(1600L)
            copiedNotice = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("server_manager_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassPill(
                onClick = onBack,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("servers_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Localhost Server Manager", style = MaterialTheme.typography.titleLarge, color = tokens.strongText)
                Text(
                    "Embedded HTTP/1.1 + SSE Live Reload Engine",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.subtleText
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (serverState.isRunning) Color(0xFF10B981).copy(alpha = 0.18f)
                        else tokens.subtleText.copy(alpha = 0.14f)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (serverState.isRunning) Color(0xFF10B981) else tokens.subtleText)
                    )
                    Text(
                        text = if (serverState.isRunning) "LIVE :${serverState.port}" else "STOPPED",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (serverState.isRunning) Color(0xFF10B981) else tokens.subtleText
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Active Status Card
            item {
                LiquidGlassCard(elevated = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Dns, contentDescription = null, tint = accent)
                            Text(
                                text = activeProject?.name ?: "No active project",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.strongText,
                                modifier = Modifier.weight(1f)
                            )
                            if (serverState.isRunning) {
                                Text(
                                    text = formatUptime(uptimeSec),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = tokens.subtleText
                                )
                            }
                        }

                        if (serverState.isRunning) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.12f))
                                    .clickable {
                                        clipboard.setText(AnnotatedString(serverState.url))
                                        copiedNotice = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        serverState.url,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        "${serverState.requestCount} requests • ${if (serverState.liveReloadEnabled) "SSE Live Reload ON" else "Live Reload OFF"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.subtleText
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (copiedNotice) {
                                        Text("Copied", fontSize = 11.sp, color = Color(0xFF10B981), fontWeight = FontWeight.SemiBold)
                                    }
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy server URL", tint = accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        serverState.lastError?.let { err ->
                            Text(err, color = Color(0xFFEF4444), style = MaterialTheme.typography.bodySmall)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (serverState.isRunning) {
                                Button(
                                    onClick = { onOpenInBrowser(serverState.url) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("server_open_browser_btn")
                                ) {
                                    Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Preview")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val parsedPort = portText.toIntOrNull()?.coerceIn(1024, 65535) ?: 5500
                                        onStartServer(parsedPort, liveReload, spaFallback, allowLan)
                                    },
                                    modifier = Modifier.testTag("server_restart_btn")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Restart", modifier = Modifier.size(18.dp))
                                }
                                Button(
                                    onClick = onStopServer,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                    modifier = Modifier.testTag("server_stop_btn")
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Stop", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Stop")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        val parsedPort = portText.toIntOrNull()?.coerceIn(1024, 65535) ?: 5500
                                        onStartServer(parsedPort, liveReload, spaFallback, allowLan)
                                    },
                                    enabled = activeProject != null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("server_start_btn")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Start Localhost Server")
                                }
                            }
                        }
                    }
                }
            }

            // Server Configuration
            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Server Configuration", style = MaterialTheme.typography.titleMedium, color = tokens.strongText)

                        OutlinedTextField(
                            value = portText,
                            onValueChange = { txt -> portText = txt.filter { it.isDigit() }.take(5) },
                            label = { Text("Port (1024 – 65535)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("server_port_input")
                        )

                        ServerToggleRow(
                            title = "Live Reload (SSE)",
                            subtitle = "Hot-swap CSS stylesheets and auto-refresh HTML/JS on save",
                            checked = liveReload,
                            onCheckedChange = { liveReload = it }
                        )

                        ServerToggleRow(
                            title = "SPA History Fallback",
                            subtitle = "Route unknown paths to index.html for client-side routers",
                            checked = spaFallback,
                            onCheckedChange = { spaFallback = it }
                        )

                        ServerToggleRow(
                            title = "Allow LAN Device Access (0.0.0.0)",
                            subtitle = "Off by default (binds strictly to loopback 127.0.0.1)",
                            checked = allowLan,
                            onCheckedChange = { enable ->
                                if (enable) showLanWarning = true else allowLan = false
                            }
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.10f))
                                .padding(10.dp)
                        ) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                            Text(
                                "Path confinement is strictly enforced: requests outside the active project folder return 403 Forbidden.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText
                            )
                        }
                    }
                }
            }

            // Runtime capability honesty card
            item {
                LiquidGlassCard {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Available Server Runtimes", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                            Text(
                                "• Static & Live Reload HTTP/1.1 Server: Built-in & ready offline (HTML, CSS, JS, JSON, SVG, assets).\n" +
                                    "• Node.js / npm / Vite / Flask / FastAPI runtimes: Not bundled in this APK (no fake emulation).",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtleText
                            )
                        }
                    }
                }
            }

            // Live Request Logs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "HTTP Request Log (${serverState.logs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.strongText
                    )
                    if (serverState.logs.isNotEmpty()) {
                        IconButton(onClick = onClearLogs, modifier = Modifier.testTag("server_clear_logs_btn")) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear logs", tint = tokens.subtleText)
                        }
                    }
                }
            }

            if (serverState.logs.isEmpty()) {
                item {
                    LiquidGlassCard {
                        Text(
                            if (serverState.isRunning) "Waiting for HTTP requests on ${serverState.url}..."
                            else "Start the server and preview a web project to inspect live HTTP requests here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.subtleText
                        )
                    }
                }
            } else {
                items(serverState.logs, key = { it.id }) { log ->
                    RequestLogRow(log)
                }
            }
        }
    }

    if (showLanWarning) {
        AlertDialog(
            onDismissRequest = { showLanWarning = false },
            title = { Text("Enable LAN Access?") },
            text = {
                Text(
                    "Binding to 0.0.0.0 exposes files inside the active project folder to other devices on your current Wi-Fi network without authentication. Continue only on a trusted local network."
                )
            },
            confirmButton = {
                Button(onClick = {
                    allowLan = true
                    showLanWarning = false
                }) { Text("Enable LAN") }
            },
            dismissButton = {
                TextButton(onClick = { showLanWarning = false }) { Text("Keep Localhost Only") }
            }
        )
    }
}

@Composable
private fun ServerToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = tokens.strongText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun RequestLogRow(log: HttpRequestLog) {
    val tokens = LocalGlassTokens.current
    val statusColor = when {
        log.statusCode in 200..299 -> Color(0xFF10B981)
        log.statusCode in 300..399 -> Color(0xFF38BDF8)
        log.statusCode == 403 -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    LiquidGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(statusColor.copy(alpha = 0.16f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${log.statusCode}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }
            Text(
                text = log.method,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.strongText
            )
            Text(
                text = log.path,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                color = tokens.strongText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${log.durationMs}ms",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = tokens.subtleText
            )
        }
    }
}

private fun formatUptime(sec: Long): String {
    val m = sec / 60
    val s = sec % 60
    return if (m > 0) "${m}m ${s}s" else "${s}s"
}
