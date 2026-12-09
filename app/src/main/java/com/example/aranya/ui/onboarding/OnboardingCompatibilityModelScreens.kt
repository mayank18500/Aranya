package com.example.aranya.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.aranya.data.model.DeviceCompatibilityReport
import com.example.aranya.data.model.ModelCategory
import com.example.aranya.data.model.ModelCompatibilityAssessment
import com.example.aranya.data.model.ModelInstallState
import com.example.aranya.data.model.OnDeviceModelUiState
import com.example.aranya.ui.components.AranyaIcons
import com.example.aranya.ui.theme.aranyaColors
import java.util.Locale

@Composable
fun OnboardingDeviceCheckScreen(
    report: DeviceCompatibilityReport,
    onRefreshCheck: () -> Unit,
    onContinueToModelSetup: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDiagnostics by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshCheck()
    }

    val recommendedAssessment = report.assessments.firstOrNull { it.isRecommended }
        ?: report.assessments.firstOrNull { it.isCompatible }

    OnboardingScaffold(
        stepIndex = 3,
        totalSteps = 7,
        showBack = true,
        onBack = onBack,
        modifier = modifier,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                OnboardingPrimaryButton(
                    text = "Choose AI Model",
                    onClick = onContinueToModelSetup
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
                text = "DEVICE COMPATIBILITY",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Let's prepare your AI companion.",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.aranyaColors.headingColor
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Aranya inspects your device's memory, storage, and local inference runtime before recommending a model.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Primary recommendation summary card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.aranyaColors.sandTintSoft,
                border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RECOMMENDED FOR THIS DEVICE",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.aranyaColors.textMuted
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (report.isEngineRuntimeSupported) {
                                        MaterialTheme.aranyaColors.successBg
                                    } else {
                                        MaterialTheme.aranyaColors.warningBg
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (report.isEngineRuntimeSupported) "Compatible" else "Limited",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (report.isEngineRuntimeSupported) {
                                    MaterialTheme.aranyaColors.success
                                } else {
                                    MaterialTheme.aranyaColors.warning
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (recommendedAssessment?.spec != null) {
                            "${recommendedAssessment.category.title} · ${recommendedAssessment.spec.title}"
                        } else {
                            "Offline Field Guide Mode"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.aranyaColors.headingColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = recommendedAssessment?.compatibilityReason
                            ?: "Local inference models require a 64-bit ARM/x86_64 device with sufficient memory.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "DEVICE SNAPSHOT",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.aranyaColors.divider)

            OnboardingDetailDividerRow(
                label = "Device memory (RAM)",
                value = String.format(
                    Locale.US,
                    "%.1f GB total · %.1f GB free",
                    report.totalRamGb,
                    report.availableRamGb
                )
            )
            OnboardingDetailDividerRow(
                label = "Free internal storage",
                value = String.format(Locale.US, "%.1f GB available", report.availableStorageGb)
            )
            OnboardingDetailDividerRow(
                label = "Operating system",
                value = report.androidVersionLabel
            )
            OnboardingDetailDividerRow(
                label = "Local AI runtime",
                value = if (report.isEngineRuntimeSupported) "LiteRT-LM supported" else "Unsupported",
                valueColor = if (report.isEngineRuntimeSupported) {
                    MaterialTheme.aranyaColors.success
                } else {
                    MaterialTheme.aranyaColors.danger
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showDiagnostics = !showDiagnostics }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showDiagnostics) "Hide hardware & tier diagnostics" else "View hardware & tier diagnostics",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = AranyaIcons.ChevronDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }

            AnimatedVisibility(visible = showDiagnostics) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(14.dp)
                ) {
                    Text(
                        text = report.runtimeStatusLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ABIs: ${report.supportedAbis.joinToString(", ").ifBlank { "Unknown" }} · ${report.cpuCores} cores",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    report.assessments.forEach { assessment ->
                        Text(
                            text = "${assessment.category.title}: ${assessment.compatibilityReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingModelSetupScreen(
    report: DeviceCompatibilityReport,
    models: List<OnDeviceModelUiState>,
    selectedCategory: ModelCategory,
    onSelectCategory: (ModelCategory) -> Unit,
    onDownloadModel: (String) -> Unit,
    onPauseModel: (String) -> Unit,
    onCancelModel: (String) -> Unit,
    onDeleteModel: (String) -> Unit,
    onContinue: () -> Unit,
    onSkipLater: () -> Unit,
    onOpenDownloadManager: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedAssessment = report.assessments.firstOrNull { it.category == selectedCategory }
    val selectedSpec = selectedAssessment?.spec
    val selectedUiState = selectedSpec?.let { spec ->
        models.firstOrNull { it.spec.id == spec.id }
    }

    val anyModelReady = models.any { it.status == ModelInstallState.INSTALLED }
    val anyModelDownloading = models.any { it.status.isActiveTransfer }

    OnboardingScaffold(
        stepIndex = 4,
        totalSteps = 7,
        showBack = true,
        onBack = onBack,
        rightActionLabel = if (anyModelReady || anyModelDownloading) "Download Mgr" else "Setup later",
        onRightAction = if (anyModelReady || anyModelDownloading) onOpenDownloadManager else onSkipLater,
        modifier = modifier,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    selectedUiState?.status == ModelInstallState.INSTALLED -> {
                        OnboardingPrimaryButton(
                            text = "Continue with ${selectedUiState.spec.title}",
                            onClick = onContinue
                        )
                    }
                    anyModelDownloading -> {
                        OnboardingPrimaryButton(
                            text = "Continue in background",
                            onClick = onContinue
                        )
                    }
                    selectedUiState != null && selectedAssessment.isCompatible -> {
                        OnboardingPrimaryButton(
                            text = if (selectedUiState.status == ModelInstallState.PAUSED) {
                                "Resume Download"
                            } else {
                                "Download ${selectedUiState.spec.title} (~${formatOnboardingMbOrGb(selectedUiState.spec.approxSizeMb)})"
                            },
                            onClick = { onDownloadModel(selectedUiState.spec.id) }
                        )
                        TextButton(
                            onClick = onSkipLater,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = "Resume setup later",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        OnboardingPrimaryButton(
                            text = if (anyModelReady) "Continue" else "Continue with Field Guide",
                            onClick = onSkipLater
                        )
                    }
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
                text = "OFFLINE AI MODEL",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.aranyaColors.textMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Select your on-device model.",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.aranyaColors.headingColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Models are downloaded inside Aranya and run directly on your phone with zero cloud calls.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            report.assessments.forEach { assessment ->
                val uiState = assessment.spec?.let { s -> models.firstOrNull { it.spec.id == s.id } }
                ModelCategoryTierCard(
                    assessment = assessment,
                    modelState = uiState,
                    isSelected = assessment.category == selectedCategory,
                    onSelect = { onSelectCategory(assessment.category) }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (selectedUiState != null) {
                Spacer(modifier = Modifier.height(8.dp))
                ModelTransferStatusBlock(
                    modelState = selectedUiState,
                    onDownload = { onDownloadModel(selectedUiState.spec.id) },
                    onPause = { onPauseModel(selectedUiState.spec.id) },
                    onResume = { onDownloadModel(selectedUiState.spec.id) },
                    onCancel = { onCancelModel(selectedUiState.spec.id) },
                    onDelete = { onDeleteModel(selectedUiState.spec.id) }
                )
            } else if (selectedAssessment != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.aranyaColors.sandTintSoft,
                    border = BorderStroke(1.dp, MaterialTheme.aranyaColors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = selectedAssessment.compatibilityReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelCategoryTierCard(
    assessment: ModelCompatibilityAssessment,
    modelState: OnDeviceModelUiState?,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.aranyaColors.divider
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
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = assessment.category.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.aranyaColors.headingColor
                        )
                        if (assessment.isRecommended) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.aranyaColors.brandGreen)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Recommended",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        } else if (!assessment.isAvailableInCatalog) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.aranyaColors.sandTint)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Catalog slot",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.aranyaColors.textMuted
                                )
                            }
                        }
                    }
                    Text(
                        text = assessment.category.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (modelState?.status == ModelInstallState.INSTALLED) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.aranyaColors.successBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.aranyaColors.success
                        )
                    }
                }
            }

            if (assessment.spec != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${assessment.spec.title} · ~${formatOnboardingMbOrGb(assessment.spec.approxSizeMb)} download · ${String.format(Locale.US, "%.1f", assessment.spec.minRamGb)}+ GB RAM · ~${formatOnboardingMbOrGb(assessment.spec.estimatedStorageMb)} storage",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.aranyaColors.headingColor
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            assessment.category.highlights.forEach { point ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = AranyaIcons.Check,
                        contentDescription = null,
                        tint = if (assessment.isCompatible) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.aranyaColors.textMuted
                        },
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = point,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!assessment.isCompatible) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = assessment.compatibilityReason,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (assessment.isAvailableInCatalog) {
                        MaterialTheme.aranyaColors.warning
                    } else {
                        MaterialTheme.aranyaColors.textMuted
                    }
                )
            }
        }
    }
}
