package com.example.aranya.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import com.example.aranya.data.model.ModelInstallState
import com.example.aranya.data.model.OnDeviceModelSpec
import com.example.aranya.data.model.OnDeviceModelUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

enum class DownloadTriggerResult {
    STARTED,
    NEEDS_WIFI_CONFIRMATION,
    INSUFFICIENT_STORAGE,
    ALREADY_DOWNLOADING
}

object AranyaModelCatalog {
    const val TEXT_MODEL_ID = "qwen3_0_6b"
    const val VISION_MODEL_ID = "gemma4_e2b"

    val specs: List<OnDeviceModelSpec> = listOf(
        OnDeviceModelSpec(
            id = TEXT_MODEL_ID,
            title = "Qwen3 0.6B",
            subtitle = "Text chat & PDF/TXT document guide",
            capabilitySummary = "Fast on-device travel advice, itineraries, and document Q&A.",
            fileName = "Qwen3-0.6B.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm",
            approxSizeMb = 585,
            minValidBytes = 400L * 1024L * 1024L,
            isVision = false,
            minRamGb = 2.5f,
            recommendedRamGb = 4.0f,
            estimatedStorageMb = 720,
            tierLabel = "Essential"
        ),
        OnDeviceModelSpec(
            id = VISION_MODEL_ID,
            title = "Gemma 4 E2B",
            subtitle = "Camera & photo trail understanding",
            capabilitySummary = "Identify trail signs, plants, gear, and landmarks from photos offline.",
            fileName = "gemma-4-E2B-it.litertlm",
            downloadUrl = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm",
            approxSizeMb = 2600,
            minValidBytes = 1500L * 1024L * 1024L,
            isVision = true,
            minRamGb = 5.5f,
            recommendedRamGb = 8.0f,
            estimatedStorageMb = 2950,
            tierLabel = "Balanced"
        )
    )
}

interface ModelRepository {
    val models: StateFlow<List<OnDeviceModelUiState>>
    val deviceFreeGb: StateFlow<Float>
    fun refresh()
    fun startDownload(modelId: String, bypassWifiCheck: Boolean = false): DownloadTriggerResult
    fun pauseDownload(modelId: String)
    fun cancelDownload(modelId: String)
    suspend fun deleteModel(modelId: String): Boolean
}

