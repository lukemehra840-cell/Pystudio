package com.example.feature.packages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassPill
import com.example.core.glass.LiquidGlassSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class InstalledModuleInfo(
    val name: String,
    val version: String,
    val summary: String,
    val offlineReady: Boolean = true
)

data class PypiLookupResult(
    val name: String,
    val version: String,
    val summary: String,
    val compatibilityNote: String,
    val isPurePythonLikely: Boolean
)

object StdlibInventory {
    val bundledModules = listOf(
        InstalledModuleInfo("math", "3.12 stdlib", "Mathematical functions (sqrt, trig, log, factorial, gcd, lcm)"),
        InstalledModuleInfo("random", "3.12 stdlib", "Pseudo-random number & sequence generators"),
        InstalledModuleInfo("json", "3.12 stdlib", "RFC 8259 JSON encoder and decoder"),
        InstalledModuleInfo("os / os.path", "3.12 stdlib", "Workspace-sandboxed filesystem and path helpers"),
        InstalledModuleInfo("sys", "3.12 stdlib", "Runtime version, argv, path, and exit utilities"),
        InstalledModuleInfo("time", "3.12 stdlib", "Clocks, sleep, and timestamp formatting"),
        InstalledModuleInfo("datetime", "3.12 stdlib", "Date and timestamp constructors"),
        InstalledModuleInfo("re", "3.12 stdlib", "Regular expression matching, search, findall, and substitution"),
        InstalledModuleInfo("statistics", "3.12 stdlib", "Mean, median, mode, variance, and standard deviation"),
        InstalledModuleInfo("collections", "3.12 stdlib", "Specialized containers including Counter"),
        InstalledModuleInfo("itertools", "3.12 stdlib", "Combinatoric & functional iteration tools"),
        InstalledModuleInfo("functools", "3.12 stdlib", "Higher-order function helpers including reduce"),
        InstalledModuleInfo("csv", "3.12 stdlib", "CSV tabular file parsing"),
        InstalledModuleInfo("hashlib", "3.12 stdlib", "MD5, SHA-1, SHA-256, and SHA-512 cryptographic digests"),
        InstalledModuleInfo("base64", "3.12 stdlib", "Base64 data encoding and decoding"),
        InstalledModuleInfo("string", "3.12 stdlib", "Common ASCII and punctuation constants"),
        InstalledModuleInfo("copy / textwrap / pprint", "3.12 stdlib", "Deep copy, dedent/indent, and pretty printing")
    )
}

@Composable
fun PackageManagerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current
    val scope = rememberCoroutineScope()
    val httpClient = remember { OkHttpClient() }

    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var lookupResult by remember { mutableStateOf<PypiLookupResult?>(null) }
    var lookupError by remember { mutableStateOf<String?>(null) }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 12.dp)
        ) {
            LiquidGlassSurface(
                cornerRadius = 16.dp,
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
                    }
                    Column {
                        Text("Package Manager", style = MaterialTheme.typography.titleSmall, color = tokens.strongText)
                        Text("${StdlibInventory.bundledModules.size} offline modules • Live PyPI metadata search", style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                }
            }

            // Live PyPI Search Box
            LiquidGlassSurface(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Query PyPI package (e.g. requests, numpy)", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pypi_search_input")
                        )
                        LiquidGlassPill(
                            onClick = {
                                val pkg = query.trim().lowercase()
                                if (pkg.isEmpty()) return@LiquidGlassPill
                                searching = true
                                lookupError = null
                                lookupResult = null
                                scope.launch {
                                    val res = lookupPypiPackage(httpClient, pkg)
                                    searching = false
                                    res.onSuccess { lookupResult = it }
                                        .onFailure { lookupError = it.message }
                                }
                            },
                            highlighted = true,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("pypi_search_button")
                        ) {
                            if (searching) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accent)
                            } else {
                                Icon(Icons.Rounded.Search, contentDescription = "Search PyPI", tint = accent, modifier = Modifier.size(19.dp))
                            }
                        }
                    }

                    lookupError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = syntax.errorUnderline)
                    }

                    lookupResult?.let { info ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.surfaceGlass)
                                .border(0.75.dp, tokens.dividerColor, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${info.name} ${info.version}", fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, color = tokens.strongText)
                                Text(
                                    text = if (info.isPurePythonLikely) "Pure Python Wheel" else "Native C-Ext Required",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (info.isPurePythonLikely) syntax.terminalSuccess else Color(0xFFFBBF24)
                                )
                            }
                            Text(info.summary, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                Text(info.compatibilityNote, style = MaterialTheme.typography.labelSmall, color = accent)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("Installed Offline Standard Library", style = MaterialTheme.typography.titleSmall, color = tokens.strongText, modifier = Modifier.padding(bottom = 6.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(StdlibInventory.bundledModules, key = { it.name }) { mod ->
                    LiquidGlassSurface(cornerRadius = 12.dp, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mod.name, fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, color = tokens.strongText)
                                Text(mod.summary, style = MaterialTheme.typography.bodySmall, color = tokens.subtleText)
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Bundled offline", tint = syntax.terminalSuccess, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

private suspend fun lookupPypiPackage(client: OkHttpClient, pkgName: String): Result<PypiLookupResult> = withContext(Dispatchers.IO) {
    runCatching {
        val req = Request.Builder().url("https://pypi.org/pypi/$pkgName/json").build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Package '$pkgName' not found on PyPI (HTTP ${resp.code}).")
            val body = resp.body?.string() ?: error("Empty response from PyPI.")
            val root = JSONObject(body)
            val info = root.getJSONObject("info")
            val urls = root.optJSONArray("urls")
            var hasPureWheel = false
            if (urls != null) {
                for (i in 0 until urls.length()) {
                    val fn = urls.getJSONObject(i).optString("filename")
                    if (fn.endsWith("-none-any.whl")) {
                        hasPureWheel = true
                        break
                    }
                }
            }
            val nativeHeavy = pkgName in setOf("numpy", "pandas", "scipy", "matplotlib", "pillow", "opencv-python", "pygame")
            val note = when {
                nativeHeavy -> "Requires compiled Android ARM64/NDK C-extension wheels (planned for Phase 4 native wheel pipeline)."
                hasPureWheel -> "Pure Python wheel detected on PyPI. Compatible with pure-Python runtime layers."
                else -> "Contains platform-specific binaries; check Android ABI wheel compatibility before deploying."
            }
            PypiLookupResult(
                name = info.optString("name", pkgName),
                version = info.optString("version", ""),
                summary = info.optString("summary", "No summary provided."),
                compatibilityNote = note,
                isPurePythonLikely = hasPureWheel && !nativeHeavy
            )
        }
    }
}
