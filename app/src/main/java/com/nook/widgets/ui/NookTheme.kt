package com.nook.widgets.ui

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.nook.widgets.design.AppThemeMode
import com.nook.widgets.design.ColorMode
import com.nook.widgets.design.NookColors
import com.nook.widgets.design.NookPalettes
import com.nook.widgets.design.TypeRole

fun NookColors.toColorScheme() = if (isDark) {
    darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = surface,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceContainerHigh,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = outline,
        outlineVariant = outlineVariant,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
    )
} else {
    lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = surface,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceContainerHigh,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = outline,
        outlineVariant = outlineVariant,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
    )
}

fun nookTypography(): Typography {
    fun style(role: TypeRole, emphasized: Boolean = false): TextStyle = TextStyle(
        fontSize = role.value.sp,
        lineHeight = role.lineHeight.sp,
        fontWeight = androidx.compose.ui.text.font.FontWeight(
            if (emphasized) role.emphasizedWeight() else role.weight
        ),
        letterSpacing = (if (emphasized) -0.2f else 0f).sp,
    )
    return Typography(
        displayLarge = style(TypeRole.DisplayLarge, true),
        displayMedium = style(TypeRole.DisplayMedium, true),
        displaySmall = style(TypeRole.DisplaySmall, true),
        headlineLarge = style(TypeRole.HeadlineLarge),
        headlineMedium = style(TypeRole.HeadlineMedium),
        headlineSmall = style(TypeRole.HeadlineSmall),
        titleLarge = style(TypeRole.TitleLarge),
        titleMedium = style(TypeRole.TitleMedium),
        titleSmall = style(TypeRole.TitleSmall),
        bodyLarge = style(TypeRole.BodyLarge),
        bodyMedium = style(TypeRole.BodyMedium),
        bodySmall = style(TypeRole.BodySmall),
        labelLarge = style(TypeRole.LabelLarge),
        labelMedium = style(TypeRole.LabelMedium),
        labelSmall = style(TypeRole.LabelSmall),
    )
}

@Composable
fun NookAppTheme(
    context: Context = LocalContext.current,
    colorMode: ColorMode = ColorMode.WALLPAPER,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val colors = NookPalettes.resolveApp(context, colorMode, themeMode)
    MaterialTheme(
        colorScheme = colors.toColorScheme(),
        typography = nookTypography(),
        content = content,
    )
}

@Composable
fun NookSurfaceCard(
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable () -> Unit,
) {
    androidx.compose.material3.Surface(
        color = color,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dpValue()),
        content = content,
    )
}

private fun Int.dpValue() = androidx.compose.ui.unit.Dp(this.toFloat())
