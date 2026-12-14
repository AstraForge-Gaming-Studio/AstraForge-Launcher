/*
 * AstraForge Launcher UI layer for PojavLauncher.
 * Ported from mirai-launcher- (Zalith Launcher 2 fork):
 *   MiraiLauncher/src/main/java/com/movtery/zalithlauncher/ui/theme/Theme.kt (astraforgeDark scheme)
 *   MiraiLauncher/src/main/java/com/movtery/zalithlauncher/ui/theme/Type.kt
 * Zalith Launcher 2 Copyright (C) 2025 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package net.kdt.pojavlaunch.astraforge.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import net.kdt.pojavlaunch.astraforge.bridge.AstraForgeColorTheme
import net.kdt.pojavlaunch.astraforge.bridge.AstraForgePreferences

private val defaults = Typography()

private fun TextStyle.astraforgeText(family: FontFamily, weight: FontWeight = fontWeight ?: FontWeight.Normal) = copy(
    fontFamily = family,
    fontWeight = weight
)

private fun astraforgeTypography(family: FontFamily) = Typography(
    displayLarge = defaults.displayLarge.astraforgeText(family, FontWeight.Bold),
    displayMedium = defaults.displayMedium.astraforgeText(family, FontWeight.Bold),
    displaySmall = defaults.displaySmall.astraforgeText(family, FontWeight.Bold),
    headlineLarge = defaults.headlineLarge.astraforgeText(family, FontWeight.Bold),
    headlineMedium = defaults.headlineMedium.astraforgeText(family, FontWeight.SemiBold),
    headlineSmall = defaults.headlineSmall.astraforgeText(family, FontWeight.SemiBold),
    titleLarge = defaults.titleLarge.astraforgeText(family, FontWeight.SemiBold),
    titleMedium = defaults.titleMedium.astraforgeText(family, FontWeight.Medium),
    titleSmall = defaults.titleSmall.astraforgeText(family, FontWeight.Medium),
    bodyLarge = defaults.bodyLarge.astraforgeText(family),
    bodyMedium = defaults.bodyMedium.astraforgeText(family),
    bodySmall = defaults.bodySmall.astraforgeText(family),
    labelLarge = defaults.labelLarge.astraforgeText(family, FontWeight.Medium),
    labelMedium = defaults.labelMedium.astraforgeText(family, FontWeight.Medium),
    labelSmall = defaults.labelSmall.astraforgeText(family, FontWeight.Medium),
)

/**
 * Built as a function, not a val: its surface roles come from `AstraForgeSurface.panel*`, which follow
 * the "Layout transparency" setting, so the scheme has to be assembled on every pass rather than
 * baked once into a top-level property.
 */
private fun astraforgeDark(): ColorScheme = darkColorScheme(
    primary = AstraForgeSurface.accentDefault,
    onPrimary = AstraForgeSurface.onAccentDefault,
    primaryContainer = AstraForgeSurface.accentContainerDefault,
    onPrimaryContainer = AstraForgeSurface.onAccentContainer,
    secondary = AstraForgeSurface.accentSecondary,
    onSecondary = AstraForgeSurface.canvas,
    secondaryContainer = AstraForgeSurface.panelRaised,
    onSecondaryContainer = AstraForgeSurface.textPrimary,
    tertiary = AstraForgeSurface.success,
    onTertiary = AstraForgeSurface.canvas,
    tertiaryContainer = AstraForgeSurface.panelRaised,
    onTertiaryContainer = AstraForgeSurface.textPrimary,
    error = AstraForgeSurface.danger,
    onError = AstraForgeSurface.canvas,
    errorContainer = AstraForgeSurface.errorDarkContainer,
    onErrorContainer = AstraForgeSurface.textPrimary,
    background = AstraForgeSurface.canvas,
    onBackground = AstraForgeSurface.textPrimary,
    surface = AstraForgeSurface.panel,
    onSurface = AstraForgeSurface.textPrimary,
    surfaceVariant = AstraForgeSurface.panelRaised,
    onSurfaceVariant = AstraForgeSurface.textSecondary,
    outline = AstraForgeSurface.textMuted,
    outlineVariant = AstraForgeSurface.border,
    scrim = Color.Black,
    inverseSurface = AstraForgeSurface.lightTextPrimary,
    inverseOnSurface = AstraForgeSurface.lightPanel,
    inversePrimary = AstraForgeSurface.accentLight,
    surfaceDim = AstraForgeSurface.canvas,
    surfaceBright = AstraForgeSurface.panelRaised,
    surfaceContainerLowest = AstraForgeSurface.canvas,
    surfaceContainerLow = AstraForgeSurface.panelTrack,
    surfaceContainer = AstraForgeSurface.canvas,
    surfaceContainerHigh = AstraForgeSurface.panel,
    surfaceContainerHighest = AstraForgeSurface.panelRaised
)

/**
 * The CUSTOM theme in Zalith builds a full tonal palette through MaterialKolor. The port keeps the
 * AstraForge glass surfaces and swaps only the accent roles, which is what the AstraForge shell renders.
 */
private fun customAccentScheme(accent: Color): ColorScheme {
    val onAccent = if (accent.luminance() > 0.45f) AstraForgeSurface.onAccentDefault else Color.White
    return astraforgeDark().copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent.copy(alpha = 0.33f),
        onPrimaryContainer = AstraForgeSurface.textPrimary,
        inversePrimary = accent
    )
}

@Composable
fun AstraForgeLauncherTheme(content: @Composable () -> Unit) {
    val theme = AstraForgePreferences.colorTheme
    val custom = AstraForgePreferences.customColor
    // astraforgeDark() reads AstraForgePreferences.layoutTransparency, so Material's surface roles follow the
    // "Layout transparency" slider the same way the AstraForge cards do.
    val scheme = when (theme) {
        AstraForgeColorTheme.ASTRAFORGE -> astraforgeDark()
        AstraForgeColorTheme.CUSTOM -> customAccentScheme(Color(custom))
    }
    AstraForgeFonts.initialize(LocalContext.current)
    val fontId = AstraForgeFonts.selectedId
    val typography = remember(fontId) { astraforgeTypography(AstraForgeFonts.selected().family()) }
    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        content = content
    )
}
