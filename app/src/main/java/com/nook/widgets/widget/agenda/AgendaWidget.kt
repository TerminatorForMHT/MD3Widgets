package com.nook.widgets.widget.agenda

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.text.Text
import com.nook.widgets.data.AgendaEvent
import com.nook.widgets.data.CalendarRepository
import com.nook.widgets.data.NookStore
import com.nook.widgets.design.SilhouetteKind
import com.nook.widgets.design.TypeRole
import com.nook.widgets.widget.NookCard
import com.nook.widgets.widget.WidgetTheme
import com.nook.widgets.widget.glanceStyle
import com.nook.widgets.widget.provider
import com.nook.widgets.widget.resolveTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AgendaWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val config = NookStore.widgetConfig(context, appWidgetId)
        val theme = resolveTheme(context, config, SilhouetteKind.BLOB)
        val granted = CalendarRepository.hasPermission(context)
        val events = if (granted) CalendarRepository.today(context) else emptyList()
        provideContent { AgendaContent(context, theme, granted, events) }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        NookStore.clearWidget(context, GlanceAppWidgetManager(context).getAppWidgetId(glanceId))
    }
}

@Composable
private fun AgendaContent(
    context: Context,
    theme: WidgetTheme,
    granted: Boolean,
    events: List<AgendaEvent>,
) {
    val size = LocalSize.current
    val wide = size.width > size.height * 1.4f
    val now = Calendar.getInstance()

    val openAgenda = actionStartActivity(CalendarRepository.agendaIntent())

    NookCard(theme = theme, size = size) {
        when {
            !granted -> Column(
                modifier = GlanceModifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "授予日历权限",
                    style = TypeRole.TitleMedium.glanceStyle(color = theme.onSurface.provider(), emphasized = true),
                    maxLines = 1,
                    modifier = GlanceModifier.clickableToApp(context),
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = "日程只在本机读取",
                    style = TypeRole.LabelMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                    maxLines = 1,
                )
            }

            events.isEmpty() -> Column(
                modifier = GlanceModifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = SimpleDateFormat("M 月 d 日", Locale.getDefault()).format(Date()),
                    style = TypeRole.TitleMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = "今天没有安排",
                    style = TypeRole.TitleLarge.glanceStyle(color = theme.onSurface.provider(), emphasized = true),
                    maxLines = 1,
                )
            }

            else -> Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = GlanceModifier.width(if (wide) 64.dp else 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = SimpleDateFormat("d", Locale.getDefault()).format(now.time),
                        style = TypeRole.DisplaySmall.glanceStyle(color = theme.accent.provider(), emphasized = true),
                        maxLines = 1,
                    )
                    Text(
                        text = SimpleDateFormat("EEE", Locale.getDefault()).format(now.time),
                        style = TypeRole.LabelMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                        maxLines = 1,
                    )
                }
                Spacer(GlanceModifier.width(12.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    val visible = if (wide) {
                        events.take(
                            when (theme.density) {
                                com.nook.widgets.design.Density.COMPACT -> 1
                                com.nook.widgets.design.Density.DETAILED -> 3
                                else -> 2
                            }
                        )
                    } else {
                        events.take(1)
                    }
                    visible.forEachIndexed { index, event ->
                        if (index > 0) Spacer(GlanceModifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (event.allDay) "全天" else
                                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(event.startMillis)),
                                style = TypeRole.LabelLarge.glanceStyle(
                                    color = if (index == 0) theme.accent.provider() else theme.onSurfaceVariant.provider(),
                                    emphasized = index == 0,
                                ),
                                maxLines = 1,
                            )
                            Spacer(GlanceModifier.width(8.dp))
                            Text(
                                text = event.title,
                                style = TypeRole.BodyMedium.glanceStyle(
                                    color = if (index == 0) theme.onSurface.provider() else theme.onSurfaceVariant.provider(),
                                ),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight(),
                            )
                        }
                    }
                    if (wide && events.size > 2) {
                        Spacer(GlanceModifier.height(4.dp))
                        Text(
                            text = "还有 ${events.size - 2} 项",
                            style = TypeRole.LabelSmall.glanceStyle(color = theme.outline.provider()),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun GlanceModifier.clickableToApp(context: Context): GlanceModifier =
    clickable(
        actionStartActivity(
            android.content.Intent(context, com.nook.widgets.MainActivity::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("request_permission", "calendar")
        )
    )

class AgendaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AgendaWidget()
}
