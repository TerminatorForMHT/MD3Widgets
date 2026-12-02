package com.nook.widgets.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.nook.widgets.design.SilhouetteKind
import com.nook.widgets.design.TypeRole

internal fun Color.provider(): ColorProvider = ColorProvider(this)

internal fun TypeRole.glanceStyle(
    color: ColorProvider,
    emphasized: Boolean = false,
    fontFamily: FontFamily = FontFamily.SansSerif,
): TextStyle = TextStyle(
    color = color,
    fontSize = value.sp,
    fontWeight = glanceWeight(if (emphasized) emphasizedWeight() else weight),
    fontFamily = fontFamily,
)

private fun glanceWeight(weight: Int): FontWeight = when {
    weight >= 700 -> FontWeight.Bold
    weight >= 500 -> FontWeight.Medium
    else -> FontWeight.Normal
}

/** Safe-area inset: the largest of the size-based margin and the silhouette's own inset. */
fun contentInset(silhouette: SilhouetteKind, size: DpSize): Dp {
    val min = minOf(size.width, size.height)
    val base = when {
        min <= 110.dp -> 8.dp
        min <= 190.dp -> 16.dp
        min <= 280.dp -> 20.dp
        else -> 24.dp
    }
    val safe = when (silhouette) {
        SilhouetteKind.FLOWER_13, SilhouetteKind.FLOWER_11, SilhouetteKind.FLOWER_10 -> min * 0.13f
        SilhouetteKind.BLOB -> min * 0.11f
        SilhouetteKind.PILL -> 20.dp
        SilhouetteKind.SQUIRCLE -> 16.dp
    }
    return if (safe > base) safe else base
}

/** Compact / standard / detailed degrade by content, never by shrinking below the type scale. */
fun isCompact(size: DpSize): Boolean = minOf(size.width, size.height) < 190.dp
fun isLarge(size: DpSize): Boolean = minOf(size.width, size.height) >= 280.dp

@Composable
fun WidgetIcon(
    res: Int,
    tint: Color,
    size: Dp,
    contentDescription: String? = null,
) {
    Image(
        provider = ImageProvider(res),
        contentDescription = contentDescription,
        modifier = GlanceModifier.size(size),
        colorFilter = ColorFilter.tint(tint.provider()),
    )
}

/**
 * The single container layer: an expressive silhouette or the system squircle.
 * Content sits inside the silhouette's safe area; nothing is nested in a second card.
 */
@Composable
fun NookCard(
    theme: WidgetTheme,
    size: DpSize,
    modifier: GlanceModifier = GlanceModifier,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable () -> Unit,
) {
    val inset = contentInset(theme.silhouette, size)
    Box(modifier = modifier.fillMaxSize()) {
        if (theme.silhouette == SilhouetteKind.SQUIRCLE) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(theme.cardColor.provider())
                    .cornerRadius(theme.cornerRadius.dp)
            ) {}
        } else {
            Image(
                provider = ImageProvider(theme.silhouette.drawableRes),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
                colorFilter = ColorFilter.tint(theme.cardColor.provider()),
            )
        }
        Box(
            modifier = GlanceModifier.fillMaxSize().padding(inset),
            contentAlignment = contentAlignment,
        ) {
            content()
        }
    }
}
