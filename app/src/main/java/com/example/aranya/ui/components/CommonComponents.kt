package com.example.aranya.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import com.example.aranya.ui.theme.AranyaCardBorder
import com.example.aranya.ui.theme.AranyaDanger
import com.example.aranya.ui.theme.AranyaForestGreen
import com.example.aranya.ui.theme.AranyaForestGreenDark
import com.example.aranya.ui.theme.AranyaMintTint
import com.example.aranya.ui.theme.AranyaMintTintLight
import com.example.aranya.ui.theme.AranyaSage
import com.example.aranya.ui.theme.AranyaSuccess
import com.example.aranya.ui.theme.AranyaSurface
import com.example.aranya.ui.theme.AranyaTextMuted
import com.example.aranya.ui.theme.AranyaTextPrimary
import com.example.aranya.ui.theme.AranyaTextSecondary
import com.example.aranya.ui.theme.AranyaWarning
import com.example.aranya.ui.theme.AranyaWarningBg
import com.example.aranya.ui.theme.SerifFamily

/**
 * Standard brand top bar with Aranya leaf logo, title, and optional settings gear or back button.
 */
@Composable
fun AranyaTopBar(
    title: String? = null,
    subtitle: String? = null,
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    showSettingsButton: Boolean = true,
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBackButton) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AranyaSurface)
                    .border(1.dp, AranyaCardBorder, CircleShape)
                    .clickable(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AranyaIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = AranyaTextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Circular leaf badge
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
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = AranyaForestGreenDark
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = AranyaTextSecondary,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
            }
        }

        if (title != null && showBackButton) {
            Text(
                text = title,
                fontFamily = SerifFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AranyaForestGreenDark,
                modifier = Modifier.weight(1f, fill = false).padding(horizontal = 12.dp)
            )
        }

        if (showSettingsButton) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AranyaSurface)
                    .border(1.dp, AranyaCardBorder, CircleShape)
                    .clickable(onClick = onSettingsClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AranyaIcons.SettingsGear,
                    contentDescription = "Settings",
                    tint = AranyaTextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.size(40.dp))
        }
    }
}

/**
 * Bottom navigation bar with 4 tabs: Home, Explore, Assistant, Safety.
 * Styled with active pill background matching Figma.
 */
@Composable
fun AranyaBottomBar(
    currentTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = AranyaSurface,
        tonalElevation = 8.dp,
        shadowElevation = 16.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround,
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
                icon = AranyaIcons.Sparkle,
                label = "Assistant",
                isSelected = currentTab == 2,
                onClick = { onTabSelected(2) }
            )
            BottomNavItem(
                icon = AranyaIcons.ShieldCheck,
                label = "Safety",
                isSelected = currentTab == 3,
                onClick = { onTabSelected(3) }
            )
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
    val backgroundColor = if (isSelected) AranyaMintTint else Color.Transparent
    val contentColor = if (isSelected) AranyaForestGreen else AranyaTextMuted

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor
        )
    }
}

/**
 * Offline readiness summary pill card on Home screen.
 */
@Composable
fun OfflineReadinessCard(
    isReady: Boolean = false,
    readyCount: String = "6 of 7 essentials ready",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = AranyaMintTintLight,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AranyaMintTint)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AranyaIcons.ShieldCheck,
                    contentDescription = null,
                    tint = AranyaForestGreen,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Offline readiness",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AranyaForestGreenDark
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isReady) "Fully ready" else "Partially ready",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = AranyaForestGreen
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = AranyaIcons.ArrowForward,
                    contentDescription = null,
                    tint = AranyaForestGreen,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Beautiful scenic illustration canvas simulating mountain & nature photography
 * to accurately replicate the Figma cards without external network image dependencies.
 */
