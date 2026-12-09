package com.example.aranya.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.aranya.data.model.CapabilityStatus
import com.example.aranya.data.model.TravelPack
import com.example.aranya.ui.theme.aranyaColors

/**
 * Minimal editorial top bar with Aranya mark, optional subtle offline status text, and clean actions.
 */
@Composable
fun AranyaTopBar(
    title: String? = null,
    offlineStatusText: String? = null,
    onOfflineStatusClick: (() -> Unit)? = null,
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    showSettingsButton: Boolean = true,
    onSettingsClick: () -> Unit = {},
    extraActions: @Composable RowScope.() -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBackButton) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = AranyaIcons.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (title != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.aranyaColors.headingColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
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
                    text = title ?: "Aranya",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.aranyaColors.headingColor
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (offlineStatusText != null && !showBackButton) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (onOfflineStatusClick != null) {
                                Modifier.clickable(onClick = onOfflineStatusClick)
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.aranyaColors.success)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = offlineStatusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            extraActions()
            if (showSettingsButton) {
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = AranyaIcons.SettingsGear,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Calm, flat bottom navigation bar with a subtle top hairline divider and clear labels.
 */
@Composable
fun AranyaBottomBar(
    currentTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    icon = AranyaIcons.Home,
                    label = "Home",
                    isSelected = currentTab == 0,
                    onClick = { onTabSelected(0) }
                )
                BottomNavItem(
                    icon = AranyaIcons.Compass,
                    label = "Explore",
                    isSelected = currentTab == 1,
                    onClick = { onTabSelected(1) }
                )
                BottomNavItem(
                    icon = AranyaIcons.MapFold,
                    label = "Map",
                    isSelected = currentTab == 2,
                    onClick = { onTabSelected(2) }
                )
                BottomNavItem(
                    icon = AranyaIcons.Sparkle,
                    label = "Assistant",
                    isSelected = currentTab == 3,
                    onClick = { onTabSelected(3) }
                )
                BottomNavItem(
                    icon = AranyaIcons.ShieldCheck,
                    label = "Safety",
                    isSelected = currentTab == 4,
                    onClick = { onTabSelected(4) }
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.aranyaColors.textMuted
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Painterly, atmospheric landscape illustration canvas using soft bezier ridges,
 * warm horizon light, and misty valley layers.
 */
@Composable
fun ScenicBackgroundCanvas(
    packId: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val palette = when (packId) {
            "western_ghats" -> listOf(
                Color(0xFF47645C),
                Color(0xFF8AA399),
                Color(0xFFD6DFD3),
                Color(0xFF2D4D3F),
                Color(0xFF1E372D),
                Color(0xFF12231C)
            )
            "rajasthan" -> listOf(
                Color(0xFFB37E4B),
                Color(0xFFD6A874),
                Color(0xFFF0D4AA),
                Color(0xFFA86F38),
                Color(0xFF835022),
                Color(0xFF563214)
            )
            "andaman" -> listOf(
                Color(0xFF275B68),
                Color(0xFF56909C),
                Color(0xFFBDD5D4),
                Color(0xFF1F4E59),
                Color(0xFF163A43),
                Color(0xFF0E252B)
            )
            else -> listOf( // Himalayas — misty alpine ridges
                Color(0xFF4F6660),
                Color(0xFF899E96),
                Color(0xFFDAD5C4),
                Color(0xFF334942),
                Color(0xFF21332D),
                Color(0xFF13211C)
            )
        }

        val skyTop = palette[0]
        val skyMid = palette[1]
        val sunGlow = palette[2]
        val ridgeFar = palette[3]
        val ridgeMid = palette[4]
        val foreground = palette[5]

        // Soft sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(skyTop, skyMid, sunGlow.copy(alpha = 0.72f)),
                startY = 0f,
                endY = h * 0.68f
            )
        )

        // Subtle warm horizon sun / atmospheric glow
        val sunCenter = Offset(
            x = when (packId) {
                "rajasthan" -> w * 0.72f
                "andaman" -> w * 0.28f
                else -> w * 0.66f
            },
            y = h * 0.34f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(sunGlow.copy(alpha = 0.55f), Color.Transparent),
                center = sunCenter,
                radius = w * 0.42f
            ),
            radius = w * 0.42f,
            center = sunCenter
        )

        // Distant soft mountain ridge
        val farPath = Path().apply {
            moveTo(0f, h * 0.52f)
            cubicTo(w * 0.18f, h * 0.40f, w * 0.34f, h * 0.36f, w * 0.50f, h * 0.45f)
            cubicTo(w * 0.66f, h * 0.53f, w * 0.82f, h * 0.31f, w, h * 0.42f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(farPath, ridgeFar.copy(alpha = 0.78f))

        // Subtle valley mist band
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    sunGlow.copy(alpha = 0.20f),
                    Color.Transparent
                ),
                startY = h * 0.44f,
                endY = h * 0.64f
            )
        )

        // Midground rolling ridge / dunes
        val midPath = Path().apply {
            moveTo(0f, h * 0.62f)
            cubicTo(w * 0.26f, h * 0.50f, w * 0.48f, h * 0.66f, w * 0.72f, h * 0.54f)
            cubicTo(w * 0.86f, h * 0.48f, w * 0.94f, h * 0.56f, w, h * 0.52f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(midPath, ridgeMid)

        // Foreground organic contour
        val fgPath = Path().apply {
            moveTo(0f, h * 0.76f)
            cubicTo(w * 0.30f, h * 0.68f, w * 0.62f, h * 0.82f, w, h * 0.71f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(fgPath, foreground)

        // Bottom-weighted calm scrim for crisp white typography
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.14f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.72f)
                ),
                startY = 0f,
                endY = h
            )
        )
    }
}

