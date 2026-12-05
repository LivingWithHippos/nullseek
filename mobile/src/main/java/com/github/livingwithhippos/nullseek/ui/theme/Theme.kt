package com.github.livingwithhippos.nullseek.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.data.repository.TextScale
import com.github.livingwithhippos.nullseek.data.repository.ThemeColor
import com.github.livingwithhippos.nullseek.data.repository.ThemeMode

private val SquareShapes =
    Shapes(
        extraSmall = RoundedCornerShape(0.dp),
        small = RoundedCornerShape(0.dp),
        medium = RoundedCornerShape(0.dp),
        large = RoundedCornerShape(0.dp),
        extraLarge = RoundedCornerShape(0.dp),
    )

@Composable
fun shouldUseDarkTheme(themeMode: ThemeMode): Boolean =
    when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

// Pure black surfaces for AMOLED screens; containers stay slightly lighter so cards remain visible.
private fun ColorScheme.toPureBlack(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0A0A0A),
        surfaceContainer = Color(0xFF121212),
        surfaceContainerHigh = Color(0xFF1C1C1C),
        surfaceContainerHighest = Color(0xFF262626),
    )

// Text and outlines pushed to the extremes, keeping the theme's accent colors.
private fun ColorScheme.toHighContrast(dark: Boolean): ColorScheme {
    val text = if (dark) Color.White else Color.Black
    val variantText = if (dark) Color(0xFFE6E6E6) else Color(0xFF1A1A1A)
    val outlines = if (dark) Color(0xFFBDBDBD) else Color(0xFF424242)
    return copy(
        onBackground = text,
        onSurface = text,
        onSurfaceVariant = variantText,
        outline = outlines,
        outlineVariant = outlines,
        onPrimaryContainer = text,
        onSecondaryContainer = text,
        onTertiaryContainer = text,
        onErrorContainer = text,
    )
}

@Composable
fun NullSeekTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeColor: ThemeColor = ThemeColor.SYSTEM,
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = themeColor == ThemeColor.SYSTEM,
    pureBlack: Boolean = false,
    standardFont: Boolean = false,
    textScale: TextScale = TextScale.DEFAULT,
    boldText: Boolean = false,
    highContrast: Boolean = false,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val baseColorScheme =
        when {
            dynamicColor && themeColor == ThemeColor.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            else -> themeColor.colorScheme(darkTheme)
        }
    val blackScheme = if (darkTheme && pureBlack) baseColorScheme.toPureBlack() else baseColorScheme
    val colorScheme = if (highContrast) blackScheme.toHighContrast(darkTheme) else blackScheme
    val baseTypography = if (standardFont) StandardTypography else Typography
    val typography = if (boldText) baseTypography.bolder() else baseTypography

    // the in-app text size multiplies the system one
    val density = LocalDensity.current
    val scaledDensity = Density(density.density, density.fontScale * textScale.factor)

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = SquareShapes,
            content = content,
        )
    }
}
