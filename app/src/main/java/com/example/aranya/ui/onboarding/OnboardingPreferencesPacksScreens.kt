package com.example.aranya.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.aranya.data.model.IndiaRegionCatalog
import com.example.aranya.data.model.IndiaRegionPackGroup
import com.example.aranya.data.model.ModelInstallState
import com.example.aranya.data.model.OnDeviceModelUiState
import com.example.aranya.data.model.TravelInterest
import com.example.aranya.data.model.TravelPace
import com.example.aranya.data.model.TravelPack
import com.example.aranya.data.model.TravelStyle
import com.example.aranya.data.model.TravellerPreferences
import com.example.aranya.data.model.TravellerType
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.components.ScenicBackgroundCanvas
import com.example.aranya.ui.theme.aranyaColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingTravellerPreferencesScreen(
    preferences: TravellerPreferences,
    onSelectTravellerType: (TravellerType) -> Unit,
    onToggleInterest: (TravelInterest) -> Unit,
    onSelectTravelStyle: (TravelStyle) -> Unit,
    onSelectTravelPace: (TravelPace) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    OnboardingScaffold(
        stepIndex = 5,
        totalSteps = 7,
        showBack = true,
        onBack = onBack,
        rightActionLabel = "Skip for now",
        onRightAction = onSkip,
        modifier = modifier,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                OnboardingPrimaryButton(
                    text = "Continue",
                    onClick = onContinue
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Text(
                text = "TRAVELLER PREFERENCES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "How do you like to travel?",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.aranyaColors.headingColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Aranya uses these preferences locally to shape trail notes, packing ideas, and destination suggestions.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 1. How do you usually explore?
            Text(
                text = "1. How do you usually explore?",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.aranyaColors.headingColor
            )
            Spacer(modifier = Modifier.height(10.dp))
            TravellerType.entries.forEach { type ->
                SelectableOptionCard(
                    title = type.label,
                    subtitle = type.subtitle,
                    selected = preferences.travellerType == type,
                    onClick = { onSelectTravellerType(type) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 2. What draws you to a place?
            Text(
                text = "2. What draws you to a place?",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.aranyaColors.headingColor
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Select as many as resonate with you.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            val interests = TravelInterest.entries
            interests.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { interest ->
                        val isSelected = interest in preferences.interests
                        InterestVisualCard(
                            interest = interest,
                            selected = isSelected,
                            onClick = { onToggleInterest(interest) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 3. What is your travel style?
            Text(
                text = "3. What is your travel style?",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.aranyaColors.headingColor
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TravelStyle.entries.forEach { style ->
                    PreferenceChoiceChip(
                        label = style.label,
                        selected = preferences.travelStyle == style,
                        onClick = { onSelectTravelStyle(style) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 4. How do you like your journeys paced?
            Text(
                text = "4. How do you like your journeys paced?",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.aranyaColors.headingColor
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TravelPace.entries.forEach { pace ->
                    PreferenceChoiceChip(
                        label = pace.label,
                        selected = preferences.travelPace == pace,
                        onClick = { onSelectTravelPace(pace) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun InterestVisualCard(
    interest: TravelInterest,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.aranyaColors.divider,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        ScenicBackgroundCanvas(packId = interest.visualKey)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (selected) 0.28f else 0.42f))
                .padding(12.dp)
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.aranyaColors.brandGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AranyaIcons.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Text(
                text = interest.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }
    }
}

@Composable
private fun PreferenceChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.aranyaColors.brandGreen else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.aranyaColors.brandGreen else MaterialTheme.aranyaColors.divider
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingKnowledgePacksScreen(
    packs: List<TravelPack>,
    selectedPackIds: Set<String>,
    onTogglePack: (String) -> Unit,
    onDownloadAndContinue: () -> Unit,
    onOpenDownloadManager: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedPacks = packs.filter { it.id in selectedPackIds }
    val pendingDownloadCount = selectedPacks.count { !it.isDownloaded }
    val selectedSizeMb = selectedPacks.sumOf { it.totalSelectedSizeMb }

    OnboardingScaffold(
        stepIndex = 6,
        totalSteps = 7,
        showBack = true,
        onBack = onBack,
        rightActionLabel = "Skip for now",
        onRightAction = onSkip,
        modifier = modifier,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OnboardingPrimaryButton(
                    text = when {
                        pendingDownloadCount > 0 ->
                            "Download $pendingDownloadCount Region${if (pendingDownloadCount > 1) "s" else ""} & Continue"
                        selectedPacks.isNotEmpty() -> "Continue with Selected Packs"
                        else -> "Continue"
                    },
                    onClick = onDownloadAndContinue
                )
                TextButton(
                    onClick = onOpenDownloadManager,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "Open Download Manager",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Text(
                text = "GEOGRAPHICAL KNOWLEDGE PACKS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Choose regions to explore offline.",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.aranyaColors.headingColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Your AI model provides intelligence. Knowledge packs provide information about the places you want to explore.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Country header pill + total estimate
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AranyaIcons.Globe,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "India · Regional Guides",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                }
                if (selectedPacks.isNotEmpty()) {
                    Text(
                        text = "${selectedPacks.size} selected · ${formatOnboardingMbOrGb(selectedSizeMb)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            IndiaRegionCatalog.regions.forEach { regionGroup ->
                val mappedPacks = packs.filter { it.id in regionGroup.mappedPackIds }
                val primaryPack = mappedPacks.firstOrNull()
                val isSelected = primaryPack != null && primaryPack.id in selectedPackIds

                IndiaRegionSelectionCard(
                    regionGroup = regionGroup,
                    mappedPack = primaryPack,
                    isSelected = isSelected,
                    onClick = {
                        if (primaryPack != null) {
                            onTogglePack(primaryPack.id)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IndiaRegionSelectionCard(
    regionGroup: IndiaRegionPackGroup,
    mappedPack: TravelPack?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val selectable = regionGroup.isDatasetAvailable && mappedPack != null
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.aranyaColors.divider
    }
    val containerColor = if (isSelected) {
        MaterialTheme.aranyaColors.sandTintSoft
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = selectable, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = regionGroup.regionName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.aranyaColors.headingColor
                        )
                        if (mappedPack != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "· ${mappedPack.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = regionGroup.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                if (!selectable) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.aranyaColors.sandTint)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Coming soon",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.aranyaColors.textMuted
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.aranyaColors.brandGreen else Color.Transparent
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) MaterialTheme.aranyaColors.brandGreen else MaterialTheme.aranyaColors.textMuted,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = AranyaIcons.Check,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                regionGroup.availableCategories.forEach { cat ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.aranyaColors.sandTintSoft)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (mappedPack != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (mappedPack.isDownloaded) {
                        "Already installed · ${mappedPack.totalSelectedSizeMb} MB offline"
                    } else {
                        "Estimated pack size: ${mappedPack.totalSelectedSizeMb} MB"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (mappedPack.isDownloaded) {
                        MaterialTheme.aranyaColors.success
                    } else {
                        MaterialTheme.aranyaColors.textMuted
                    }
                )
            }
        }
    }
}

private sealed class DownloadItemEntry {
    data class ModelEntry(val state: OnDeviceModelUiState) : DownloadItemEntry()
    data class PackEntry(
        val pack: TravelPack,
        val progress: Float?,
        val errorMessage: String?
    ) : DownloadItemEntry()
}

@Composable
fun UnifiedDownloadManagerScreen(
    models: List<OnDeviceModelUiState>,
    packs: List<TravelPack>,
    packProgress: Map<String, Float>,
    failedPacks: Map<String, String>,
    deviceFreeGb: Float,
    selectedFilter: DownloadManagerFilter,
    onSelectFilter: (DownloadManagerFilter) -> Unit,
    onStartModel: (String) -> Unit,
    onPauseModel: (String) -> Unit,
    onCancelModel: (String) -> Unit,
    onDeleteModel: (String) -> Unit,
    onStartPack: (String) -> Unit,
    onRemovePack: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    primaryContinueLabel: String? = null,
    onPrimaryContinue: (() -> Unit)? = null
) {
    val modelsUsedMb = models
        .filter { it.status == ModelInstallState.INSTALLED }
        .sumOf { (it.installedBytes / (1024L * 1024L)).toInt() }
    val packsUsedMb = packs.filter { it.isDownloaded }.sumOf { it.totalSelectedSizeMb }
    val totalUsedMb = modelsUsedMb + packsUsedMb
    val totalCapacityMb = (totalUsedMb + (deviceFreeGb * 1024f)).coerceAtLeast(1024f)
    val storageFraction = (totalUsedMb / totalCapacityMb).coerceIn(0.02f, 1f)

    // Group items cleanly into Active / Paused & Issues / Installed / Available (Image 3 layout)
    val activeItems = buildList<DownloadItemEntry> {
        models.filter { it.status.isActiveTransfer }.forEach { add(DownloadItemEntry.ModelEntry(it)) }
        packs.filter { packProgress.containsKey(it.id) }.forEach {
            add(DownloadItemEntry.PackEntry(it, packProgress[it.id], null))
        }
    }
    val attentionItems = buildList<DownloadItemEntry> {
        models.filter {
            it.status == ModelInstallState.PAUSED || it.status == ModelInstallState.ERROR
        }.forEach { add(DownloadItemEntry.ModelEntry(it)) }
        packs.filter { failedPacks.containsKey(it.id) }.forEach {
            add(DownloadItemEntry.PackEntry(it, null, failedPacks[it.id]))
        }
    }
    val installedItems = buildList<DownloadItemEntry> {
        models.filter { it.status == ModelInstallState.INSTALLED }.forEach {
            add(DownloadItemEntry.ModelEntry(it))
        }
        packs.filter { it.isDownloaded && !packProgress.containsKey(it.id) }.forEach {
            add(DownloadItemEntry.PackEntry(it, null, null))
        }
    }
    val availableItems = buildList<DownloadItemEntry> {
        models.filter { it.status == ModelInstallState.NOT_INSTALLED }.forEach {
            add(DownloadItemEntry.ModelEntry(it))
        }
        packs.filter {
            !it.isDownloaded && !packProgress.containsKey(it.id) && !failedPacks.containsKey(it.id)
        }.forEach { add(DownloadItemEntry.PackEntry(it, null, null)) }
    }

    var activeExpanded by remember { mutableStateOf(true) }
    var attentionExpanded by remember { mutableStateOf(true) }
    var installedExpanded by remember { mutableStateOf(true) }
    var availableExpanded by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AranyaTopBar(
            title = "Downloads",
            showBackButton = true,
            onBackClick = onBack,
            showSettingsButton = false
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            // Compact Storage Overview Bar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.aranyaColors.sandTintSoft,
                border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "STORAGE USED",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.aranyaColors.textMuted
                            )
                            Text(
                                text = formatOnboardingMbOrGb(totalUsedMb),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.aranyaColors.headingColor
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "%.1f GB free", deviceFreeGb),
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
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "AI models: ${formatOnboardingMbOrGb(modelsUsedMb)} · Knowledge packs: ${formatOnboardingMbOrGb(packsUsedMb)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DownloadManagerFilter.entries.forEach { filter ->
                    PreferenceChoiceChip(
                        label = filter.label,
                        selected = selectedFilter == filter,
                        onClick = { onSelectFilter(filter) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            val showActive = selectedFilter == DownloadManagerFilter.ALL || selectedFilter == DownloadManagerFilter.ACTIVE
            val showAttention = selectedFilter == DownloadManagerFilter.ALL || selectedFilter == DownloadManagerFilter.ATTENTION
            val showInstalled = selectedFilter == DownloadManagerFilter.ALL || selectedFilter == DownloadManagerFilter.INSTALLED
            val showAvailable = selectedFilter == DownloadManagerFilter.ALL

            if (showActive && (activeItems.isNotEmpty() || selectedFilter == DownloadManagerFilter.ACTIVE)) {
                val activeModelIds = activeItems
                    .filterIsInstance<DownloadItemEntry.ModelEntry>()
                    .filter { it.state.status == ModelInstallState.DOWNLOADING }
                    .map { it.state.spec.id }

                DownloadStatusSection(
                    title = "Active",
                    count = activeItems.size,
                    dotColor = MaterialTheme.colorScheme.primary,
                    expanded = activeExpanded,
                    onToggleExpand = { activeExpanded = !activeExpanded },
                    headerActionIcon = if (activeModelIds.isNotEmpty()) AranyaIcons.Pause else null,
                    headerActionTint = MaterialTheme.aranyaColors.warning,
                    headerActionBg = MaterialTheme.aranyaColors.warningBg,
                    onHeaderAction = {
                        activeModelIds.forEach(onPauseModel)
                    },
                    emptyMessage = "No active downloads right now."
                ) {
                    activeItems.forEach { entry ->
                        GroupedDownloadRow(
                            entry = entry,
                            onStartModel = onStartModel,
                            onPauseModel = onPauseModel,
                            onCancelModel = onCancelModel,
                            onDeleteModel = onDeleteModel,
                            onStartPack = onStartPack,
                            onRemovePack = onRemovePack
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (showAttention && (attentionItems.isNotEmpty() || selectedFilter == DownloadManagerFilter.ATTENTION)) {
                DownloadStatusSection(
                    title = "Paused & Issues",
                    count = attentionItems.size,
                    dotColor = MaterialTheme.aranyaColors.warning,
                    expanded = attentionExpanded,
                    onToggleExpand = { attentionExpanded = !attentionExpanded },
                    emptyMessage = "No paused downloads or transfer errors."
                ) {
                    attentionItems.forEach { entry ->
                        GroupedDownloadRow(
                            entry = entry,
                            onStartModel = onStartModel,
                            onPauseModel = onPauseModel,
                            onCancelModel = onCancelModel,
                            onDeleteModel = onDeleteModel,
                            onStartPack = onStartPack,
                            onRemovePack = onRemovePack
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (showInstalled && (installedItems.isNotEmpty() || selectedFilter == DownloadManagerFilter.INSTALLED)) {
                DownloadStatusSection(
                    title = "Completed",
                    count = installedItems.size,
                    dotColor = MaterialTheme.aranyaColors.success,
                    expanded = installedExpanded,
                    onToggleExpand = { installedExpanded = !installedExpanded },
                    emptyMessage = "No models or packs installed offline yet."
                ) {
                    installedItems.forEach { entry ->
                        GroupedDownloadRow(
                            entry = entry,
                            onStartModel = onStartModel,
                            onPauseModel = onPauseModel,
                            onCancelModel = onCancelModel,
                            onDeleteModel = onDeleteModel,
                            onStartPack = onStartPack,
                            onRemovePack = onRemovePack
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (showAvailable && availableItems.isNotEmpty()) {
                DownloadStatusSection(
                    title = "Available for Offline",
                    count = availableItems.size,
                    dotColor = MaterialTheme.aranyaColors.textMuted,
                    expanded = availableExpanded,
                    onToggleExpand = { availableExpanded = !availableExpanded },
                    emptyMessage = "Everything is downloaded."
                ) {
                    availableItems.forEach { entry ->
                        GroupedDownloadRow(
                            entry = entry,
                            onStartModel = onStartModel,
                            onPauseModel = onPauseModel,
                            onCancelModel = onCancelModel,
                            onDeleteModel = onDeleteModel,
                            onStartPack = onStartPack,
                            onRemovePack = onRemovePack
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        if (primaryContinueLabel != null && onPrimaryContinue != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                OnboardingPrimaryButton(
                    text = primaryContinueLabel,
                    onClick = onPrimaryContinue
                )
            }
        }
    }
}

@Composable
private fun DownloadStatusSection(
    title: String,
    count: Int,
    dotColor: Color,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    emptyMessage: String,
    headerActionIcon: ImageVector? = null,
    headerActionTint: Color = MaterialTheme.colorScheme.primary,
    headerActionBg: Color = MaterialTheme.aranyaColors.sandTint,
    onHeaderAction: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.aranyaColors.sandTintSoft,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (headerActionIcon != null && onHeaderAction != null) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(headerActionBg)
                                .clickable(onClick = onHeaderAction),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = headerActionIcon,
                                contentDescription = title,
                                tint = headerActionTint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Icon(
                        imageVector = if (expanded) AranyaIcons.ChevronUp else AranyaIcons.ChevronDown,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.aranyaColors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (count == 0) {
                        Text(
                            text = emptyMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                        )
                    } else {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupedDownloadRow(
    entry: DownloadItemEntry,
    onStartModel: (String) -> Unit,
    onPauseModel: (String) -> Unit,
    onCancelModel: (String) -> Unit,
    onDeleteModel: (String) -> Unit,
    onStartPack: (String) -> Unit,
    onRemovePack: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
        modifier = Modifier.fillMaxWidth()
    ) {
        when (entry) {
            is DownloadItemEntry.ModelEntry -> {
                val m = entry.state
                val totalBytes = if (m.totalBytes > 0L) m.totalBytes else m.spec.approxSizeMb.toLong() * 1024L * 1024L
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.aranyaColors.sandTintSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Sparkle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = m.spec.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.aranyaColors.headingColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when (m.status) {
                                    ModelInstallState.PREPARING -> "Preparing AI model download…"
                                    ModelInstallState.DOWNLOADING ->
                                        "${formatOnboardingBytes(m.downloadedBytes)} / ${formatOnboardingBytes(totalBytes)} · ${(m.progress * 100).toInt()}%"
                                    ModelInstallState.VERIFYING -> "Verifying model file integrity…"
                                    ModelInstallState.INITIALIZING -> "Initializing LiteRT-LM runtime…"
                                    ModelInstallState.PAUSED ->
                                        "Paused · ${formatOnboardingBytes(m.downloadedBytes)} / ${formatOnboardingBytes(totalBytes)}"
                                    ModelInstallState.ERROR -> m.errorMessage ?: "Transfer failed"
                                    ModelInstallState.INSTALLED ->
                                        "AI Model · ${formatOnboardingBytes(m.installedBytes)} · Ready offline"
                                    ModelInstallState.NOT_INSTALLED ->
                                        "AI Model · ~${formatOnboardingMbOrGb(m.spec.approxSizeMb)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = when (m.status) {
                                    ModelInstallState.ERROR -> MaterialTheme.aranyaColors.danger
                                    ModelInstallState.PAUSED -> MaterialTheme.aranyaColors.warning
                                    ModelInstallState.INSTALLED -> MaterialTheme.aranyaColors.success
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        when (m.status) {
                            ModelInstallState.DOWNLOADING -> {
                                IconButton(onClick = { onPauseModel(m.spec.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        imageVector = AranyaIcons.Pause,
                                        contentDescription = "Pause",
                                        tint = MaterialTheme.aranyaColors.warning,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(onClick = { onCancelModel(m.spec.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        imageVector = AranyaIcons.Close,
                                        contentDescription = "Cancel",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            ModelInstallState.PREPARING,
                            ModelInstallState.VERIFYING,
                            ModelInstallState.INITIALIZING -> {
                                Text(
                                    text = "Wait",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            ModelInstallState.PAUSED,
                            ModelInstallState.ERROR -> {
                                IconButton(onClick = { onStartModel(m.spec.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        imageVector = AranyaIcons.Play,
                                        contentDescription = "Resume",
                                        tint = MaterialTheme.aranyaColors.success,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(onClick = { onCancelModel(m.spec.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        imageVector = AranyaIcons.Close,
                                        contentDescription = "Cancel",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            ModelInstallState.INSTALLED -> {
                                IconButton(onClick = { onDeleteModel(m.spec.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        imageVector = AranyaIcons.Trash,
                                        contentDescription = "Remove model",
                                        tint = MaterialTheme.aranyaColors.danger,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            ModelInstallState.NOT_INSTALLED -> {
                                IconButton(onClick = { onStartModel(m.spec.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        imageVector = AranyaIcons.Download,
                                        contentDescription = "Download model",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (m.status.isActiveTransfer || m.status == ModelInstallState.PAUSED) {
                        Spacer(modifier = Modifier.height(8.dp))
                        if (m.status == ModelInstallState.DOWNLOADING || m.status == ModelInstallState.PAUSED) {
                            LinearProgressIndicator(
                                progress = { m.progress },
                                color = if (m.status == ModelInstallState.PAUSED) {
                                    MaterialTheme.aranyaColors.warning
                                } else {
                                    MaterialTheme.aranyaColors.success
                                },
                                trackColor = MaterialTheme.aranyaColors.sandTint,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        } else {
                            LinearProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.aranyaColors.sandTint,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
            }

            is DownloadItemEntry.PackEntry -> {
                val p = entry.pack
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.aranyaColors.sandTintSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Trail,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = p.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.aranyaColors.headingColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    entry.errorMessage != null -> entry.errorMessage
                                    entry.progress != null -> "Installing regional pack · ${(entry.progress * 100).toInt()}%"
                                    p.isDownloaded -> "Knowledge Pack · ${p.totalSelectedSizeMb} MB · Ready offline"
                                    else -> "${p.countryRegion} · ${p.totalSelectedSizeMb} MB"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    entry.errorMessage != null -> MaterialTheme.aranyaColors.danger
                                    entry.progress != null -> MaterialTheme.colorScheme.primary
                                    p.isDownloaded -> MaterialTheme.aranyaColors.success
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        when {
                            entry.progress != null -> {
                                Text(
                                    text = "${(entry.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            p.isDownloaded -> {
                                IconButton(onClick = { onRemovePack(p.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        imageVector = AranyaIcons.Trash,
                                        contentDescription = "Remove pack",
                                        tint = MaterialTheme.aranyaColors.danger,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            else -> {
                                IconButton(onClick = { onStartPack(p.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        imageVector = AranyaIcons.Download,
                                        contentDescription = "Download pack",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (entry.progress != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { entry.progress },
                            color = MaterialTheme.aranyaColors.success,
                            trackColor = MaterialTheme.aranyaColors.sandTint,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingCompletionScreen(
    selectedLanguage: String,
    models: List<OnDeviceModelUiState>,
    selectedModelId: String?,
    packs: List<TravelPack>,
    packProgress: Map<String, Float>,
    preferences: TravellerPreferences,
    onExploreAranya: () -> Unit,
    onOpenDownloadManager: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val installedModels = models.filter { it.status == ModelInstallState.INSTALLED }
    val activeModels = models.filter { it.status.isActiveTransfer }
    val chosenModel = models.firstOrNull { it.spec.id == selectedModelId }
    val modelSummary = when {
        installedModels.isNotEmpty() -> installedModels.joinToString(", ") { it.spec.title } + " · Ready offline"
        activeModels.isNotEmpty() -> activeModels.joinToString(", ") { "${it.spec.title} (${(it.progress * 100).toInt()}%)" }
        chosenModel != null -> "${chosenModel.spec.title} (Resume anytime in Download Manager)"
        else -> "Field Guide mode (No AI model downloaded yet)"
    }

    val downloadedPacks = packs.filter { it.isDownloaded }
    val activePacksCount = packProgress.size
    val packsSummary = when {
        downloadedPacks.isNotEmpty() -> downloadedPacks.joinToString(", ") { it.name }
        activePacksCount > 0 -> "$activePacksCount pack(s) installing now"
        else -> "None downloaded yet (browse Explore anytime)"
    }

    val profileSummary = if (preferences.skipped || !preferences.hasAnyPreference) {
        "General explorer (customize anytime in Settings)"
    } else {
        buildList {
            preferences.travellerType?.let { add(it.label) }
            if (preferences.interests.isNotEmpty()) {
                add(preferences.interests.take(2).joinToString(", ") { it.label })
            }
            preferences.travelPace?.let { add(it.label) }
        }.joinToString(" · ")
    }

    OnboardingScaffold(
        stepIndex = 7,
        totalSteps = 7,
        showBack = true,
        onBack = onBack,
        rightActionLabel = if (activeModels.isNotEmpty() || activePacksCount > 0) "Downloads" else null,
        onRightAction = onOpenDownloadManager,
        modifier = modifier,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                OnboardingPrimaryButton(
                    text = "Explore Aranya",
                    onClick = onExploreAranya
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.aranyaColors.successBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AranyaIcons.Check,
                    contentDescription = "Ready",
                    tint = MaterialTheme.aranyaColors.success,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Your companion is ready.",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.aranyaColors.headingColor
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Your AI companion is prepared. The world is waiting to be explored.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "SETUP SUMMARY",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.aranyaColors.textMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

                    OnboardingDetailDividerRow(
                        label = "AI model",
                        value = modelSummary,
                        valueColor = if (installedModels.isNotEmpty()) {
                            MaterialTheme.aranyaColors.success
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    OnboardingDetailDividerRow(
                        label = "Knowledge packs",
                        value = packsSummary
                    )
                    OnboardingDetailDividerRow(
                        label = "Language",
                        value = selectedLanguage
                    )
                    OnboardingDetailDividerRow(
                        label = "Traveller profile",
                        value = profileSummary
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.aranyaColors.sandTintSoft,
                border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "What works offline vs. online",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Offline: Regional guides, safety checklists, emergency contacts, local phrases, and your downloaded on-device AI model.\nRequires internet: Downloading new AI models or regional packs, plus live weather or live road closures.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
