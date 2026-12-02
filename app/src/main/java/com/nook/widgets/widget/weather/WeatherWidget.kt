package com.nook.widgets.widget.weather

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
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
import com.nook.widgets.data.City
import com.nook.widgets.data.NookStore
import com.nook.widgets.data.StoreKeys
import com.nook.widgets.data.WeatherRepository
import com.nook.widgets.data.WeatherSnapshot
import com.nook.widgets.data.WeatherSourceId
import com.nook.widgets.data.nookDataStore
import com.nook.widgets.design.SilhouetteKind
import com.nook.widgets.design.TypeRole
import com.nook.widgets.widget.NookCard
import com.nook.widgets.widget.WidgetIcon
import com.nook.widgets.widget.WidgetTheme
import com.nook.widgets.widget.glanceStyle
import com.nook.widgets.widget.isLarge
import com.nook.widgets.widget.provider
import com.nook.widgets.widget.resolveTheme
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WeatherWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val config = NookStore.widgetConfig(context, appWidgetId)
        val theme = resolveTheme(context, config, SilhouetteKind.BLOB)
        val cities = City.listFromJson(
            context.nookDataStore.data.first()[StoreKeys.CITIES]
        )
        val city = cities.firstOrNull { it.id == config.cityId }
        val snapshot = city?.let { WeatherRepository.cachedFor(context, it.id) }

        provideContent {
            WeatherContent(context, theme, city, snapshot)
        }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        NookStore.clearWidget(context, GlanceAppWidgetManager(context).getAppWidgetId(glanceId))
    }
}

@Composable
private fun WeatherContent(
    context: Context,
    theme: WidgetTheme,
    city: City?,
    snapshot: WeatherSnapshot?,
) {
    val size = LocalSize.current
    val wide = size.width > size.height * 1.4f
    val large = isLarge(size)

    val configure = actionStartActivity(configIntent(context))

    NookCard(theme = theme, size = size) {
        when {
            city == null -> EmptyWeather(configure, theme)
            snapshot == null -> Column(
                modifier = GlanceModifier.fillMaxSize().clickable(actionRunCallback<RefreshWeatherAction>()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = city.name,
                    style = TypeRole.LabelLarge.glanceStyle(color = theme.onSurfaceVariant.provider()),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = "轻点获取天气",
                    style = TypeRole.TitleMedium.glanceStyle(color = theme.onSurface.provider(), emphasized = true),
                    maxLines = 1,
                )
            }
            large -> WeatherLarge(theme, city, snapshot, configure)
            wide -> WeatherWide(theme, city, snapshot, configure)
            else -> WeatherSquare(theme, city, snapshot, configure)
        }
    }
}

@Composable
private fun EmptyWeather(configure: androidx.glance.action.Action, theme: WidgetTheme) {
    Column(
        modifier = GlanceModifier.fillMaxSize().clickable(configure),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "选择城市",
            style = TypeRole.TitleMedium.glanceStyle(color = theme.onSurface.provider(), emphasized = true),
            maxLines = 1,
        )
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = "天气组件需要先配置",
            style = TypeRole.LabelMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
            maxLines = 2,
        )
    }
}

@Composable
private fun WeatherSquare(
    theme: WidgetTheme,
    city: City,
    snapshot: WeatherSnapshot,
    configure: androidx.glance.action.Action,
) {
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .clickable(actionRunCallback<RefreshWeatherAction>()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = city.name,
            style = TypeRole.LabelMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
            maxLines = 1,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            WidgetIcon(snapshot.sky.icon.res, theme.onSurface, 22.dp)
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = "${snapshot.tempC}°",
                style = TypeRole.DisplayMedium.glanceStyle(color = theme.onSurface.provider(), emphasized = true),
                maxLines = 1,
            )
        }
        Text(
            text = "${snapshot.sky.label} · ${snapshot.highC}° / ${snapshot.lowC}°",
            style = TypeRole.BodyMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
            maxLines = 1,
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = WeatherRepository.ageLabel(snapshot.fetchedAt),
            style = TypeRole.LabelSmall.glanceStyle(color = theme.outline.provider()),
            maxLines = 1,
        )
    }
}

