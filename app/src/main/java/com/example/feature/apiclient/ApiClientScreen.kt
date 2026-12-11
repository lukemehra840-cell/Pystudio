package com.example.feature.apiclient

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassCard
import com.example.core.glass.LiquidGlassPill
import com.example.core.server.LocalServerState
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class ApiHeaderPair(val key: String, val value: String)

data class ApiResponseSnapshot(
    val method: String,
    val url: String,
    val statusCode: Int,
    val statusMessage: String,
    val durationMs: Long,
    val sizeBytes: Int,
    val headers: List<Pair<String, String>>,
    val bodyPretty: String,
    val error: String? = null
)

private val HTTP_METHODS = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")

object ApiClientExecutor {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun execute(
        method: String,
        url: String,
        headers: List<ApiHeaderPair>,
        bodyText: String
    ): ApiResponseSnapshot = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        try {
            val builder = Request.Builder().url(url.trim())
            var contentType = "application/json; charset=utf-8"
            headers.forEach { pair ->
                val k = pair.key.trim()
                val v = pair.value.trim()
                if (k.isNotEmpty()) {
                    builder.header(k, v)
                    if (k.equals("Content-Type", ignoreCase = true)) contentType = v
                }
            }
            val needsBody = method in setOf("POST", "PUT", "PATCH")
            val body = if (needsBody) bodyText.toRequestBody(contentType.toMediaTypeOrNull()) else null
            builder.method(method, body)

            client.newCall(builder.build()).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - started
                val rawBody = resp.body?.string().orEmpty()
                val respHeaders = resp.headers.names().sorted().map { name ->
                    name to (resp.headers[name] ?: "")
                }
                ApiResponseSnapshot(
                    method = method,
                    url = url.trim(),
                    statusCode = resp.code,
                    statusMessage = resp.message,
                    durationMs = elapsed,
                    sizeBytes = rawBody.toByteArray(Charsets.UTF_8).size,
                    headers = respHeaders,
                    bodyPretty = prettyFormatBody(rawBody)
                )
            }
        } catch (e: Exception) {
            ApiResponseSnapshot(
                method = method,
                url = url.trim(),
                statusCode = 0,
                statusMessage = "Network Error",
                durationMs = System.currentTimeMillis() - started,
                sizeBytes = 0,
                headers = emptyList(),
                bodyPretty = "",
                error = e.message ?: e::class.java.simpleName
            )
        }
    }

    fun prettyFormatBody(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "(empty body)"
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) return raw
        val out = StringBuilder(trimmed.length + 64)
        var indent = 0
        var inString = false
        var escaped = false
        for (ch in trimmed) {
            if (inString) {
                out.append(ch)
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> {
                        inString = true
                        out.append(ch)
                    }
                    '{', '[' -> {
                        out.append(ch)
                        indent++
                        out.append('\n').append("  ".repeat(indent))
                    }
                    '}', ']' -> {
                        indent = (indent - 1).coerceAtLeast(0)
                        out.append('\n').append("  ".repeat(indent)).append(ch)
                    }
                    ',' -> {
                        out.append(ch).append('\n').append("  ".repeat(indent))
                    }
                    ':' -> {
                        out.append(": ")
                    }
                    ' ', '\n', '\r', '\t' -> Unit
                    else -> out.append(ch)
                }
            }
        }
        return out.toString()
    }
}

