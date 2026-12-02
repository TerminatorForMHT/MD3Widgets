package com.nook.widgets.config

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.datastore.preferences.core.edit
import com.nook.widgets.data.City
import com.nook.widgets.data.Feed
import com.nook.widgets.data.GlobalConfig
import com.nook.widgets.data.NewsRepository
import com.nook.widgets.data.NookStore
import com.nook.widgets.data.StoreKeys
import com.nook.widgets.data.nookDataStore
import com.nook.widgets.design.Density
import com.nook.widgets.design.SilhouetteKind
import com.nook.widgets.design.SurfaceStyle
import com.nook.widgets.refresh.WidgetRefresh
import com.nook.widgets.ui.NookAppTheme
import com.nook.widgets.ui.ScreenContent
import com.nook.widgets.ui.SectionCard
import com.nook.widgets.ui.SilhouetteCanvas
import com.nook.widgets.widget.agenda.AgendaWidget
import com.nook.widgets.widget.alarm.AlarmWidget
import com.nook.widgets.widget.battery.BatteryWidget
import com.nook.widgets.widget.clock.ClockWidget
import com.nook.widgets.widget.media.MediaWidget
import com.nook.widgets.widget.news.NewsWidget
import com.nook.widgets.widget.weather.WeatherWidget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class WidgetKind(val label: String, val defaultSilhouette: SilhouetteKind) {
    CLOCK("指针时钟", SilhouetteKind.FLOWER_13),
    ALARM("闹钟", SilhouetteKind.FLOWER_11),
    WEATHER("天气", SilhouetteKind.BLOB),
    MEDIA("媒体", SilhouetteKind.BLOB),
    AGENDA("日程", SilhouetteKind.BLOB),
    NEWS("新闻流", SilhouetteKind.PILL),
    BATTERY("电池", SilhouetteKind.FLOWER_10);

    val expressiveOptions: List<SilhouetteKind>
        get() = when (this) {
            CLOCK -> listOf(SilhouetteKind.FLOWER_13, SilhouetteKind.BLOB, SilhouetteKind.SQUIRCLE)
            ALARM -> listOf(SilhouetteKind.FLOWER_11, SilhouetteKind.PILL, SilhouetteKind.SQUIRCLE)
            BATTERY -> listOf(SilhouetteKind.FLOWER_10, SilhouetteKind.BLOB, SilhouetteKind.SQUIRCLE)
            else -> listOf(SilhouetteKind.BLOB, SilhouetteKind.PILL, SilhouetteKind.FLOWER_11, SilhouetteKind.SQUIRCLE)
        }

    fun glanceWidget(): GlanceAppWidget = when (this) {
        CLOCK -> ClockWidget()
        ALARM -> AlarmWidget()
        WEATHER -> WeatherWidget()
        MEDIA -> MediaWidget()
        AGENDA -> AgendaWidget()
        NEWS -> NewsWidget()
        BATTERY -> BatteryWidget()
    }

    companion object {
        fun fromProvider(className: String?): WidgetKind? {
            val name = className ?: return null
            return when {
                name.contains("ClockWidgetReceiver") -> CLOCK
                name.contains("AlarmWidgetReceiver") -> ALARM
                name.contains("WeatherWidgetReceiver") -> WEATHER
                name.contains("MediaWidgetReceiver") -> MEDIA
                name.contains("AgendaWidgetReceiver") -> AGENDA
                name.contains("NewsWidgetReceiver") -> NEWS
                name.contains("BatteryWidgetReceiver") -> BATTERY
                else -> null
            }
        }
    }
}

class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var kind: WidgetKind = WidgetKind.CLOCK

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val args = intent.extras
        kind = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val provider: ComponentName? = AppWidgetManager.getInstance(this)
                .getAppWidgetInfo(appWidgetId)?.provider
            WidgetKind.fromProvider(provider?.className) ?: WidgetKind.CLOCK
        } else {
            WidgetKind.fromProvider(args?.getString("provider")) ?: WidgetKind.CLOCK
        }

        setContent { ConfigScreen(this, appWidgetId, kind) }
    }
}