class LocalModelRepository(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val onModelInstalled: suspend (isVision: Boolean) -> Boolean = { true },
    private val onBeforeModelDeleted: suspend (isVision: Boolean) -> Unit = {}
) : ModelRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val pausedIds = ConcurrentHashMap.newKeySet<String>()

    private val _models = MutableStateFlow(
        AranyaModelCatalog.specs.map { OnDeviceModelUiState(spec = it) }
    )
    override val models: StateFlow<List<OnDeviceModelUiState>> = _models.asStateFlow()

    private val _deviceFreeGb = MutableStateFlow(readDeviceFreeGb())
    override val deviceFreeGb: StateFlow<Float> = _deviceFreeGb.asStateFlow()

    init {
        refresh()
    }

    override fun refresh() {
        _deviceFreeGb.value = readDeviceFreeGb()
        _models.update { currentList ->
            currentList.map { current ->
                if (activeJobs[current.spec.id]?.isActive == true) {
                    current
                } else {
                    val installed = findInstalledFiles(current.spec).firstOrNull()
                    if (installed != null) {
                        OnDeviceModelUiState(
                            spec = current.spec,
                            status = ModelInstallState.INSTALLED,
                            installedBytes = installed.length(),
                            downloadedBytes = installed.length(),
                            totalBytes = installed.length(),
                            fileNameOnDisk = installed.name
                        )
                    } else {
                        val partFile = File(context.filesDir, "${current.spec.fileName}.part")
                        if (partFile.exists() && partFile.length() > 0L) {
                            val approxTotal = current.spec.approxSizeMb.toLong() * 1024L * 1024L
                            OnDeviceModelUiState(
                                spec = current.spec,
                                status = if (current.status == ModelInstallState.ERROR) ModelInstallState.ERROR else ModelInstallState.PAUSED,
                                downloadedBytes = partFile.length(),
                                totalBytes = maxOf(current.totalBytes, approxTotal),
                                errorMessage = current.errorMessage
                            )
                        } else if (current.status == ModelInstallState.ERROR) {
                            current
                        } else {
                            OnDeviceModelUiState(
                                spec = current.spec,
                                status = ModelInstallState.NOT_INSTALLED
                            )
                        }
                    }
                }
            }
        }
    }

    override fun startDownload(modelId: String, bypassWifiCheck: Boolean): DownloadTriggerResult {
        val spec = AranyaModelCatalog.specs.firstOrNull { it.id == modelId }
            ?: return DownloadTriggerResult.ALREADY_DOWNLOADING

        if (activeJobs[modelId]?.isActive == true) {
            return DownloadTriggerResult.ALREADY_DOWNLOADING
        }

        if (findInstalledFiles(spec).isNotEmpty()) {
            refresh()
            return DownloadTriggerResult.ALREADY_DOWNLOADING
        }

        if (
            !bypassWifiCheck &&
            settingsRepository.settings.value.wifiOnlyDownloads &&
            hasActiveInternet() &&
            !isOnUnmeteredNetwork()
        ) {
            return DownloadTriggerResult.NEEDS_WIFI_CONFIRMATION
        }

        val partFile = File(context.filesDir, "${spec.fileName}.part")
        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        val expectedBytes = spec.approxSizeMb.toLong() * 1024L * 1024L
        val headroomBytes = 300L * 1024L * 1024L
        val neededBytes = (expectedBytes - existingBytes).coerceAtLeast(0L) + headroomBytes
        val availableBytes = readAvailableBytes()
        if (availableBytes < neededBytes) {
            val neededGb = neededBytes / (1024f * 1024f * 1024f)
            updateModelState(modelId) {
                it.copy(
                    status = ModelInstallState.ERROR,
                    errorMessage = "Not enough storage. Needs about %.1f GB free.".format(neededGb)
                )
            }
            return DownloadTriggerResult.INSUFFICIENT_STORAGE
        }

        pausedIds.remove(modelId)
        val job = scope.launch {
            runDownload(spec)
        }
        activeJobs[modelId] = job
        ModelDownloadService.start(context)
        return DownloadTriggerResult.STARTED
    }

    override fun pauseDownload(modelId: String) {
        pausedIds.add(modelId)
        activeJobs.remove(modelId)?.cancel()
        val spec = AranyaModelCatalog.specs.firstOrNull { it.id == modelId } ?: return
        val partFile = File(context.filesDir, "${spec.fileName}.part")
        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        val approxTotal = spec.approxSizeMb.toLong() * 1024L * 1024L
        updateModelState(modelId) {
            it.copy(
                status = if (existingBytes > 0L) ModelInstallState.PAUSED else ModelInstallState.NOT_INSTALLED,
                downloadedBytes = existingBytes,
                totalBytes = maxOf(it.totalBytes, approxTotal),
                errorMessage = null
            )
        }
    }

    override fun cancelDownload(modelId: String) {
        pausedIds.remove(modelId)
        val job = activeJobs.remove(modelId)
        job?.cancel()
        val spec = AranyaModelCatalog.specs.firstOrNull { it.id == modelId }
        if (spec != null) {
            File(context.filesDir, "${spec.fileName}.part").delete()
            updateModelState(modelId) {
                OnDeviceModelUiState(
                    spec = it.spec,
                    status = ModelInstallState.NOT_INSTALLED
                )
            }
        }
        _deviceFreeGb.value = readDeviceFreeGb()
    }

    override suspend fun deleteModel(modelId: String): Boolean {
        val spec = AranyaModelCatalog.specs.firstOrNull { it.id == modelId } ?: return false
        activeJobs.remove(modelId)?.cancel()

        onBeforeModelDeleted(spec.isVision)

        val deleted = withContext(Dispatchers.IO) {
            var anyDeleted = false
            findInstalledFiles(spec).forEach { file ->
                if (file.delete()) {
                    anyDeleted = true
                }
            }
            val partFile = File(context.filesDir, "${spec.fileName}.part")
            if (partFile.exists()) {
                partFile.delete()
            }
            findInstalledFiles(spec).isEmpty() || anyDeleted
        }

        _deviceFreeGb.value = readDeviceFreeGb()
        updateModelState(modelId) {
            OnDeviceModelUiState(
                spec = it.spec,
                status = ModelInstallState.NOT_INSTALLED
            )
        }
        refresh()
        return deleted
    }

    private suspend fun runDownload(spec: OnDeviceModelSpec) {
        val modelId = spec.id
        val finalFile = File(context.filesDir, spec.fileName)
        val partFile = File(context.filesDir, "${spec.fileName}.part")
        val fallbackTotalBytes = spec.approxSizeMb.toLong() * 1024L * 1024L

        try {
            if (!hasActiveInternet()) {
                throw IOException("No internet connection. Connect to Wi-Fi or mobile data and try again.")
            }

            val existingPart = if (partFile.exists()) partFile.length() else 0L
            updateModelState(modelId) {
                it.copy(
                    status = ModelInstallState.PREPARING,
                    downloadedBytes = existingPart,
                    totalBytes = fallbackTotalBytes,
                    errorMessage = null
                )
            }

            var conn = openConnectionWithRedirects(spec.downloadUrl, existingPart)
            var responseCode = conn.responseCode

            // If partial file range is stale or invalid (416), reset and download from byte 0
            if (responseCode == 416) {
                conn.disconnect()
                partFile.delete()
                conn = openConnectionWithRedirects(spec.downloadUrl, 0L)
                responseCode = conn.responseCode
            }

            if (responseCode !in 200..299) {
                conn.disconnect()
                throw IOException("Download failed (HTTP $responseCode).")
            }

            val isResumed = responseCode == HttpURLConnection.HTTP_PARTIAL && existingPart > 0L
            var downloadedBytes = if (isResumed) existingPart else 0L
            val contentLength = conn.contentLengthLong
            val expectedTotalBytes = when {
                isResumed -> parseTotalFromContentRange(conn.getHeaderField("Content-Range"))
                    ?: if (contentLength > 0L) existingPart + contentLength else -1L
                contentLength > 0L -> contentLength
                else -> -1L
            }
            val displayTotalBytes = if (expectedTotalBytes > 0L) expectedTotalBytes else fallbackTotalBytes

            updateModelState(modelId) {
                it.copy(
                    status = ModelInstallState.DOWNLOADING,
                    downloadedBytes = downloadedBytes,
                    totalBytes = displayTotalBytes,
                    errorMessage = null
                )
            }

            conn.inputStream.use { input ->
                FileOutputStream(partFile, isResumed).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var lastEmitMs = 0L
                    while (currentCoroutineContext().isActive) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read

                        val now = System.currentTimeMillis()
                        if (now - lastEmitMs >= 200L) {
                            lastEmitMs = now
                            val currentDownloaded = downloadedBytes
                            updateModelState(modelId) {
                                it.copy(
                                    status = ModelInstallState.DOWNLOADING,
                                    downloadedBytes = currentDownloaded,
                                    totalBytes = displayTotalBytes
                                )
                            }
                        }
                    }
                    output.flush()
                }
            }
            conn.disconnect()

            if (!currentCoroutineContext().isActive) {
                throw CancellationException("Download paused or cancelled")
            }

            updateModelState(modelId) {
                it.copy(
                    status = ModelInstallState.VERIFYING,
                    downloadedBytes = partFile.length(),
                    totalBytes = displayTotalBytes
                )
            }

            val actualBytes = partFile.length()
            if (expectedTotalBytes > 0L && actualBytes != expectedTotalBytes) {
                throw IOException("Download ended early ($actualBytes of $expectedTotalBytes bytes). Tap Retry to resume.")
            }
            if (actualBytes < spec.minValidBytes) {
                partFile.delete()
                throw IOException("Downloaded file failed size verification. Please retry.")
            }

            if (finalFile.exists()) {
                finalFile.delete()
            }
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            updateModelState(modelId) {
                it.copy(
                    status = ModelInstallState.INITIALIZING,
                    installedBytes = finalFile.length(),
                    downloadedBytes = finalFile.length(),
                    totalBytes = finalFile.length(),
                    fileNameOnDisk = finalFile.name
                )
            }

            val initialized = onModelInstalled(spec.isVision)
            if (!initialized) {
                throw IOException("${spec.title} downloaded, but failed to initialize on this device's LiteRT-LM runtime.")
            }

            _deviceFreeGb.value = readDeviceFreeGb()
            updateModelState(modelId) {
                OnDeviceModelUiState(
                    spec = spec,
                    status = ModelInstallState.INSTALLED,
                    installedBytes = finalFile.length(),
                    downloadedBytes = finalFile.length(),
                    totalBytes = finalFile.length(),
                    fileNameOnDisk = finalFile.name
                )
            }
        } catch (e: CancellationException) {
            if (pausedIds.remove(modelId)) {
                val keptBytes = if (partFile.exists()) partFile.length() else 0L
                updateModelState(modelId) {
                    it.copy(
                        status = if (keptBytes > 0L) ModelInstallState.PAUSED else ModelInstallState.NOT_INSTALLED,
                        downloadedBytes = keptBytes,
                        totalBytes = maxOf(it.totalBytes, fallbackTotalBytes),
                        errorMessage = null
                    )
                }
            } else {
                partFile.delete()
                updateModelState(modelId) {
                    OnDeviceModelUiState(
                        spec = spec,
                        status = ModelInstallState.NOT_INSTALLED
                    )
                }
            }
            throw e
        } catch (e: Exception) {
            _deviceFreeGb.value = readDeviceFreeGb()
            updateModelState(modelId) {
                it.copy(
                    status = ModelInstallState.ERROR,
                    errorMessage = e.message ?: "Download failed. Check your connection and retry."
                )
            }
        } finally {
            activeJobs.remove(modelId)
        }
    }

    private fun openConnectionWithRedirects(
        initialUrl: String,
        rangeStart: Long
    ): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(8) {
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 30_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Aranya-Android/1.0")
                if (rangeStart > 0L) {
                    setRequestProperty("Range", "bytes=$rangeStart-")
                }
            }
            val code = connection.responseCode
            if (code in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("Redirect without location (HTTP $code).")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return connection
            }
        }
        throw IOException("Too many redirects while contacting model server.")
    }

    private fun parseTotalFromContentRange(contentRange: String?): Long? {
        if (contentRange.isNullOrBlank()) return null
        val slashIndex = contentRange.lastIndexOf('/')
        if (slashIndex == -1 || slashIndex == contentRange.lastIndex) return null
        return contentRange.substring(slashIndex + 1).trim().toLongOrNull()
    }

    private fun findInstalledFiles(spec: OnDeviceModelSpec): List<File> {
        val directories = listOfNotNull(context.filesDir, context.getExternalFilesDir(null))
        return directories.flatMap { dir -> dir.listFiles()?.toList().orEmpty() }
            .filter { file ->
                file.isFile && file.length() > 0L && matchesSpecFile(spec, file.name)
            }
    }

    private fun matchesSpecFile(spec: OnDeviceModelSpec, fileName: String): Boolean {
        if (!fileName.endsWith(".litertlm", ignoreCase = true)) return false
        return if (spec.isVision) {
            fileName.contains("gemma-4-E2B", ignoreCase = true)
        } else {
            fileName == "model.litertlm" ||
                fileName.equals(spec.fileName, ignoreCase = true) ||
                fileName.contains("qwen", ignoreCase = true)
        }
    }

    private fun hasActiveInternet(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun isOnUnmeteredNetwork(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    private fun readAvailableBytes(): Long {
        return try {
            StatFs(context.filesDir.path).availableBytes
        } catch (_: Exception) {
            0L
        }
    }

    private fun readDeviceFreeGb(): Float {
        val bytes = readAvailableBytes()
        return bytes / (1024f * 1024f * 1024f)
    }

    private fun updateModelState(
        modelId: String,
        transform: (OnDeviceModelUiState) -> OnDeviceModelUiState
    ) {
        _models.update { list ->
            list.map { item ->
                if (item.spec.id == modelId) transform(item) else item
            }
        }
    }
}

class MockModelRepository(
    initialModels: List<OnDeviceModelUiState> = listOf(
        OnDeviceModelUiState(
            spec = AranyaModelCatalog.specs[0],
            status = ModelInstallState.INSTALLED,
            installedBytes = 585L * 1024L * 1024L,
            fileNameOnDisk = "Qwen3-0.6B.litertlm"
        ),
        OnDeviceModelUiState(
            spec = AranyaModelCatalog.specs[1],
            status = ModelInstallState.NOT_INSTALLED
        )
    )
) : ModelRepository {
    private val _models = MutableStateFlow(initialModels)
    override val models: StateFlow<List<OnDeviceModelUiState>> = _models.asStateFlow()

    private val _deviceFreeGb = MutableStateFlow(12.4f)
    override val deviceFreeGb: StateFlow<Float> = _deviceFreeGb.asStateFlow()

    override fun refresh() = Unit

    override fun startDownload(modelId: String, bypassWifiCheck: Boolean): DownloadTriggerResult {
        _models.update { list ->
            list.map {
                if (it.spec.id == modelId) {
                    val total = it.spec.approxSizeMb.toLong() * 1024L * 1024L
                    it.copy(
                        status = ModelInstallState.INSTALLED,
                        installedBytes = total,
                        downloadedBytes = total,
                        totalBytes = total,
                        fileNameOnDisk = it.spec.fileName
                    )
                } else it
            }
        }
        return DownloadTriggerResult.STARTED
    }

    override fun pauseDownload(modelId: String) = Unit

    override fun cancelDownload(modelId: String) = Unit

    override suspend fun deleteModel(modelId: String): Boolean {
        _models.update { list ->
            list.map {
                if (it.spec.id == modelId) {
                    OnDeviceModelUiState(spec = it.spec, status = ModelInstallState.NOT_INSTALLED)
                } else it
            }
        }
        return true
    }
}
