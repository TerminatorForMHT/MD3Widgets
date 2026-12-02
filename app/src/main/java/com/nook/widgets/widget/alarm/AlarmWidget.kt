package com.nook.widgets.widget.alarm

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
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.text.Text
import com.nook.widgets.data.AlarmRepository
import com.nook.widgets.data.NextAlarm
import com.nook.widgets.data.NookStore
import com.nook.widgets.design.SilhouetteKind
import com.nook.widgets.design.TypeRole
import com.nook.widgets.widget.NookCard
import com.nook.widgets.widget.WidgetTheme
import com.nook.widgets.widget.glanceStyle
import com.nook.widgets.widget.isCompact
import com.nook.widgets.widget.provider
import com.nook.widgets.widget.resolveTheme

class AlarmWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val config = NookStore.widgetConfig(context, appWidgetId)
        val theme = resolveTheme(context, config, SilhouetteKind.FLOWER_11)
        val alarm = AlarmRepository.next(context)
        provideContent { AlarmContent(context, theme, alarm) }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        NookStore.clearWidget(context, GlanceAppWidgetManager(context).getAppWidgetId(glanceId))
    }
}

@Composable
private fun AlarmContent(context: Context, theme: WidgetTheme, alarm: NextAlarm) {
    val size = LocalSize.current
    val wide = size.width > size.height * 1.4f
    val openClock = actionStartActivity(AlarmRepository.openClockIntent(context))
    val timeColor = if (alarm.hasAlarm) theme.onSurface else theme.onSurfaceVariant

    NookCard(theme = theme, size = size) {
        if (!wide) {
            Column(
                modifier = GlanceModifier.fillMaxSize().clickable(openClock),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = alarm.timeText(),
                    style = TypeRole.DisplayMedium.glanceStyle(color = timeColor.provider(), emphasized = alarm.hasAlarm),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = if (alarm.hasAlarm) alarm.dayText() else "点击打开时钟",
                    style = TypeRole.LabelLarge.glanceStyle(color = theme.onSurfaceVariant.provider()),
                    maxLines = 1,
                )
                if (alarm.hasAlarm) {
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = alarm.countdownText(),
                        style = TypeRole.LabelMedium.glanceStyle(color = theme.accent.provider()),
                        maxLines = 1,
                    )
                }
            }
        } else {
            Row(
                modifier = GlanceModifier.fillMaxSize().clickable(openClock),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = Alignment.Start,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = alarm.timeText(),
                        style = TypeRole.DisplayMedium.glanceStyle(color = timeColor.provider(), emphasized = alarm.hasAlarm),
                        maxLines = 1,
                    )
                    Text(
                        text = if (alarm.hasAlarm) alarm.dayText() else "未设置闹钟",
                        style = TypeRole.LabelLarge.glanceStyle(color = theme.onSurfaceVariant.provider()),
                        maxLines = 1,
                    )
                    if (alarm.hasAlarm) {
                        Text(
                            text = alarm.countdownText(),
                            style = TypeRole.LabelMedium.glanceStyle(color = theme.accent.provider()),
                            maxLines = 1,
                        )
                    }
                }
                Spacer(GlanceModifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "系统闹钟",
                        style = TypeRole.BodyMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = if (alarm.hasAlarm) "已开启 · 去调整" else "去设置",
                        style = TypeRole.LabelLarge.glanceStyle(
                            color = theme.onAccentContainer.provider(),
                            emphasized = true,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

class AlarmWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AlarmWidget()
}
