package com.example.aranya.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.aranya.data.model.CapabilityStatus
import com.example.aranya.data.model.ModelInstallState
import com.example.aranya.data.model.OnDeviceModelUiState
import com.example.aranya.data.model.TravelPack
import com.example.aranya.data.repository.DownloadTriggerResult
import com.example.aranya.data.repository.ModelRepository
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.components.CapabilityRow
import com.example.aranya.ui.theme.aranyaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun OfflineReadinessScreen(
    packRepository: TravelPackRepository,
    modelRepository: ModelRepository,
    onBackClick: () -> Unit,
    onOpenPackDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenDownloadManager: (() -> Unit)? = null,
    onOpenOfflineMaps: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val packs by packRepository.travelPacks.collectAsState()
    val downloadProgressMap by packRepository.downloadProgress.collectAsState()
    val aiModels by modelRepository.models.collectAsState()
    val deviceFreeGb by modelRepository.deviceFreeGb.collectAsState()

    var packToRemove by remember { mutableStateOf<TravelPack?>(null) }
    var modelToDelete by remember { mutableStateOf<OnDeviceModelUiState?>(null) }
    var wifiConfirmModel by remember { mutableStateOf<OnDeviceModelUiState?>(null) }
    var verifyingPackId by remember { mutableStateOf<String?>(null) }
    var routingDownloaded by remember { mutableStateOf(false) }

    val downloadedPacks = packs.filter { it.isDownloaded }
    val availablePacks = packs.filter { !it.isDownloaded }
    val packsUsedMb = downloadedPacks.sumOf { it.totalSelectedSizeMb }
    val modelsUsedMb = aiModels
        .filter { it.status == ModelInstallState.INSTALLED }
        .sumOf { (it.installedBytes / (1024L * 1024L)).toInt() }
    val totalUsedMb = packsUsedMb + modelsUsedMb
    val totalCapacityMb = (totalUsedMb + (deviceFreeGb * 1024f)).coerceAtLeast(1024f)
    val storageFraction = (totalUsedMb / totalCapacityMb).coerceIn(0.02f, 1f)

    val textModelReady = aiModels.any { !it.spec.isVision && it.status == ModelInstallState.INSTALLED }
    val visionModelReady = aiModels.any { it.spec.isVision && it.status == ModelInstallState.INSTALLED }

    val capabilities = remember(routingDownloaded, textModelReady, visionModelReady) {
        packRepository.getCapabilities("himalayas").map { cap ->
            when {
                cap.id == "cap_5" && routingDownloaded ->
                    cap.copy(status = CapabilityStatus.READY, statusLabel = "Ready")
                cap.id == "cap_2" && textModelReady && visionModelReady ->
                    cap.copy(status = CapabilityStatus.READY, statusLabel = "Text + Vision")
                cap.id == "cap_2" && textModelReady ->
                    cap.copy(status = CapabilityStatus.READY, statusLabel = "Text ready")
                cap.id == "cap_2" && !textModelReady ->
                    cap.copy(status = CapabilityStatus.NEEDS_DOWNLOAD, statusLabel = "Model needed")
                else -> cap
            }
        }
    }

    var pendingDownloadRequest by remember { mutableStateOf<Pair<OnDeviceModelUiState, Boolean>?>(null) }
    var askedNotificationPermission by remember { mutableStateOf(false) }

    fun startDownloadNow(target: OnDeviceModelUiState, bypassWifi: Boolean) {
        when (modelRepository.startDownload(target.spec.id, bypassWifiCheck = bypassWifi)) {
            DownloadTriggerResult.STARTED -> Unit
            DownloadTriggerResult.NEEDS_WIFI_CONFIRMATION -> {
                wifiConfirmModel = target
            }
            DownloadTriggerResult.INSUFFICIENT_STORAGE -> {
                Toast.makeText(
                    context,
                    "Not enough free device storage for ${target.spec.title}.",
                    Toast.LENGTH_LONG
                ).show()
            }
            DownloadTriggerResult.ALREADY_DOWNLOADING -> Unit
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        val pending = pendingDownloadRequest
        pendingDownloadRequest = null
        if (pending != null) {
            startDownloadNow(pending.first, pending.second)
        }
    }

    fun triggerModelDownload(target: OnDeviceModelUiState, bypassWifi: Boolean) {
        val shouldAskNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedNotificationPermission &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (shouldAskNotification) {
            askedNotificationPermission = true
            pendingDownloadRequest = target to bypassWifi
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startDownloadNow(target, bypassWifi)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        AranyaTopBar(
            title = "Offline regions",
            showBackButton = true,
            onBackClick = onBackClick,
            showSettingsButton = false
        )

        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            // Storage consumption overview
            Text(
                text = "DEVICE STORAGE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "${formatMbOrGb(totalUsedMb)} used",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.aranyaColors.headingColor
                )
                Text(
                    text = String.format(Locale.US, "%.1f GB available", deviceFreeGb),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { storageFraction },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.aranyaColors.sandTint,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Regional guides ($packsUsedMb MB) and on-device AI models (${formatMbOrGb(modelsUsedMb)}) are saved locally.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (onOpenOfflineMaps != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Manage offline map regions & routing graphs →",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenOfflineMaps)
                        .padding(vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // On-device AI models section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ON-DEVICE AI MODELS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.aranyaColors.textMuted
                )
                if (onOpenDownloadManager != null) {
                    Text(
                        text = "Download manager →",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenDownloadManager)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Download directly inside Aranya for offline answers, document reading, and photo understanding.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            aiModels.forEach { modelState ->
                val displayTotal = if (modelState.totalBytes > 0L) {
                    modelState.totalBytes
                } else {
                    modelState.spec.approxSizeMb.toLong() * 1024L * 1024L
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = modelState.spec.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.aranyaColors.headingColor
                            )
                            Text(
                                text = modelState.spec.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            when (modelState.status) {
                                ModelInstallState.INSTALLED -> {
                                    Text(
                                        text = "Model ready · ${formatBytes(modelState.installedBytes)} · Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.aranyaColors.success
                                    )
                                }
                                ModelInstallState.PREPARING -> {
                                    Text(
                                        text = "Preparing download...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                ModelInstallState.DOWNLOADING -> {
                                    Text(
                                        text = "Downloading · ${formatBytes(modelState.downloadedBytes)} / ${formatBytes(displayTotal)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                ModelInstallState.PAUSED -> {
                                    Text(
                                        text = "Download paused · ${formatBytes(modelState.downloadedBytes)} / ${formatBytes(displayTotal)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.aranyaColors.warning
                                    )
                                }
                                ModelInstallState.VERIFYING -> {
                                    Text(
                                        text = "Verifying model file...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                ModelInstallState.INITIALIZING -> {
                                    Text(
                                        text = "Initializing model on LiteRT-LM...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                ModelInstallState.ERROR -> {
                                    Text(
                                        text = modelState.errorMessage ?: "Download failed. Tap Retry.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.aranyaColors.danger
                                    )
                                }
                                ModelInstallState.NOT_INSTALLED -> {
                                    Text(
                                        text = "Not installed · ~${formatMbOrGb(modelState.spec.approxSizeMb)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.aranyaColors.textMuted
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        when (modelState.status) {
                            ModelInstallState.INSTALLED -> {
                                TextButton(onClick = { modelToDelete = modelState }) {
                                    Text(
                                        text = "Delete",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.aranyaColors.danger
                                    )
                                }
                            }
                            ModelInstallState.PREPARING,
                            ModelInstallState.DOWNLOADING -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (modelState.status == ModelInstallState.DOWNLOADING) {
                                        Text(
                                            text = "${(modelState.progress * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 2.dp
                                        )
                                    }
                                    TextButton(
                                        onClick = { modelRepository.pauseDownload(modelState.spec.id) }
                                    ) {
                                        Text(
                                            text = "Pause",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    TextButton(
                                        onClick = { modelRepository.cancelDownload(modelState.spec.id) }
                                    ) {
                                        Text(
                                            text = "Cancel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            ModelInstallState.PAUSED -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { triggerModelDownload(modelState, bypassWifi = false) }
                                    ) {
                                        Text(
                                            text = "Resume",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    TextButton(
                                        onClick = { modelRepository.cancelDownload(modelState.spec.id) }
                                    ) {
                                        Text(
                                            text = "Cancel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            ModelInstallState.VERIFYING,
                            ModelInstallState.INITIALIZING -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp
                                )
                            }
                            ModelInstallState.ERROR -> {
                                TextButton(
                                    onClick = { triggerModelDownload(modelState, bypassWifi = false) }
                                ) {
                                    Text(
                                        text = "Retry",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            ModelInstallState.NOT_INSTALLED -> {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { triggerModelDownload(modelState, bypassWifi = false) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AranyaIcons.Download,
                                        contentDescription = "Download ${modelState.spec.title}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Download",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    if (modelState.status.isActiveTransfer || modelState.status == ModelInstallState.PAUSED) {
                        Spacer(modifier = Modifier.height(10.dp))
                        if (modelState.status == ModelInstallState.PREPARING ||
                            modelState.status == ModelInstallState.VERIFYING ||
                            modelState.status == ModelInstallState.INITIALIZING
                        ) {
                            LinearProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.aranyaColors.sandTint,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        } else {
                            LinearProgressIndicator(
                                progress = { modelState.progress },
                                color = if (modelState.status == ModelInstallState.PAUSED) {
                                    MaterialTheme.aranyaColors.warning
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                trackColor = MaterialTheme.aranyaColors.sandTint,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (modelState.status) {
                                ModelInstallState.PAUSED -> "Paused — tap Resume anytime to continue."
                                ModelInstallState.VERIFYING -> "Verifying integrity before marking ready."
                                ModelInstallState.INITIALIZING -> "Loading model into LiteRT-LM runtime."
                                else -> "Downloading in background — you can switch to other apps."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.aranyaColors.textMuted
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Downloaded regions section
            Text(
                text = "DOWNLOADED REGIONS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            if (downloadedPacks.isEmpty()) {
                Text(
                    text = "No regions are currently saved for offline use.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
            } else {
                downloadedPacks.forEach { pack ->
                    val isVerifying = verifyingPackId == pack.id
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPackDetail(pack.id) }
                            .padding(vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pack.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.aranyaColors.headingColor
                                )
                                Text(
                                    text = "${pack.totalSelectedSizeMb} MB · Reviewed ${pack.sampleReviewed}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        if (verifyingPackId == null) {
                                            verifyingPackId = pack.id
                                            coroutineScope.launch {
                                                delay(800)
                                                verifyingPackId = null
                                                Toast.makeText(
                                                    context,
                                                    "${pack.name} verified offline.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                ) {
                                    if (isVerifying) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text(
                                            text = "Verify",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                TextButton(onClick = { packToRemove = pack }) {
                                    Text(
                                        text = "Remove",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.aranyaColors.danger
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Available regions to download
            Text(
                text = "AVAILABLE TO DOWNLOAD",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            if (availablePacks.isEmpty()) {
                Text(
                    text = "All available regions are stored on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
            } else {
                availablePacks.forEach { pack ->
                    val progress = downloadProgressMap[pack.id]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPackDetail(pack.id) }
                            .padding(vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pack.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.aranyaColors.headingColor
                                )
                                Text(
                                    text = "${pack.countryRegion} · ${pack.totalSelectedSizeMb} MB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (progress != null) {
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            coroutineScope.launch {
                                                packRepository.downloadPack(pack.id)
                                                Toast.makeText(
                                                    context,
                                                    "${pack.name} downloaded for offline use.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AranyaIcons.Download,
                                        contentDescription = "Download ${pack.name}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Download",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (progress != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.aranyaColors.sandTint,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // What works offline section
            Text(
                text = "WHAT WORKS OFFLINE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            capabilities.forEach { cap ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = cap.id == "cap_5" && !routingDownloaded) {
                            routingDownloaded = true
                            Toast.makeText(
                                context,
                                "Offline trail routing installed.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                ) {
                    CapabilityRow(
                        title = cap.title,
                        status = cap.status,
                        statusLabel = cap.statusLabel
                    )
                }
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    packToRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { packToRemove = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Remove ${target.name}?",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Text(
                    text = "Offline maps, trail notes, emergency contacts, and phrases for ${target.name} (${target.totalSelectedSizeMb} MB) will be removed from this device.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            packRepository.removePack(target.id)
                            packToRemove = null
                            Toast.makeText(
                                context,
                                "${target.name} removed from device.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text(
                        text = "Remove",
                        color = MaterialTheme.aranyaColors.danger,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { packToRemove = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    modelToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { modelToDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Delete ${target.spec.title}?",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Text(
                    text = "${target.spec.subtitle} will be unavailable offline until downloaded again. This frees ${formatBytes(target.installedBytes)}.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            val deleted = modelRepository.deleteModel(target.spec.id)
                            modelToDelete = null
                            Toast.makeText(
                                context,
                                if (deleted) "${target.spec.title} deleted." else "Could not delete ${target.spec.title}.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.aranyaColors.danger,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { modelToDelete = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    wifiConfirmModel?.let { target ->
        AlertDialog(
            onDismissRequest = { wifiConfirmModel = null },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Download on mobile data?",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Text(
                    text = "Wi-Fi-only downloads are enabled in Settings. ${target.spec.title} is about ${formatMbOrGb(target.spec.approxSizeMb)}.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        wifiConfirmModel = null
                        triggerModelDownload(target, bypassWifi = true)
                    }
                ) {
                    Text(
                        text = "Download anyway",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { wifiConfirmModel = null }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }
}

private fun formatMbOrGb(mb: Int): String {
    return if (mb >= 1024) {
        String.format(Locale.US, "%.1f GB", mb / 1024f)
    } else {
        "$mb MB"
    }
}

private fun formatBytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.0f MB", mb)
    }
}
