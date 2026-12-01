package com.example.aranya.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.aranya.data.model.SafetyTopic
import com.example.aranya.data.repository.SafetyRepository
import com.example.aranya.data.repository.SettingsRepository
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.components.ChecklistDialog
import com.example.aranya.ui.components.EmergencyDialog
import com.example.aranya.ui.components.PhrasesDialog
import com.example.aranya.ui.components.SafetyTopicDialog
import com.example.aranya.ui.theme.aranyaColors

@Composable
fun SafetyScreen(
    safetyRepository: SafetyRepository,
    settingsRepository: SettingsRepository,
    packRepository: TravelPackRepository,
    onNavigateToReadiness: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val checklist by safetyRepository.checklist.collectAsState()
    val settings by settingsRepository.settings.collectAsState()
    val packs by packRepository.travelPacks.collectAsState()
    val downloadedCount = packs.count { it.isDownloaded }

    var showEmergencyDialog by remember { mutableStateOf(false) }
    var showChecklistDialog by remember { mutableStateOf(false) }
    var selectedSafetyTopic by remember { mutableStateOf<SafetyTopic?>(null) }
    var showPhrasesDialog by remember { mutableStateOf(false) }

    val emergencyContacts = remember { safetyRepository.getEmergencyContacts("himalayas") }
    val safetyTopics = remember { safetyRepository.getSafetyTopics("himalayas") }
    val emergencyPhrases = remember { safetyRepository.getEmergencyPhrases("himalayas") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        AranyaTopBar(
            title = "Safety",
            offlineStatusText = if (downloadedCount > 0) "$downloadedCount offline" else "Offline ready",
            onOfflineStatusClick = onNavigateToReadiness,
            showBackButton = false,
            showSettingsButton = true,
            onSettingsClick = onNavigateToSettings
        )

        // Calm Forest Green editorial header band
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.aranyaColors.safetyHeroBg)
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Column {
                Text(
                    text = "PREPARED, NOT ALARMED",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Stay safe out there.",
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Essential offline contacts, preparation checklists, and terrain notes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f)
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            // Active region & GPS permission strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Himalayas safety guide",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                    Text(
                        text = "Reviewed 18 Apr 2025 · Available offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.aranyaColors.sandTintSoft)
                        .clickable {
                            settingsRepository.toggleLocationPermission(!settings.locationPermissionEnabled)
                            val status = if (!settings.locationPermissionEnabled) "Enabled" else "Disabled"
                            Toast.makeText(context, "Location permission: $status", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (settings.locationPermissionEnabled) {
                                    MaterialTheme.aranyaColors.success
                                } else {
                                    MaterialTheme.aranyaColors.textMuted
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (settings.locationPermissionEnabled) "Location on" else "Location off",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "FIELD REFERENCES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Highlighted calm emergency reference block
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.aranyaColors.emergencyCardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showEmergencyDialog = true }
            ) {
                SafetyActionRowContent(
                    title = "Emergency information",
                    subtitle = "Verified responder numbers and offline instructions",
                    icon = AranyaIcons.Warning,
                    iconTint = MaterialTheme.aranyaColors.warning,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            // Hairline-divided safety references
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showChecklistDialog = true }
            ) {
                val doneCount = checklist.count { it.isCompleted }
                SafetyActionRowContent(
                    title = "Before you go",
                    subtitle = "$doneCount of ${checklist.size} trip items checked",
                    icon = AranyaIcons.Check,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 14.dp)
                )
            }
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        selectedSafetyTopic = safetyTopics.find { it.id == "topic_trail" }
                    }
            ) {
                SafetyActionRowContent(
                    title = "Trail & terrain safety",
                    subtitle = "Altitude, weather shifts, and ridge precautions",
                    icon = AranyaIcons.Trail,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 14.dp)
                )
            }
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        selectedSafetyTopic = safetyTopics.find { it.id == "topic_hazards" }
                    }
            ) {
                SafetyActionRowContent(
                    title = "Local hazards",
                    subtitle = "Wildlife etiquette and regional seasonal risks",
                    icon = AranyaIcons.ShieldCheck,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 14.dp)
                )
            }
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPhrasesDialog = true }
            ) {
                SafetyActionRowContent(
                    title = "Useful phrases",
                    subtitle = "Emergency communication with local pronunciation",
                    icon = AranyaIcons.Translate,
                    iconTint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 14.dp)
                )
            }
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            Spacer(modifier = Modifier.height(20.dp))

            // Honest offline disclaimer
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = AranyaIcons.Info,
                    contentDescription = null,
                    tint = MaterialTheme.aranyaColors.textMuted,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(top = 2.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Aranya cannot place calls or broadcast your location without cellular service. Carry a dedicated satellite messenger or local emergency radio in remote backcountry.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showEmergencyDialog) {
        EmergencyDialog(
            contacts = emergencyContacts,
            onDismiss = { showEmergencyDialog = false }
        )
    }

    if (showChecklistDialog) {
        ChecklistDialog(
            items = checklist,
            onToggle = { safetyRepository.toggleChecklist(it) },
            onDismiss = { showChecklistDialog = false }
        )
    }

    selectedSafetyTopic?.let { topic ->
        SafetyTopicDialog(
            topic = topic,
            onDismiss = { selectedSafetyTopic = null }
        )
    }

    if (showPhrasesDialog) {
        PhrasesDialog(
            phrases = emergencyPhrases,
            onDismiss = { showPhrasesDialog = false }
        )
    }
}

@Composable
private fun SafetyActionRowContent(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.aranyaColors.headingColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = AranyaIcons.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
    }
}
