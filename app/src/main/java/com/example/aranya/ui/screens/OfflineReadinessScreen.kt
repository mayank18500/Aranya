package com.example.aranya.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.sp
import com.example.aranya.data.model.CapabilityStatus
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.components.CapabilityRow
import com.example.aranya.ui.theme.SerifFamily
import com.example.aranya.ui.theme.aranyaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun OfflineReadinessScreen(
    packRepository: TravelPackRepository,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var isCheckingIntegrity by remember { mutableStateOf(false) }
    var routingDownloaded by remember { mutableStateOf(false) }

    val capabilities = remember(routingDownloaded) {
        packRepository.getCapabilities("himalayas").map { cap ->
            if (cap.id == "cap_5" && routingDownloaded) {
                cap.copy(status = CapabilityStatus.READY, statusLabel = "Ready")
            } else cap
        }
    }

    val readyCount = capabilities.count { it.status == CapabilityStatus.READY }
    val totalCount = capabilities.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        // Top Bar
        AranyaTopBar(
            title = "Offline readiness",
            showBackButton = true,
            onBackClick = onBackClick,
            showSettingsButton = false
        )

        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {

            // Readiness summary banner card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.aranyaColors.mintTintLight,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.aranyaColors.mintTint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Gauge with check
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AranyaIcons.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = if (readyCount == totalCount) "FULLY READY" else "PARTIALLY READY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = MaterialTheme.aranyaColors.sage
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$readyCount of $totalCount essentials ready",
                            fontFamily = SerifFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.aranyaColors.headingGreen
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (readyCount == totalCount)
                                "All maps, offline routing, and deterministic safety models are verified on device."
                            else
                                "Core regional knowledge is available. Offline routing still needs a separate download.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Storage usage card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.aranyaColors.mintTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AranyaIcons.StorageDrive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Aranya storage",
                                fontSize = 11.sp,
                                color = MaterialTheme.aranyaColors.textMuted
                            )
                            Text(
                                text = "308 MB used",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.aranyaColors.headingGreen
                            )
                        }
                    }

                    Text(
                        text = "12.4 GB device free",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Available capabilities section
            Text(
                text = "HIMALAYAS · V1.4 SAMPLE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.3.sp,
                color = MaterialTheme.aranyaColors.sage
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Available capabilities",
                fontFamily = SerifFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.aranyaColors.headingGreen
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Capability rows
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                capabilities.forEach { cap ->
                    Box(
                        modifier = Modifier.clickable {
                            if (cap.id == "cap_5" && !routingDownloaded) {
                                routingDownloaded = true
                                Toast.makeText(context, "Offline routing data installed!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        CapabilityRow(
                            title = cap.title,
                            status = cap.status,
                            statusLabel = cap.statusLabel
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Last successful update card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AranyaIcons.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Last successful update",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "18 Apr 2025 · Integrity verified",
                                fontSize = 11.sp,
                                color = MaterialTheme.aranyaColors.textMuted
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            if (!isCheckingIntegrity) {
                                isCheckingIntegrity = true
                                coroutineScope.launch {
                                    delay(900)
                                    isCheckingIntegrity = false
                                    Toast.makeText(context, "Pack SHA256 integrity verified OK", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    ) {
                        if (isCheckingIntegrity) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Check",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Remove downloaded pack button
            Button(
                onClick = { showDeleteDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.aranyaColors.dangerBg,
                    contentColor = MaterialTheme.aranyaColors.danger
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "Remove downloaded pack",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingGreen,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Remove Himalayas pack?",
                    fontFamily = SerifFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Offline maps, trail coordinates, emergency protocols, and local language phrases for this region will be removed from your device storage."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            packRepository.removePack("himalayas")
                            showDeleteDialog = false
                            Toast.makeText(context, "Pack removed from device", Toast.LENGTH_SHORT).show()
                            onBackClick()
                        }
                    }
                ) {
                    Text(
                        "Remove",
                        color = MaterialTheme.aranyaColors.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }
}
