package com.example.aranya.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.aranya.data.model.TravelPack
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.components.NearbyPlacesDialog
import com.example.aranya.ui.components.ScenicBackgroundCanvas
import com.example.aranya.ui.components.SectionHeader
import com.example.aranya.ui.theme.aranyaColors

@Composable
fun HomeScreen(
    packRepository: TravelPackRepository,
    onNavigateToReadiness: () -> Unit,
    onNavigateToPackDetail: (String) -> Unit,
    onNavigateToExplore: (category: String, query: String) -> Unit,
    onNavigateToAssistant: (region: String?, prompt: String?) -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val packs by packRepository.travelPacks.collectAsState()
    val scrollState = rememberScrollState()

    var searchQuery by remember { mutableStateOf("") }
    var showNearbyDialog by remember { mutableStateOf(false) }

    val downloadedCount = packs.count { it.isDownloaded }
    val savedCount = packs.count { it.isSaved }
    val featuredPack = packs.firstOrNull { it.isDownloaded } ?: packs.firstOrNull()

    fun submitSearch() {
        onNavigateToExplore("All", searchQuery.trim())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        // 1. Minimal top bar with logo and subtle offline status indicator
        AranyaTopBar(
            offlineStatusText = if (downloadedCount > 0) "$downloadedCount offline" else "Offline ready",
            onOfflineStatusClick = onNavigateToReadiness,
            showBackButton = false,
            showSettingsButton = true,
            onSettingsClick = onNavigateToSettings
        )

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(modifier = Modifier.height(10.dp))

            // 2. Welcoming headline & short supporting sentence
            Text(
                text = "Find your way into the wild.",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.aranyaColors.headingColor
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Offline regional guides, terrain notes, and quiet intelligence wherever the trail leads.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Prominent destination exploration / search area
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
                shape = RoundedCornerShape(12.dp),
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

            // 4. Featured destination section
            if (featuredPack != null) {
                Spacer(modifier = Modifier.height(26.dp))

                SectionHeader(
                    tag = "Featured destination",
                    title = featuredPack.name,
                    actionText = "All regions →",
                    onActionClick = { onNavigateToExplore("All", "") }
                )

                Spacer(modifier = Modifier.height(12.dp))

                FeaturedDestinationBlock(
                    pack = featuredPack,
                    onClick = { onNavigateToPackDetail(featuredPack.id) }
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            // 5. Quick-access options (2x2 clean tonal grid)
            Text(
                text = "QUICK ACCESS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickAccessTile(
                    icon = AranyaIcons.Compass,
                    title = "Explore destinations",
                    subtitle = "${packs.size} regional guides",
                    onClick = { onNavigateToExplore("All", "") },
                    modifier = Modifier.weight(1f)
                )
                QuickAccessTile(
                    icon = AranyaIcons.LocationOn,
                    title = "Nearby places",
                    subtitle = "${featuredPack?.nearbyPlaces?.size ?: 0} trail waypoints",
                    onClick = { showNearbyDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickAccessTile(
                    icon = AranyaIcons.Bookmark,
                    title = "Saved journeys",
                    subtitle = if (savedCount == 1) "1 bookmarked" else "$savedCount bookmarked",
                    onClick = { onNavigateToExplore("Saved", "") },
                    modifier = Modifier.weight(1f)
                )
                QuickAccessTile(
                    icon = AranyaIcons.Download,
                    title = "Offline regions",
                    subtitle = "$downloadedCount stored on device",
                    onClick = onNavigateToReadiness,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            // 6. Subtle AI travel companion entry point
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        onNavigateToAssistant(featuredPack?.name, null)
                    }
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.aranyaColors.sandTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AranyaIcons.Sparkle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Ask Aranya",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.aranyaColors.headingColor
                        )
                        Text(
                            text = "Offline advice on routes, wildlife, or packing",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = AranyaIcons.ArrowForward,
                    contentDescription = "Open assistant",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            Spacer(modifier = Modifier.height(24.dp))
        }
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
private fun FeaturedDestinationBlock(
    pack: TravelPack,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            ScenicBackgroundCanvas(packId = pack.id)

            // Subtle top-left status label
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.36f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (pack.isDownloaded) "Available offline" else "${pack.totalSelectedSizeMb} MB",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.94f)
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(18.dp)
            ) {
                Text(
                    text = pack.countryRegion.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = pack.subtitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${pack.climate}  ·  Best ${pack.bestSeason}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Open guide →",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun QuickAccessTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.aranyaColors.headingColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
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
