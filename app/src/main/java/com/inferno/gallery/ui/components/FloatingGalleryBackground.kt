package com.inferno.gallery.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.lerp
import com.inferno.gallery.ui.oneui.OneUi
import kotlin.math.cos
import kotlin.math.sin

/**
 * One UI 9 serene lifestyle atmosphere shader (AGSL RuntimeShader on API 33+,
 * smooth 2D gradient fallback on older APIs).
 *
 * Keeps neutral One UI background dominance (`#F3F3F5` light / `#010102` dark)
 * with a very soft lilac-to-cyan Galaxy AI pastel wash so foreground cards and
 * typography remain crisp and legible.
 */
private const val ONEUI_ATMOSPHERE_AGSL_SHADER = """
uniform float2 iResolution;
uniform float iTime;
uniform vec4 color1; // Neutral One UI base
uniform vec4 color2; // Soft periwinkle / accent haze
uniform vec4 color3; // Gentle cyan / mint drift
uniform vec4 color4; // Soft lilac tint

vec4 main(float2 fragCoord) {
    float2 uv = fragCoord / iResolution;
    float aspect = iResolution.x / iResolution.y;
    float2 p = uv;
    p.x *= aspect;

    float t = iTime * 0.45;
    float2 adv = p + float2(-t * 0.20, t * 0.12);

    float2 q = float2(
        sin(adv.y * 1.65 + t * 0.50) + 0.75 * cos(adv.x * 1.35 - t * 0.40),
        cos(adv.x * 1.55 - t * 0.44) + 0.75 * sin(adv.y * 1.45 + t * 0.52)
    );

    float w1 = sin(adv.x * 1.35 - adv.y * 0.95 + q.x * 1.10 + t * 0.42) * 0.5 + 0.5;
    float w2 = cos(adv.y * 1.30 + adv.x * 0.80 + q.y * 1.15 - t * 0.36) * 0.5 + 0.5;
    float w3 = sin((adv.x - adv.y) * 1.50 + (q.x + q.y) * 0.75 + t * 0.30) * 0.5 + 0.5;

    float f1 = smoothstep(0.22, 0.88, w1);
    float f2 = smoothstep(0.26, 0.86, w2);
    float f3 = smoothstep(0.30, 0.84, w3);

    vec4 col = color1;
    col = mix(col, color2, pow(f1, 1.5) * 0.65);
    col = mix(col, color3, pow(f2, 1.45) * 0.50);
    col = mix(col, color4, pow(f3, 1.55) * 0.40);

    // Subtle top-weighted atmospheric fade toward neutral base below
    float topBias = smoothstep(1.0, 0.10, uv.y);
    col = mix(color1, col, 0.45 + 0.55 * topBias);

    float ign = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715))));
    float lumaMask = smoothstep(0.02, 0.16, dot(col.rgb, float3(0.3333)));
    col.rgb += (ign - 0.5) * 0.016 * lumaMask;

    return col;
}
"""

private val OneUiAtmosphereLilac = Color(0xFF8A5CFF)
private val OneUiAtmosphereCyan = Color(0xFF2FC6F5)
private val OneUiAtmosphereBlue = Color(0xFF3E6BFF)

/**
 * One UI 9 soft atmospheric backdrop for onboarding and lifestyle hero surfaces.
 * Preserves full parameter compatibility with existing callers.
 */
@Composable
fun FloatingGalleryBackground(
    modifier: Modifier = Modifier,
    baseColor: Color = OneUi.colors.background,
    primaryContainer: Color = OneUiAtmosphereBlue,
    secondaryContainer: Color = OneUiAtmosphereLilac,
    tertiaryContainer: Color = OneUiAtmosphereCyan,
    primaryGlow: Color = OneUi.colors.accent,
    content: (@Composable () -> Unit)? = null,
) {
    val isDark = OneUi.colors.isDark
    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(ONEUI_ATMOSPHERE_AGSL_SHADER) }.getOrNull()
        } else {
            null
        }
    }
    val shaderBrush = remember(runtimeShader) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && runtimeShader != null) {
            ShaderBrush(runtimeShader)
        } else {
            null
        }
    }

    val timeState = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    timeState.floatValue += dt
                }
                lastNanos = frameNanos
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            if (canvasWidth <= 0f || canvasHeight <= 0f) return@Canvas
            val elapsed = timeState.floatValue

            // Keep atmosphere subtle on One UI neutral gray/true-black canvas
            val c1 = baseColor
            val c2 = lerp(baseColor, primaryContainer, if (isDark) 0.16f else 0.12f)
            val c3 = lerp(baseColor, tertiaryContainer, if (isDark) 0.14f else 0.11f)
            val c4 = lerp(baseColor, secondaryContainer, if (isDark) 0.16f else 0.12f)

            if (runtimeShader != null && shaderBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runtimeShader.setFloatUniform("iResolution", canvasWidth, canvasHeight)
                runtimeShader.setFloatUniform("iTime", elapsed)
                runtimeShader.setFloatUniform("color1", c1.red, c1.green, c1.blue, c1.alpha)
                runtimeShader.setFloatUniform("color2", c2.red, c2.green, c2.blue, c2.alpha)
                runtimeShader.setFloatUniform("color3", c3.red, c3.green, c3.blue, c3.alpha)
                runtimeShader.setFloatUniform("color4", c4.red, c4.green, c4.blue, c4.alpha)
                drawRect(brush = shaderBrush)
            } else {
                val driftX = sin(elapsed * 0.30f) * canvasWidth * 0.18f
                val driftY = cos(elapsed * 0.24f) * canvasHeight * 0.18f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(c1, c2, c3),
                        start = Offset(driftX, driftY),
                        end = Offset(canvasWidth - driftX, canvasHeight - driftY),
                    )
                )
            }
        }

        content?.invoke()
    }
}
