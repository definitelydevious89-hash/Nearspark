package com.example.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralSpark
import kotlin.math.roundToInt

enum class BeautyFilterPreset(
    val label: String,
    val baseSmoothRadiusPx: Float,
    val brightnessBoost: Float,
    val contrastLift: Float,
    val saturation: Float,
    val warmthTint: Triple<Float, Float, Float>,
    val glowColor: Color,
) {
    OFF(
        label = "Natural",
        baseSmoothRadiusPx = 0f,
        brightnessBoost = 0f,
        contrastLift = 1f,
        saturation = 1f,
        warmthTint = Triple(1f, 1f, 1f),
        glowColor = Color.Transparent,
    ),
    SOFT_GLOW(
        label = "Soft Glow",
        baseSmoothRadiusPx = 1.6f,
        brightnessBoost = 16f,
        contrastLift = 0.94f,
        saturation = 1.06f,
        warmthTint = Triple(1.04f, 1.01f, 0.98f),
        glowColor = Color(0xFFFFD6C9),
    ),
    STUDIO(
        label = "Studio Bright",
        baseSmoothRadiusPx = 1.2f,
        brightnessBoost = 22f,
        contrastLift = 1.04f,
        saturation = 1.03f,
        warmthTint = Triple(1.01f, 1.02f, 1.04f),
        glowColor = Color(0xFFFFF4E6),
    ),
    ROSY(
        label = "Rosy Skin",
        baseSmoothRadiusPx = 1.8f,
        brightnessBoost = 14f,
        contrastLift = 0.95f,
        saturation = 1.12f,
        warmthTint = Triple(1.08f, 0.98f, 1.01f),
        glowColor = Color(0xFFFFC2D1),
    ),
    GOLDEN(
        label = "Golden Hour",
        baseSmoothRadiusPx = 1.4f,
        brightnessBoost = 12f,
        contrastLift = 1.02f,
        saturation = 1.14f,
        warmthTint = Triple(1.09f, 1.03f, 0.92f),
        glowColor = Color(0xFFFFD89B),
    );
}

fun applyBeautyFilterToPreviewView(
    previewView: PreviewView,
    preset: BeautyFilterPreset,
    intensity: Float,
) {
    val clamped = intensity.coerceIn(0f, 1f)
    if (preset == BeautyFilterPreset.OFF || clamped <= 0.01f) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            previewView.setRenderEffect(null)
        }
        previewView.setLayerType(View.LAYER_TYPE_NONE, null)
        return
    }

    val colorMatrix = buildBeautyColorMatrix(preset, clamped)
    val colorFilter = ColorMatrixColorFilter(colorMatrix)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        previewView.setLayerType(View.LAYER_TYPE_NONE, null)
        val colorEffect = RenderEffect.createColorFilterEffect(colorFilter)
        val blurPx = (preset.baseSmoothRadiusPx * clamped).coerceIn(0f, 2.5f)
        val finalEffect = if (blurPx >= 0.35f) {
            val blurEffect = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
            RenderEffect.createChainEffect(colorEffect, blurEffect)
        } else {
            colorEffect
        }
        previewView.setRenderEffect(finalEffect)
    } else {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.colorFilter = colorFilter
        }
        previewView.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
    }
}

private fun buildBeautyColorMatrix(preset: BeautyFilterPreset, intensity: Float): ColorMatrix {
    val contrast = 1f + (preset.contrastLift - 1f) * intensity
    val translate = (1f - contrast) * 128f + (preset.brightnessBoost * intensity)
    val rGain = 1f + (preset.warmthTint.first - 1f) * intensity
    val gGain = 1f + (preset.warmthTint.second - 1f) * intensity
    val bGain = 1f + (preset.warmthTint.third - 1f) * intensity
    val saturation = 1f + (preset.saturation - 1f) * intensity

    val satMatrix = ColorMatrix().apply { setSaturation(saturation) }
    val toneMatrix = ColorMatrix(
        floatArrayOf(
            contrast * rGain, 0f, 0f, 0f, translate,
            0f, contrast * gGain, 0f, 0f, translate,
            0f, 0f, contrast * bGain, 0f, translate,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    toneMatrix.preConcat(satMatrix)
    return toneMatrix
}

@Composable
fun BeautyStageGlowOverlay(
    preset: BeautyFilterPreset,
    intensity: Float,
    modifier: Modifier = Modifier,
) {
    val clamped = intensity.coerceIn(0f, 1f)
    if (preset == BeautyFilterPreset.OFF || clamped <= 0.01f) return

    val glowAlpha = 0.14f * clamped
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        preset.glowColor.copy(alpha = glowAlpha),
                        preset.glowColor.copy(alpha = glowAlpha * 0.35f),
                        Color.Transparent,
                    )
                )
            )
    )
}

@Composable
fun BeautyFilterControlsBar(
    selectedPreset: BeautyFilterPreset,
    intensity: Float,
    onSelectPreset: (BeautyFilterPreset) -> Unit,
    onIntensityChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    showIntensitySlider: Boolean = true,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .testTag("beauty_filter_controls_bar"),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = CoralSpark,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Beauty Filter",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (selectedPreset != BeautyFilterPreset.OFF) {
                    Text(
                        text = "${selectedPreset.label} • ${(intensity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralSpark,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    Text(
                        text = "Off",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BeautyFilterPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("beauty_preset_${preset.name.lowercase()}"),
                    )
                }
            }

            if (showIntensitySlider && selectedPreset != BeautyFilterPreset.OFF) {
                Slider(
                    value = intensity,
                    onValueChange = onIntensityChange,
                    valueRange = 0.1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = CoralSpark,
                        activeTrackColor = CoralSpark,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("beauty_intensity_slider"),
                )
            }
        }
    }
}
