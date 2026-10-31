package com.example.aranya.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aranya.data.model.PackModule
import com.example.aranya.data.repository.TravelPackRepository
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.components.ScenicBackgroundCanvas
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PackDetailScreen(
    packId: String,
    packRepository: TravelPackRepository,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val packs by packRepository.travelPacks.collectAsState()
    val pack = packs.find { it.id == packId } ?: packs.firstOrNull()

    var isDownloading by remember { mutableStateOf(false) }

    if (pack == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Pack not found")
        }
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 90.dp)
        ) {
            // Top action buttons floating over canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            ) {
                ScenicBackgroundCanvas(packId = pack.id)

                // Top navigation bar overlay
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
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
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.9f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(AranyaForestGreen)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sample content",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AranyaForestGreenDark
                            )
                        }
                    }
                }

                // Pack Title inside Hero
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    Text(
                        text = "REGIONAL TRAVEL PACK",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.3.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = pack.name,
                        fontFamily = SerifFamily,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AranyaIcons.LocationOn,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = pack.countryRegion,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                // Description
                Text(
                    text = pack.description,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = AranyaTextSecondary
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 2x2 Info Grid Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AranyaSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            // Quadrant 1: Languages
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "Languages",
                                    fontSize = 11.sp,
                                    color = AranyaTextMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = pack.languages,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AranyaTextPrimary
                                )
                            }
                            VerticalDivider(
                                color = AranyaDivider,
                                modifier = Modifier.height(60.dp)
                            )
                            // Quadrant 2: Sample reviewed
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "Sample reviewed",
                                    fontSize = 11.sp,
                                    color = AranyaTextMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = pack.sampleReviewed,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AranyaTextPrimary
                                )
                            }
                        }

                        HorizontalDivider(color = AranyaDivider)

                        Row(modifier = Modifier.fillMaxWidth()) {
                            // Quadrant 3: Selected size
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "Selected size",
                                    fontSize = 11.sp,
                                    color = AranyaTextMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${pack.totalSelectedSizeMb} MB",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AranyaForestGreen
                                )
                            }
                            VerticalDivider(
                                color = AranyaDivider,
                                modifier = Modifier.height(60.dp)
                            )
                            // Quadrant 4: Storage needed
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "Storage needed",
                                    fontSize = 11.sp,
                                    color = AranyaTextMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = pack.storageNeeded,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AranyaTextPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Prototype sample notice
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AranyaMintTintLight,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AranyaMintTint),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AranyaIcons.Info,
                            contentDescription = null,
                            tint = AranyaForestGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Prototype sample: Sizes and coverage are illustrative, not a live pack offer.",
                            fontSize = 11.sp,
                            color = AranyaTextSecondary,
                            lineHeight = 15.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Section: BUILD YOUR PACK
                Text(
                    text = "BUILD YOUR PACK",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp,
                    color = AranyaSage
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Choose what travels with you",
                    fontFamily = SerifFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = AranyaForestGreenDark
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Modular checklist
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pack.modules.forEach { module ->
                        ModuleCheckableCard(
                            module = module,
                            onToggle = { packRepository.toggleModule(pack.id, module.id) }
                        )
                    }
                }
            }
        }

        // Sticky bottom download bar
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = AranyaSurface,
            shadowElevation = 16.dp,
            tonalElevation = 8.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total selected",
                        fontSize = 11.sp,
                        color = AranyaTextMuted
                    )
                    Text(
                        text = "${pack.totalSelectedSizeMb} MB",
                        fontFamily = SerifFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AranyaForestGreenDark
                    )
                }

                Button(
                    onClick = {
                        if (!isDownloading) {
                            isDownloading = true
                            coroutineScope.launch {
                                // Simulate download progress
                                delay(1200)
                                packRepository.downloadPack(pack.id)
                                isDownloading = false
                                Toast.makeText(
                                    context,
                                    "${pack.name} downloaded successfully for offline use!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pack.isDownloaded) AranyaSage else AranyaForestGreen
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Downloading...", color = Color.White, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = if (pack.isDownloaded) AranyaIcons.Check else AranyaIcons.Download,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (pack.isDownloaded) "Pack installed" else "Download selected pack",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleCheckableCard(
    module: PackModule,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AranyaSurface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (module.isSelected) AranyaForestGreen.copy(alpha = 0.3f) else AranyaCardBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Leading module icon container
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AranyaMintTint),
                    contentAlignment = Alignment.Center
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
                        tint = AranyaForestGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = module.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AranyaForestGreenDark
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = module.description,
                        fontSize = 11.sp,
                        color = AranyaTextSecondary,
                        lineHeight = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Trailing size and checkbox indicator
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (module.isCore) "Core" else "${module.sizeMb} MB",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AranyaTextMuted
                )
                Spacer(modifier = Modifier.width(10.dp))
                // Custom green checkbox matching Figma
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (module.isSelected) AranyaForestGreen else Color.Transparent)
                        .border(
                            1.5.dp,
                            if (module.isSelected) AranyaForestGreen else AranyaCardBorder,
                            RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (module.isSelected) {
                        Icon(
                            imageVector = AranyaIcons.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
