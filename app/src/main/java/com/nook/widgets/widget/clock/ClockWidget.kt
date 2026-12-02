package com.nook.widgets.widget.clock

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import com.nook.widgets.data.AlarmRepository
import com.nook.widgets.data.NextAlarm
import com.nook.widgets.data.NookStore
import com.nook.widgets.design.SilhouetteKind
import com.nook.widgets.widget.WidgetTheme
import com.nook.widgets.widget.resolveTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ClockWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val config = NookStore.widgetConfig(context, appWidgetId)
        val theme = resolveTheme(context, config, SilhouetteKind.FLOWER_13)
        val alarm = AlarmRepository.next(context)
        provideContent { ClockContent(context, theme, config.global.clockSeconds, alarm) }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        NookStore.clearWidget(context, GlanceAppWidgetManager(context).getAppWidgetId(glanceId))
    }
}

@Composable
private fun ClockContent(
    context: Context,
    theme: WidgetTheme,
    showSeconds: Boolean,
    alarm: NextAlarm,
) {
    val size = LocalSize.current
    val density = context.resources.displayMetrics.density
    val widthPx = (size.width.value * density).toInt()
    val heightPx = (size.height.value * density).toInt()
    val showNextAlarm = minOf(size.width, size.height) >= 240.dp && alarm.hasAlarm
    val dateLabel = SimpleDateFormat("EEE d", Locale.getDefault()).format(Date())

    val bitmap = ClockFaceRenderer.render(
        context = context,
        widthPx = widthPx,
        heightPx = heightPx,
        theme = theme,
        showSeconds = showSeconds,
        dateLabel = dateLabel,
        nextAlarm = if (showNextAlarm) "闹钟 ${alarm.timeText()}" else "",
    )

    Image(
        provider = ImageProvider(bitmap),
        contentDescription = "时钟 $dateLabel",
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity(AlarmRepository.openClockIntent(context))),
        contentScale = ContentScale.FillBounds,
    )
}

class ClockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockWidget()
}