@Composable
fun ApiClientScreen(
    serverState: LocalServerState,
    onBack: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var selectedMethod by remember { mutableStateOf("GET") }
    var urlText by remember {
        mutableStateOf(
            if (serverState.isRunning) serverState.url else "https://jsonplaceholder.typicode.com/todos/1"
        )
    }
    var requestTab by remember { mutableStateOf(0) } // 0=Headers, 1=Body, 2=History
    val headers = remember { mutableStateListOf(ApiHeaderPair("Accept", "application/json")) }
    var newHeaderKey by remember { mutableStateOf("") }
    var newHeaderVal by remember { mutableStateOf("") }
    var bodyText by remember { mutableStateOf("{\n  \"name\": \"PyStudio\",\n  \"status\": \"ok\"\n}") }
    var isSending by remember { mutableStateOf(false) }
    var showResponseHeaders by remember { mutableStateOf(false) }
    var lastResponse by remember { mutableStateOf<ApiResponseSnapshot?>(null) }
    val history = remember { mutableStateListOf<ApiResponseSnapshot>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("api_client_screen")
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
                modifier = Modifier.size(44.dp).testTag("api_client_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("API Client", style = MaterialTheme.typography.titleLarge, color = tokens.strongText)
                Text("REST & Localhost HTTP Request Tester", style = MaterialTheme.typography.labelMedium, color = tokens.subtleText)
            }
            Icon(Icons.Rounded.Http, contentDescription = null, tint = accent)
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Request Builder Card
            item {
                LiquidGlassCard(elevated = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Method selector
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HTTP_METHODS.forEach { m ->
                                val selected = selectedMethod == m
                                val color = methodColor(m, accent)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) color.copy(alpha = 0.22f) else tokens.surfaceGlass)
                                        .border(1.dp, if (selected) color else tokens.dividerColor, RoundedCornerShape(10.dp))
                                        .clickable { selectedMethod = m }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        m,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) color else tokens.subtleText
                                    )
                                }
                            }
                        }

                        // URL Input
                        OutlinedTextField(
                            value = urlText,
                            onValueChange = { urlText = it },
                            label = { Text("Endpoint URL") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("api_url_input")
                        )

                        // Quick URL chips + Send Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (serverState.isRunning) {
                                    SmallPresetPill("Localhost :${serverState.port}") {
                                        urlText = serverState.url
                                    }
                                }
                                SmallPresetPill("Sample JSON") {
                                    urlText = "https://jsonplaceholder.typicode.com/todos/1"
                                    selectedMethod = "GET"
                                }
                            }

                            Button(
                                onClick = {
                                    if (!isSending && urlText.isNotBlank()) {
                                        isSending = true
                                        scope.launch {
                                            val result = ApiClientExecutor.execute(
                                                method = selectedMethod,
                                                url = urlText,
                                                headers = headers.toList(),
                                                bodyText = bodyText
                                            )
                                            lastResponse = result
                                            history.add(0, result)
                                            if (history.size > 20) history.removeAt(history.lastIndex)
                                            isSending = false
                                        }
                                    }
                                },
                                enabled = !isSending && urlText.isNotBlank(),
                                modifier = Modifier.testTag("api_send_btn")
                            ) {
                                if (isSending) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                } else {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSending) "Sending" else "Send")
                            }
                        }

                        // Sub-tabs: Headers / Body / History
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Headers (${headers.size})", "JSON Body", "History (${history.size})").forEachIndexed { idx, label ->
                                val active = requestTab == idx
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) accent.copy(alpha = 0.18f) else Color.Transparent)
                                        .clickable { requestTab = idx }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        label,
                                        fontSize = 12.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (active) accent else tokens.subtleText
                                    )
                                }
                            }
                        }

                        when (requestTab) {
                            0 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    headers.forEachIndexed { idx, h ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(syntax.editorBackground.copy(alpha = 0.55f))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${h.key}: ${h.value}",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 11.sp,
                                                color = tokens.strongText,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { headers.removeAt(idx) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Remove header", tint = tokens.subtleText, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = newHeaderKey,
                                            onValueChange = { newHeaderKey = it },
                                            placeholder = { Text("Header", fontSize = 11.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = newHeaderVal,
                                            onValueChange = { newHeaderVal = it },
                                            placeholder = { Text("Value", fontSize = 11.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                if (newHeaderKey.isNotBlank()) {
                                                    headers.add(ApiHeaderPair(newHeaderKey.trim(), newHeaderVal.trim()))
                                                    newHeaderKey = ""
                                                    newHeaderVal = ""
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Add header", tint = accent)
                                        }
                                    }
                                }
                            }
                            1 -> {
                                OutlinedTextField(
                                    value = bodyText,
                                    onValueChange = { bodyText = it },
                                    label = { Text("Request Body (JSON / Text)") },
                                    minLines = 4,
                                    maxLines = 8,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            2 -> {
                                if (history.isEmpty()) {
                                    Text("No requests sent in this session yet.", style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        history.take(8).forEach { h ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(syntax.editorBackground.copy(alpha = 0.5f))
                                                    .clickable {
                                                        selectedMethod = h.method
                                                        urlText = h.url
                                                        lastResponse = h
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(h.method, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = methodColor(h.method, accent))
                                                Text(h.url, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = tokens.strongText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                Text("${h.statusCode}", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = if (h.statusCode in 200..299) Color(0xFF10B981) else Color(0xFFEF4444))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Response Card
            lastResponse?.let { resp ->
                item {
                    LiquidGlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val ok = resp.statusCode in 200..299 && resp.error == null
                                val badgeColor = if (ok) Color(0xFF10B981) else Color(0xFFEF4444)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(badgeColor.copy(alpha = 0.18f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (resp.error != null) "ERROR" else "${resp.statusCode} ${resp.statusMessage}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor
                                        )
                                    }
                                    Text(
                                        "${resp.durationMs}ms • ${resp.sizeBytes}B",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = tokens.subtleText
                                    )
                                }

                                Row {
                                    SmallPresetPill(if (showResponseHeaders) "Body" else "Headers (${resp.headers.size})") {
                                        showResponseHeaders = !showResponseHeaders
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(resp.bodyPretty)) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy response", tint = accent, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(syntax.editorBackground)
                                    .padding(12.dp)
                            ) {
                                if (resp.error != null) {
                                    Text(
                                        resp.error,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        color = Color(0xFFEF4444)
                                    )
                                } else if (showResponseHeaders) {
                                    Text(
                                        resp.headers.joinToString("\n") { "${it.first}: ${it.second}" }.ifBlank { "(no headers)" },
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = tokens.strongText
                                    )
                                } else {
                                    Text(
                                        resp.bodyPretty.take(10_000),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.5.sp,
                                        color = tokens.strongText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallPresetPill(label: String, onClick: () -> Unit) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(label, fontSize = 11.sp, color = accent, fontWeight = FontWeight.Medium)
    }
}

private fun methodColor(method: String, fallback: Color): Color = when (method) {
    "GET" -> Color(0xFF10B981)
    "POST" -> Color(0xFF38BDF8)
    "PUT", "PATCH" -> Color(0xFFF59E0B)
    "DELETE" -> Color(0xFFEF4444)
    else -> fallback
}
