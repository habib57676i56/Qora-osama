package com.example.data.repository

import android.content.Context
import com.example.data.metadata.QuranMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

data class MushafDownloadState(
    val isDownloading: Boolean = false,
    val downloadedPagesCount: Int = 0,
    val totalPages: Int = QuranMetadata.TOTAL_PAGES,
    val currentPage: Int = 0,
    val storageBytes: Long = 0L,
    val errorMessage: String? = null
)

class MushafPageRepository(private val context: Context) {

    private val pagesDir: File by lazy {
        File(context.filesDir, "mushaf_pages").apply { mkdirs() }
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var bulkJob: Job? = null

    private val _downloadState = MutableStateFlow(MushafDownloadState())
    val downloadState: StateFlow<MushafDownloadState> = _downloadState.asStateFlow()

    init {
        refreshStorageStats()
    }

    fun getLocalPageFile(pageNumber: Int): File {
        val padded = pageNumber.coerceIn(1, QuranMetadata.TOTAL_PAGES).toString().padStart(3, '0')
        return File(pagesDir, "page_$padded.png")
    }

    fun isPageCached(pageNumber: Int): Boolean {
        val file = getLocalPageFile(pageNumber)
        return file.exists() && file.length() > 4096L
    }

    fun refreshStorageStats() {
        val files = pagesDir.listFiles() ?: emptyArray()
        val validFiles = files.filter { it.isFile && it.length() > 4096L }
        val totalSize = validFiles.sumOf { it.length() }
        _downloadState.value = _downloadState.value.copy(
            downloadedPagesCount = validFiles.size.coerceAtMost(QuranMetadata.TOTAL_PAGES),
            storageBytes = totalSize
        )
    }

    suspend fun getOrFetchPageFile(pageNumber: Int): Result<File> = withContext(Dispatchers.IO) {
        val clamped = pageNumber.coerceIn(1, QuranMetadata.TOTAL_PAGES)
        val target = getLocalPageFile(clamped)
        if (target.exists() && target.length() > 4096L) {
            return@withContext Result.success(target)
        }

        val urls = QuranMetadata.getPageImageMirrorUrls(clamped)
        var lastError: Throwable? = null
        for (url in urls) {
            try {
                val request = Request.Builder().url(url).build()
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        lastError = IllegalStateException("HTTP ${response.code} for $url")
                        return@use
                    }
                    val bytes = response.body?.bytes()
                    if (bytes == null || bytes.size < 4096 || !isValidImageHeader(bytes)) {
                        lastError = IllegalStateException("Invalid Mushaf page image payload")
                        return@use
                    }
                    val tempFile = File(pagesDir, "tmp_${clamped}_${System.nanoTime()}.png")
                    tempFile.writeBytes(bytes)
                    if (target.exists()) target.delete()
                    tempFile.renameTo(target)
                    refreshStorageStats()
                    return@withContext Result.success(target)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                lastError = t
            }
        }
        Result.failure(lastError ?: IllegalStateException("تعذر تحميل صفحة المصحف $clamped"))
    }

    fun prefetchAdjacentPages(currentPage: Int) {
        repoScope.launch {
            val neighbors = listOf(currentPage + 1, currentPage - 1, currentPage + 2)
                .filter { it in 1..QuranMetadata.TOTAL_PAGES && !isPageCached(it) }
            for (page in neighbors) {
                getOrFetchPageFile(page)
            }
        }
    }

    fun startDownloadRange(startPage: Int = 1, endPage: Int = QuranMetadata.TOTAL_PAGES) {
        if (bulkJob?.isActive == true) return
        val from = startPage.coerceIn(1, QuranMetadata.TOTAL_PAGES)
        val to = endPage.coerceIn(from, QuranMetadata.TOTAL_PAGES)

        bulkJob = repoScope.launch {
            _downloadState.value = _downloadState.value.copy(
                isDownloading = true,
                errorMessage = null,
                currentPage = from
            )
            var failures = 0
            for (page in from..to) {
                _downloadState.value = _downloadState.value.copy(currentPage = page)
                if (!isPageCached(page)) {
                    val res = getOrFetchPageFile(page)
                    if (res.isFailure) failures++
                }
            }
            refreshStorageStats()
            _downloadState.value = _downloadState.value.copy(
                isDownloading = false,
                errorMessage = if (failures > 0) "تعذر تحميل $failures صفحة، تحقق من الاتصال وأعد المحاولة" else null
            )
        }
    }

    fun cancelBulkDownload() {
        bulkJob?.cancel()
        bulkJob = null
        _downloadState.value = _downloadState.value.copy(isDownloading = false)
        refreshStorageStats()
    }

    suspend fun clearDownloadedPages() = withContext(Dispatchers.IO) {
        cancelBulkDownload()
        pagesDir.listFiles()?.forEach { it.delete() }
        refreshStorageStats()
    }

    private fun isValidImageHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 8) return false
        val isPng = bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        val isJpg = bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()
        return isPng || isJpg
    }
}
