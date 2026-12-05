package com.github.livingwithhippos.nullseek.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val defaultTypography = Typography()

// Set of Material typography styles using Monospace font
val Typography =
    Typography(
        displayLarge = defaultTypography.displayLarge.copy(fontFamily = FontFamily.Monospace),
        displayMedium = defaultTypography.displayMedium.copy(fontFamily = FontFamily.Monospace),
        displaySmall = defaultTypography.displaySmall.copy(fontFamily = FontFamily.Monospace),
        headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = FontFamily.Monospace),
        headlineMedium = defaultTypography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
        headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
        titleLarge = defaultTypography.titleLarge.copy(fontFamily = FontFamily.Monospace),
        titleMedium = defaultTypography.titleMedium.copy(fontFamily = FontFamily.Monospace),
        titleSmall = defaultTypography.titleSmall.copy(fontFamily = FontFamily.Monospace),
        bodyLarge =
            defaultTypography.bodyLarge.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.5.sp,
            ),
        bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
        bodySmall = defaultTypography.bodySmall.copy(fontFamily = FontFamily.Monospace),
        labelLarge = defaultTypography.labelLarge.copy(fontFamily = FontFamily.Monospace),
        labelMedium = defaultTypography.labelMedium.copy(fontFamily = FontFamily.Monospace),
        labelSmall = defaultTypography.labelSmall.copy(fontFamily = FontFamily.Monospace),
    )

// Same sizes as Typography, with the system default font
val StandardTypography =
    defaultTypography.copy(
        bodyLarge =
            defaultTypography.bodyLarge.copy(
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.5.sp,
            ),
    )

object CustomTypography {
    // Reads the current theme so it follows the standard font setting
    val cardBoldValue
        @Composable get() =
            MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
}

// how much heavier text gets with bold text on, the same step Android uses for its own bold text
private const val BOLD_TEXT_WEIGHT_STEP = 300

internal fun FontWeight?.bolder(): FontWeight =
    FontWeight(((this ?: FontWeight.Normal).weight + BOLD_TEXT_WEIGHT_STEP).coerceAtMost(FontWeight.Black.weight))

private fun TextStyle.bolder(): TextStyle = copy(fontWeight = fontWeight.bolder())

/** Every style one step heavier, for the bold text setting. */
internal fun Typography.bolder(): Typography =
    copy(
        displayLarge = displayLarge.bolder(),
        displayMedium = displayMedium.bolder(),
        displaySmall = displaySmall.bolder(),
        headlineLarge = headlineLarge.bolder(),
        headlineMedium = headlineMedium.bolder(),
        headlineSmall = headlineSmall.bolder(),
        titleLarge = titleLarge.bolder(),
        titleMedium = titleMedium.bolder(),
        titleSmall = titleSmall.bolder(),
        bodyLarge = bodyLarge.bolder(),
        bodyMedium = bodyMedium.bolder(),
        bodySmall = bodySmall.bolder(),
        labelLarge = labelLarge.bolder(),
        labelMedium = labelMedium.bolder(),
        labelSmall = labelSmall.bolder(),
    )