/**
 * Full-bleed misty pine forest & mountain atmosphere inspired by high-craft outdoor editorial screens.
 */
@Composable
fun MistyForestBackdropCanvas(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Cool misty sky fading from pale slate fog into deep forest tones
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFBAC4BD),
                    Color(0xFF93A198),
                    Color(0xFF475B51),
                    Color(0xFF1A2B23),
                    Color(0xFF0E1B15)
                ),
                startY = 0f,
                endY = h
            )
        )

        // Soft diffused daylight behind the upper canopy
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFE5EAE4).copy(alpha = 0.65f),
                    Color.Transparent
                ),
                center = Offset(w * 0.35f, h * 0.22f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.35f, h * 0.22f)
        )

        // Distant hazy mountain slope rising left to right
        val distantSlope = Path().apply {
            moveTo(0f, h * 0.42f)
            cubicTo(w * 0.28f, h * 0.37f, w * 0.56f, h * 0.28f, w, h * 0.22f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(distantSlope, Color(0xFF5D7066).copy(alpha = 0.55f))

        // Helper to draw stylized pine silhouettes in layered mist
        fun drawPineLayer(
            baseY: Float,
            color: Color,
            treeCount: Int,
            maxHeight: Float,
            seedOffset: Float
        ) {
            val step = w / treeCount.toFloat()
            val layerPath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, baseY)
                for (i in 0..treeCount) {
                    val cx = i * step + ((i % 3) - 1) * step * 0.18f
                    val heightFactor = 0.68f + (((i * 37 + seedOffset.toInt()) % 5) * 0.08f)
                    val peakY = baseY - maxHeight * heightFactor
                    val halfBase = step * 0.72f
                    lineTo(cx - halfBase * 0.45f, baseY - maxHeight * heightFactor * 0.35f)
                    lineTo(cx, peakY)
                    lineTo(cx + halfBase * 0.45f, baseY - maxHeight * heightFactor * 0.35f)
                    lineTo(cx + halfBase * 0.68f, baseY)
                }
                lineTo(w, h)
                close()
            }
            drawPath(layerPath, color)
        }

        // Far misty conifer treeline
        drawPineLayer(
            baseY = h * 0.47f,
            color = Color(0xFF43584D).copy(alpha = 0.68f),
            treeCount = 11,
            maxHeight = h * 0.14f,
            seedOffset = 3f
        )

        // Diagonal mist drift across mid-forest
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFD6DDD6).copy(alpha = 0.28f),
                    Color.Transparent
                ),
                startY = h * 0.34f,
                endY = h * 0.54f
            )
        )

        // Midground dense dark pines
        drawPineLayer(
            baseY = h * 0.58f,
            color = Color(0xFF23382E).copy(alpha = 0.90f),
            treeCount = 9,
            maxHeight = h * 0.17f,
            seedOffset = 7f
        )

        // Low mist veil before foreground trees
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFA9B8A0).copy(alpha = 0.16f),
                    Color.Transparent
                ),
                startY = h * 0.49f,
                endY = h * 0.65f
            )
        )

        // Foreground deep pine canopy
        drawPineLayer(
            baseY = h * 0.72f,
            color = Color(0xFF14241C),
            treeCount = 7,
            maxHeight = h * 0.18f,
            seedOffset = 11f
        )

        // Deep forest base scrim for clean editorial typography
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.18f),
                    Color.Transparent,
                    Color(0xFF0E1A14).copy(alpha = 0.88f),
                    Color(0xFF0B1510)
                ),
                startY = 0f,
                endY = h
            )
        )
    }
}

