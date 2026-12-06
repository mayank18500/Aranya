package com.example.aranya.data.repository

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.aranya.AranyaApplication
import com.example.aranya.MainActivity
import com.example.aranya.R
import com.example.aranya.data.model.ModelInstallState
import com.example.aranya.data.model.OnDeviceModelUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

class ModelDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotificationUpdateMs = 0L
    private var lastActiveCount = -1
    private val previousStates = mutableMapOf<String, ModelInstallState>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannels()
        val pm = getSystemService(POWER_SERVICE) as? PowerManager
        wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Aranya::ModelDownloadLock")?.apply {
            setReferenceCounted(false)
            acquire(2 * 60 * 60 * 1000L)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val repo = (application as? AranyaApplication)?.modelRepository
        val initialModels = repo?.models?.value.orEmpty()
        val initialNotification = buildProgressNotification(
            initialModels.filter { it.status == ModelInstallState.DOWNLOADING }
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                PROGRESS_NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(PROGRESS_NOTIFICATION_ID, initialNotification)
        }

        when (intent?.action) {
            ACTION_CANCEL_MODEL -> {
                val modelId = intent.getStringExtra(EXTRA_MODEL_ID)
                if (repo != null) {
                    if (modelId != null) {
                        repo.cancelDownload(modelId)
                    } else {
                        repo.models.value
                            .filter { it.status == ModelInstallState.DOWNLOADING }
                            .forEach { repo.cancelDownload(it.spec.id) }
                    }
                }
            }
        }

        if (repo == null) {
            stopDownloadForeground()
            return START_NOT_STICKY
        }

        if (monitorJob == null) {
            monitorJob = serviceScope.launch {
                repo.models.collectLatest { models ->
                    val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

                    // Notify completion or failure transitions so users in other apps see the result
                    models.forEach { state ->
                        val prev = previousStates[state.spec.id]
                        if (prev == ModelInstallState.DOWNLOADING && state.status != ModelInstallState.DOWNLOADING) {
                            when (state.status) {
                                ModelInstallState.INSTALLED -> {
                                    notifyIfPermitted(
                                        manager = manager,
                                        id = resultNotificationId(state.spec.id),
                                        notification = buildResultNotification(
                                            title = "${state.spec.title} ready offline",
                                            text = "Model downloaded and ready for offline use in Aranya."
                                        )
                                    )
                                }
                                ModelInstallState.ERROR -> {
                                    notifyIfPermitted(
                                        manager = manager,
                                        id = resultNotificationId(state.spec.id),
                                        notification = buildResultNotification(
                                            title = "${state.spec.title} download paused",
                                            text = state.errorMessage ?: "Open Aranya to retry."
                                        )
                                    )
                                }
                                else -> Unit
                            }
                        }
                        previousStates[state.spec.id] = state.status
                    }

                    val downloading = models.filter { it.status == ModelInstallState.DOWNLOADING }
                    if (downloading.isEmpty()) {
                        stopDownloadForeground()
                        return@collectLatest
                    }

                    val now = System.currentTimeMillis()
                    if (downloading.size != lastActiveCount || now - lastNotificationUpdateMs >= 550L) {
                        lastActiveCount = downloading.size
                        lastNotificationUpdateMs = now
                        notifyIfPermitted(
                            manager = manager,
                            id = PROGRESS_NOTIFICATION_ID,
                            notification = buildProgressNotification(downloading)
                        )
                    }
                }
            }
        }

        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopDownloadForeground()
    }

    private fun notifyIfPermitted(
        manager: NotificationManager,
        id: Int,
        notification: Notification
    ) {
        if (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            manager.notify(id, notification)
        }
    }

    private fun stopDownloadForeground() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}
        super.onDestroy()
    }

    private fun ensureNotificationChannels() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_PROGRESS_ID) == null) {
            val progressChannel = NotificationChannel(
                CHANNEL_PROGRESS_ID,
                "Model downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows progress while downloading offline AI models in the background."
                setShowBadge(false)
            }
            manager.createNotificationChannel(progressChannel)
        }
        if (manager.getNotificationChannel(CHANNEL_ALERTS_ID) == null) {
            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS_ID,
                "Download status",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifies when an offline AI model finishes downloading or needs attention."
            }
            manager.createNotificationChannel(alertsChannel)
        }
    }

    private fun buildProgressNotification(downloading: List<OnDeviceModelUiState>): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val singleModel = downloading.singleOrNull()
        val title = when {
            singleModel != null -> "Downloading ${singleModel.spec.title}"
            downloading.isNotEmpty() -> "Downloading ${downloading.size} AI models"
            else -> "Preparing offline model download…"
        }

        val contentText = when {
            singleModel != null -> {
                val total = if (singleModel.totalBytes > 0L) {
                    singleModel.totalBytes
                } else {
                    singleModel.spec.approxSizeMb.toLong() * 1024L * 1024L
                }
                "${formatBytes(singleModel.downloadedBytes)} / ${formatBytes(total)} · ${(singleModel.progress * 100).toInt()}%"
            }
            downloading.isNotEmpty() -> downloading.joinToString(", ") {
                "${it.spec.title} ${(it.progress * 100).toInt()}%"
            }
            else -> "Downloading in background"
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_PROGRESS_ID)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(title)
            .setContentText(contentText)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        if (singleModel != null && singleModel.totalBytes > 0L) {
            builder.setProgress(100, (singleModel.progress * 100).toInt().coerceIn(0, 100), false)
        } else if (downloading.isNotEmpty()) {
            val totalKnown = downloading.sumOf {
                if (it.totalBytes > 0L) it.totalBytes else it.spec.approxSizeMb.toLong() * 1024L * 1024L
            }.coerceAtLeast(1L)
            val totalDownloaded = downloading.sumOf { it.downloadedBytes }
            val pct = ((totalDownloaded.toDouble() / totalKnown.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            builder.setProgress(100, pct, false)
        } else {
            builder.setProgress(100, 0, true)
        }

        if (downloading.isNotEmpty()) {
            val cancelIntent = Intent(this, ModelDownloadService::class.java).apply {
                action = ACTION_CANCEL_MODEL
                if (singleModel != null) {
                    putExtra(EXTRA_MODEL_ID, singleModel.spec.id)
                }
            }
            val cancelPendingIntent = PendingIntent.getService(
                this,
                1,
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, if (singleModel != null) "Cancel" else "Cancel all", cancelPendingIntent)
        }

        return builder.build()
    }

    private fun buildResultNotification(title: String, text: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ALERTS_ID)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .build()
    }

    private fun resultNotificationId(modelId: String): Int {
        return 2000 + (modelId.hashCode() and 0x0FFF)
    }

    private fun formatBytes(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024.0) {
            String.format(Locale.US, "%.2f GB", mb / 1024.0)
        } else {
            String.format(Locale.US, "%.0f MB", mb)
        }
    }

    companion object {
        private const val CHANNEL_PROGRESS_ID = "aranya_model_downloads"
        private const val CHANNEL_ALERTS_ID = "aranya_model_download_alerts"
        private const val PROGRESS_NOTIFICATION_ID = 1001
        private const val ACTION_START_MONITOR = "com.example.aranya.action.START_MODEL_DOWNLOAD_MONITOR"
        private const val ACTION_CANCEL_MODEL = "com.example.aranya.action.CANCEL_MODEL_DOWNLOAD"
        private const val EXTRA_MODEL_ID = "extra_model_id"

        fun start(context: Context) {
            val intent = Intent(context, ModelDownloadService::class.java).apply {
                action = ACTION_START_MONITOR
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // Fallback: background coroutine inside Application scope continues running
            }
        }
    }
}
