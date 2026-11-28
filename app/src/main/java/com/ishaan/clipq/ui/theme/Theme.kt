package com.ishaan.clipq.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ishaan.clipq.data.models.AppearanceMode

val ClipQShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun isDarkThemeForMode(appearanceMode: AppearanceMode): Boolean {
    return when (appearanceMode) {
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
    }
}

@Composable
fun resolveClipQColorScheme(
    appearanceMode: AppearanceMode,
    dynamicColorEnabled: Boolean
): ColorScheme {
    val darkTheme = isDarkThemeForMode(appearanceMode)
    val context = LocalContext.current
    return if (dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (darkTheme) ClipQDarkColorScheme else ClipQLightColorScheme
    }
}

@Composable
fun ClipQTheme(
    appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    dynamicColorEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = resolveClipQColorScheme(
        appearanceMode = appearanceMode,
        dynamicColorEnabled = dynamicColorEnabled
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ClipQTypography,
        shapes = ClipQShapes,
        content = content
    )
}

/**
 * Explicit theme-locked TextField colors guaranteeing identical container surfaces across
 * focused, unfocused, disabled, and error states so the editor never flashes white on focus.
 */
@Composable
fun clipQTextFieldColors(
    colorScheme: ColorScheme = MaterialTheme.colorScheme
): TextFieldColors {
    val stableContainer = colorScheme.surfaceContainerLow
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = stableContainer,
        unfocusedContainerColor = stableContainer,
        disabledContainerColor = stableContainer.copy(alpha = 0.65f),
        errorContainerColor = stableContainer,
        focusedTextColor = colorScheme.onSurface,
        unfocusedTextColor = colorScheme.onSurface,
        disabledTextColor = colorScheme.onSurface.copy(alpha = 0.55f),
        errorTextColor = colorScheme.onSurface,
        cursorColor = colorScheme.primary,
        errorCursorColor = colorScheme.error,
        focusedBorderColor = colorScheme.primary,
        unfocusedBorderColor = colorScheme.outlineVariant,
        disabledBorderColor = colorScheme.outlineVariant.copy(alpha = 0.5f),
        errorBorderColor = colorScheme.error,
        focusedLabelColor = colorScheme.primary,
        unfocusedLabelColor = colorScheme.onSurfaceVariant,
        disabledLabelColor = colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        errorLabelColor = colorScheme.error,
        focusedPlaceholderColor = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        unfocusedPlaceholderColor = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        disabledPlaceholderColor = colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    )
}
