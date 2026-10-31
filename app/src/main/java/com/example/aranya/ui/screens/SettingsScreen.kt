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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.sp
import com.example.aranya.data.repository.SettingsRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.theme.AranyaCardBorder
import com.example.aranya.ui.theme.AranyaDivider
import com.example.aranya.ui.theme.AranyaForestGreen
import com.example.aranya.ui.theme.AranyaForestGreenDark
import com.example.aranya.ui.theme.AranyaMintTint
import com.example.aranya.ui.theme.AranyaMintTintLight
import com.example.aranya.ui.theme.AranyaSage
import com.example.aranya.ui.theme.AranyaSurface
import com.example.aranya.ui.theme.AranyaTextMuted
import com.example.aranya.ui.theme.AranyaTextPrimary
import com.example.aranya.ui.theme.AranyaTextSecondary
import com.example.aranya.ui.theme.SerifFamily

@Composable
fun SettingsScreen(
    settingsRepository: SettingsRepository,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val settings by settingsRepository.settings.collectAsState()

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
        // Top Bar
        AranyaTopBar(
            title = "Settings",
            showBackButton = true,
            onBackClick = onBackClick,
            showSettingsButton = false
        )

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {

            // Brand Profile / About Header Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AranyaSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(AranyaForestGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Leaf,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Aranya",
                            fontFamily = SerifFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = AranyaForestGreenDark
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Prepare once. Stay capable anywhere.",
                        fontSize = 12.sp,
                        color = AranyaTextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(AranyaMintTint)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "• No account required",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AranyaForestGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 1: APPEARANCE
            Text(
                text = "APPEARANCE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.3.sp,
                color = AranyaSage
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AranyaSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showThemeDialog = true }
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
                                .background(AranyaMintTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Leaf,
                                contentDescription = null,
                                tint = AranyaForestGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Theme",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = AranyaForestGreenDark
                            )
                            Text(
                                text = settings.themeMode,
                                fontSize = 11.sp,
                                color = AranyaTextSecondary
                            )
                        }
                    }

                    Text(
                        text = settings.themeMode,
                        fontSize = 12.sp,
                        color = AranyaTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 2: DOWNLOADS & DEVICE
            Text(
                text = "DOWNLOADS & DEVICE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.3.sp,
                color = AranyaSage
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AranyaSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    // Item 1: Wi-Fi-only downloads (Switch)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            SettingsIconBox(icon = AranyaIcons.Download)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Wi-Fi-only downloads",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AranyaForestGreenDark
                                )
                                Text(
                                    text = "Save mobile data",
                                    fontSize = 11.sp,
                                    color = AranyaTextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.wifiOnlyDownloads,
                            onCheckedChange = { settingsRepository.setWifiOnly(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AranyaForestGreen
                            )
                        )
                    }

                    HorizontalDivider(color = AranyaDivider)

                    // Item 2: Language
                    SettingsNavigationItem(
                        icon = AranyaIcons.Globe,
                        title = "Language",
                        subtitle = settings.selectedLanguage,
                        onClick = { showLanguageDialog = true }
                    )

                    HorizontalDivider(color = AranyaDivider)

                    // Item 3: Download preferences
                    SettingsNavigationItem(
                        icon = AranyaIcons.Download,
                        title = "Download preferences",
                        subtitle = settings.downloadPreference,
                        onClick = {
                            Toast.makeText(context, "Preferences: ${settings.downloadPreference}", Toast.LENGTH_SHORT).show()
                        }
                    )

                    HorizontalDivider(color = AranyaDivider)

                    // Item 4: Storage management
                    SettingsNavigationItem(
                        icon = AranyaIcons.StorageDrive,
                        title = "Storage management",
                        subtitle = "View downloaded packs (${settings.storageUsedMb} MB)",
                        onClick = { showStorageDialog = true }
                    )

                    HorizontalDivider(color = AranyaDivider)

                    // Item 5: Location permissions
                    SettingsNavigationItem(
                        icon = AranyaIcons.LocationOn,
                        title = "Location permissions",
                        subtitle = if (settings.locationPermissionEnabled) "On · Precise GPS" else "Off · Learn how it is used",
                        onClick = {
                            settingsRepository.toggleLocationPermission(!settings.locationPermissionEnabled)
                            val status = if (!settings.locationPermissionEnabled) "Enabled" else "Disabled"
                            Toast.makeText(context, "GPS Location: $status", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 3: TRUST & INFORMATION
            Text(
                text = "TRUST & INFORMATION",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.3.sp,
                color = AranyaSage
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AranyaSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsNavigationItem(
                        icon = AranyaIcons.ShieldCheck,
                        title = "Privacy",
                        subtitle = "On-device by default",
                        onClick = { showPrivacyDialog = true }
                    )

                    HorizontalDivider(color = AranyaDivider)

                    SettingsNavigationItem(
                        icon = AranyaIcons.Info,
                        title = "About Aranya",
                        subtitle = "Prototype · v0.1",
                        onClick = { showAboutDialog = true }
                    )

                    HorizontalDivider(color = AranyaDivider)

                    SettingsNavigationItem(
                        icon = AranyaIcons.BookDoc,
                        title = "Sources & acknowledgements",
                        subtitle = "Content and photography credits",
                        onClick = { showCreditsDialog = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }

    // Dialogs
    if (showThemeDialog) {
        val themes = listOf("Light", "Dark", "System default")
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Choose Theme", fontFamily = SerifFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    themes.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    settingsRepository.setThemeMode(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.themeMode == mode,
                                onClick = {
                                    settingsRepository.setThemeMode(mode)
                                    showThemeDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = AranyaForestGreen)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(mode, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close", color = AranyaForestGreen)
                }
            }
        )
    }

    if (showLanguageDialog) {
        val languages = listOf("English", "Hindi (हिंदी)", "Marathi (मराठी)", "Kannada (ಕನ್ನಡ)", "Bengali (বাংলা)")
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("Select Language", fontFamily = SerifFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    languages.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    settingsRepository.setLanguage(lang.substringBefore(" "))
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.selectedLanguage == lang.substringBefore(" "),
                                onClick = {
                                    settingsRepository.setLanguage(lang.substringBefore(" "))
                                    showLanguageDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = AranyaForestGreen)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(lang, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text("Done", color = AranyaForestGreen)
                }
            }
        )
    }

    if (showStorageDialog) {
        AlertDialog(
            onDismissRequest = { showStorageDialog = false },
            title = { Text("Storage Management", fontFamily = SerifFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Downloaded Packs: ${settings.storageUsedMb} MB used")
                    Text("Free Device Space: ${settings.deviceFreeGb} GB available")
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Packs are stored as deterministic SQLite FTS5 databases and MapLibre PMTiles archives.", fontSize = 12.sp, color = AranyaTextSecondary)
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
                    Text("Clear Temporary Cache", color = AranyaForestGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStorageDialog = false }) {
                    Text("Close", color = AranyaTextPrimary)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy by Design", fontFamily = SerifFamily, fontWeight = FontWeight.Bold) },
            text = {
                Text("Aranya requires zero user registration, tracking, or cloud telemetries. All queries in Ask Aranya and maps operate 100% locally on-device.", fontSize = 13.sp, lineHeight = 18.sp)
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Understood", color = AranyaForestGreen)
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About Aranya (अरण्य)", fontFamily = SerifFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("An offline-first regional AI travel, mapping, and emergency safety companion built natively for Android.", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Architecture: Decoupled Deterministic Foundation (SQLite FTS5 + MapLibre PMTiles) with On-Device LLM Extractive Summarizer.", fontSize = 11.sp, color = AranyaTextSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", color = AranyaForestGreen)
                }
            }
        )
    }

    if (showCreditsDialog) {
        AlertDialog(
            onDismissRequest = { showCreditsDialog = false },
            title = { Text("Sources & Credits", fontFamily = SerifFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("• Photography: Unsplash (Harshit Jangid, Abhishek Kirloskar, Meriç Dağlı, Spenser Sembrat)", fontSize = 12.sp)
                    Text("• Spatial Mapping: MapLibre Native & Protomaps", fontSize = 12.sp)
                    Text("• Local Intelligence: Qwen2.5-1.5B via llama.cpp JNI", fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { showCreditsDialog = false }) {
                    Text("Close", color = AranyaForestGreen)
                }
            }
        )
    }
}

@Composable
private fun SettingsIconBox(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(AranyaMintTint),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AranyaForestGreen,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsNavigationItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            SettingsIconBox(icon = icon)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = AranyaForestGreenDark
                )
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
