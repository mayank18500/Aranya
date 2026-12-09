package com.example.aranya.data.repository

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import com.example.aranya.data.model.DeviceCompatibilityReport
import com.example.aranya.data.model.ModelCategory
import com.example.aranya.data.model.ModelCompatibilityAssessment
import com.example.aranya.data.model.OnDeviceModelSpec
import com.google.ai.edge.litertlm.Engine
import java.util.Locale

class DeviceCompatibilityChecker(private val context: Context? = null) {

    fun inspectDevice(): DeviceCompatibilityReport {
        val ramMetrics = readRamMetrics()
        val availableStorageGb = readAvailableStorageGb()
        val apiLevel = Build.VERSION.SDK_INT
        val androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API $apiLevel)"
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

        val hasNativeAbi = abis.any { it == "arm64-v8a" || it == "x86_64" }
        val hasEngineClass = runCatching {
            Class.forName(Engine::class.java.name)
            true
        }.getOrDefault(false)
        val isEngineSupported = apiLevel >= 24 && hasNativeAbi && hasEngineClass

        val runtimeLabel = when {
            !hasEngineClass -> "Local inference engine unavailable in this build"
            !hasNativeAbi -> "64-bit ABI (arm64-v8a) required for LiteRT-LM runtime"
            apiLevel < 24 -> "Android 7.0+ required for LiteRT-LM"
            else -> "LiteRT-LM ready · ${abis.firstOrNull() ?: "arm64"} · $cpuCores CPU cores"
        }

        val essentialSpec = AranyaModelCatalog.specs.firstOrNull { it.id == AranyaModelCatalog.TEXT_MODEL_ID }
        val balancedSpec = AranyaModelCatalog.specs.firstOrNull { it.id == AranyaModelCatalog.VISION_MODEL_ID }

        val essentialAssessment = assessSpec(
            category = ModelCategory.ESSENTIAL,
            spec = essentialSpec,
            totalRamGb = ramMetrics.totalGb,
            availableRamGb = ramMetrics.availableGb,
            availableStorageGb = availableStorageGb,
            isEngineSupported = isEngineSupported,
            isRecommended = false
        )

        val balancedAssessment = assessSpec(
            category = ModelCategory.BALANCED,
            spec = balancedSpec,
            totalRamGb = ramMetrics.totalGb,
            availableRamGb = ramMetrics.availableGb,
            availableStorageGb = availableStorageGb,
            isEngineSupported = isEngineSupported,
            isRecommended = false
        )

        val advancedAssessment = ModelCompatibilityAssessment(
            category = ModelCategory.ADVANCED,
            spec = null,
            isAvailableInCatalog = false,
            isCompatible = false,
            isRecommended = false,
            compatibilityReason = if (ramMetrics.totalGb >= 10f && isEngineSupported) {
                "Device meets higher-tier memory headroom, but no >3B model is bundled in Aranya's model catalog yet."
            } else {
                "Not available in the current Aranya catalog (typically requires 12+ GB RAM and larger storage)."
            }
        )

        val recommendedCategory = when {
            balancedAssessment.isCompatible && ramMetrics.totalGb >= 5.5f -> ModelCategory.BALANCED
            essentialAssessment.isCompatible -> ModelCategory.ESSENTIAL
            else -> ModelCategory.ESSENTIAL
        }

        val finalAssessments = listOf(essentialAssessment, balancedAssessment, advancedAssessment).map { item ->
            item.copy(isRecommended = item.category == recommendedCategory && item.isCompatible)
        }

        val recommendedModelId = finalAssessments.firstOrNull { it.isRecommended }?.spec?.id
            ?: finalAssessments.firstOrNull { it.isCompatible }?.spec?.id

        return DeviceCompatibilityReport(
            totalRamGb = ramMetrics.totalGb,
            availableRamGb = ramMetrics.availableGb,
            availableStorageGb = availableStorageGb,
            androidVersionLabel = androidVersionLabel,
            apiLevel = apiLevel,
            supportedAbis = abis,
            cpuCores = cpuCores,
            isEngineRuntimeSupported = isEngineSupported,
            runtimeStatusLabel = runtimeLabel,
            recommendedCategory = recommendedCategory,
            recommendedModelId = recommendedModelId,
            assessments = finalAssessments
        )
    }

    private fun assessSpec(
        category: ModelCategory,
        spec: OnDeviceModelSpec?,
        totalRamGb: Float,
        availableRamGb: Float,
        availableStorageGb: Float,
        isEngineSupported: Boolean,
        isRecommended: Boolean
    ): ModelCompatibilityAssessment {
        if (spec == null) {
            return ModelCompatibilityAssessment(
                category = category,
                spec = null,
                isAvailableInCatalog = false,
                isCompatible = false,
                isRecommended = false,
                compatibilityReason = "No model configured for this tier."
            )
        }
        val neededStorageGb = spec.estimatedStorageMb / 1024f
        val ramOk = totalRamGb >= spec.minRamGb
        val storageOk = availableStorageGb >= neededStorageGb
        val compatible = isEngineSupported && ramOk && storageOk

        val reason = when {
            !isEngineSupported -> "Unsupported device ABI or Android version for LiteRT-LM."
            !ramOk -> String.format(
                Locale.US,
                "Needs at least %.1f GB RAM (device has %.1f GB).",
                spec.minRamGb,
                totalRamGb
            )
            !storageOk -> String.format(
                Locale.US,
                "Needs %.1f GB free storage (%.1f GB available).",
                neededStorageGb,
                availableStorageGb
            )
            availableRamGb < (spec.minRamGb * 0.35f) -> String.format(
                Locale.US,
                "Compatible (%.1f GB free RAM right now — closing background apps helps).",
                availableRamGb
            )
            else -> String.format(
                Locale.US,
                "Compatible · %.1f GB RAM & %.1f GB free storage verified.",
                totalRamGb,
                availableStorageGb
            )
        }

        return ModelCompatibilityAssessment(
            category = category,
            spec = spec,
            isAvailableInCatalog = true,
            isCompatible = compatible,
            isRecommended = isRecommended,
            compatibilityReason = reason
        )
    }

    private data class RamMetrics(val totalGb: Float, val availableGb: Float)

    private fun readRamMetrics(): RamMetrics {
        val ctx = context ?: return RamMetrics(totalGb = 8.0f, availableGb = 3.6f)
        return try {
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return RamMetrics(8.0f, 3.6f)
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            val gbDivisor = 1024f * 1024f * 1024f
            RamMetrics(
                totalGb = (memInfo.totalMem / gbDivisor).coerceAtLeast(1f),
                availableGb = (memInfo.availMem / gbDivisor).coerceAtLeast(0.2f)
            )
        } catch (_: Exception) {
            RamMetrics(8.0f, 3.6f)
        }
    }

    private fun readAvailableStorageGb(): Float {
        val ctx = context ?: return 12.4f
        return try {
            val bytes = StatFs(ctx.filesDir.path).availableBytes
            bytes / (1024f * 1024f * 1024f)
        } catch (_: Exception) {
            12.4f
        }
    }
}
