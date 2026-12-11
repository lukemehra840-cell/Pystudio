package com.example.feature.browser

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import com.example.core.designsystem.LocalSyntaxColors
import com.example.core.glass.LiquidGlassPill
import com.example.core.glass.LiquidGlassSurface
import com.example.core.server.LocalServerState
import org.json.JSONTokener

enum class ViewportPreset(val label: String, val widthDp: Int?, val heightDp: Int?) {
    RESPONSIVE("Full", null, null),
    PHONE("360×740", 360, 740),
    IPHONE("390×844", 390, 844),
    GALAXY("412×915", 412, 915),
    TABLET("768×1024", 768, 1024)
}

enum class DevToolsTab(val label: String) {
    CONSOLE("Console"),
    DOM("DOM"),
    STORAGE("Storage"),
    SOURCE("Source")
}

data class BrowserConsoleEntry(
    val id: Long,
    val level: String,
    val message: String,
    val source: String
)

/**
 * Sandboxed WebView preview browser exclusively for rendering user-created websites
 * and localhost previews. Never registers @JavascriptInterface bridges and disables
 * direct file:// access, serving workspace projects strictly via LocalHttpServerManager.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebBrowserScreen(
    initialUrl: String,
    serverState: LocalServerState,
    embeddedPane: Boolean = false,
    onOpenServerManager: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val syntax = LocalSyntaxColors.current
    val accent = LocalAccentColor.current
    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl.ifBlank { serverState.url }) }
    var activeUrl by remember(initialUrl) { mutableStateOf(initialUrl.ifBlank { serverState.url }) }
    var loadProgress by remember { mutableIntStateOf(100) }
    var desktopMode by remember { mutableStateOf(false) }
    var viewportPreset by remember { mutableStateOf(ViewportPreset.RESPONSIVE) }
    var showDevTools by remember { mutableStateOf(false) }
    var devToolsTab by remember { mutableStateOf(DevToolsTab.CONSOLE) }
    var jsCommand by remember { mutableStateOf("") }
    var domSnapshot by remember { mutableStateOf("Tap Refresh to inspect DOM structure.") }
    var storageSnapshot by remember { mutableStateOf("Tap Refresh to inspect LocalStorage & SessionStorage.") }
    var sourceSnapshot by remember { mutableStateOf("Tap Refresh to capture current DOM HTML.") }
    val consoleLogs = remember { mutableStateListOf<BrowserConsoleEntry>() }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Auto-reload localhost page when workspace files are saved
    LaunchedEffect(serverState.reloadVersion) {
        if (serverState.isRunning && serverState.reloadVersion > 1 && activeUrl.startsWith(serverState.url)) {
            webViewRef?.reload()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    fun navigateToUrl(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val normalized = when {
            trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) -> trimmed
            trimmed.startsWith("127.0.0.1") || trimmed.startsWith("localhost") -> "http://$trimmed"
            else -> "https://$trimmed"
        }
        urlInput = normalized
        activeUrl = normalized
        webViewRef?.loadUrl(normalized)
    }

    fun refreshInspector(tab: DevToolsTab) {
        val wv = webViewRef ?: return
        when (tab) {
            DevToolsTab.DOM -> {
                wv.evaluateJavascript(
                    """
                    (function(){
                      var tags = document.querySelectorAll('*');
                      var outline = [];
                      var max = Math.min(tags.length, 45);
                      for (var i = 0; i < max; i++) {
                        var el = tags[i];
                        var id = el.id ? '#' + el.id : '';
                        var cls = (el.className && typeof el.className === 'string') ? '.' + el.className.trim().split(/\s+/).join('.') : '';
                        outline.push('<' + el.tagName.toLowerCase() + id + cls + '>');
                      }
                      return 'Title: ' + document.title + '\nURL: ' + location.href + '\nTotal Elements: ' + tags.length + '\nStylesheets: ' + document.styleSheets.length + '\nScripts: ' + document.scripts.length + '\n\nDOM Outline (first ' + max + '):\n' + outline.join('\n');
                    })();
                    """.trimIndent()
                ) { raw ->
                    domSnapshot = decodeJsString(raw)
                }
            }
            DevToolsTab.STORAGE -> {
                wv.evaluateJavascript(
                    """
                    (function(){
                      function dump(s){
                        var lines = [];
                        for (var i = 0; i < s.length; i++) {
                          var k = s.key(i);
                          lines.push(k + ' = ' + s.getItem(k));
                        }
                        return lines.length ? lines.join('\n') : '(empty)';
                      }
                      return '=== localStorage ===\n' + dump(localStorage) + '\n\n=== sessionStorage ===\n' + dump(sessionStorage);
                    })();
                    """.trimIndent()
                ) { raw ->
                    storageSnapshot = decodeJsString(raw)
                }
            }
            DevToolsTab.SOURCE -> {
                wv.evaluateJavascript("document.documentElement ? document.documentElement.outerHTML : ''") { raw ->
                    sourceSnapshot = decodeJsString(raw).take(12_000)
                }
            }
            DevToolsTab.CONSOLE -> Unit
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("web_browser_screen")
    ) {
        // Top Browser Toolbar
        LiquidGlassSurface(
            cornerRadius = 0.dp,
            elevated = true,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!embeddedPane) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(38.dp).testTag("browser_back_ide_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to IDE", tint = tokens.strongText)
                        }
                    }

                    // Address Bar
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(syntax.editorBackground.copy(alpha = 0.72f))
                            .border(1.dp, tokens.dividerColor, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        BasicTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = tokens.strongText
                            ),
                            cursorBrush = SolidColor(accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { navigateToUrl(urlInput) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("browser_url_input")
                        )
                    }

                    IconButton(
                        onClick = { webViewRef?.reload() },
                        modifier = Modifier.size(36.dp).testTag("browser_reload_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = tokens.strongText, modifier = Modifier.size(19.dp))
                    }

                    IconButton(
                        onClick = {
                            showDevTools = !showDevTools
                            if (showDevTools) refreshInspector(devToolsTab)
                        },
                        modifier = Modifier.size(36.dp).testTag("browser_devtools_btn")
                    ) {
                        Icon(
                            Icons.Rounded.DeveloperMode,
                            contentDescription = "Toggle DevTools",
                            tint = if (showDevTools) accent else tokens.subtleText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Secondary controls: navigation, localhost shortcut, Desktop UA, Viewport Simulation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmallBrowserChip(
                        label = "◀",
                        onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }
                    )
                    SmallBrowserChip(
                        label = "▶",
                        onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }
                    )
                    if (serverState.isRunning) {
                        SmallBrowserChip(
                            label = "Live :${serverState.port}",
                            highlighted = activeUrl.startsWith(serverState.url),
                            onClick = { navigateToUrl(serverState.url) }
                        )
                    } else {
                        SmallBrowserChip(
                            label = "Start Server",
                            highlighted = true,
                            onClick = onOpenServerManager
                        )
                    }
                    SmallBrowserChip(
                        label = if (desktopMode) "Desktop UA" else "Mobile UA",
                        highlighted = desktopMode,
                        onClick = {
                            desktopMode = !desktopMode
                            webViewRef?.settings?.userAgentString = if (desktopMode) {
                                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                            } else {
                                null
                            }
                            webViewRef?.reload()
                        }
                    )

                    Text("Viewport Sim:", fontSize = 10.sp, color = tokens.subtleText)
                    ViewportPreset.entries.forEach { preset ->
                        SmallBrowserChip(
                            label = preset.label,
                            highlighted = viewportPreset == preset,
                            onClick = { viewportPreset = preset }
                        )
                    }
                }
            }
        }

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = accent
            )
        }

        // Sandboxed WebView Viewport Container
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(syntax.editorBackground.copy(alpha = 0.55f))
        ) {
            val frameModifier = if (viewportPreset.widthDp != null && viewportPreset.heightDp != null) {
                Modifier
                    .padding(vertical = 8.dp)
                    .width(viewportPreset.widthDp!!.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            } else {
                Modifier.fillMaxSize()
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.databaseEnabled = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false

                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (!url.isNullOrBlank()) {
                                    urlInput = url
                                    activeUrl = url
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    consoleLogs.add(
                                        0,
                                        BrowserConsoleEntry(
                                            id = System.nanoTime(),
                                            level = "ERROR",
                                            message = "Load failed: ${error?.description ?: "Connection refused"}",
                                            source = request.url.toString()
                                        )
                                    )
                                }
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                            }

                            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                                if (consoleMessage != null) {
                                    val lvl = when (consoleMessage.messageLevel()) {
                                        ConsoleMessage.MessageLevel.ERROR -> "ERROR"
                                        ConsoleMessage.MessageLevel.WARNING -> "WARN"
                                        ConsoleMessage.MessageLevel.DEBUG -> "DEBUG"
                                        else -> "LOG"
                                    }
                                    consoleLogs.add(
                                        0,
                                        BrowserConsoleEntry(
                                            id = System.nanoTime(),
                                            level = lvl,
                                            message = consoleMessage.message() ?: "",
                                            source = "${consoleMessage.sourceId().substringAfterLast('/')}:${consoleMessage.lineNumber()}"
                                        )
                                    )
                                    if (consoleLogs.size > 120) consoleLogs.removeAt(consoleLogs.lastIndex)
                                }
                                return true
                            }
                        }

                        webViewRef = this
                        if (activeUrl.isNotBlank()) loadUrl(activeUrl)
                    }
                },
                update = { wv ->
                    webViewRef = wv
                },
                modifier = frameModifier
            )
        }

        // Collapsible Real DevTools Panel
        AnimatedVisibility(visible = showDevTools) {
            LiquidGlassSurface(
                cornerRadius = 0.dp,
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .testTag("browser_devtools_panel")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DevToolsTab.entries.forEach { tab ->
                            val selected = devToolsTab == tab
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) accent.copy(alpha = 0.2f) else Color.Transparent)
                                    .clickable {
                                        devToolsTab = tab
                                        refreshInspector(tab)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (tab == DevToolsTab.CONSOLE) "${tab.label} (${consoleLogs.size})" else tab.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) accent else tokens.subtleText
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (devToolsTab == DevToolsTab.CONSOLE) {
                            IconButton(onClick = { consoleLogs.clear() }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear console", tint = tokens.subtleText, modifier = Modifier.size(16.dp))
                            }
                        } else {
                            IconButton(onClick = { refreshInspector(devToolsTab) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh inspector", tint = accent, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    HorizontalDivider(color = tokens.dividerColor)

                    when (devToolsTab) {
                        DevToolsTab.CONSOLE -> {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (consoleLogs.isEmpty()) {
                                    item {
                                        Text(
                                            "Real WebView console.log / warn / error output appears here. Evaluate JS below.",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 11.sp,
                                            color = tokens.subtleText
                                        )
                                    }
                                } else {
                                    items(consoleLogs, key = { it.id }) { entry ->
                                        val lvlColor = when (entry.level) {
                                            "ERROR" -> Color(0xFFEF4444)
                                            "WARN" -> Color(0xFFF59E0B)
                                            else -> tokens.strongText
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                "[${entry.level}]",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = lvlColor
                                            )
                                            Text(
                                                entry.message,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 11.sp,
                                                color = lvlColor,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                entry.source,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 9.sp,
                                                color = tokens.subtleText
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = tokens.dividerColor)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(">", fontFamily = JetBrainsMonoFontFamily, color = accent, fontWeight = FontWeight.Bold)
                                BasicTextField(
                                    value = jsCommand,
                                    onValueChange = { jsCommand = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        color = tokens.strongText
                                    ),
                                    cursorBrush = SolidColor(accent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("devtools_js_input")
                                )
                                IconButton(
                                    onClick = {
                                        val expr = jsCommand.trim()
                                        if (expr.isNotEmpty()) {
                                            webViewRef?.evaluateJavascript(expr) { res ->
                                                consoleLogs.add(
                                                    0,
                                                    BrowserConsoleEntry(
                                                        id = System.nanoTime(),
                                                        level = "EVAL",
                                                        message = "$expr => ${decodeJsString(res)}",
                                                        source = "console"
                                                    )
                                                )
                                            }
                                            jsCommand = ""
                                        }
                                    },
                                    modifier = Modifier.size(32.dp).testTag("devtools_js_run_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Evaluate JS", tint = accent, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        DevToolsTab.DOM -> {
                            Text(
                                text = domSnapshot,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = tokens.strongText,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(10.dp)
                            )
                        }

                        DevToolsTab.STORAGE -> {
                            Text(
                                text = storageSnapshot,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = tokens.strongText,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(10.dp)
                            )
                        }

                        DevToolsTab.SOURCE -> {
                            Text(
                                text = sourceSnapshot,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp,
                                color = tokens.strongText,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallBrowserChip(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) accent.copy(alpha = 0.2f) else tokens.surfaceGlass)
            .border(0.75.dp, if (highlighted) accent.copy(alpha = 0.55f) else tokens.dividerColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
            color = if (highlighted) accent else tokens.strongText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun decodeJsString(raw: String?): String {
    if (raw == null || raw == "null") return "null"
    return runCatching {
        val parsed = JSONTokener(raw).nextValue()
        parsed?.toString() ?: raw
    }.getOrDefault(raw)
}
