package com.example.aranya.data.maps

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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MapDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotificationMs = 0L
    private var lastCount = -1
    private val prevStates = mutableMapOf<String, MapDownloadStatus>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels()
        val pm = getSystemService(POWER_SERVICE) as? PowerManager
        wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Aranya::MapDownloadLock")?.apply {
            setReferenceCounted(false)
            acquire(60 * 60 * 1000L)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val repo = (application as? AranyaApplication)?.mapRepository
        val initialActive = repo?.regions?.value
            ?.filter { it.status.isActiveTransfer || it.routingStatus == RoutingDataStatus.DOWNLOADING }
            .orEmpty()

        val initialNotification = buildProgressNotification(initialActive)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                PROGRESS_NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(PROGRESS_NOTIFICATION_ID, initialNotification)
        }

        if (intent?.action == ACTION_CANCEL_ALL && repo != null) {
            repo.regions.value
                .filter { it.status.isActiveTransfer }
                .forEach { repo.cancelRegionDownload(it.id) }
        }

        if (repo == null) {
            stopServiceCleanly()
            return START_NOT_STICKY
        }

        if (monitorJob == null) {
            monitorJob = serviceScope.launch {
                repo.regions.collectLatest { regions ->
                    val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                    regions.forEach { region ->
                        val prev = prevStates[region.id]
                        if (prev?.isActiveTransfer == true && !region.status.isActiveTransfer) {
                            when (region.status) {
                                MapDownloadStatus.INSTALLED -> {
                                    notifyIfPermitted(
                                        nm,
                                        resultNotificationId(region.id),
                                        buildResultNotification(
                                            title = "${region.name} ready offline",
                                            text = "${region.poiCount} places indexed · Ready without internet"
                                        )
                                    )
                                }
                                MapDownloadStatus.ERROR -> {
                                    notifyIfPermitted(
                                        nm,
                                        resultNotificationId(region.id),
                                        buildResultNotification(
                                            title = "${region.name} download paused",
                                            text = region.errorMessage ?: "Open Aranya to retry."
                                        )
                                    )
                                }
                                else -> Unit
                            }
                        }
                        prevStates[region.id] = region.status
                    }

                    val active = regions.filter {
                        it.status.isActiveTransfer || it.routingStatus == RoutingDataStatus.DOWNLOADING
                    }
                    if (active.isEmpty()) {
                        stopServiceCleanly()
                        return@collectLatest
                    }

                    val now = System.currentTimeMillis()
                    if (active.size != lastCount || now - lastNotificationMs >= 650L) {
                        lastCount = active.size
                        lastNotificationMs = now
                        notifyIfPermitted(nm, PROGRESS_NOTIFICATION_ID, buildProgressNotification(active))
                    }
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        super.onDestroy()
    }

    private fun stopServiceCleanly() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            val progressChannel = NotificationChannel(
                CHANNEL_PROGRESS,
                "Offline Map Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live progress for offline regional map and routing downloads"
                setShowBadge(false)
            }
            val resultChannel = NotificationChannel(
                CHANNEL_RESULTS,
                "Offline Map Status",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Completion and retry notices for offline map downloads"
            }
            nm.createNotificationChannel(progressChannel)
            nm.createNotificationChannel(resultChannel)
        }
    }

    private fun buildProgressNotification(active: List<OfflineMapRegion>): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancelIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MapDownloadService::class.java).apply { action = ACTION_CANCEL_ALL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val primary = active.firstOrNull()
        val title = when {
            primary == null -> "Preparing offline map download…"
            active.size == 1 -> "Downloading ${primary.name}"
            else -> "Downloading ${active.size} offline regions"
        }
        val pct = ((primary?.tileProgressFraction ?: 0f) * 100f).toInt().coerceIn(0, 100)
        val stageText = when (primary?.status) {
            MapDownloadStatus.DOWNLOADING_TILES -> if (primary.errorMessage != null) {
                "Map tiles · $pct% (retrying…)"
            } else {
                "Map tiles · $pct%"
            }
            MapDownloadStatus.DOWNLOADING_POIS -> "Indexing places & trails…"
            MapDownloadStatus.DOWNLOADING_ROUTING -> "Downloading road & trail graph…"
            MapDownloadStatus.VERIFYING -> "Verifying offline files…"
            else -> if (primary?.routingStatus == RoutingDataStatus.DOWNLOADING) {
                "Downloading offline routing graph…"
            } else {
                "Starting transfer…"
            }
        }

        val indeterminate = primary == null ||
            primary.status == MapDownloadStatus.QUEUED ||
            primary.status == MapDownloadStatus.DOWNLOADING_POIS ||
            primary.status == MapDownloadStatus.DOWNLOADING_ROUTING ||
            primary.status == MapDownloadStatus.VERIFYING ||
            primary.requiredResources <= 0L

        return NotificationCompat.Builder(this, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(title)
            .setContentText(stageText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, pct, indeterminate)
            .setContentIntent(openIntent)
            .addAction(0, "Cancel", cancelIntent)
            .build()
    }

    private fun buildResultNotification(title: String, text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_RESULTS)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
    }

    private fun notifyIfPermitted(
        nm: NotificationManager,
        id: Int,
        notification: Notification
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        nm.notify(id, notification)
    }

    private fun resultNotificationId(regionId: String): Int =
        3_000 + (regionId.hashCode() and 0x0FFF)

    companion object {
        private const val CHANNEL_PROGRESS = "aranya_map_downloads"
        private const val CHANNEL_RESULTS = "aranya_map_results"
        private const val PROGRESS_NOTIFICATION_ID = 2001
        private const val ACTION_CANCEL_ALL = "com.example.aranya.maps.CANCEL_ALL"

        fun start(context: Context) {
            val intent = Intent(context, MapDownloadService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
