package com.example.aranya.ui.screens

import android.widget.Toast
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
import com.example.aranya.data.model.CapabilityStatus
import com.example.aranya.data.model.TravelPack
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.components.CapabilityRow
import com.example.aranya.ui.theme.aranyaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun OfflineReadinessScreen(
    packRepository: TravelPackRepository,
    onBackClick: () -> Unit,
    onOpenPackDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val packs by packRepository.travelPacks.collectAsState()
    val downloadProgressMap by packRepository.downloadProgress.collectAsState()

    var packToRemove by remember { mutableStateOf<TravelPack?>(null) }
    var verifyingPackId by remember { mutableStateOf<String?>(null) }
    var routingDownloaded by remember { mutableStateOf(false) }

    val downloadedPacks = packs.filter { it.isDownloaded }
    val availablePacks = packs.filter { !it.isDownloaded }
    val totalUsedMb = downloadedPacks.sumOf { it.totalSelectedSizeMb }
    val storageFraction = (totalUsedMb / 2048f).coerceIn(0.02f, 1f)

    val capabilities = remember(routingDownloaded) {
        packRepository.getCapabilities("himalayas").map { cap ->
            if (cap.id == "cap_5" && routingDownloaded) {
                cap.copy(status = CapabilityStatus.READY, statusLabel = "Ready")
            } else cap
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
                    text = "$totalUsedMb MB used",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.aranyaColors.headingColor
                )
                Text(
                    text = "12.4 GB available",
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
                text = "Regional knowledge, trail maps, and safety guides are saved locally on your device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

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
}
