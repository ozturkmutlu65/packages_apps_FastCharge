/*
 * SPDX-FileCopyrightText: 2026 Mutlu
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.android.fastcharge.data.Settings

// Fallback palette without dynamic color: charge green on near black
private val DarkColors = darkColorScheme(
    primary = Color(0xFF5FDBA7),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF005236),
    onPrimaryContainer = Color(0xFF7DF8C2),
    secondary = Color(0xFFB4CCBE),
    onSecondary = Color(0xFF20352A),
    secondaryContainer = Color(0xFF364B40),
    onSecondaryContainer = Color(0xFFD0E8D9),
    tertiary = Color(0xFFA5CCDF),
    background = Color(0xFF121212),
    onBackground = Color(0xFFDFE4DF),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFDFE4DF),
    surfaceVariant = Color(0xFF242B27),
    onSurfaceVariant = Color(0xFFBFC9C1),
    surfaceContainerLowest = Color(0xFF0C0C0C),
    surfaceContainerLow = Color(0xFF181818),
    surfaceContainer = Color(0xFF1E1E1E),
    surfaceContainerHigh = Color(0xFF282828),
    surfaceContainerHighest = Color(0xFF333333),
    outline = Color(0xFF8A938C),
    outlineVariant = Color(0xFF404943),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF006C49),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF7DF8C2),
    onPrimaryContainer = Color(0xFF002114),
    secondary = Color(0xFF4D6357),
    secondaryContainer = Color(0xFFD0E8D9),
    background = Color(0xFFFBFDF8),
    surface = Color(0xFFFBFDF8),
)

private val FastChargeTypography = Typography().let { base ->
    base.copy(
        displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

/**
 * Whether the app should be dark with these settings.
 */
@Composable
fun Settings.Values.isDark(): Boolean = when (themeMode) {
    Settings.ThemeMode.SYSTEM -> isSystemInDarkTheme()
    Settings.ThemeMode.DARK -> true
    Settings.ThemeMode.LIGHT -> false
}

@Composable
fun FastChargeTheme(
    settings: Settings.Values,
    content: @Composable () -> Unit,
) {
    val dark = settings.isDark()
    val context = LocalContext.current

    val base: ColorScheme = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> when (dark) {
            true -> dynamicDarkColorScheme(context)
            false -> dynamicLightColorScheme(context)
        }

        dark -> DarkColors
        else -> LightColors
    }

    val colorScheme = when (dark && settings.pureBlack) {
        true -> base.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0A),
        )

        false -> base
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FastChargeTypography,
        content = content,
    )
}