/**
 * Clean landscape category thumbnail artwork used in Explore category grids.
 */
@Composable
fun TerrainCategoryCanvas(
    category: String,
    modifier: Modifier = Modifier
) {
    val mappedPackId = when (category.lowercase()) {
        "mountains", "peaks & passes" -> "himalayas"
        "forests", "national parks" -> "western_ghats"
        "coastal", "islands & coasts" -> "andaman"
        "culture", "deserts & dunes" -> "rajasthan"
        else -> "himalayas"
    }
    ScenicBackgroundCanvas(packId = mappedPackId, modifier = modifier)
}

/**
 * Minimal underlined tab strip matching modern editorial travel layouts.
 */
@Composable
fun AranyaUnderlinedTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.aranyaColors.textMuted
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 26.dp else 0.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
        )
    }
}

/**
 * Image-led destination card used in Explore with concise metadata and bookmark toggle.
 */
@Composable
fun TravelPackCard(
    pack: TravelPack,
    onClick: () -> Unit,
    onToggleSave: (() -> Unit)? = null,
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
                .height(196.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            ScenicBackgroundCanvas(packId = pack.id)

            // Top row: subtle status on left, bookmark icon on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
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

                if (onToggleSave != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.34f))
                            .clickable(onClick = onToggleSave),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (pack.isSaved) AranyaIcons.BookmarkFilled else AranyaIcons.Bookmark,
                            contentDescription = if (pack.isSaved) "Remove from saved" else "Save journey",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Bottom overlay: region & destination title
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = pack.countryRegion.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = pack.name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
                Text(
                    text = pack.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }

        // Concise editorial metadata directly underneath image (no extra card wrapper)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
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
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Clean editorial section header with optional inline action.
 */
@Composable
fun SectionHeader(
    tag: String? = null,
    title: String,
    actionText: String? = null,
    onActionClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (tag != null) {
                Text(
                    text = tag.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.aranyaColors.textMuted
                )
                Spacer(modifier = Modifier.height(3.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.aranyaColors.headingColor
            )
        }
        if (actionText != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * Clean capability row used in Offline Regions (hairline-divided, no nested card clutter).
 */
@Composable
fun CapabilityRow(
    title: String,
    status: CapabilityStatus,
    statusLabel: String,
    modifier: Modifier = Modifier
) {
    val statusColor = when (status) {
        CapabilityStatus.READY -> MaterialTheme.aranyaColors.success
        CapabilityStatus.PARTIALLY_AVAILABLE -> MaterialTheme.aranyaColors.warning
        CapabilityStatus.NEEDS_DOWNLOAD -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = when (status) {
                    CapabilityStatus.READY -> AranyaIcons.Check
                    CapabilityStatus.PARTIALLY_AVAILABLE -> AranyaIcons.Info
                    CapabilityStatus.NEEDS_DOWNLOAD -> AranyaIcons.Download
                },
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor
            )
        }
    }
}