@Composable
private fun ConfigScreen(activity: ComponentActivity, appWidgetId: Int, kind: WidgetKind) {
    val context = activity
    val scope = rememberCoroutineScope()
    val global by NookStore.globalFlow(context).collectAsState(initial = GlobalConfig())

    var silhouette by remember { mutableStateOf(kind.defaultSilhouette) }
    var density by remember { mutableStateOf(Density.STANDARD) }
    var surfaceStyle by remember { mutableStateOf<SurfaceStyle?>(null) }
    var cityId by remember { mutableStateOf<String?>(null) }
    var feedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var cities by remember { mutableStateOf<List<City>>(emptyList()) }
    var feeds by remember { mutableStateOf<List<Feed>>(emptyList()) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        cities = City.listFromJson(context.nookDataStore.data.first()[StoreKeys.CITIES])
        feeds = NewsRepository.feeds(context)
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val stored = NookStore.widgetConfig(context, appWidgetId)
            SilhouetteKind.fromKey(stored.silhouette)?.let { silhouette = it }
            density = stored.density
            cityId = stored.cityId ?: cities.firstOrNull()?.id
            feedIds = stored.feedIds.toSet()
        } else {
            cityId = cities.firstOrNull()?.id
        }
    }

    NookAppTheme(
        context = context,
        colorMode = global.colorMode,
        themeMode = global.appThemeMode,
    ) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            ScreenContent {
                item {
                    Text(kind.label, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID)
                            "这里的改动会应用到所有组件实例"
                        else "为这个组件单独设置外观与数据",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    SectionCard("剪影") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            kind.expressiveOptions.chunked(2).forEach { options ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    options.forEach { option ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            FilterChip(
                                                selected = silhouette == option,
                                                onClick = { silhouette = option },
                                                label = { Text(shortName(option), maxLines = 1) },
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            SilhouetteCanvas(
                                                silhouette = option,
                                                color = if (silhouette == option) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant,
                                                modifier = Modifier.size(32.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "形状只表达风格，不改变信息布局。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item {
                    SectionCard("内容密度") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Density.entries.forEach { option ->
                                FilterChip(
                                    selected = density == option,
                                    onClick = { density = option },
                                    label = {
                                        Text(
                                            when (option) {
                                                Density.COMPACT -> "简洁"
                                                Density.STANDARD -> "标准"
                                                Density.DETAILED -> "详细"
                                            }
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
                item {
                    SectionCard("组件表面") {
                        Text(
                            "底色跟随系统壁纸色调，与桌面图标一致。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SurfaceStyle.entries.forEach { option ->
                                FilterChip(
                                    selected = (surfaceStyle ?: global.surfaceStyle) == option,
                                    onClick = { surfaceStyle = option },
                                    label = {
                                        Text(
                                            when (option) {
                                                SurfaceStyle.LIGHT -> "浅色"
                                                SurfaceStyle.DARK -> "深色"
                                                SurfaceStyle.TRANSLUCENT -> "半透明"
                                            }
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
                if (kind == WidgetKind.WEATHER) {
                    item {
                        SectionCard("城市") {
                            if (cities.isEmpty()) {
                                Text(
                                    "先在应用中添加城市",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            cities.forEach { city ->
                                FilterChip(
                                    selected = cityId == city.id,
                                    onClick = { cityId = city.id },
                                    label = { Text(city.label, maxLines = 1) },
                                    modifier = Modifier.padding(vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
                if (kind == WidgetKind.NEWS) {
                    item {
                        SectionCard("订阅源") {
                            if (feeds.isEmpty()) {
                                Text(
                                    "先在应用中添加订阅",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            feeds.forEach { feed ->
                                FilterChip(
                                    selected = feed.id in feedIds,
                                    onClick = {
                                        feedIds = if (feed.id in feedIds) feedIds - feed.id else feedIds + feed.id
                                    },
                                    label = { Text(feed.title, maxLines = 1) },
                                    modifier = Modifier.padding(vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = {
                            activity.finish()
                        }) { Text("取消") }
                        Button(onClick = {
                            scope.launch {
                                save(context, appWidgetId, kind, silhouette, density, cityId, feedIds, surfaceStyle)
                                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                                    val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
                                    runCatching { kind.glanceWidget().update(context, glanceId) }
                                    activity.setResult(
                                        android.app.Activity.RESULT_OK,
                                        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                                    )
                                }
                                activity.finish()
                            }
                        }) { Text("保存") }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "保存后会立即刷新一次组件。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private fun shortName(kind: SilhouetteKind): String = when (kind) {
    SilhouetteKind.FLOWER_13 -> "13 瓣"
    SilhouetteKind.FLOWER_11 -> "11 瓣"
    SilhouetteKind.FLOWER_10 -> "10 瓣"
    SilhouetteKind.BLOB -> "有机"
    SilhouetteKind.PILL -> "胶囊"
    SilhouetteKind.SQUIRCLE -> "系统"
}

private suspend fun save(
    context: Context,
    appWidgetId: Int,
    kind: WidgetKind,
    silhouette: SilhouetteKind,
    density: Density,
    cityId: String?,
    feedIds: Set<String>,
    surfaceStyle: SurfaceStyle?,
) {
    if (surfaceStyle != null) {
        NookStore.updateGlobal(context) { it.copy(surfaceStyle = surfaceStyle) }
    }
    if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
        NookStore.setWidgetAppearance(context, appWidgetId, silhouette.name, density)
        if (kind == WidgetKind.WEATHER) NookStore.setWidgetCity(context, appWidgetId, cityId)
        if (kind == WidgetKind.NEWS) NookStore.setWidgetFeeds(context, appWidgetId, feedIds.toList())
        WidgetRefresh.updateAll(context)
    } else {
        NookStore.updateGlobal(context) { it }
        WidgetRefresh.updateAll(context)
    }
}
