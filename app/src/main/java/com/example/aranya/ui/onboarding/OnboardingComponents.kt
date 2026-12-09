package com.example.aranya.ui.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.aranya.data.model.ModelInstallState
import com.example.aranya.data.model.OnDeviceModelUiState
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.theme.aranyaColors
import java.util.Locale

@Composable
fun OnboardingScaffold(
    stepIndex: Int,
    totalSteps: Int,
    showBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    rightActionLabel: String? = null,
    onRightAction: () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val targetProgress = (stepIndex.toFloat() / totalSteps.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "OnboardingStepProgress"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showBack) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = AranyaIcons.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(MaterialTheme.aranyaColors.brandGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AranyaIcons.Leaf,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Step $stepIndex of $totalSteps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.aranyaColors.textMuted
                )
            }

            if (rightActionLabel != null) {
                TextButton(onClick = onRightAction) {
                    Text(
                        text = rightActionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.aranyaColors.sandTint,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            content = content
        )

        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                bottomBar()
            }
        }
    }
}

@Composable
fun OnboardingPrimaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.aranyaColors.brandGreen,
            contentColor = Color.White,
            disabledContainerColor = MaterialTheme.aranyaColors.sandTint,
            disabledContentColor = MaterialTheme.aranyaColors.textMuted
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun OnboardingSecondaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun SelectableOptionCard(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    onClick: () -> Unit,
    badgeText: String? = null,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) {
        MaterialTheme.aranyaColors.sandTintSoft
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.aranyaColors.divider
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                    if (badgeText != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.aranyaColors.brandGreen.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.aranyaColors.brandGreen else Color.Transparent
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (selected) MaterialTheme.aranyaColors.brandGreen else MaterialTheme.aranyaColors.textMuted,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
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

@Composable
fun AranyaLandscapeIllustration(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "AranyaHorizonGlow")
    val sunBreath by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SunGlowScale"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Serene sage-to-warm-sand alpine dawn sky
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF23473B),
                    Color(0xFF567668),
                    Color(0xFFA9B8A0),
                    Color(0xFFE8E1D3)
                ),
                startY = 0f,
                endY = h * 0.72f
            )
        )

        val sunCenter = Offset(w * 0.68f, h * 0.36f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF6C677).copy(alpha = 0.85f),
                    Color(0xFFF6C677).copy(alpha = 0.25f),
                    Color.Transparent
                ),
                center = sunCenter,
                radius = w * 0.30f * sunBreath
            ),
            radius = w * 0.30f * sunBreath,
            center = sunCenter
        )
        drawCircle(
            color = Color(0xFFF4C578),
            radius = w * 0.105f,
            center = sunCenter
        )

        // Subtle compass arc above peak (referencing the Aranya emblem)
        drawArc(
            color = Color(0xFFF7F5ED).copy(alpha = 0.55f),
            startAngle = 205f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(w * 0.23f, h * 0.14f),
            size = androidx.compose.ui.geometry.Size(w * 0.54f, w * 0.54f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // Distant soft ridge
        val farRidge = Path().apply {
            moveTo(0f, h * 0.58f)
            cubicTo(w * 0.18f, h * 0.45f, w * 0.35f, h * 0.48f, w * 0.52f, h * 0.56f)
            cubicTo(w * 0.72f, h * 0.63f, w * 0.84f, h * 0.42f, w, h * 0.50f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(farRidge, Color(0xFF3E5F51))

        // Midground mountain peak + winding trail silhouette
        val mainPeak = Path().apply {
            moveTo(0f, h * 0.72f)
            lineTo(w * 0.16f, h * 0.66f)
            lineTo(w * 0.48f, h * 0.34f)
            lineTo(w * 0.82f, h * 0.68f)
            lineTo(w, h * 0.62f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(mainPeak, Color(0xFF1F4438))

        // Winding sunlit trail into the valley
        val trail = Path().apply {
            moveTo(w * 0.44f, h * 0.96f)
            cubicTo(w * 0.62f, h * 0.86f, w * 0.36f, h * 0.77f, w * 0.52f, h * 0.68f)
            cubicTo(w * 0.57f, h * 0.65f, w * 0.51f, h * 0.62f, w * 0.48f, h * 0.59f)
            cubicTo(w * 0.56f, h * 0.63f, w * 0.66f, h * 0.68f, w * 0.56f, h * 0.74f)
            cubicTo(w * 0.46f, h * 0.80f, w * 0.76f, h * 0.88f, w * 0.64f, h * 0.98f)
            close()
        }
        drawPath(trail, Color(0xFFEBE4D4).copy(alpha = 0.88f))

        // Foreground pine hill
        val foreground = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(w * 0.25f, h * 0.72f, w * 0.44f, h * 0.88f, w, h * 0.80f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(foreground, Color(0xFF142D25))
    }
}

@Composable
fun ModelTransferStatusBlock(
    modelState: OnDeviceModelUiState,
    onDownload: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayTotal = if (modelState.totalBytes > 0L) {
        modelState.totalBytes
    } else {
        modelState.spec.approxSizeMb.toLong() * 1024L * 1024L
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.aranyaColors.sandTintSoft,
        border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = modelState.spec.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when (modelState.status) {
                            ModelInstallState.NOT_INSTALLED -> "Not downloaded · ~${formatOnboardingMbOrGb(modelState.spec.approxSizeMb)}"
                            ModelInstallState.PREPARING -> "Preparing download…"
                            ModelInstallState.DOWNLOADING ->
                                "Downloading · ${formatOnboardingBytes(modelState.downloadedBytes)} / ${formatOnboardingBytes(displayTotal)} (${(modelState.progress * 100).toInt()}%)"
                            ModelInstallState.PAUSED ->
                                "Download paused · ${formatOnboardingBytes(modelState.downloadedBytes)} / ${formatOnboardingBytes(displayTotal)}"
                            ModelInstallState.VERIFYING -> "Verifying model integrity…"
                            ModelInstallState.INITIALIZING -> "Initializing LiteRT-LM runtime…"
                            ModelInstallState.INSTALLED ->
                                "Model ready · ${formatOnboardingBytes(modelState.installedBytes)} · Offline"
                            ModelInstallState.ERROR ->
                                modelState.errorMessage ?: "Download failed"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when (modelState.status) {
                            ModelInstallState.INSTALLED -> MaterialTheme.aranyaColors.success
                            ModelInstallState.PAUSED -> MaterialTheme.aranyaColors.warning
                            ModelInstallState.ERROR -> MaterialTheme.aranyaColors.danger
                            ModelInstallState.PREPARING,
                            ModelInstallState.DOWNLOADING,
                            ModelInstallState.VERIFYING,
                            ModelInstallState.INITIALIZING -> MaterialTheme.colorScheme.primary
                            ModelInstallState.NOT_INSTALLED -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                when (modelState.status) {
                    ModelInstallState.NOT_INSTALLED -> {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.aranyaColors.brandGreen)
                                .clickable(onClick = onDownload)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AranyaIcons.Download,
                                contentDescription = "Download",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Download",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                    ModelInstallState.PREPARING,
                    ModelInstallState.VERIFYING,
                    ModelInstallState.INITIALIZING -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp
                        )
                    }
                    ModelInstallState.DOWNLOADING -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onPause) {
                                Icon(
                                    imageVector = AranyaIcons.Pause,
                                    contentDescription = "Pause download",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = onCancel) {
                                Icon(
                                    imageVector = AranyaIcons.Close,
                                    contentDescription = "Cancel download",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    ModelInstallState.PAUSED -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onResume) {
                                Text(
                                    text = "Resume",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = onCancel) {
                                Icon(
                                    imageVector = AranyaIcons.Close,
                                    contentDescription = "Cancel",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    ModelInstallState.INSTALLED -> {
                        TextButton(onClick = onDelete) {
                            Text(
                                text = "Remove",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.aranyaColors.danger
                            )
                        }
                    }
                    ModelInstallState.ERROR -> {
                        TextButton(onClick = onDownload) {
                            Text(
                                text = "Retry",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (modelState.status.isActiveTransfer || modelState.status == ModelInstallState.PAUSED) {
                Spacer(modifier = Modifier.height(10.dp))
                if (modelState.status == ModelInstallState.DOWNLOADING ||
                    modelState.status == ModelInstallState.PAUSED
                ) {
                    LinearProgressIndicator(
                        progress = { modelState.progress },
                        color = if (modelState.status == ModelInstallState.PAUSED) {
                            MaterialTheme.aranyaColors.warning
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        trackColor = MaterialTheme.aranyaColors.sandTint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                } else {
                    LinearProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.aranyaColors.sandTint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when (modelState.status) {
                        ModelInstallState.PAUSED -> "Download paused — partial progress is kept on-device."
                        ModelInstallState.VERIFYING -> "Checking file integrity before activation."
                        ModelInstallState.INITIALIZING -> "Verifying the model opens cleanly in LiteRT-LM."
                        else -> "Runs in the background — you can continue setup or switch apps."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.aranyaColors.textMuted
                )
            }
        }
    }
}

@Composable
fun OnboardingDetailDividerRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor
        )
    }
    HorizontalDivider(color = MaterialTheme.aranyaColors.divider)
}

fun formatOnboardingMbOrGb(mb: Int): String {
    return if (mb >= 1024) {
        String.format(Locale.US, "%.1f GB", mb / 1024f)
    } else {
        "$mb MB"
    }
}

fun formatOnboardingBytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.0f MB", mb)
    }
}
