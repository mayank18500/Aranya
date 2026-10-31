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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.sp
import com.example.aranya.data.model.SafetyTopic
import com.example.aranya.data.repository.SafetyRepository
import com.example.aranya.data.repository.SettingsRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.components.ChecklistDialog
import com.example.aranya.ui.components.EmergencyDialog
import com.example.aranya.ui.components.PhrasesDialog
import com.example.aranya.ui.components.SafetyTopicDialog
import com.example.aranya.ui.theme.AranyaCardBorder
import com.example.aranya.ui.theme.AranyaForestGreen
import com.example.aranya.ui.theme.AranyaForestGreenDark
import com.example.aranya.ui.theme.AranyaMintTint
import com.example.aranya.ui.theme.AranyaMintTintLight
import com.example.aranya.ui.theme.AranyaSage
import com.example.aranya.ui.theme.AranyaSuccess
import com.example.aranya.ui.theme.AranyaSurface
import com.example.aranya.ui.theme.AranyaTextMuted
import com.example.aranya.ui.theme.AranyaTextPrimary
import com.example.aranya.ui.theme.AranyaTextSecondary
import com.example.aranya.ui.theme.AranyaWarning
import com.example.aranya.ui.theme.AranyaWarningBg
import com.example.aranya.ui.theme.SerifFamily

@Composable
fun SafetyScreen(
    safetyRepository: SafetyRepository,
    settingsRepository: SettingsRepository,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val checklist by safetyRepository.checklist.collectAsState()
    val settings by settingsRepository.settings.collectAsState()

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
        // Top Bar with Settings
        AranyaTopBar(
            subtitle = "WANDER FURTHER. WORRY LESS.",
            showBackButton = false,
            showSettingsButton = true,
            onSettingsClick = onNavigateToSettings
        )

        // Hero Header Card (Dark green)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = AranyaForestGreenDark,
            shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Text(
                    text = "PREPARED, NOT ALARMED",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Stay safe\nout there.",
                    fontFamily = SerifFamily,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    lineHeight = 38.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Know what to do before you need it.",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {

            // Region Status Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AranyaSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AranyaIcons.LocationOn,
                                contentDescription = null,
                                tint = AranyaForestGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "Selected region",
                                    fontSize = 10.sp,
                                    color = AranyaTextMuted
                                )
                                Text(
                                    text = "Himalayas",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AranyaForestGreenDark
                                )
                            }
                        }

                        // Status pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(AranyaMintTint)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(AranyaSuccess)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Safety pack installed",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AranyaForestGreen
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AranyaIcons.Check,
                                contentDescription = null,
                                tint = AranyaSage,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Sample reviewed 18 Apr 2025",
                                fontSize = 11.sp,
                                color = AranyaTextSecondary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    settingsRepository.toggleLocationPermission(!settings.locationPermissionEnabled)
                                    val status = if (!settings.locationPermissionEnabled) "Enabled" else "Disabled"
                                    Toast.makeText(context, "Location permission: $status", Toast.LENGTH_SHORT).show()
                                }
                                .padding(2.dp)
                        ) {
                            Icon(
                                imageVector = AranyaIcons.LocationOn,
                                contentDescription = null,
                                tint = if (settings.locationPermissionEnabled) AranyaSuccess else AranyaTextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (settings.locationPermissionEnabled) "Location on" else "Location permission off",
                                fontSize = 11.sp,
                                color = if (settings.locationPermissionEnabled) AranyaSuccess else AranyaTextMuted
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Quick Access Section
            Text(
                text = "QUICK ACCESS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.3.sp,
                color = AranyaSage
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "What do you need?",
                fontFamily = SerifFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = AranyaForestGreenDark
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Access Cards Stack
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // 1. Emergency information (Yellow warm card)
                SafetyActionCard(
                    title = "Emergency information",
                    subtitle = "Verified contacts and clear instructions",
                    icon = AranyaIcons.Warning,
                    iconBg = AranyaWarningBg,
                    iconTint = AranyaWarning,
                    cardBg = Color(0xFFFFFDF5),
                    onClick = { showEmergencyDialog = true }
                )

                // 2. Before you go (Checklist)
                SafetyActionCard(
                    title = "Before you go",
                    subtitle = "A practical trip-preparation checklist",
                    icon = AranyaIcons.Check,
                    iconBg = AranyaMintTint,
                    iconTint = AranyaForestGreen,
                    cardBg = AranyaSurface,
                    onClick = { showChecklistDialog = true }
                )

                // 3. Trail & terrain safety
                SafetyActionCard(
                    title = "Trail & terrain safety",
                    subtitle = "Mountain precautions and preparedness",
                    icon = AranyaIcons.Trail,
                    iconBg = AranyaMintTintLight,
                    iconTint = AranyaSage,
                    cardBg = AranyaSurface,
                    onClick = {
                        selectedSafetyTopic = safetyTopics.find { it.id == "topic_trail" }
                    }
                )

                // 4. Local hazards
                SafetyActionCard(
                    title = "Local hazards",
                    subtitle = "Reviewed information for this region",
                    icon = AranyaIcons.ShieldCheck,
                    iconBg = AranyaMintTintLight,
                    iconTint = AranyaForestGreen,
                    cardBg = AranyaSurface,
                    onClick = {
                        selectedSafetyTopic = safetyTopics.find { it.id == "topic_hazards" }
                    }
                )

                // 5. Useful phrases
                SafetyActionCard(
                    title = "Useful phrases",
                    subtitle = "Emergency communication phrases",
                    icon = AranyaIcons.Translate,
                    iconBg = AranyaMintTintLight,
                    iconTint = AranyaForestGreen,
                    cardBg = AranyaSurface,
                    onClick = { showPhrasesDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Emergency limitation disclaimer notice
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AranyaMintTintLight,
                border = androidx.compose.foundation.BorderStroke(1.dp, AranyaMintTint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = AranyaIcons.Info,
                        contentDescription = null,
                        tint = AranyaSage,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "This app cannot call emergency services or transmit your location while offline. Use a satellite communicator or local emergency systems when needed.",
                        fontSize = 11.sp,
                        color = AranyaTextSecondary,
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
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
private fun SafetyActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    cardBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AranyaForestGreenDark
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = AranyaTextSecondary
                    )
                }
            }

            Icon(
                imageVector = AranyaIcons.ArrowForward,
                contentDescription = null,
                tint = AranyaForestGreen,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
