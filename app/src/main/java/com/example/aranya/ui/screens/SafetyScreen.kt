package com.example.aranya.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.aranya.data.maps.GeoPoint
import com.example.aranya.data.maps.LocationFixStatus
import com.example.aranya.data.maps.LocationRepository
import com.example.aranya.data.maps.LocationState
import com.example.aranya.data.maps.MapLayerType
import com.example.aranya.data.maps.MapRepository
import com.example.aranya.data.maps.OfflineSearchMatch
import com.example.aranya.data.maps.PreviewLocationRepository
import com.example.aranya.data.maps.PreviewMapRepository
import com.example.aranya.data.model.SafetyTopic
import com.example.aranya.data.sos.SosOutbox
import com.example.aranya.data.sos.SosStatus
import com.example.aranya.data.repository.SafetyRepository
import com.example.aranya.data.repository.SettingsRepository
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.components.ChecklistDialog
import com.example.aranya.ui.components.EmergencyDialog
import com.example.aranya.ui.components.PhrasesDialog
import com.example.aranya.ui.components.SafetyTopicDialog
import com.example.aranya.ui.maps.MapLibreComposeView
import com.example.aranya.ui.theme.aranyaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.Instant
import java.time.temporal.ChronoUnit

@Composable
fun SafetyScreen(
    safetyRepository: SafetyRepository,
    settingsRepository: SettingsRepository,
    packRepository: TravelPackRepository,
    onNavigateToReadiness: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    locationRepository: LocationRepository = remember { PreviewLocationRepository() },
    mapRepository: MapRepository = remember { PreviewMapRepository() },
    onOpenOfflineMaps: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val scrollState = rememberScrollState()
    var showSosContacts by remember { mutableStateOf(false) }

    val checklist by safetyRepository.checklist.collectAsState()
    val settings by settingsRepository.settings.collectAsState()
    val packs by packRepository.travelPacks.collectAsState()
    val locationState by locationRepository.locationState.collectAsState()
    val mapRegions by mapRepository.regions.collectAsState()
    val savedDestinations by mapRepository.savedDestinations.collectAsState()
    val userMarkers by mapRepository.userMarkers.collectAsState()

    val downloadedCount = packs.count { it.isDownloaded }
    var nearbyLandmarks by remember { mutableStateOf<List<OfflineSearchMatch>>(emptyList()) }
    var showSosMapPreview by remember { mutableStateOf(false) }

    var showEmergencyDialog by remember { mutableStateOf(false) }
    var showChecklistDialog by remember { mutableStateOf(false) }
    var selectedSafetyTopic by remember { mutableStateOf<SafetyTopic?>(null) }
    var showPhrasesDialog by remember { mutableStateOf(false) }

    val emergencyContacts = remember { safetyRepository.getEmergencyContacts("himalayas") }
    val safetyTopics = remember { safetyRepository.getSafetyTopics("himalayas") }
    val emergencyPhrases = remember { safetyRepository.getEmergencyPhrases("himalayas") }

    var hasLocationPermission by remember {
        mutableStateOf(locationRepository.hasLocationPermission())
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        locationRepository.onPermissionResult(granted)
    }

    DisposableEffect(locationRepository) {
        if (!isPreview) {
            locationRepository.startTracking()
        }
        onDispose {
            if (!isPreview) {
                locationRepository.stopTracking()
            }
        }
    }

    LaunchedEffect(locationState.latitude, locationState.longitude, mapRegions) {
        val lat = locationState.latitude
        val lon = locationState.longitude
        if (lat != null && lon != null) {
            nearbyLandmarks = mapRepository.getNearbyLandmarks(GeoPoint(lat, lon), limit = 4)
        }
    }

    val sosMessage = remember(locationState, nearbyLandmarks) {
        buildSosMessage(locationState, nearbyLandmarks)
    }
    val outbox = remember(context) { if (isPreview) null else SosOutbox(context) }
    var personalRecipients by remember(outbox) { mutableStateOf(outbox?.recipients().orEmpty()) }
    val results = outbox?.results?.collectAsState()?.value.orEmpty()
    val alertPending = results.any { it.status == SosStatus.QUEUED || it.status == SosStatus.SENDING }
    DisposableEffect(outbox) {
        outbox?.observe()
        onDispose { outbox?.close() }
    }

    fun openSmsComposer(message: String) {
        val address = personalRecipients.joinToString(";")
        val intent = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", address, null))
            .putExtra("sms_body", message)
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, "No SMS app is available.", Toast.LENGTH_SHORT).show()
        }
    }

    fun queueSos() {
        val snapshot = buildQueuedSosMessage(locationRepository.locationState.value)
        if (outbox?.enqueue(snapshot, personalRecipients) != true) {
            Toast.makeText(context, "Couldn't queue an SOS. Check the outbox or use the SMS app.", Toast.LENGTH_LONG).show()
        }
    }

    val smsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && outbox?.canSendDirectly() == true) queueSos()
        else openSmsComposer(buildQueuedSosMessage(locationRepository.locationState.value))
    }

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
                    text = "Offline GPS positioning, nearest landmarks, emergency contacts, and SOS preparation.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f)
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            // Emergency SOS Position & Preparedness Panel
            Text(
                text = "EMERGENCY SOS & POSITION",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.aranyaColors.emergencyCardBg,
                border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val dotColor = when (locationState.status) {
                                LocationFixStatus.LIVE_GPS -> MaterialTheme.aranyaColors.success
                                LocationFixStatus.LAST_KNOWN,
                                LocationFixStatus.ACQUIRING -> MaterialTheme.aranyaColors.warning
                                else -> MaterialTheme.aranyaColors.danger
                            }
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (locationState.status) {
                                    LocationFixStatus.LIVE_GPS -> "Live GPS fix"
                                    LocationFixStatus.LAST_KNOWN -> "Last known position"
                                    LocationFixStatus.ACQUIRING -> "Acquiring GPS…"
                                    LocationFixStatus.PERMISSION_DENIED -> "Permission required"
                                    LocationFixStatus.GPS_DISABLED -> "GPS disabled"
                                    LocationFixStatus.UNAVAILABLE -> "Location unavailable"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.aranyaColors.headingColor
                            )
                        }

                        TextButton(
                            onClick = {
                                when (locationState.status) {
                                    LocationFixStatus.PERMISSION_DENIED -> {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                    LocationFixStatus.GPS_DISABLED -> {
                                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                    }
                                    else -> locationRepository.refreshLocation()
                                }
                            }
                        ) {
                            Text(
                                text = when (locationState.status) {
                                    LocationFixStatus.PERMISSION_DENIED -> "Grant GPS"
                                    LocationFixStatus.GPS_DISABLED -> "Enable GPS"
                                    else -> "Refresh"
                                },
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (locationState.hasCoordinates) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.5f°N, %.5f°E",
                                locationState.latitude,
                                locationState.longitude
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.aranyaColors.headingColor
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        val meta = buildList {
                            locationState.accuracyMeters?.let { add("Accuracy ±${it.toInt()} m") }
                            locationState.altitudeMeters?.let { add("Alt ${it.toInt()} m") }
                            locationState.timestampMs?.let { ts ->
                                val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
                                add("Updated ${fmt.format(Date(ts))}")
                            }
                        }.joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = locationState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Nearest downloaded landmarks
                    if (nearbyLandmarks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "NEAREST OFFLINE LANDMARKS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.aranyaColors.textMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val userPt = if (locationState.hasCoordinates) {
                            GeoPoint(locationState.latitude!!, locationState.longitude!!)
                        } else null
                        nearbyLandmarks.forEach { landmark ->
                            val dist = landmark.distanceMeters?.let { d ->
                                if (d >= 1000.0) String.format(Locale.US, "%.1f km", d / 1000.0)
                                else "${d.toInt()} m"
                            } ?: ""
                            val dir = if (userPt != null) {
                                cardinal(userPt.bearingDegreesTo(GeoPoint(landmark.latitude, landmark.longitude)))
                            } else ""
                            Text(
                                text = "• ${landmark.name} (${landmark.category.label}) — $dist $dir",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else if (mapRegions.none { it.isMapUsableOffline }) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No offline map regions downloaded yet for nearby landmark lookup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (onOpenOfflineMaps != null) {
                            TextButton(onClick = onOpenOfflineMaps) {
                                Text(
                                    text = "Download offline maps →",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Optional Offline Map Preview for SOS
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = { showSosMapPreview = !showSosMapPreview }) {
                        Text(
                            text = if (showSosMapPreview) "Hide offline map preview" else "Show offline map preview",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (showSosMapPreview) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            MapLibreComposeView(
                                selectedLayer = MapLayerType.STANDARD,
                                showPois = true,
                                regions = mapRegions,
                                pois = emptyList(),
                                savedDestinations = savedDestinations,
                                userMarkers = userMarkers,
                                selectedPlace = null,
                                routeResult = null,
                                locationState = locationState,
                                hasLocationPermission = hasLocationPermission,
                                cameraCommand = null,
                                onMapTap = {},
                                onMapLongPress = {},
                                onCameraIdle = { _, _, _ -> }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Prepared SOS Message & Launch Actions
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "PREPARED SOS MESSAGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.aranyaColors.textMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = sosMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                when {
                                    personalRecipients.isEmpty() -> showSosContacts = true
                                    outbox?.canSendDirectly() == true -> queueSos()
                                    outbox?.isSmsDevice() == true -> smsPermission.launch(Manifest.permission.SEND_SMS)
                                    else -> openSmsComposer(buildQueuedSosMessage(locationRepository.locationState.value))
                                }
                            },
                            enabled = !alertPending,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.aranyaColors.danger
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Send SOS")
                        }

                        OutlinedButton(
                            onClick = {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))
                                runCatching { context.startActivity(dialIntent) }
                            },
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Text("Dial 112")
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Aranya SOS", sosMessage))
                                Toast.makeText(context, "SOS coordinates copied.", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Copy details", color = MaterialTheme.colorScheme.primary)
                        }

                        TextButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, sosMessage)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share SOS location"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Share", color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { showSosContacts = true }) {
                            Text("SOS contacts (${personalRecipients.size})")
                        }
                        TextButton(
                            onClick = { openSmsComposer(buildQueuedSosMessage(locationRepository.locationState.value)) },
                            enabled = !alertPending
                        ) { Text("Open SMS app") }
                    }
                    if (results.isNotEmpty()) {
                        Text("SOS outbox", style = MaterialTheme.typography.titleSmall)
                        results.take(10).forEach { result ->
                            Text(
                                listOf(result.number, result.status.label, result.detail)
                                    .filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    if (results.any { it.status == SosStatus.QUEUED }) {
                        TextButton(onClick = { outbox?.cancelQueued() }) { Text("Cancel queued SMS") }
                    }
                    Text(
                        text = "Queued alerts retry for up to 24 hours when Android can run the app and SMS service is available. Delivery appears when the carrier confirms it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.aranyaColors.textMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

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
                            if (!hasLocationPermission) {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            } else {
                                settingsRepository.toggleLocationPermission(!settings.locationPermissionEnabled)
                                val status = if (!settings.locationPermissionEnabled) "Enabled" else "Disabled"
                                Toast.makeText(context, "Location permission: $status", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (hasLocationPermission && settings.locationPermissionEnabled) {
                                    MaterialTheme.aranyaColors.success
                                } else {
                                    MaterialTheme.aranyaColors.textMuted
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasLocationPermission) "Location on" else "Location off",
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
                color = MaterialTheme.aranyaColors.sandTintSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showEmergencyDialog = true }
            ) {
                SafetyActionRowContent(
                    title = "Emergency contacts",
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

    if (showSosContacts) {
        var numbers by remember { mutableStateOf(personalRecipients.joinToString("\n")) }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showSosContacts = false },
            title = { Text("Personal SOS contacts") },
            text = {
                Column {
                    Text("Enter up to five mobile numbers, one per line. Include the country code when possible.")
                    OutlinedTextField(
                        value = numbers,
                        onValueChange = { numbers = it; error = null },
                        label = { Text("Phone numbers") },
                        isError = error != null,
                        supportingText = { error?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val normalized = numbers.lineSequence()
                        .map { it.trim().replace(Regex("[ ()-]"), "") }
                        .filter { it.isNotEmpty() }.distinct().toList()
                    if (normalized.size > 5 || normalized.any { !it.matches(Regex("[+]?[0-9]{7,15}")) }) {
                        error = "Enter up to five valid mobile numbers."
                    } else if (outbox?.saveRecipients(normalized) == true) {
                        personalRecipients = normalized
                        showSosContacts = false
                    } else {
                        error = "Couldn't save contacts. Try again."
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSosContacts = false }) { Text("Cancel") } }
        )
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

private fun buildQueuedSosMessage(location: LocationState): String = buildString {
    append("ARANYA SOS: I need help.")
    if (!location.hasCoordinates) {
        append(" GPS location unavailable.")
        return@buildString
    }
    val label = if (location.status == LocationFixStatus.LIVE_GPS) "GPS" else "Last known GPS"
    append(String.format(Locale.US, " %s: %.5f, %.5f.", label, location.latitude, location.longitude))
    location.accuracyMeters?.let { append(" Accuracy ${it.toInt()} m.") }
    location.timestampMs?.let {
        append(" Fix ${Instant.ofEpochMilli(it).truncatedTo(ChronoUnit.SECONDS)}.")
    }
}

private fun buildSosMessage(
    locationState: LocationState,
    nearbyLandmarks: List<OfflineSearchMatch>
): String {
    return buildString {
        append("ARANYA SOS: Assistance needed.")
        if (locationState.hasCoordinates) {
            append(
                String.format(
                    Locale.US,
                    " Coordinates: %.5f, %.5f",
                    locationState.latitude,
                    locationState.longitude
                )
            )
            val statusLabel = when (locationState.status) {
                LocationFixStatus.LIVE_GPS -> "Live GPS"
                LocationFixStatus.LAST_KNOWN -> "Last known GPS"
                else -> "Cached"
            }
            append(" ($statusLabel")
            locationState.accuracyMeters?.let { append(", ±${it.toInt()}m") }
            locationState.altitudeMeters?.let { append(", Alt ${it.toInt()}m") }
            append(").")
        } else {
            append(" Coordinates unavailable (${locationState.statusMessage}).")
        }
        if (nearbyLandmarks.isNotEmpty()) {
            val top = nearbyLandmarks.take(2).joinToString("; ") { lm ->
                val dist = lm.distanceMeters?.let {
                    if (it >= 1000.0) String.format(Locale.US, "%.1f km", it / 1000.0)
                    else "${it.toInt()} m"
                } ?: ""
                "${lm.name} ($dist)"
            }
            append(" Nearby: $top.")
        }
    }
}

private fun cardinal(deg: Double): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val index = (((deg + 22.5) % 360.0) / 45.0).toInt().coerceIn(0, 7)
    return dirs[index]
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
