package com.example.core.server

import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class HttpRequestLog(
    val id: Long,
    val method: String,
    val path: String,
    val statusCode: Int,
    val mimeType: String,
    val durationMs: Long,
    val timestampMs: Long = System.currentTimeMillis()
)

data class LocalServerState(
    val isRunning: Boolean = false,
    val host: String = "127.0.0.1",
    val port: Int = 5500,
    val documentRoot: String = "",
    val projectName: String = "",
    val indexFile: String = "index.html",
    val liveReloadEnabled: Boolean = true,
    val spaFallback: Boolean = false,
    val allowLanAccess: Boolean = false,
    val startedAtMs: Long = 0L,
    val requestCount: Int = 0,
    val reloadVersion: Int = 0,
    val lastError: String? = null,
    val logs: List<HttpRequestLog> = emptyList()
) {
    val url: String get() = "http://$host:$port"
}

/**
 * Genuine embedded Kotlin HTTP/1.1 + SSE Live Reload development server.
 * Binds strictly to loopback (127.0.0.1) by default and enforces canonical
 * path containment so files outside the authorized project directory can never be served.
 */
class LocalHttpServerManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(LocalServerState())
    val state: StateFlow<LocalServerState> = _state.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private val sseClients = CopyOnWriteArrayList<OutputStream>()
    private val logSeq = AtomicInteger(0)

    companion object {
        private const val LIVE_RELOAD_ENDPOINT = "/__pystudio_live_reload"
        private const val LIVE_RELOAD_SCRIPT = """
<script>
(function(){
  try {
    var es = new EventSource('/__pystudio_live_reload');
    es.addEventListener('css', function(){
      var links = document.querySelectorAll('link[rel="stylesheet"]');
      links.forEach(function(l){
        var base = l.href.split('?')[0];
        l.href = base + '?v=' + Date.now();
      });
    });
    es.addEventListener('reload', function(){
      try { sessionStorage.setItem('__pystudio_scroll_y', String(window.scrollY)); } catch(e){}
      window.location.reload();
    });
    window.addEventListener('load', function(){
      try {
        var y = parseInt(sessionStorage.getItem('__pystudio_scroll_y') || '0', 10);
        if (y > 0) window.scrollTo(0, y);
      } catch(e){}
    });
  } catch(e) {}
})();
</script>
"""

        fun mimeTypeFor(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
            "html", "htm" -> "text/html; charset=utf-8"
            "css" -> "text/css; charset=utf-8"
            "js", "mjs" -> "application/javascript; charset=utf-8"
            "json" -> "application/json; charset=utf-8"
            "svg" -> "image/svg+xml"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "ico" -> "image/x-icon"
            "woff2" -> "font/woff2"
            "ttf" -> "font/ttf"
            "xml" -> "application/xml; charset=utf-8"
            "md", "txt", "py" -> "text/plain; charset=utf-8"
            else -> "application/octet-stream"
        }

        /**
         * Strictly resolves a request path inside [rootDir], blocking path traversal (`..`, encoded escapes, symlinks).
         */
        fun resolveConfinedFile(rootDir: File, rawRequestPath: String, indexFile: String): File? {
            val rootCanonical = rootDir.canonicalFile
            val decoded = runCatching { URLDecoder.decode(rawRequestPath.substringBefore('?'), "UTF-8") }
                .getOrDefault("/")
            val cleaned = decoded.replace('\\', '/').trimStart('/')
            val relPath = if (cleaned.isEmpty()) indexFile else cleaned
            val candidate = File(rootCanonical, relPath).canonicalFile

            val rootPathWithSep = rootCanonical.path.let { if (it.endsWith(File.separator)) it else it + File.separator }
            val insideRoot = candidate.path == rootCanonical.path || candidate.path.startsWith(rootPathWithSep)
            if (!insideRoot) return null

            return if (candidate.isDirectory) {
                val idx = File(candidate, indexFile).canonicalFile
                if (idx.path.startsWith(rootPathWithSep)) idx else null
            } else {
                candidate
            }
        }
    }

    fun startServer(
        documentRoot: File,
        projectName: String,
        preferredPort: Int = 5500,
        liveReload: Boolean = true,
        spaFallback: Boolean = false,
        allowLan: Boolean = false
    ): Boolean {
        stopServer()
        if (!documentRoot.exists() || !documentRoot.isDirectory) {
            _state.value = _state.value.copy(lastError = "Project directory not found.")
            return false
        }

        val bindAddr = if (allowLan) InetAddress.getByName("0.0.0.0") else InetAddress.getByName("127.0.0.1")
        var boundSocket: ServerSocket? = null
        var chosenPort = preferredPort
        for (attempt in 0 until 20) {
            val tryPort = if (preferredPort == 0) 0 else preferredPort + attempt
            try {
                boundSocket = ServerSocket(tryPort, 32, bindAddr)
                chosenPort = boundSocket.localPort
                break
            } catch (_: Exception) {
                if (preferredPort == 0) break
            }
        }

        if (boundSocket == null) {
            _state.value = _state.value.copy(lastError = "Unable to bind port starting at $preferredPort")
            return false
        }

        serverSocket = boundSocket
        _state.value = LocalServerState(
            isRunning = true,
            host = if (allowLan) "0.0.0.0" else "127.0.0.1",
            port = chosenPort,
            documentRoot = documentRoot.canonicalPath,
            projectName = projectName,
            liveReloadEnabled = liveReload,
            spaFallback = spaFallback,
            allowLanAccess = allowLan,
            startedAtMs = System.currentTimeMillis(),
            requestCount = 0,
            reloadVersion = 1,
            lastError = null,
            logs = emptyList()
        )

        acceptJob = scope.launch {
            while (isActive && !boundSocket.isClosed) {
                val client = try {
                    boundSocket.accept()
                } catch (_: Exception) {
                    break
                }
                launch { handleClient(client, documentRoot) }
            }
        }
        return true
    }

    fun stopServer() {
        acceptJob?.cancel()
        acceptJob = null
        sseClients.forEach { runCatching { it.close() } }
        sseClients.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
        _state.value = _state.value.copy(isRunning = false)
    }

    fun notifyFileSaved(fileName: String) {
        if (!_state.value.isRunning || !_state.value.liveReloadEnabled) return
        val isCss = fileName.endsWith(".css", ignoreCase = true)
        val eventName = if (isCss) "css" else "reload"
        val payload = "event: $eventName\ndata: ${System.currentTimeMillis()}\n\n".toByteArray()
        val dead = mutableListOf<OutputStream>()
        for (out in sseClients) {
            try {
                out.write(payload)
                out.flush()
            } catch (_: Exception) {
                dead.add(out)
            }
        }
        sseClients.removeAll(dead.toSet())
        _state.value = _state.value.copy(reloadVersion = _state.value.reloadVersion + 1)
    }

    fun clearLogs() {
        _state.value = _state.value.copy(logs = emptyList())
    }

    private fun handleClient(socket: Socket, rootDir: File) {
        val start = System.currentTimeMillis()
        try {
            socket.soTimeout = 10_000
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val out = socket.getOutputStream()
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val rawPath = parts[1]

            // Drain HTTP headers
            while (true) {
                val line = reader.readLine()
                if (line.isNullOrEmpty()) break
            }

            if (rawPath.startsWith(LIVE_RELOAD_ENDPOINT)) {
                socket.soTimeout = 0
                val headers = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: text/event-stream\r\n" +
                    "Cache-Control: no-cache\r\n" +
                    "Connection: keep-alive\r\n\r\n" +
                    ": connected\n\n"
                out.write(headers.toByteArray())
                out.flush()
                sseClients.add(out)
                // Keep SSE socket open until closed
                try {
                    while (!socket.isClosed && _state.value.isRunning) {
                        Thread.sleep(5_000)
                        out.write(": ping\n\n".toByteArray())
                        out.flush()
                    }
                } catch (_: Exception) {
                } finally {
                    sseClients.remove(out)
                    runCatching { socket.close() }
                }
                return
            }

            val st = _state.value
            val confined = resolveConfinedFile(rootDir, rawPath, st.indexFile)
            if (confined == null) {
                sendText(out, 403, "Forbidden", "403 Forbidden: Access outside authorized project root is blocked.")
                recordLog(method, rawPath, 403, "text/plain", System.currentTimeMillis() - start)
                socket.close()
                return
            }

            val targetFile = when {
                confined.isFile -> confined
                st.spaFallback && File(rootDir, st.indexFile).isFile -> File(rootDir, st.indexFile)
                else -> null
            }

            if (targetFile == null) {
                sendText(out, 404, "Not Found", "404 Not Found: $rawPath")
                recordLog(method, rawPath, 404, "text/plain", System.currentTimeMillis() - start)
                socket.close()
                return
            }

            val mime = mimeTypeFor(targetFile.name)
            val bodyBytes = if (st.liveReloadEnabled && (targetFile.name.endsWith(".html", true) || targetFile.name.endsWith(".htm", true))) {
                val html = targetFile.readText(Charsets.UTF_8)
                val injected = if (html.contains("</body>", ignoreCase = true)) {
                    html.replaceFirst(Regex("</body>", RegexOption.IGNORE_CASE), "$LIVE_RELOAD_SCRIPT\n</body>")
                } else {
                    html + LIVE_RELOAD_SCRIPT
                }
                injected.toByteArray(Charsets.UTF_8)
            } else {
                targetFile.readBytes()
            }

            val header = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: $mime\r\n")
                append("Content-Length: ${bodyBytes.size}\r\n")
                append("Cache-Control: no-cache, no-store, must-revalidate\r\n")
                append("X-Content-Type-Options: nosniff\r\n")
                append("Connection: close\r\n\r\n")
            }
            out.write(header.toByteArray())
            if (method != "HEAD") out.write(bodyBytes)
            out.flush()
            recordLog(method, rawPath, 200, mime.substringBefore(';'), System.currentTimeMillis() - start)
            socket.close()
        } catch (_: Exception) {
            runCatching { socket.close() }
        }
    }

    private fun sendText(out: OutputStream, code: Int, reason: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val resp = "HTTP/1.1 $code $reason\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        out.write(resp.toByteArray())
        out.write(bytes)
        out.flush()
    }

    private fun recordLog(method: String, path: String, status: Int, mime: String, durationMs: Long) {
        val entry = HttpRequestLog(
            id = logSeq.incrementAndGet().toLong(),
            method = method,
            path = path,
            statusCode = status,
            mimeType = mime,
            durationMs = durationMs
        )
        val cur = _state.value
        _state.value = cur.copy(
            requestCount = cur.requestCount + 1,
            logs = (listOf(entry) + cur.logs).take(120)
        )
    }
}
