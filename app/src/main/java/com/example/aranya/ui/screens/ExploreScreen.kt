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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.aranya.data.model.TravelPack
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.AranyaTopBar
import com.example.aranya.ui.components.AranyaUnderlinedTab
import com.example.aranya.ui.components.FilterDialog
import com.example.aranya.ui.components.TerrainCategoryCanvas
import com.example.aranya.ui.components.TravelPackCard
import com.example.aranya.ui.theme.aranyaColors

private enum class ExploreViewTab(val label: String) {
    CATEGORIES("Categories"),
    REGIONS("Regions"),
    SAVED("Saved"),
    OFFLINE("Offline")
}

private data class TerrainCategoryTile(
    val title: String,
    val categoryKey: String,
    val subtitle: String
)

@Composable
fun ExploreScreen(
    packRepository: TravelPackRepository,
    selectedCategory: String,
    onCategoryChange: (String) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onNavigateToPackDetail: (String) -> Unit,
    onNavigateToReadiness: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilterDialog by remember { mutableStateOf(false) }
    var searchExpanded by remember(searchQuery) { mutableStateOf(searchQuery.isNotBlank()) }
    var activeTab by remember(selectedCategory) {
        mutableStateOf(
            when {
                selectedCategory == "Saved" -> ExploreViewTab.SAVED
                selectedCategory != "All" -> ExploreViewTab.REGIONS
                else -> ExploreViewTab.CATEGORIES
            }
        )
    }

    val allPacks by packRepository.travelPacks.collectAsState()
    val downloadedCount = allPacks.count { it.isDownloaded }
    val filteredPacks = remember(allPacks, searchQuery, selectedCategory, activeTab) {
        when (activeTab) {
            ExploreViewTab.SAVED -> packRepository.searchPacks(searchQuery, "Saved")
            ExploreViewTab.OFFLINE -> packRepository.searchPacks(searchQuery, "All").filter { it.isDownloaded }
            ExploreViewTab.CATEGORIES,
            ExploreViewTab.REGIONS -> packRepository.searchPacks(searchQuery, selectedCategory)
        }
    }

    val categories = listOf("All", "Saved", "Mountains", "Forests", "Coastal", "Culture")
    val terrainTiles = remember(allPacks) {
        listOf(
            TerrainCategoryTile(
                title = "Mountains",
                categoryKey = "Mountains",
                subtitle = "${allPacks.count { it.category == "Mountains" }} guide"
            ),
            TerrainCategoryTile(
                title = "Forests",
                categoryKey = "Forests",
                subtitle = "${allPacks.count { it.category == "Forests" }} guide"
            ),
            TerrainCategoryTile(
                title = "Islands & Coasts",
                categoryKey = "Coastal",
                subtitle = "${allPacks.count { it.category == "Coastal" }} guide"
            ),
            TerrainCategoryTile(
                title = "Deserts & Culture",
                categoryKey = "Culture",
                subtitle = "${allPacks.count { it.category == "Culture" }} guide"
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AranyaTopBar(
            title = "Explore",
            offlineStatusText = if (downloadedCount > 0) "$downloadedCount offline" else "Offline ready",
            onOfflineStatusClick = onNavigateToReadiness,
            showBackButton = false,
            showSettingsButton = true,
            extraActions = {
                IconButton(onClick = { searchExpanded = !searchExpanded }) {
                    Icon(
                        imageVector = AranyaIcons.Search,
                        contentDescription = "Search regions",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            },
            onSettingsClick = onNavigateToSettings
        )

        // Underlined top tabs inspired by Image 4
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            ExploreViewTab.entries.forEach { tab ->
                AranyaUnderlinedTab(
                    label = tab.label,
                    selected = activeTab == tab,
                    onClick = {
                        activeTab = tab
                        when (tab) {
                            ExploreViewTab.SAVED -> onCategoryChange("Saved")
                            ExploreViewTab.CATEGORIES -> onCategoryChange("All")
                            ExploreViewTab.REGIONS -> if (selectedCategory == "Saved") onCategoryChange("All")
                            ExploreViewTab.OFFLINE -> onCategoryChange("All")
                        }
                    }
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

        if (searchExpanded || searchQuery.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    onSearchQueryChange(it)
                    if (it.isNotBlank() && activeTab == ExploreViewTab.CATEGORIES) {
                        activeTab = ExploreViewTab.REGIONS
                    }
                },
                placeholder = {
                    Text(
                        text = "Search regions, climate, or terrain",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.aranyaColors.textMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = AranyaIcons.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = AranyaIcons.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
        }

        if (activeTab == ExploreViewTab.CATEGORIES && searchQuery.isBlank()) {
            // 2-Column Visual Landscape Category Grid + All Guides below (Image 4 left layout)
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Text(
                        text = "Browse by landscape",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap a terrain to explore regional guides and offline packs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                items(terrainTiles.chunked(2).size) { rowIndex ->
                    val rowPair = terrainTiles.chunked(2)[rowIndex]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowPair.forEach { tile ->
                            LandscapeCategoryGridCard(
                                tile = tile,
                                onClick = {
                                    onCategoryChange(tile.categoryKey)
                                    activeTab = ExploreViewTab.REGIONS
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowPair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ALL REGIONS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.aranyaColors.textMuted
                        )
                        Text(
                            text = "View list →",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    onCategoryChange("All")
                                    activeTab = ExploreViewTab.REGIONS
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                itemsIndexed(allPacks, key = { _, pack -> "cat_list_${pack.id}" }) { index, pack ->
                    CompactRegionRow(
                        pack = pack,
                        onClick = { onNavigateToPackDetail(pack.id) }
                    )
                    if (index < allPacks.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                    }
                }
            }
        } else {
            // Filtered Regions / Saved / Offline List
            Spacer(modifier = Modifier.height(12.dp))

            if (activeTab == ExploreViewTab.REGIONS) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(categories) { _, cat ->
                        val isSelected = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) MaterialTheme.aranyaColors.brandGreen
                                    else MaterialTheme.aranyaColors.sandTintSoft
                                )
                                .clickable { onCategoryChange(cat) }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (filteredPacks.size == 1) "1 destination" else "${filteredPacks.size} destinations",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showFilterDialog = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AranyaIcons.Sliders,
                        contentDescription = "Filters",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Filter",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(
                color = MaterialTheme.aranyaColors.divider,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (filteredPacks.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = when (activeTab) {
                                    ExploreViewTab.SAVED -> "No saved journeys yet"
                                    ExploreViewTab.OFFLINE -> "No offline packs installed"
                                    else -> "No matching destinations"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.aranyaColors.headingColor
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when (activeTab) {
                                    ExploreViewTab.SAVED -> "Bookmark any region to keep it handy for your trip."
                                    ExploreViewTab.OFFLINE -> "Download any regional guide to carry maps and safety notes offline."
                                    else -> "Try clearing your search or switching category."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    itemsIndexed(filteredPacks, key = { _, pack -> pack.id }) { index, pack ->
                        Column {
                            TravelPackCard(
                                pack = pack,
                                onClick = { onNavigateToPackDetail(pack.id) },
                                onToggleSave = { packRepository.toggleSavePack(pack.id) }
                            )
                            if (index < filteredPacks.lastIndex) {
                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterDialog) {
        FilterDialog(
            selectedCategory = selectedCategory,
            onCategorySelected = {
                onCategoryChange(it)
                activeTab = if (it == "Saved") ExploreViewTab.SAVED else ExploreViewTab.REGIONS
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false }
        )
    }
}

@Composable
private fun LandscapeCategoryGridCard(
    tile: TerrainCategoryTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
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
                    .height(116.dp)
            ) {
                TerrainCategoryCanvas(category = tile.categoryKey)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.aranyaColors.headingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.aranyaColors.textMuted
                )
            }
        }
    }
}

@Composable
private fun CompactRegionRow(
    pack: TravelPack,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
        ) {
            TerrainCategoryCanvas(category = pack.category)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = pack.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.aranyaColors.headingColor
            )
            Text(
                text = "${pack.countryRegion} · ${pack.subtitle}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (pack.isDownloaded) "Available offline · ${pack.totalSelectedSizeMb} MB" else "${pack.totalSelectedSizeMb} MB",
                style = MaterialTheme.typography.labelSmall,
                color = if (pack.isDownloaded) MaterialTheme.aranyaColors.success else MaterialTheme.aranyaColors.textMuted
            )
        }
        Icon(
            imageVector = AranyaIcons.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.aranyaColors.textMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}