@Composable
private fun WeatherWide(
    theme: WidgetTheme,
    city: City,
    snapshot: WeatherSnapshot,
    configure: androidx.glance.action.Action,
) {
    Row(
        modifier = GlanceModifier.fillMaxSize().clickable(actionRunCallback<RefreshWeatherAction>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight(),
            horizontalAlignment = Alignment.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = city.name,
                style = TypeRole.LabelMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                maxLines = 1,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${snapshot.tempC}°",
                    style = TypeRole.DisplayMedium.glanceStyle(color = theme.onSurface.provider(), emphasized = true),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.width(4.dp))
                WidgetIcon(snapshot.sky.icon.res, theme.accent, 24.dp)
            }
            Text(
                text = "${snapshot.sky.label} · ${snapshot.highC}° / ${snapshot.lowC}°",
                style = TypeRole.LabelMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                maxLines = 1,
            )
        }
        Spacer(GlanceModifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            snapshot.hours.take(3).forEach { hour ->
                Column(
                    modifier = GlanceModifier.width(44.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = SimpleDateFormat("HH", Locale.getDefault()).format(Date(hour.epochSeconds * 1000)),
                        style = TypeRole.LabelSmall.glanceStyle(color = theme.onSurfaceVariant.provider()),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    WidgetIcon(hour.sky.icon.res, theme.onSurface, 18.dp)
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = "${hour.tempC}°",
                        style = TypeRole.LabelMedium.glanceStyle(color = theme.onSurface.provider()),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherLarge(
    theme: WidgetTheme,
    city: City,
    snapshot: WeatherSnapshot,
    configure: androidx.glance.action.Action,
) {
    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = city.name,
                    style = TypeRole.TitleMedium.glanceStyle(color = theme.onSurface.provider()),
                    maxLines = 1,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${snapshot.tempC}°",
                        style = TypeRole.DisplayLarge.glanceStyle(color = theme.onSurface.provider(), emphasized = true),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.width(6.dp))
                    WidgetIcon(snapshot.sky.icon.res, theme.accent, 32.dp)
                }
                Text(
                    text = "${snapshot.sky.label} · 最高 ${snapshot.highC}° 最低 ${snapshot.lowC}°",
                    style = TypeRole.BodyMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                    maxLines = 1,
                )
            }
        }
        Spacer(GlanceModifier.height(8.dp))
        snapshot.days.take(
            when (theme.density) {
                com.nook.widgets.design.Density.COMPACT -> 2
                com.nook.widgets.design.Density.DETAILED -> 5
                else -> 4
            }
        ).forEach { day ->
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = SimpleDateFormat("EEE", Locale.getDefault()).format(Date(day.epochSeconds * 1000)),
                    style = TypeRole.BodyMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight(),
                )
                WidgetIcon(day.sky.icon.res, theme.onSurface, 16.dp)
                Spacer(GlanceModifier.width(10.dp))
                Text(
                    text = "${day.highC}°",
                    style = TypeRole.BodyMedium.glanceStyle(color = theme.onSurface.provider(), emphasized = true),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = "${day.lowC}°",
                    style = TypeRole.BodyMedium.glanceStyle(color = theme.onSurfaceVariant.provider()),
                    maxLines = 1,
                )
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        Text(
            text = "${WeatherSourceId.label(snapshot.sourceId)} · 湿度 ${snapshot.humidity}% · " +
                WeatherRepository.ageLabel(snapshot.fetchedAt),
            style = TypeRole.LabelSmall.glanceStyle(color = theme.outline.provider()),
            maxLines = 1,
            modifier = GlanceModifier.clickable(configure),
        )
    }
}

private fun configIntent(context: Context) = android.content.Intent(context, com.nook.widgets.config.WidgetConfigActivity::class.java)
    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)

class RefreshWeatherAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        val config = NookStore.widgetConfig(context, appWidgetId)
        val cities = City.listFromJson(
            context.nookDataStore.data.first()[StoreKeys.CITIES]
        )
        val city = cities.firstOrNull { it.id == config.cityId } ?: return
        WeatherRepository.refresh(context, city)
        WeatherWidget().update(context, glanceId)
    }
}

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherWidget()
}