@Composable
fun ScenicBackgroundCanvas(
    packId: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        val (skyTop, skyBottom, mountainColor1, mountainColor2, forestColor) = when (packId) {
            "western_ghats" -> listOf(
                Color(0xFF5D7A88),
                Color(0xFF9AB2BE),
                Color(0xFF2D4D3D),
                Color(0xFF1E392B),
                Color(0xFF13271D)
            )
            "rajasthan" -> listOf(
                Color(0xFFC7955B),
                Color(0xFFDEB47F),
                Color(0xFFB0783D),
                Color(0xFF8C5824),
                Color(0xFF6B3E13)
            )
            "andaman" -> listOf(
                Color(0xFF286477),
                Color(0xFF5CA3B3),
                Color(0xFF1F5866),
                Color(0xFF163E47),
                Color(0xFF0F2C33)
            )
            else -> listOf( // Himalayas (foggy alpine mist)
                Color(0xFF6F7D84),
                Color(0xFFA1ACB2),
                Color(0xFF384950),
                Color(0xFF253338),
                Color(0xFF192428)
            )
        }

        // Sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(skyTop, skyBottom),
                startY = 0f,
                endY = height * 0.7f
            )
        )

        // Distant mountains
        val path1 = Path().apply {
            moveTo(0f, height * 0.55f)
            lineTo(width * 0.25f, height * 0.38f)
            lineTo(width * 0.55f, height * 0.48f)
            lineTo(width * 0.85f, height * 0.32f)
            lineTo(width, height * 0.45f)
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        drawPath(path1, mountainColor1)

        // Midground ridgeline
        val path2 = Path().apply {
            moveTo(0f, height * 0.65f)
            lineTo(width * 0.35f, height * 0.50f)
            lineTo(width * 0.7f, height * 0.60f)
            lineTo(width, height * 0.52f)
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        drawPath(path2, mountainColor2)

        // Foreground pine forest tree silhouettes
        val path3 = Path().apply {
            moveTo(0f, height * 0.82f)
            var curX = 0f
            while (curX < width) {
                val step = width * 0.05f
                val treeHeight = height * (0.15f + ((curX.toInt() % 7) * 0.015f))
                lineTo(curX + step * 0.5f, height - treeHeight)
                lineTo(curX + step, height * 0.85f)
                curX += step
            }
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        drawPath(path3, forestColor)

        // Dramatic atmospheric dark scrim overlay for text readability
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.25f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.80f)
                ),
                startY = 0f,
                endY = height
            )
        )
    }
}

/**
 * Regional Travel Pack card for Explore and Home screens.
 */
@Composable
fun TravelPackCard(
    pack: TravelPack,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ScenicBackgroundCanvas(packId = pack.id)

            // Top right badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = pack.tag,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            // Bottom text content
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(18.dp)
            ) {
                Text(
                    text = pack.countryRegion.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = pack.name,
                    fontFamily = SerifFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = pack.subtitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}

/**
 * Section Header with title and optional action link (e.g. "View all ->").
 */
@Composable
fun SectionHeader(
    tag: String,
    title: String,
    actionText: String? = null,
    onActionClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = tag.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp,
                    color = AranyaSage
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    fontFamily = SerifFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = AranyaForestGreenDark
                )
            }
            if (actionText != null) {
                Text(
                    text = actionText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AranyaForestGreen,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onActionClick)
                        .padding(4.dp)
                )
            }
        }
    }
}

/**
 * Capability Row item on the Offline Readiness screen.
 */
@Composable
fun CapabilityRow(
    title: String,
    status: CapabilityStatus,
    statusLabel: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        color = AranyaSurface,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AranyaCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Leading icon based on status
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            when (status) {
                                CapabilityStatus.READY -> AranyaMintTint
                                CapabilityStatus.PARTIALLY_AVAILABLE -> AranyaWarningBg
                                CapabilityStatus.NEEDS_DOWNLOAD -> AranyaCardBorder.copy(alpha = 0.5f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (status) {
                            CapabilityStatus.READY -> AranyaIcons.Check
                            CapabilityStatus.PARTIALLY_AVAILABLE -> AranyaIcons.Info
                            CapabilityStatus.NEEDS_DOWNLOAD -> AranyaIcons.Download
                        },
                        contentDescription = null,
                        tint = when (status) {
                            CapabilityStatus.READY -> AranyaForestGreen
                            CapabilityStatus.PARTIALLY_AVAILABLE -> AranyaWarning
                            CapabilityStatus.NEEDS_DOWNLOAD -> AranyaTextSecondary
                        },
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = AranyaTextPrimary
                )
            }

            // Trailing status pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        when (status) {
                            CapabilityStatus.READY -> AranyaMintTint
                            CapabilityStatus.PARTIALLY_AVAILABLE -> AranyaWarningBg
                            CapabilityStatus.NEEDS_DOWNLOAD -> AranyaCardBorder.copy(alpha = 0.5f)
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                when (status) {
                                    CapabilityStatus.READY -> AranyaSuccess
                                    CapabilityStatus.PARTIALLY_AVAILABLE -> AranyaWarning
                                    CapabilityStatus.NEEDS_DOWNLOAD -> AranyaTextMuted
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when (status) {
                            CapabilityStatus.READY -> AranyaForestGreen
                            CapabilityStatus.PARTIALLY_AVAILABLE -> AranyaWarning
                            CapabilityStatus.NEEDS_DOWNLOAD -> AranyaTextSecondary
                        }
                    )
                }
            }
        }
    }
}
