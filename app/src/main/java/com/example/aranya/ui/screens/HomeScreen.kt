package com.example.aranya.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.aranya.data.model.TravelPack
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaUnderlinedTab
import com.example.aranya.ui.components.NearbyPlacesDialog
import com.example.aranya.ui.components.ScenicBackgroundCanvas
import com.example.aranya.ui.theme.aranyaColors

@Composable
fun HomeScreen(
    packRepository: TravelPackRepository,
    onNavigateToReadiness: () -> Unit,
    onNavigateToPackDetail: (String) -> Unit,
    onNavigateToExplore: (category: String, query: String) -> Unit,
    onNavigateToAssistant: (region: String?, prompt: String?) -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    accountName: String? = null
) {
    val packs by packRepository.travelPacks.collectAsState()
    val scrollState = rememberScrollState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf("Featured") }
    var showNearbyDialog by remember { mutableStateOf(false) }

    val downloadedCount = packs.count { it.isDownloaded }
    val savedCount = packs.count { it.isSaved }
    val featuredPack = packs.firstOrNull { it.isDownloaded } ?: packs.firstOrNull()

    val tabs = listOf("Featured", "Mountains", "Forests", "Coastal", "Culture")
    val stripPacks = remember(packs, selectedTab) {
        if (selectedTab == "Featured") packs
        else packs.filter { it.category.equals(selectedTab, ignoreCase = true) }.ifEmpty { packs }
    }

    fun submitSearch() {
        onNavigateToExplore("All", searchQuery.trim())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
    ) {
        // 1. Clean Dashboard Top Bar with Aranya mark, offline status & profile avatar chip (Image 2)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.aranyaColors.brandGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AranyaIcons.Leaf,
                        contentDescription = "Aranya",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Aranya",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.aranyaColors.headingColor
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.aranyaColors.sandTintSoft,
                    border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onNavigateToReadiness)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.aranyaColors.success)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (downloadedCount > 0) "$downloadedCount offline" else "Offline ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Profile / Settings circular avatar chip
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.aranyaColors.sandTint)
                        .clickable(onClick = onNavigateToSettings),
                    contentAlignment = Alignment.Center
                ) {
                    val initial = accountName
                        ?.trim()
                        ?.firstOrNull()
                        ?.uppercaseChar()
                    if (initial != null && accountName != "Traveler") {
                        Text(
                            text = initial.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.aranyaColors.headingColor
                        )
                    } else {
                        Icon(
                            imageVector = AranyaIcons.User,
                            contentDescription = "Settings and profile",
                            tint = MaterialTheme.aranyaColors.headingColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (!accountName.isNullOrBlank() && accountName != "Traveler") {
                    "OFFLINE FIELD JOURNAL · ${accountName.uppercase()}"
                } else {
                    "OFFLINE FIELD JOURNAL"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Discover your next\nwilderness journey.",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.aranyaColors.headingColor
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Compact inline search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search regions, trails, or terrain",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.aranyaColors.textMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = AranyaIcons.Search,
                        contentDescription = "Search destinations",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { submitSearch() }) {
                            Icon(
                                imageVector = AranyaIcons.ArrowForward,
                                contentDescription = "Go to Explore",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.aranyaColors.divider,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Underlined category tab strip + compact horizontal visual landscape strip (Image 2)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            items(tabs) { tab ->
                AranyaUnderlinedTab(
                    label = tab,
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(stripPacks, key = { "strip_${it.id}" }) { pack ->
                CompactDiscoveryThumb(
                    pack = pack,
                    onClick = { onNavigateToPackDetail(pack.id) }
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // 3. Three-column experience tiles (Image 2: "UNLOCK NEW EXPERIENCES")
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = "EXPLORE & PREPARE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExperienceActionTile(
                    icon = AranyaIcons.Compass,
                    title = "Regional Guides",
                    subtitle = "${packs.size} regions",
                    onClick = { onNavigateToExplore("All", "") },
                    modifier = Modifier.weight(1f)
                )
                ExperienceActionTile(
                    icon = AranyaIcons.LocationOn,
                    title = "Trail Waypoints",
                    subtitle = "${featuredPack?.nearbyPlaces?.size ?: 0} nearby",
                    onClick = {
                        if (featuredPack != null) showNearbyDialog = true
                        else onNavigateToExplore("All", "")
                    },
                    modifier = Modifier.weight(1f)
                )
                ExperienceActionTile(
                    icon = AranyaIcons.Sparkle,
                    title = "Ask Aranya",
                    subtitle = "Offline AI",
                    onClick = { onNavigateToAssistant(featuredPack?.name, null) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // 4. Top Destinations portrait carousel (Image 2: "TOP DESTINATIONS")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TOP DESTINATIONS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Text(
                text = "See all →",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onNavigateToExplore("All", "") }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(packs, key = { "top_${it.id}" }) { pack ->
                TopDestinationPortraitCard(
                    pack = pack,
                    onClick = { onNavigateToPackDetail(pack.id) }
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // 5. Field Readiness & Travel Guides horizontal strip (Image 2: "TRAVEL GUIDES")
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = "FIELD READINESS & GUIDES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HorizontalGuideCard(
                    icon = AranyaIcons.Download,
                    badge = if (downloadedCount > 0) "$downloadedCount Ready" else "Setup",
                    title = "Offline Regions & AI",
                    subtitle = "Verify models & regional packs",
                    onClick = onNavigateToReadiness
                )
            }
            item {
                HorizontalGuideCard(
                    icon = AranyaIcons.Bookmark,
                    badge = if (savedCount == 1) "1 Saved" else "$savedCount Saved",
                    title = "Saved Journeys",
                    subtitle = "Quickly reopen bookmarked trails",
                    onClick = { onNavigateToExplore("Saved", "") }
                )
            }
            item {
                HorizontalGuideCard(
                    icon = AranyaIcons.Trail,
                    badge = "Guide",
                    title = "Ask for Packing Notes",
                    subtitle = "Tailored terrain & altitude advice",
                    onClick = {
                        onNavigateToAssistant(
                            featuredPack?.name,
                            "What essential layers, hydration, and navigation gear should I pack for ${featuredPack?.name ?: "mountain trails"}?"
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider(
            color = MaterialTheme.aranyaColors.divider,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
    }

    if (showNearbyDialog && featuredPack != null) {
        NearbyPlacesDialog(
            regionName = featuredPack.name,
            places = featuredPack.nearbyPlaces,
            onAskAboutPlace = { place ->
                showNearbyDialog = false
                onNavigateToAssistant(
                    featuredPack.name,
                    "Tell me about ${place.name} (${place.distanceNote}) and what to prepare."
                )
            },
            onDismiss = { showNearbyDialog = false }
        )
    }
}

@Composable
private fun CompactDiscoveryThumb(
    pack: TravelPack,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(156.dp)
            .height(94.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        ScenicBackgroundCanvas(packId = pack.id)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                    )
                )
        )
        if (pack.isDownloaded) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = pack.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = pack.category,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExperienceActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.aranyaColors.sandTintSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.aranyaColors.headingColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TopDestinationPortraitCard(
    pack: TravelPack,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
            ) {
                ScenicBackgroundCanvas(packId = pack.id)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (pack.isDownloaded) MaterialTheme.aranyaColors.brandGreen.copy(alpha = 0.88f)
                            else Color.Black.copy(alpha = 0.42f)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (pack.isDownloaded) "Offline" else "${pack.totalSelectedSizeMb} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = pack.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.aranyaColors.headingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = pack.countryRegion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HorizontalGuideCard(
    icon: ImageVector,
    badge: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(226.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.aranyaColors.sandTintSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(MaterialTheme.aranyaColors.sandTint)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.aranyaColors.headingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
