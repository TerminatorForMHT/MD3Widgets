package com.nook.widgets.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.nook.widgets.R
import com.nook.widgets.data.WidgetConfig
import com.nook.widgets.design.ContainerForm
import com.nook.widgets.design.Density
import com.nook.widgets.design.NookColors
import com.nook.widgets.design.NookPalettes
import com.nook.widgets.design.SilhouetteKind
import com.nook.widgets.design.SurfaceStyle

enum class WeatherIcon(val res: Int) {
    SUN(R.drawable.ic_sun),
    PARTLY(R.drawable.ic_partly),
    CLOUD(R.drawable.ic_cloud),
    RAIN(R.drawable.ic_rain),
    THUNDER(R.drawable.ic_thunder),
    SNOW(R.drawable.ic_snow),
    FOG(R.drawable.ic_fog),
}

val SilhouetteKind.drawableRes: Int
    get() = when (this) {
        SilhouetteKind.FLOWER_13 -> R.drawable.shape_flower13
        SilhouetteKind.FLOWER_11 -> R.drawable.shape_flower11
        SilhouetteKind.FLOWER_10 -> R.drawable.shape_flower10
        SilhouetteKind.BLOB -> R.drawable.shape_blob
        SilhouetteKind.PILL -> R.drawable.shape_pill
        SilhouetteKind.SQUIRCLE -> R.drawable.shape_blob
    }

val SilhouetteKind.pathData: String
    get() = when (this) {
        SilhouetteKind.FLOWER_13 -> ShapePaths.FLOWER13
        SilhouetteKind.FLOWER_11 -> ShapePaths.FLOWER11
        SilhouetteKind.FLOWER_10 -> ShapePaths.FLOWER10
        SilhouetteKind.PILL -> ShapePaths.PILL
        else -> ShapePaths.BLOB
    }

/** Fully resolved look for one widget instance. */
data class WidgetTheme(
    val colors: NookColors,
    val surfaceStyle: SurfaceStyle,
    val form: ContainerForm,
    val silhouette: SilhouetteKind,
    val density: Density,
    val cardColor: Color,
) {
    /** 卡片是主色容器时，文字必须用容器配色，半透明才用中性表面文字。 */
    private val tintedCard: Boolean get() = surfaceStyle != SurfaceStyle.TRANSLUCENT

    val onSurface: Color
        get() = if (tintedCard) colors.onPrimaryContainer else colors.onSurface
    val onSurfaceVariant: Color
        get() = if (tintedCard) colors.onPrimaryContainer.copy(alpha = 0.75f) else colors.onSurfaceVariant
    val accent: Color get() = colors.primary
    val accentContainer: Color get() = colors.primaryContainer
    val onAccentContainer: Color get() = colors.onPrimaryContainer
    val tertiary: Color get() = colors.tertiary
    val tertiaryContainer: Color get() = colors.tertiaryContainer
    val onTertiaryContainer: Color get() = colors.onTertiaryContainer
    val error: Color get() = colors.error
    val outline: Color
        get() = if (tintedCard) colors.onPrimaryContainer.copy(alpha = 0.55f) else colors.outline
    /** 彩色卡片上的次级按钮用同色系淡层，避免和主色容器撞色。 */
    val secondaryContainer: Color
        get() = if (tintedCard) colors.onPrimaryContainer.copy(alpha = 0.12f) else colors.secondaryContainer
    val onSecondaryContainer: Color
        get() = if (tintedCard) colors.onPrimaryContainer else colors.onSecondaryContainer

    val isExpressive: Boolean get() = form == ContainerForm.EXPRESSIVE

    /** Squircle follows the M3 extra-large corner token; expressive shapes carry no radius. */
    val cornerRadius: Int get() = 28
}

fun resolveTheme(
    context: Context,
    config: WidgetConfig,
    defaultSilhouette: SilhouetteKind,
): WidgetTheme {
    val colors = NookPalettes.resolve(context, config.global.colorMode, config.global.surfaceStyle)
    val silhouette = SilhouetteKind.fromKey(config.silhouette) ?: defaultSilhouette
    return WidgetTheme(
        colors = colors,
        surfaceStyle = config.global.surfaceStyle,
        form = if (silhouette == SilhouetteKind.SQUIRCLE) ContainerForm.SYSTEM else ContainerForm.EXPRESSIVE,
        silhouette = silhouette,
        density = config.density,
        cardColor = NookPalettes.cardSurface(colors, config.global.surfaceStyle),
    )
}
