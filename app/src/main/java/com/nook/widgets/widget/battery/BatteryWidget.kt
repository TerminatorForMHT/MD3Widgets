package com.nook.widgets.widget.battery

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.width
import androidx.glance.layout.ContentScale
import androidx.glance.text.Text
import com.nook.widgets.R
import com.nook.widgets.data.BatteryRepository
import com.nook.widgets.data.BatteryState
import com.nook.widgets.data.NookStore
import com.nook.widgets.design.SilhouetteKind
import com.nook.widgets.design.TypeRole
import com.nook.widgets.widget.NookCard
import com.nook.widgets.widget.WidgetIcon
import com.nook.widgets.widget.WidgetTheme
import com.nook.widgets.widget.glanceStyle
import com.nook.widgets.widget.isCompact
import com.nook.widgets.widget.provider
import com.nook.widgets.widget.resolveTheme
import kotlin.math.min

class BatteryWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val config = NookStore.widgetConfig(context, appWidgetId)
        val theme = resolveTheme(context, config, SilhouetteKind.FLOWER_10)
        val state = BatteryRepository.read(context)
        provideContent { BatteryContent(context, theme, state) }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        NookStore.clearWidget(context, GlanceAppWidgetManager(context).getAppWidgetId(glanceId))
    }
}

@Composable
private fun BatteryContent(context: Context, theme: WidgetTheme, state: BatteryState) {
    val size = LocalSize.current
    val compact = isCompact(size) && size.width < size.height * 1.4f
    val ringColor = if (state.low) theme.error else theme.accent
    val density = context.resources.displayMetrics.density
    val widthPx = (size.width.value * density).toInt().coerceAtLeast(64)
    val heightPx = (size.height.value * density).toInt().coerceAtLeast(64)
    val bitmap = BatteryRingRenderer.render(
        widthPx = widthPx,
        heightPx = if (compact) heightPx else (heightPx * 0.72f).toInt(),
        percent = state.percent,
        charging = state.charging,
        ringColor = ringColor,
        trackColor = theme.colors.surfaceContainerHighest,
        textColor = theme.onSurface,
    )

    NookCard(theme = theme, size = size) {
        if (compact) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = "电量 ${state.percent}%",
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
        } else {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(bitmap),
                    contentDescription = "电量 ${state.percent}%",
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    contentScale = ContentScale.FillBounds,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WidgetIcon(
                        if (state.charging) R.drawable.ic_bolt else R.drawable.ic_battery,
                        if (state.low) theme.error else theme.onSurfaceVariant,
                        16.dp,
                    )
                    Spacer(GlanceModifier.width(4.dp))
                    Text(
                        text = BatteryRepository.chargingLabel(state),
                        style = TypeRole.LabelMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

object BatteryRingRenderer {

    private const val MAX_SIDE_PX = 460

    fun render(
        widthPx: Int,
        heightPx: Int,
        percent: Int,
        charging: Boolean,
        ringColor: Color,
        trackColor: Color,
        textColor: Color,
    ): Bitmap {
        val scale = min(1f, MAX_SIDE_PX.toFloat() / maxOf(widthPx, heightPx).toFloat())
        val width = (widthPx * scale).toInt().coerceAtLeast(32)
        val height = (heightPx * scale).toInt().coerceAtLeast(32)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val size = min(width, height).toFloat()
        val stroke = size * 0.06f
        val radius = (size - stroke) / 2f
        val cx = width / 2f
        val cy = height / 2f

        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = stroke
        }
        val bounds = RectF(cx - radius, cy - radius, cx + radius, cy + radius)

        ring.color = trackColor.toArgb()
        canvas.drawArc(bounds, 0f, 360f, false, ring)
        ring.color = ringColor.toArgb()
        canvas.drawArc(bounds, -90f, 360f * percent.coerceIn(0, 100) / 100f, false, ring)

        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            color = textColor.toArgb()
        }
        text.textSize = size * 0.24f
        val baseline = cy - (text.descent() + text.ascent()) / 2f
        canvas.drawText("$percent", cx, baseline, text)

        if (charging) {
            text.textSize = size * 0.10f
            canvas.drawText("充电中", cx, cy + size * 0.24f, text)
        }
        return bitmap
    }
}

class BatteryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BatteryWidget()
}
