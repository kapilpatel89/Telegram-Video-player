package com.kaps.telegramvideo.data.remote

import android.util.Log
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.request.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import org.drinkless.tdlib.TdApi
import java.io.OutputStream
import java.util.concurrent.TimeUnit

data class ProxyStats(
    val totalServedBytes: Long = 0,
    val activeRequests: Int = 0,
    val lastError: String = "",
    val lastUrl: String = "",
    val isFileFound: Boolean = false,
    val status: String = "Idle"
)

/**
 * A local HTTP Proxy Server that bridges HTTP Range requests to Telegram's TDLib.
 */
class StreamProxyServer(
    private val client: TelegramClient
) {
    private var server: NettyApplicationEngine? = null
    private val port = 8080

    private val _stats = MutableStateFlow(ProxyStats())
    val stats: StateFlow<ProxyStats> = _stats.asStateFlow()

    fun start() {
        if (server != null) return

        try {
            server = embeddedServer(Netty, port = port, host = "127.0.0.1") {
                routing {
                    // Match /stream/123/video.mp4 or /stream/123 
                    get("/stream/{fileId}/{any...}") {
                        handleStreamRequest(call)
                    }
                    get("/stream/{fileId}") {
                        handleStreamRequest(call)
                    }
                }
            }.apply { start(wait = false) }
            Log.i("StreamProxy", "Server started on 127.0.0.1:$port")
        } catch (e: Exception) {
            Log.e("StreamProxy", "Fatal: Could not start server: ${e.message}")
            _stats.update { it.copy(lastError = "Port $port occupied") }
        }
    }

    private suspend fun handleStreamRequest(call: ApplicationCall) {
        val fileIdStr = call.parameters["fileId"] ?: return call.respond(HttpStatusCode.BadRequest)
        val fileId = fileIdStr.toIntOrNull() ?: return call.respond(HttpStatusCode.BadRequest, "Invalid File Id")
        
        val url = call.request.uri
        val rangeHeader = call.request.headers[HttpHeaders.Range]
        
        _stats.update { it.copy(lastUrl = url, lastError = "") }
        
        try {
            val file = client.send(TdApi.GetFile(fileId))
            val fileSize = if (file.expectedSize > 0L) file.expectedSize else file.size.toLong()
            
            _stats.update { it.copy(isFileFound = true, status = "Serving") }

            var start = 0L
            var end = fileSize - 1
            
            rangeHeader?.let { rh ->
                if (rh.startsWith("bytes=")) {
                    val parts = rh.replace("bytes=", "").split("-")
                    start = parts[0].toLongOrNull() ?: 0L
                    if (parts.size > 1 && parts[1].isNotEmpty()) {
                        end = parts[1].toLongOrNull() ?: (fileSize - 1)
                    }
                }
            }

            val contentLength = end - start + 1
            
            call.response.header(HttpHeaders.AcceptRanges, "bytes")
            if (rangeHeader != null) {
                call.response.header(HttpHeaders.ContentRange, "bytes $start-$end/$fileSize")
            }

            // Determine content type: check extension in URL
            val extension = url.substringAfterLast(".", "").lowercase()
            val responseContentType = when (extension) {
                "mp4" -> ContentType.Video.MP4
                "mkv" -> ContentType("video", "x-matroska")
                "webm" -> ContentType("video", "webm")
                else -> ContentType.Video.Any
            }

            // Proactive tail fetch (Metadata for non-faststart files)
            if (start == 0L && !file.local.isDownloadingCompleted && fileSize > 1024 * 1024) {
                try {
                    client.send(TdApi.DownloadFile(fileId, 32, fileSize - 1024 * 1024, 1024 * 1024, false))
                } catch (e: Exception) {}
            }
            
            call.respondOutputStream(
                contentType = responseContentType,
                status = if (rangeHeader != null) HttpStatusCode.PartialContent else HttpStatusCode.OK,
                contentLength = contentLength
            ) {
                serveFileFromTelegram(fileId, start, end, this)
            }
        } catch (e: Exception) {
            val msg = e.message ?: "Stream Error"
            Log.e("StreamProxy", "Error serving $url: $msg")
            _stats.update { it.copy(lastError = msg, isFileFound = false, status = "Error") }
            if (!call.response.isCommitted) {
                try { call.respond(HttpStatusCode.InternalServerError, msg) } catch (err: Exception) {}
            }
        } finally {
            _stats.update { it.copy(status = "Idle") }
        }
    }

    private suspend fun serveFileFromTelegram(fileId: Int, start: Long, end: Long, outputStream: OutputStream) {
        var current = start
        val bufferSize = 1024 * 256 // Smaller response chunks for smoother flow
        val downloadChunkSize = 1024L * 1024L * 8 // 8MB high-priority chunks
        
        _stats.update { it.copy(activeRequests = it.activeRequests + 1) }
        
        var raf: java.io.RandomAccessFile? = null
        
        try {
            while (current <= end) {
                val remaining = end - current + 1
                val toRead = if (remaining < bufferSize) remaining.toInt() else bufferSize
                
                // Get latest file status
                val file = client.send(TdApi.GetFile(fileId))
                
                // 1. Ensure path exists
                if (file.local.path.isBlank()) {
                    kotlinx.coroutines.delay(200)
                    continue
                }

                // 2. Ensure data is on disk (High Priority 32)
                if (!file.local.isDownloadingCompleted) {
                    val inPrefix = current < file.local.downloadedPrefixSize
                    val needsDownload = !inPrefix || (current + toRead > file.local.downloadedPrefixSize)
                    
                    if (needsDownload) {
                        try {
                            val requestSize = Math.max(toRead.toLong(), downloadChunkSize)
                            val limit = Math.min(requestSize, end - current + 1)
                            client.send(TdApi.DownloadFile(fileId, 32, current, limit, true))
                        } catch (e: Exception) {
                            Log.w("StreamProxy", "Download stalled at $current")
                            kotlinx.coroutines.delay(500)
                            continue
                        }
                    }
                }

                // 3. Read and serve using persistent RAF
                try {
                    if (raf == null) {
                        raf = java.io.RandomAccessFile(file.local.path, "r")
                    }
                    
                    raf!!.seek(current)
                    val buffer = ByteArray(toRead)
                    val readCount = raf!!.read(buffer)
                    
                    if (readCount > 0) {
                        outputStream.write(buffer, 0, readCount)
                        outputStream.flush()
                        current += readCount
                        _stats.update { it.copy(totalServedBytes = it.totalServedBytes + readCount) }
                    } else if (readCount == -1) {
                        break // End of file
                    }
                } catch (e: Exception) {
                    Log.e("StreamProxy", "Read error: ${e.message}")
                    raf?.close()
                    raf = null
                    kotlinx.coroutines.delay(200)
                }
            }
        } catch (e: Exception) {
            Log.e("StreamProxy", "Proxy stream interrupted: ${e.message}")
        } finally {
            raf?.close()
            _stats.update { it.copy(activeRequests = it.activeRequests - 1) }
        }
    }

    fun stop() {
        server?.stop(1, 2, TimeUnit.SECONDS)
        server = null
    }

    fun resetStats() {
        _stats.value = ProxyStats()
    }

    fun getStreamUrl(fileId: Int, mimeType: String? = null): String {
        val extension = when {
            mimeType?.contains("matroska", true) == true -> ".mkv"
            mimeType?.contains("webm", true) == true -> ".webm"
            mimeType?.contains("mp4", true) == true -> ".mp4"
            else -> ".mp4"
        }
        return "http://127.0.0.1:$port/stream/$fileId/video$extension"
    }
}
