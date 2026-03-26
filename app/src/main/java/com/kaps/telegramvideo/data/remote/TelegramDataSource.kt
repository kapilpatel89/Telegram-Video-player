package com.kaps.telegramvideo.data.remote

import android.net.Uri
import android.util.Log
import androidx.media3.common.C
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import org.drinkless.tdlib.TdApi
import java.io.EOFException
import java.io.File
import java.io.RandomAccessFile

/**
 * Advanced Telegram DataSource for high-performance streaming of files up to 4GB+.
 * Specifically optimized to prevent 'Container Malformed' by dual-end pre-fetching.
 */
class TelegramDataSource(
    private val client: TelegramClient
) : BaseDataSource(true) {

    data class StreamStats(
        val mode: String = "IDLE",
        val speedBps: Long = 0,
        val totalBytesDownloaded: Long = 0,
        val currentOffset: Long = 0,
        val lastError: String = ""
    )

    private val _stats = MutableStateFlow(StreamStats())
    val stats: StateFlow<StreamStats> = _stats.asStateFlow()

    private var fileId: Int = 0
    private var uri: Uri? = null
    private var dataSpec: DataSpec? = null
    private var randomAccessFile: RandomAccessFile? = null
    private var totalSize: Long = 0
    private var bytesRemaining: Long = 0
    private var opened = false
    private var localPath: String = ""
    
    private var lastSpeedCalcTime: Long = 0
    private var bytesSinceLastCalc: Long = 0
    private val CHUNK_LIMIT: Long = 1024 * 1024 * 10 // 10MB segments for higher throughput

    private val tag = "TelegramDataSource"

    override fun open(dataSpec: DataSpec): Long {
        this.dataSpec = dataSpec
        this.uri = dataSpec.uri
        val fileIdStr = uri?.host ?: throw Exception("Invalid file ID")
        this.fileId = fileIdStr.toInt()

        updateStats(mode = "OPENING", offset = dataSpec.position)
        transferInitializing(dataSpec)

        try {
            val file = runBlocking { client.send(TdApi.GetFile(fileId)) }
            totalSize = if (file.expectedSize > 0) file.expectedSize.toLong() else if (file.size > 0) file.size.toLong() else 0L
            
            val position = dataSpec.position
            bytesRemaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                dataSpec.length
            } else {
                if (totalSize > 0) totalSize - position else C.LENGTH_UNSET.toLong()
            }

            // CRITICAL FIX: DUAL-END PRE-FETCH
            // 1. Request current position (High priority)
            requestChunk(position, priority = 1) 
            
            // 2. Request tail of file (Metadata often lives here for MP4/MKV)
            if (totalSize > 1024 * 1024) {
                 requestChunk(totalSize - 1024 * 512, priority = 10) // Last 512KB
            }

            localPath = file.local.path
            if (localPath.isNotBlank()) {
                reopenFile(position)
            }

            opened = true
            lastSpeedCalcTime = System.currentTimeMillis()
            transferStarted(dataSpec)
            return bytesRemaining
        } catch (e: Exception) {
            updateStats(mode = "OPEN_ERROR", error = e.localizedMessage ?: "Unknown")
            throw e
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT

        val bytesToRead = if (bytesRemaining == C.LENGTH_UNSET.toLong()) {
            length.toLong()
        } else {
            Math.min(bytesRemaining, length.toLong())
        }.toInt()

        try {
            waitForData(bytesToRead)
            
            val raf = randomAccessFile ?: return -1
            val read = raf.read(buffer, offset, bytesToRead)
            
            if (read == -1) {
                // Check if file is still growing
                val file = runBlocking { client.send(TdApi.GetFile(fileId)) }
                if (!file.local.isDownloadingCompleted) {
                    updateStats(mode = "RETRYING")
                    return 0 // Allow player to try again
                }
                if (bytesRemaining != C.LENGTH_UNSET.toLong() && bytesRemaining > 0) throw EOFException()
                return C.RESULT_END_OF_INPUT
            }

            if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
                bytesRemaining -= read
            }
            
            trackSpeed(read.toLong())
            bytesTransferred(read)
            return read
        } catch (e: Exception) {
            updateStats(mode = "READ_ERROR", error = e.localizedMessage ?: "Unknown")
            return -1
        }
    }

    private fun reopenFile(position: Long) {
        try {
            randomAccessFile?.close()
            if (localPath.isNotBlank()) {
                randomAccessFile = RandomAccessFile(localPath, "r")
                randomAccessFile?.seek(position)
            }
        } catch (e: Exception) {
            Log.e(tag, "Error re-opening file: ${e.message}")
        }
    }

    private fun trackSpeed(bytes: Long) {
        val now = System.currentTimeMillis()
        bytesSinceLastCalc += bytes
        
        val diff = now - lastSpeedCalcTime
        if (diff >= 1000) {
            val speed = (bytesSinceLastCalc * 1000) / diff
            updateStats(speedBps = speed, totalAdd = bytesSinceLastCalc)
            bytesSinceLastCalc = 0
            lastSpeedCalcTime = now
        }
    }

    private fun updateStats(
        mode: String? = null, 
        speedBps: Long? = null, 
        totalAdd: Long = 0, 
        offset: Long? = null,
        error: String? = null
    ) {
        val current = _stats.value
        _stats.value = current.copy(
            mode = mode ?: current.mode,
            speedBps = speedBps ?: current.speedBps,
            totalBytesDownloaded = current.totalBytesDownloaded + totalAdd,
            currentOffset = offset ?: current.currentOffset,
            lastError = error ?: current.lastError
        )
    }

    private fun requestChunk(offset: Long, priority: Int = 1) {
        runBlocking {
            try {
                // Priority 1 is highest in TDLib for DownloadFile
                client.send(TdApi.DownloadFile(fileId, priority, offset, CHUNK_LIMIT, true))
            } catch (e: Exception) {}
        }
    }

    private fun waitForData(requiredBytes: Int) {
        val currentPos = randomAccessFile?.filePointer ?: dataSpec?.position ?: 0L
        
        // Ensure we have a local path and the file is initialized
        val initialFile = runBlocking { client.send(TdApi.GetFile(fileId)) }
        if (localPath.isBlank() && initialFile.local.path.isNotBlank()) {
            localPath = initialFile.local.path
            reopenFile(currentPos)
        }

        if (initialFile.local.isDownloadingCompleted) return

        // 1. Check if we already have the data in the prefix
        if (currentPos + requiredBytes <= initialFile.local.downloadedPrefixSize) {
            if (localPath.isNotBlank() && File(localPath).exists()) {
                return
            }
        }

        // 2. If not in prefix (or prefix not yet at target), use synchronous download
        updateStats(mode = "DOWNLOADING", offset = currentPos)
        try {
            runBlocking {
                // synchronous=true blocks until this specific chunk is downloaded
                // Use CHUNK_LIMIT or requiredBytes, whichever is larger for efficiency
                val limit = Math.max(requiredBytes.toLong(), CHUNK_LIMIT)
                client.send(TdApi.DownloadFile(fileId, 1, currentPos, limit, true))
            }
            
            // Re-check path in case it just became available
            val updatedFile = runBlocking { client.send(TdApi.GetFile(fileId)) }
            if (localPath.isBlank() && updatedFile.local.path.isNotBlank()) {
                localPath = updatedFile.local.path
                reopenFile(currentPos)
            }
        } catch (e: Exception) {
            updateStats(mode = "ERROR", error = e.localizedMessage ?: "Download failed")
            // Still return and try to read, as the exception might be transient or partial
        }
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        updateStats(mode = "IDLE")
        uri = null
        try { randomAccessFile?.close() } catch (e: Exception) {}
        randomAccessFile = null
        if (opened) {
            opened = false
            transferEnded()
        }
    }
}
