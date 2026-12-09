package com.example.aranya.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.aranya.data.model.OnboardingState
import com.example.aranya.data.model.UserAccount
import com.example.aranya.data.repository.AuthRepository
import com.example.aranya.data.repository.OnboardingRepository
import com.example.aranya.data.repository.SettingsRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.theme.aranyaColors

@Composable
fun SettingsScreen(
    settingsRepository: SettingsRepository,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    authRepository: AuthRepository? = null,
    onboardingRepository: OnboardingRepository? = null,
    onOpenDownloadManager: (() -> Unit)? = null,
    onOpenOfflineMaps: (() -> Unit)? = null,
    onEditTravellerPreferences: (() -> Unit)? = null,
    onRerunOnboarding: (() -> Unit)? = null,
    onSignOutOrSwitchAccount: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val settings by settingsRepository.settings.collectAsState()
    val account: UserAccount? by (
        authRepository?.currentAccount?.collectAsState()
            ?: remember { mutableStateOf(null) }
        )
    val onboardingState: OnboardingState? by (
        onboardingRepository?.state?.collectAsState()
            ?: remember { mutableStateOf(null) }
        )

    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showStorageDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showCreditsDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        AranyaTopBar(
            title = "Settings",
            showBackButton = true,
            onBackClick = onBackClick,
            showSettingsButton = false
        )

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(modifier = Modifier.height(6.dp))

            // Quiet brand identity summary
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.aranyaColors.brandGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AranyaIcons.Leaf,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Aranya",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                    Text(
                        text = when {
                            account != null && account?.isGuest == false ->
                                "${account?.displayName} · ${account?.email}"
                            account?.isGuest == true -> "Offline traveler · Local profile"
                            else -> "Offline travel companion · No account required"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (authRepository != null || onboardingRepository != null) {
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = "PROFILE & SETUP",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.aranyaColors.textMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

                if (onSignOutOrSwitchAccount != null) {
                    SettingsRowItem(
                        icon = AranyaIcons.User,
                        title = if (account?.isGuest == false) "Account" else "Traveler profile",
                        subtitle = if (account?.isGuest == false) {
                            "${account?.displayName} · Tap to sign out or switch"
                        } else {
                            "Guest mode · Tap to sign in or create profile"
                        },
                        onClick = onSignOutOrSwitchAccount
                    )
                    HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                }

                if (onEditTravellerPreferences != null) {
                    val prefs = onboardingState?.travellerPreferences
                    val prefsSubtitle = if (prefs == null || prefs.skipped || !prefs.hasAnyPreference) {
                        "Set explorer style, interests, and pace"
                    } else {
                        buildList {
                            prefs.travellerType?.let { add(it.label) }
                            if (prefs.interests.isNotEmpty()) {
                                val count = prefs.interests.size
                                add("$count ${if (count == 1) "interest" else "interests"}")
                            }
                            prefs.travelPace?.let { add(it.label) }
                        }.joinToString(" · ")
                    }
                    SettingsRowItem(
                        icon = AranyaIcons.Sliders,
                        title = "Traveller preferences",
                        subtitle = prefsSubtitle,
                        onClick = onEditTravellerPreferences
                    )
                    HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                }

                if (onOpenDownloadManager != null) {
                    SettingsRowItem(
                        icon = AranyaIcons.Download,
                        title = "AI models & download manager",
                        subtitle = "Manage offline models and regional knowledge packs",
                        onClick = onOpenDownloadManager
                    )
                    HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                }

                if (onOpenOfflineMaps != null) {
                    SettingsRowItem(
                        icon = AranyaIcons.MapFold,
                        title = "Offline maps & routing storage",
                        subtitle = "Download India regions, custom areas & trail graphs",
                        onClick = onOpenOfflineMaps
                    )
                    HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                }

                if (onRerunOnboarding != null) {
                    SettingsRowItem(
                        icon = AranyaIcons.Sparkle,
                        title = "Guided setup",
                        subtitle = "Revisit language, device compatibility, and model setup",
                        onClick = onRerunOnboarding
                    )
                    HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Section 1: APPEARANCE
            Text(
                text = "APPEARANCE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            val isSystemDark = isSystemInDarkTheme()
            val themeSubtitle = if (settings.themeMode == "System default") {
                "System default (${if (isSystemDark) "Dark" else "Light"})"
            } else {
                settings.themeMode
            }
            SettingsRowItem(
                icon = AranyaIcons.Leaf,
                title = "Theme",
                subtitle = themeSubtitle,
                onClick = { showThemeDialog = true }
            )
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            Spacer(modifier = Modifier.height(24.dp))

            // Section 2: DOWNLOADS & DEVICE
            Text(
                text = "DOWNLOADS & DEVICE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = AranyaIcons.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Wi-Fi-only downloads",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.aranyaColors.headingColor
                        )
                        Text(
                            text = "Avoid mobile data for regional packs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = settings.wifiOnlyDownloads,
                    onCheckedChange = { settingsRepository.setWifiOnly(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.aranyaColors.brandGreen,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        uncheckedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            SettingsRowItem(
                icon = AranyaIcons.Globe,
                title = "Language",
                subtitle = settings.selectedLanguage,
                onClick = { showLanguageDialog = true }
            )
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            SettingsRowItem(
                icon = AranyaIcons.Download,
                title = "Download preferences",
                subtitle = settings.downloadPreference,
                onClick = {
                    Toast.makeText(
                        context,
                        "Preferences: ${settings.downloadPreference}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            SettingsRowItem(
                icon = AranyaIcons.StorageDrive,
                title = "Storage management",
                subtitle = "${settings.storageUsedMb} MB used on device",
                onClick = { showStorageDialog = true }
            )
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            SettingsRowItem(
                icon = AranyaIcons.LocationOn,
                title = "Location permissions",
                subtitle = if (settings.locationPermissionEnabled) "On · Precise GPS" else "Off · Tap to enable",
                onClick = {
                    settingsRepository.toggleLocationPermission(!settings.locationPermissionEnabled)
                    val status = if (!settings.locationPermissionEnabled) "Enabled" else "Disabled"
                    Toast.makeText(context, "GPS Location: $status", Toast.LENGTH_SHORT).show()
                }
            )
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            Spacer(modifier = Modifier.height(24.dp))

            // Section 3: TRUST & INFORMATION
            Text(
                text = "TRUST & INFORMATION",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            SettingsRowItem(
                icon = AranyaIcons.ShieldCheck,
                title = "Privacy",
                subtitle = "On-device processing by default",
                onClick = { showPrivacyDialog = true }
            )
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            SettingsRowItem(
                icon = AranyaIcons.Info,
                title = "About Aranya",
                subtitle = "Prototype · v0.1",
                onClick = { showAboutDialog = true }
            )
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            SettingsRowItem(
                icon = AranyaIcons.BookDoc,
                title = "Sources & acknowledgements",
                subtitle = "Offline guides and model credits",
                onClick = { showCreditsDialog = true }
            )
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showThemeDialog) {
        val themes = listOf("Light", "Dark", "System default")
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = {
                Text(
                    text = "Choose Theme",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column {
                    themes.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    settingsRepository.setThemeMode(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.themeMode == mode,
                                onClick = {
                                    settingsRepository.setThemeMode(mode)
                                    showThemeDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = MaterialTheme.colorScheme.primary,
                                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = mode,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }

    if (showLanguageDialog) {
        val languages = listOf("English", "Hindi (हिंदी)", "Bengali (বাংলা)", "Marathi (मराठी)", "Kannada (ಕನ್ನಡ)")
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = {
                Text(
                    text = "Select Language",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column {
                    languages.forEach { lang ->
                        val cleanName = lang.substringBefore(" ")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    settingsRepository.setLanguage(cleanName)
                                    onboardingRepository?.setLanguage(cleanName)
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.selectedLanguage == cleanName,
                                onClick = {
                                    settingsRepository.setLanguage(cleanName)
                                    onboardingRepository?.setLanguage(cleanName)
                                    showLanguageDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = MaterialTheme.colorScheme.primary,
                                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = lang,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text("Done", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }

    if (showStorageDialog) {
        AlertDialog(
            onDismissRequest = { showStorageDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = {
                Text(
                    text = "Storage Management",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column {
                    Text("Downloaded Packs: ${settings.storageUsedMb} MB used", style = MaterialTheme.typography.bodyMedium)
                    Text("Free Device Space: ${settings.deviceFreeGb} GB available", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Packs are stored as deterministic SQLite FTS5 databases and MapLibre PMTiles archives.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        settingsRepository.clearCache()
                        showStorageDialog = false
                        Toast.makeText(context, "Cache cleared", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Clear Temporary Cache", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStorageDialog = false }) {
                    Text("Close", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Privacy by Design",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Text(
                    text = "Aranya keeps traveler profiles locally on-device with zero tracking or cloud telemetry. All queries in Ask Aranya and regional guides operate locally on-device.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Understood", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = {
                Text(
                    text = "About Aranya (अरण्य)",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column {
                    Text(
                        text = "An offline-first regional AI travel, mapping, and emergency safety companion built natively for Android.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Architecture: Deterministic regional knowledge paired with an on-device LiteRT-LM language model.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }

    if (showCreditsDialog) {
        AlertDialog(
            onDismissRequest = { showCreditsDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.aranyaColors.headingColor,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = "Sources & Credits",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column {
                    Text("• Spatial Mapping: MapLibre Native & Protomaps", style = MaterialTheme.typography.bodySmall)
                    Text("• Local Intelligence: Qwen3-0.6B & Gemma 4 E2B via LiteRT-LM", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showCreditsDialog = false }) {
                    Text("Close", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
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
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = AranyaIcons.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
    }
}
