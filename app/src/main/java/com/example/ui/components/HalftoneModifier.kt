package com.example.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.ui.theme.RisoColorTokens
import kotlin.math.hypot
import kotlin.math.max

/**
 * Halftone Pattern Types for Physical Print Reproduction
 */
enum class HalftonePatternType {
    RADIAL_DENSITY,  // Dot radius expands outward radially from focus center
    RADIAL_INVERTED, // Dot radius shrinks outward radially from focus center
    UNIFORM_GRID     // Classic uniform risograph dot screen
}

/**
 * Custom HalftoneModifier for Jetpack Compose
 * Applies a radial-based halftone dot pattern to simulate risograph screen printing,
 * deliberately avoiding all standard linear or radial CSS/Compose gradient fills.
 */
fun Modifier.halftoneModifier(
    dotColor: Color = RisoColorTokens.CarbonInk.copy(alpha = 0.22f),
    spacingDp: Float = 5.5f,
    minDotRadiusDp: Float = 0.8f,
    maxDotRadiusDp: Float = 2.4f,
    patternType: HalftonePatternType = HalftonePatternType.RADIAL_DENSITY,
    centerFraction: Offset = Offset(0.5f, 0.5f)
): Modifier = this.drawBehind {
    if (size.width <= 0f || size.height <= 0f || !size.width.isFinite() || !size.height.isFinite()) return@drawBehind

    val density = this.density.coerceAtLeast(0.5f)
    val spacingPx = (spacingDp.coerceAtLeast(2.0f) * density).coerceAtLeast(4f)
    val minRadiusPx = minDotRadiusDp * density
    val maxRadiusPx = maxDotRadiusDp * density

    val origin = Offset(
        x = size.width * centerFraction.x.coerceIn(0f, 1f),
        y = size.height * centerFraction.y.coerceIn(0f, 1f)
    )
    val maxDistance = hypot(
        max(origin.x, size.width - origin.x),
        max(origin.y, size.height - origin.y)
    ).coerceAtLeast(1f)

    var y = spacingPx / 2
    while (y < size.height) {
        var x = spacingPx / 2
        while (x < size.width) {
            val dist = hypot(x - origin.x, y - origin.y)
            val factor = (dist / maxDistance).coerceIn(0f, 1f)

            val currentRadius = when (patternType) {
                HalftonePatternType.RADIAL_DENSITY -> {
                    minRadiusPx + (maxRadiusPx - minRadiusPx) * factor
                }
                HalftonePatternType.RADIAL_INVERTED -> {
                    maxRadiusPx - (maxRadiusPx - minRadiusPx) * factor
                }
                HalftonePatternType.UNIFORM_GRID -> {
                    (minRadiusPx + maxRadiusPx) / 2f
                }
            }

            if (currentRadius > 0.3f) {
                drawCircle(
                    color = dotColor,
                    radius = currentRadius,
                    center = Offset(x, y)
                )
            }
            x += spacingPx
        }
        y += spacingPx
    }
}

/**
 * Convenience Extension for quick halftone styling
 */
fun Modifier.halftone(
    dotColor: Color = RisoColorTokens.CarbonInk.copy(alpha = 0.18f),
    spacingDp: Float = 5.0f,
    dotRadiusDp: Float = 1.2f
): Modifier = this.halftoneModifier(
    dotColor = dotColor,
    spacingDp = spacingDp,
    minDotRadiusDp = dotRadiusDp,
    maxDotRadiusDp = dotRadiusDp,
    patternType = HalftonePatternType.UNIFORM_GRID
)
