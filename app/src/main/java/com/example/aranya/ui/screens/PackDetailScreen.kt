package com.example.aranya.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.aranya.data.model.NearbyPlace
import com.example.aranya.data.model.PackModule
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.ScenicBackgroundCanvas
import com.example.aranya.ui.theme.aranyaColors
import kotlinx.coroutines.launch

@Composable
fun PackDetailScreen(
    packId: String,
    packRepository: TravelPackRepository,
    onBackClick: () -> Unit,
    onAskAssistant: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val packs by packRepository.travelPacks.collectAsState()
    val downloadProgressMap by packRepository.downloadProgress.collectAsState()
    val pack = packs.find { it.id == packId } ?: packs.firstOrNull()

    if (pack == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Region not found",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        return
    }

    var detailSearch by remember { mutableStateOf("") }
    var selectedPlaceFilter by remember { mutableStateOf("All") }

    val placeFilters = remember(pack.nearbyPlaces) {
        listOf("All") + pack.nearbyPlaces.map { it.category }.distinct()
    }
    val filteredPlaces = remember(pack.nearbyPlaces, detailSearch, selectedPlaceFilter) {
        pack.nearbyPlaces.filter { place ->
            val matchesFilter = selectedPlaceFilter == "All" || place.category == selectedPlaceFilter
            val matchesQuery = detailSearch.isBlank() ||
                place.name.contains(detailSearch, ignoreCase = true) ||
                place.detail.contains(detailSearch, ignoreCase = true) ||
                place.category.contains(detailSearch, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val activeProgress = downloadProgressMap[pack.id]
    val isDownloading = activeProgress != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 96.dp)
        ) {
            // Edge-to-edge atmospheric landscape hero (Image 4 middle)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(254.dp)
            ) {
                ScenicBackgroundCanvas(packId = pack.id)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.36f))
                            .clickable(onClick = onBackClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AranyaIcons.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.36f))
                            .clickable { packRepository.toggleSavePack(pack.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (pack.isSaved) AranyaIcons.BookmarkFilled else AranyaIcons.Bookmark,
                            contentDescription = if (pack.isSaved) "Remove bookmark" else "Save journey",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 20.dp, end = 20.dp, bottom = 36.dp)
                ) {
                    Text(
                        text = pack.countryRegion.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Explore ${pack.name}",
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = pack.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            // Overlapping search pill matching Image 4 middle screen
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .offset(y = (-22).dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                shadowElevation = 2.dp
            ) {
                OutlinedTextField(
                    value = detailSearch,
                    onValueChange = { detailSearch = it },
                    placeholder = {
                        Text(
                            text = "Search trails, waypoints, or terrain...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.aranyaColors.textMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = AranyaIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (detailSearch.isNotEmpty()) {
                            Icon(
                                imageVector = AranyaIcons.Close,
                                contentDescription = "Clear",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { detailSearch = "" }
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Featured Waypoints Horizontal Strip + Filterable List (Image 4 middle & right)
            if (pack.nearbyPlaces.isNotEmpty()) {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = "Featured Waypoints",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(pack.nearbyPlaces, key = { it.id }) { place ->
                        FeaturedWaypointCard(
                            packId = pack.id,
                            place = place,
                            onClick = { onAskAssistant(pack.name) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Filter chips (Image 4 right)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(placeFilters) { filter ->
                        val selected = selectedPlaceFilter == filter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (selected) MaterialTheme.aranyaColors.brandGreen
                                    else MaterialTheme.aranyaColors.sandTintSoft
                                )
                                .clickable { selectedPlaceFilter = filter }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = filter,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    if (filteredPlaces.isEmpty()) {
                        Text(
                            text = "No waypoints match \"$detailSearch\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    } else {
                        filteredPlaces.forEach { place ->
                            WaypointListRow(
                                packId = pack.id,
                                place = place,
                                onClick = { onAskAssistant(pack.name) }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    text = pack.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                // At a glance metadata grid with hairline dividers
                Text(
                    text = "AT A GLANCE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.aranyaColors.textMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

                Row(modifier = Modifier.fillMaxWidth()) {
                    MetadataCell(
                        label = "Climate",
                        value = pack.climate,
                        modifier = Modifier.weight(1f)
                    )
                    MetadataCell(
                        label = "Best season",
                        value = pack.bestSeason,
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

                Row(modifier = Modifier.fillMaxWidth()) {
                    MetadataCell(
                        label = "Terrain",
                        value = pack.terrain,
                        modifier = Modifier.weight(1f)
                    )
                    MetadataCell(
                        label = "Languages",
                        value = pack.languages,
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

                Row(modifier = Modifier.fillMaxWidth()) {
                    MetadataCell(
                        label = "Reviewed",
                        value = pack.sampleReviewed,
                        modifier = Modifier.weight(1f)
                    )
                    MetadataCell(
                        label = "Selected size",
                        value = "${pack.totalSelectedSizeMb} MB",
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

                Spacer(modifier = Modifier.height(18.dp))

                // Subtle AI assistant entry scoped to this region
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onAskAssistant(pack.name) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Sparkle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Ask Aranya about ${pack.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.aranyaColors.headingColor
                                )
                                Text(
                                    text = "Routes, terrain conditions, and packing notes",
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

                Spacer(modifier = Modifier.height(26.dp))

                // Modular offline selection
                Text(
                    text = "INCLUDED OFFLINE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.aranyaColors.textMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Choose what travels with you",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.aranyaColors.headingColor
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

                pack.modules.forEach { module ->
                    ModuleChecklistRow(
                        module = module,
                        onToggle = { packRepository.toggleModule(pack.id, module.id) }
                    )
                    HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                }
            }
        }

        // Calm sticky bottom action bar
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
                if (activeProgress != null) {
                    LinearProgressIndicator(
                        progress = { activeProgress },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.aranyaColors.sandTint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Offline package",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.aranyaColors.textMuted
                        )
                        Text(
                            text = "${pack.totalSelectedSizeMb} MB",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.aranyaColors.headingColor
                        )
                    }

                    val ctaContainerColor = if (pack.isDownloaded) {
                        MaterialTheme.aranyaColors.sandTint
                    } else {
                        MaterialTheme.aranyaColors.brandGreen
                    }
                    val ctaContentColor = if (pack.isDownloaded) {
                        MaterialTheme.aranyaColors.headingColor
                    } else {
                        Color.White
                    }

                    Button(
                        onClick = {
                            if (!isDownloading && !pack.isDownloaded) {
                                coroutineScope.launch {
                                    packRepository.downloadPack(pack.id)
                                    Toast.makeText(
                                        context,
                                        "${pack.name} is ready offline.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } else if (pack.isDownloaded) {
                                Toast.makeText(
                                    context,
                                    "${pack.name} is already stored on this device.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ctaContainerColor,
                            contentColor = ctaContentColor
                        ),
                        modifier = Modifier.height(46.dp)
                    ) {
                        if (activeProgress != null) {
                            val pct = (activeProgress * 100).toInt()
                            Text(
                                text = "Downloading $pct%",
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Icon(
                                imageVector = if (pack.isDownloaded) AranyaIcons.Check else AranyaIcons.Download,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (pack.isDownloaded) "Available offline" else "Download region",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedWaypointCard(
    packId: String,
    place: NearbyPlace,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(172.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                ScenicBackgroundCanvas(packId = packId)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.40f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = place.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
            Column(modifier = Modifier.padding(11.dp)) {
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.aranyaColors.headingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = place.distanceNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = place.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WaypointListRow(
    packId: String,
    place: NearbyPlace,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                ScenicBackgroundCanvas(packId = packId)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = place.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.aranyaColors.headingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${place.category} · ${place.distanceNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = place.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = AranyaIcons.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.aranyaColors.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MetadataCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 12.dp, horizontal = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.aranyaColors.textMuted
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ModuleChecklistRow(
    module: PackModule,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !module.isCore, onClick = onToggle)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = when (module.id) {
                    "mod_maps" -> AranyaIcons.Trail
                    "mod_knowledge" -> AranyaIcons.BookDoc
                    "mod_language" -> AranyaIcons.Translate
                    "mod_safety" -> AranyaIcons.ShieldCheck
                    else -> AranyaIcons.Leaf
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = module.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.aranyaColors.headingColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = module.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (module.isCore) "Core" else "${module.sizeMb} MB",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        if (module.isSelected) MaterialTheme.aranyaColors.brandGreen
                        else Color.Transparent
                    )
                    .border(
                        1.5.dp,
                        if (module.isSelected) MaterialTheme.aranyaColors.brandGreen
                        else MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(5.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (module.isSelected) {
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
}
