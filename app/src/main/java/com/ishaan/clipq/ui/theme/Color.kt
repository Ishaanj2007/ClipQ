package com.ishaan.clipq.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Forest Sage Green + Warm Stone Light Palette
private val SageLightPrimary = Color(0xFF2F5D46)
private val SageLightOnPrimary = Color(0xFFF6F5F0)
private val SageLightPrimaryContainer = Color(0xFFD4E7DC)
private val SageLightOnPrimaryContainer = Color(0xFF122B1E)

private val SageLightSecondary = Color(0xFF4C6054)
private val SageLightOnSecondary = Color(0xFFF6F5F0)
private val SageLightSecondaryContainer = Color(0xFFDCE6DF)
private val SageLightOnSecondaryContainer = Color(0xFF1D2B22)

private val SageLightTertiary = Color(0xFF3E6359)
private val SageLightOnTertiary = Color(0xFFF6F5F0)
private val SageLightTertiaryContainer = Color(0xFFD3E7E1)
private val SageLightOnTertiaryContainer = Color(0xFF162C26)

private val StoneLightBackground = Color(0xFFF6F5F0)
private val StoneLightSurface = Color(0xFFF6F5F0)
private val StoneLightSurfaceLowest = Color(0xFFFAF9F5)
private val StoneLightSurfaceLow = Color(0xFFEFECE5)
private val StoneLightSurfaceContainer = Color(0xFFE8E4DB)
private val StoneLightSurfaceHigh = Color(0xFFE0DBD0)
private val StoneLightSurfaceHighest = Color(0xFFD8D2C5)
private val StoneLightSurfaceVariant = Color(0xFFE6E2D8)
private val StoneLightOnSurface = Color(0xFF1C1F1D)
private val StoneLightOnSurfaceVariant = Color(0xFF525A55)
private val StoneLightOutline = Color(0xFF7D847E)
private val StoneLightOutlineVariant = Color(0xFFD4CFC3)

private val LightError = Color(0xFFA6382E)
private val LightOnError = Color(0xFFFFFFFF)
private val LightErrorContainer = Color(0xFFF7DFDC)
private val LightOnErrorContainer = Color(0xFF410E0B)

// Forest Sage Green + Deep Warm Obsidian Dark Palette
private val SageDarkPrimary = Color(0xFF86C1A0)
private val SageDarkOnPrimary = Color(0xFF102B1C)
private val SageDarkPrimaryContainer = Color(0xFF214231)
private val SageDarkOnPrimaryContainer = Color(0xFFD1EADB)

private val SageDarkSecondary = Color(0xFFA5B9AC)
private val SageDarkOnSecondary = Color(0xFF1C2A22)
private val SageDarkSecondaryContainer = Color(0xFF2E3D34)
private val SageDarkOnSecondaryContainer = Color(0xFFDCE9E0)

private val SageDarkTertiary = Color(0xFF9AC2B7)
private val SageDarkOnTertiary = Color(0xFF152C26)
private val SageDarkTertiaryContainer = Color(0xFF25423B)
private val SageDarkOnTertiaryContainer = Color(0xFFD2EBE4)

private val ObsidianDarkBackground = Color(0xFF131513)
private val ObsidianDarkSurface = Color(0xFF131513)
private val ObsidianDarkSurfaceLowest = Color(0xFF0E100E)
private val ObsidianDarkSurfaceLow = Color(0xFF1B1E1B)
private val ObsidianDarkSurfaceContainer = Color(0xFF222622)
private val ObsidianDarkSurfaceHigh = Color(0xFF2A2F2A)
private val ObsidianDarkSurfaceHighest = Color(0xFF323832)
private val ObsidianDarkSurfaceVariant = Color(0xFF252A25)
private val ObsidianDarkOnSurface = Color(0xFFE8EAE6)
private val ObsidianDarkOnSurfaceVariant = Color(0xFFA3ACA5)
private val ObsidianDarkOutline = Color(0xFF6E7871)
private val ObsidianDarkOutlineVariant = Color(0xFF313732)

private val DarkError = Color(0xFFF2A7A0)
private val DarkOnError = Color(0xFF57140F)
private val DarkErrorContainer = Color(0xFF7A241D)
private val DarkOnErrorContainer = Color(0xFFFADCD9)

val ClipQLightColorScheme = lightColorScheme(
    primary = SageLightPrimary,
    onPrimary = SageLightOnPrimary,
    primaryContainer = SageLightPrimaryContainer,
    onPrimaryContainer = SageLightOnPrimaryContainer,
    secondary = SageLightSecondary,
    onSecondary = SageLightOnSecondary,
    secondaryContainer = SageLightSecondaryContainer,
    onSecondaryContainer = SageLightOnSecondaryContainer,
    tertiary = SageLightTertiary,
    onTertiary = SageLightOnTertiary,
    tertiaryContainer = SageLightTertiaryContainer,
    onTertiaryContainer = SageLightOnTertiaryContainer,
    background = StoneLightBackground,
    onBackground = StoneLightOnSurface,
    surface = StoneLightSurface,
    onSurface = StoneLightOnSurface,
    surfaceVariant = StoneLightSurfaceVariant,
    onSurfaceVariant = StoneLightOnSurfaceVariant,
    surfaceContainerLowest = StoneLightSurfaceLowest,
    surfaceContainerLow = StoneLightSurfaceLow,
    surfaceContainer = StoneLightSurfaceContainer,
    surfaceContainerHigh = StoneLightSurfaceHigh,
    surfaceContainerHighest = StoneLightSurfaceHighest,
    outline = StoneLightOutline,
    outlineVariant = StoneLightOutlineVariant,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

val ClipQDarkColorScheme = darkColorScheme(
    primary = SageDarkPrimary,
    onPrimary = SageDarkOnPrimary,
    primaryContainer = SageDarkPrimaryContainer,
    onPrimaryContainer = SageDarkOnPrimaryContainer,
    secondary = SageDarkSecondary,
    onSecondary = SageDarkOnSecondary,
    secondaryContainer = SageDarkSecondaryContainer,
    onSecondaryContainer = SageDarkOnSecondaryContainer,
    tertiary = SageDarkTertiary,
    onTertiary = SageDarkOnTertiary,
    tertiaryContainer = SageDarkTertiaryContainer,
    onTertiaryContainer = SageDarkOnTertiaryContainer,
    background = ObsidianDarkBackground,
    onBackground = ObsidianDarkOnSurface,
    surface = ObsidianDarkSurface,
    onSurface = ObsidianDarkOnSurface,
    surfaceVariant = ObsidianDarkSurfaceVariant,
    onSurfaceVariant = ObsidianDarkOnSurfaceVariant,
    surfaceContainerLowest = ObsidianDarkSurfaceLowest,
    surfaceContainerLow = ObsidianDarkSurfaceLow,
    surfaceContainer = ObsidianDarkSurfaceContainer,
    surfaceContainerHigh = ObsidianDarkSurfaceHigh,
    surfaceContainerHighest = ObsidianDarkSurfaceHighest,
    outline = ObsidianDarkOutline,
    outlineVariant = ObsidianDarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)
