package com.nook.widgets.design

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color

enum class ColorMode { WALLPAPER, BRAND }

enum class AppThemeMode { SYSTEM, LIGHT, DARK }

enum class SurfaceStyle { LIGHT, DARK, TRANSLUCENT }

enum class ContainerForm { EXPRESSIVE, SYSTEM }

enum class SilhouetteKind {
    FLOWER_13, FLOWER_11, FLOWER_10, BLOB, PILL, SQUIRCLE;

    val isExpressive: Boolean get() = this != SQUIRCLE

    companion object {
        fun fromKey(key: String?): SilhouetteKind? = entries.firstOrNull { it.name == key }
        fun expressiveFor(key: String?): SilhouetteKind? =
            fromKey(key)?.takeIf { it.isExpressive }
    }
}

enum class Density { COMPACT, STANDARD, DETAILED }

/** Material Design 3 color roles resolved for one surface mode. */
data class NookColors(
    val isDark: Boolean,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val surface: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val outline: Color,
    val outlineVariant: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
)

object NookPalettes {

    private fun c(hex: Long) = Color(0xFF000000L or hex)

    val brandLight = NookColors(
        isDark = false,
        primary = c(0x43557F),
        onPrimary = c(0xFFFFFF),
        primaryContainer = c(0xD8E2FF),
        onPrimaryContainer = c(0x14274F),
        secondary = c(0x5C5F70),
        onSecondary = c(0xFFFFFF),
        secondaryContainer = c(0xE0E1F0),
        onSecondaryContainer = c(0x191B27),
        tertiary = c(0x8A4C63),
        onTertiary = c(0xFFFFFF),
        tertiaryContainer = c(0xFFD8E4),
        onTertiaryContainer = c(0x3B071C),
        surface = c(0xF8F9FD),
        onSurface = c(0x1A1B21),
        onSurfaceVariant = c(0x5F6472),
        surfaceContainerLowest = c(0xFFFFFF),
        surfaceContainerLow = c(0xF4F5FB),
        surfaceContainer = c(0xEFEDF4),
        surfaceContainerHigh = c(0xE9E7EF),
        surfaceContainerHighest = c(0xE3E1EA),
        outline = c(0x7A7D8A),
        outlineVariant = c(0xC5C6D0),
        error = c(0xBA1A1A),
        onError = c(0xFFFFFF),
        errorContainer = c(0xFFDAD6),
        onErrorContainer = c(0x410002),
    )

    val brandDark = NookColors(
        isDark = true,
        primary = c(0xB4C5FF),
        onPrimary = c(0x12274F),
        primaryContainer = c(0x2B3E66),
        onPrimaryContainer = c(0xD8E2FF),
        secondary = c(0xC4C6D8),
        onSecondary = c(0x2E303F),
        secondaryContainer = c(0x444754),
        onSecondaryContainer = c(0xE0E1F0),
        tertiary = c(0xFFB1C8),
        onTertiary = c(0x541D31),
        tertiaryContainer = c(0x6E3B4D),
        onTertiaryContainer = c(0xFFD8E4),
        surface = c(0x121318),
        onSurface = c(0xE3E1E9),
        onSurfaceVariant = c(0xC3C6D4),
        surfaceContainerLowest = c(0x0C0D11),
        surfaceContainerLow = c(0x17181E),
        surfaceContainer = c(0x1E1F25),
        surfaceContainerHigh = c(0x25262C),
        surfaceContainerHighest = c(0x2B2C33),
        outline = c(0x8E9099),
        outlineVariant = c(0x45474F),
        error = c(0xFFB4AB),
        onError = c(0x690005),
        errorContainer = c(0x93000A),
        onErrorContainer = c(0xFFDAD6),
    )

    /** Wallpaper palette from the platform's Material You generator (Android 12+). */
    fun dynamic(context: Context, dark: Boolean): NookColors {
        val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return NookColors(
            isDark = dark,
            primary = scheme.primary,
            onPrimary = scheme.onPrimary,
            primaryContainer = scheme.primaryContainer,
            onPrimaryContainer = scheme.onPrimaryContainer,
            secondary = scheme.secondary,
            onSecondary = scheme.onSecondary,
            secondaryContainer = scheme.secondaryContainer,
            onSecondaryContainer = scheme.onSecondaryContainer,
            tertiary = scheme.tertiary,
            onTertiary = scheme.onTertiary,
            tertiaryContainer = scheme.tertiaryContainer,
            onTertiaryContainer = scheme.onTertiaryContainer,
            surface = scheme.surface,
            onSurface = scheme.onSurface,
            onSurfaceVariant = scheme.onSurfaceVariant,
            surfaceContainerLowest = scheme.surfaceContainerLowest,
            surfaceContainerLow = scheme.surfaceContainerLow,
            surfaceContainer = scheme.surfaceContainer,
            surfaceContainerHigh = scheme.surfaceContainerHigh,
            surfaceContainerHighest = scheme.surfaceContainerHighest,
            outline = scheme.outline,
            outlineVariant = scheme.outlineVariant,
            error = scheme.error,
            onError = scheme.onError,
            errorContainer = scheme.errorContainer,
            onErrorContainer = scheme.onErrorContainer,
        )
    }

    fun systemIsDark(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    /**
     * Resolves the scheme for a widget/app surface.
     * Surface style is decoupled from the system theme; translucent follows the system.
     */
    fun resolve(context: Context, mode: ColorMode, style: SurfaceStyle): NookColors {
        val systemDark = systemIsDark(context)
        val dark = when (style) {
            SurfaceStyle.LIGHT -> false
            SurfaceStyle.DARK -> true
            SurfaceStyle.TRANSLUCENT -> systemDark
        }
        return if (mode == ColorMode.WALLPAPER && Build.VERSION.SDK_INT >= 31) {
            dynamic(context, dark)
        } else {
            if (dark) brandDark else brandLight
        }
    }

    /** 应用明暗只由主题模式决定，与桌面组件表面无关。 */
    fun resolveApp(context: Context, mode: ColorMode, themeMode: AppThemeMode): NookColors {
        val dark = when (themeMode) {
            AppThemeMode.SYSTEM -> systemIsDark(context)
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
        }
        return if (mode == ColorMode.WALLPAPER && Build.VERSION.SDK_INT >= 31) {
            dynamic(context, dark)
        } else {
            if (dark) brandDark else brandLight
        }
    }

    /**
     * 组件卡片底色：浅色/深色都用系统主色容器，和桌面图标同一套壁纸色调；
     * 半透明保持中性表面，让壁纸透出来。
     */
    fun cardSurface(colors: NookColors, style: SurfaceStyle): Color = when (style) {
        SurfaceStyle.LIGHT, SurfaceStyle.DARK -> colors.primaryContainer
        SurfaceStyle.TRANSLUCENT -> colors.surfaceContainerLow.copy(alpha = 0.88f)
    }
}
