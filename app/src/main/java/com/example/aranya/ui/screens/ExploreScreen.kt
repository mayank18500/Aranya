package com.example.aranya.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.FilterDialog
import com.example.aranya.ui.components.TravelPackCard
import com.example.aranya.ui.theme.AranyaCardBorder
import com.example.aranya.ui.theme.AranyaForestGreen
import com.example.aranya.ui.theme.AranyaForestGreenDark
import com.example.aranya.ui.theme.AranyaSurface
import com.example.aranya.ui.theme.AranyaTextMuted
import com.example.aranya.ui.theme.AranyaTextPrimary
import com.example.aranya.ui.theme.AranyaTextSecondary
import com.example.aranya.ui.theme.SerifFamily

@Composable
fun ExploreScreen(
    packRepository: TravelPackRepository,
    onNavigateToPackDetail: (String) -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showFilterDialog by remember { mutableStateOf(false) }

    val allPacks by packRepository.travelPacks.collectAsState()
    val filteredPacks = remember(allPacks, searchQuery, selectedCategory) {
        packRepository.searchPacks(searchQuery, selectedCategory)
    }

    val categories = listOf("All", "Mountains", "Forests", "Cities", "Coastal", "Culture")

    Column(modifier = modifier.fillMaxSize()) {
        // Top Header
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
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(AranyaForestGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AranyaIcons.Leaf,
                        contentDescription = "Aranya Logo",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Aranya",
                        fontFamily = SerifFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AranyaForestGreenDark
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Explore the world",
                    fontFamily = SerifFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AranyaForestGreenDark
                )
                Text(
                    text = "Choose what you want to take offline",
                    fontSize = 11.sp,
                    color = AranyaTextSecondary
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AranyaSurface)
                    .border(1.dp, AranyaCardBorder, CircleShape)
                    .clickable(onClick = onNavigateToSettings),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AranyaIcons.SettingsGear,
                    contentDescription = "Settings",
                    tint = AranyaTextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search Input Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = "Search regions or countries",
                    fontSize = 14.sp,
                    color = AranyaTextMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = AranyaIcons.Search,
                    contentDescription = "Search",
                    tint = AranyaTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AranyaSurface,
                unfocusedContainerColor = AranyaSurface,
                focusedBorderColor = AranyaForestGreen,
                unfocusedBorderColor = AranyaCardBorder
            ),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Filter chips horizontal scroll
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                val isSelected = cat == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) AranyaForestGreen else AranyaSurface)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) AranyaForestGreen else AranyaCardBorder,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = cat,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else AranyaTextPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Results count and Filters button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filteredPacks.size} regional sample packs",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = AranyaTextSecondary
            )

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showFilterDialog = true },
                color = AranyaSurface,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AranyaIcons.Sliders,
                        contentDescription = "Filters",
                        tint = AranyaForestGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Filters",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AranyaForestGreenDark
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // List of Travel Packs
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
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
                            text = "No regional packs found",
                            fontFamily = SerifFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = AranyaForestGreenDark
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Try adjusting your search query or filters.",
                            fontSize = 13.sp,
                            color = AranyaTextSecondary
                        )
                    }
                }
            } else {
                items(filteredPacks) { pack ->
                    TravelPackCard(
                        pack = pack,
                        onClick = { onNavigateToPackDetail(pack.id) }
                    )
                }
            }
        }
    }

    if (showFilterDialog) {
        FilterDialog(
            selectedCategory = selectedCategory,
            onCategorySelected = {
                selectedCategory = it
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false }
        )
    }
}
