package com.nook.widgets.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser
import androidx.compose.ui.graphics.asComposePath
import androidx.datastore.preferences.core.edit
import com.nook.widgets.R
import com.nook.widgets.data.Feed
import com.nook.widgets.data.City
import com.nook.widgets.data.GlobalConfig
import com.nook.widgets.data.NewsRepository
import com.nook.widgets.data.SecureKeys
import com.nook.widgets.data.StoreKeys
import com.nook.widgets.data.WeatherRepository
import com.nook.widgets.data.WeatherSourceId
import com.nook.widgets.data.nookDataStore
import com.nook.widgets.data.suggestedFeeds
import com.nook.widgets.design.AppThemeMode
import com.nook.widgets.design.ColorMode
import com.nook.widgets.design.NookPalettes
import com.nook.widgets.design.SilhouetteKind
import com.nook.widgets.design.SurfaceStyle
import com.nook.widgets.widget.ShapePaths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CatalogEntry(
    val title: String,
    val summary: String,
    val receiver: Class<*>,
    val silhouette: SilhouetteKind,
)

val widgetCatalog = listOf(
    CatalogEntry("指针时钟", "花形表盘，只留时间与日期", com.nook.widgets.widget.clock.ClockWidgetReceiver::class.java, SilhouetteKind.FLOWER_13),
    CatalogEntry("闹钟", "下一个系统闹钟与倒计时", com.nook.widgets.widget.alarm.AlarmWidgetReceiver::class.java, SilhouetteKind.FLOWER_11),
    CatalogEntry("天气", "温度、逐小时与多日预报", com.nook.widgets.widget.weather.WeatherWidgetReceiver::class.java, SilhouetteKind.BLOB),
    CatalogEntry("媒体", "任意 MediaSession 应用的播放控制", com.nook.widgets.widget.media.MediaWidgetReceiver::class.java, SilhouetteKind.BLOB),
    CatalogEntry("日程", "今日安排与下一事件", com.nook.widgets.widget.agenda.AgendaWidgetReceiver::class.java, SilhouetteKind.BLOB),
    CatalogEntry("新闻流", "RSS 标题与来源时间", com.nook.widgets.widget.news.NewsWidgetReceiver::class.java, SilhouetteKind.PILL),
    CatalogEntry("电池", "环形电量与充电状态", com.nook.widgets.widget.battery.BatteryWidgetReceiver::class.java, SilhouetteKind.FLOWER_10),
)

@Composable
fun SilhouetteCanvas(
    silhouette: SilhouetteKind,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val path = remember(silhouette) {
        PathParser.createPathFromPathData(silhouette.pathData()).asComposePath()
    }
    Canvas(modifier = modifier) {
        val sx = size.width / 100f
        val sy = size.height / 100f
        scale(sx, sy, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(path, color = color, style = Fill)
        }
    }
}

private fun SilhouetteKind.pathData(): String = when (this) {
    SilhouetteKind.FLOWER_13 -> ShapePaths.FLOWER13
    SilhouetteKind.FLOWER_11 -> ShapePaths.FLOWER11
    SilhouetteKind.FLOWER_10 -> ShapePaths.FLOWER10
    SilhouetteKind.PILL -> ShapePaths.PILL
    SilhouetteKind.BLOB, SilhouetteKind.SQUIRCLE -> ShapePaths.BLOB
}

@Composable
fun ScreenContent(content: LazyListScope.() -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
private fun SettingDescription(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun GalleryScreen(context: Context, onConfigure: (Class<*>) -> Unit) {
    ScreenContent {
        item {
            Text("一隅", style = MaterialTheme.typography.displaySmall)
            Text(
                "七种小组件，一套形状与配色。长按桌面组件可随时改形态。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
        }
        items(widgetCatalog) { entry ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        SilhouetteCanvas(
                            silhouette = entry.silhouette,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            entry.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Button(onClick = { requestPin(context, entry.receiver) }) { Text("添加") }
                        TextButton(onClick = { onConfigure(entry.receiver) }) { Text("配置") }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text(
                "提示：部分启动器需要长按桌面空白处从「小组件」列表拖入。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

fun requestPin(context: Context, receiver: Class<*>) {
    val manager = context.getSystemService(AppWidgetManager::class.java) ?: return
    if (!manager.isRequestPinAppWidgetSupported) return
    manager.requestPinAppWidget(ComponentName(context, receiver), null, null)
}

@Composable
fun AppearanceScreen(context: Context, global: GlobalConfig, onUpdate: (GlobalConfig) -> Unit) {
    val preview = NookPalettes.resolveApp(context, global.colorMode, global.appThemeMode)
    ScreenContent {
        item {
            Text("外观", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "设置应用主题，以及所有桌面组件的默认样式。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            SectionCard("应用主题") {
                SettingDescription("默认跟随系统，在系统切换深浅色时自动更新。")
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = global.appThemeMode == mode,
                            onClick = { onUpdate(global.copy(appThemeMode = mode)) },
                            label = {
                                Text(
                                    when (mode) {
                                        AppThemeMode.SYSTEM -> "跟随系统"
                                        AppThemeMode.LIGHT -> "浅色"
                                        AppThemeMode.DARK -> "深色"
                                    }
                                )
                            },
                        )
                    }
                }
            }
        }
        item {
            SectionCard("配色来源") {
                SettingDescription("同时应用于应用和组件；跟随壁纸使用系统 Material You 配色。")
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = global.colorMode == ColorMode.WALLPAPER,
                        onClick = { onUpdate(global.copy(colorMode = ColorMode.WALLPAPER)) },
                        label = { Text("跟随壁纸") },
                    )
                    FilterChip(
                        selected = global.colorMode == ColorMode.BRAND,
                        onClick = { onUpdate(global.copy(colorMode = ColorMode.BRAND)) },
                        label = { Text("品牌色") },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Swatch(preview.primary)
                    Swatch(preview.primaryContainer)
                    Swatch(preview.tertiary)
                    Swatch(preview.tertiaryContainer)
                    Swatch(preview.surfaceContainerHighest)
                }
            }
        }
        item {
            SectionCard("组件表面") {
                SettingDescription("组件底色取自系统壁纸色调，和桌面图标一致；浅色/深色只决定明暗，半透明会透出壁纸。")
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = global.surfaceStyle == SurfaceStyle.LIGHT,
                        onClick = { onUpdate(global.copy(surfaceStyle = SurfaceStyle.LIGHT)) },
                        label = { Text("浅色") },
                    )
                    FilterChip(
                        selected = global.surfaceStyle == SurfaceStyle.DARK,
                        onClick = { onUpdate(global.copy(surfaceStyle = SurfaceStyle.DARK)) },
                        label = { Text("深色") },
                    )
                    FilterChip(
                        selected = global.surfaceStyle == SurfaceStyle.TRANSLUCENT,
                        onClick = { onUpdate(global.copy(surfaceStyle = SurfaceStyle.TRANSLUCENT)) },
                        label = { Text("半透明") },
                    )
                }
            }
        }
        item {
            SectionCard("组件刷新") {
                SettingDescription("天气和新闻的后台更新频率，较短的间隔会增加网络与电量消耗。")
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 60).forEach { minutes ->
                        FilterChip(
                            selected = global.refreshMinutes == minutes,
                            onClick = { onUpdate(global.copy(refreshMinutes = minutes)) },
                            label = { Text("$minutes 分钟") },
                        )
                    }
                }
            }
        }
        item {
            SectionCard("时钟") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("显示秒点", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "秒点每 1 秒移动，关闭后每分钟刷新",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = global.clockSeconds,
                        onCheckedChange = { onUpdate(global.copy(clockSeconds = it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Swatch(color: Color) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(color)
            .then(Modifier)
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(color = color)
        }
    }
}

@Composable
fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun WeatherScreen(context: Context, global: GlobalConfig, onUpdate: (GlobalConfig) -> Unit) {
    val scope = rememberCoroutineScope()
    var cities by remember { mutableStateOf<List<City>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<City>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var keyInput by remember { mutableStateOf("") }
    var hostInput by remember { mutableStateOf(global.qweatherHost) }
    var keyState by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        cities = City.listFromJson(context.nookDataStore.data.first()[StoreKeys.CITIES])
    }

    ScreenContent {
        item {
            Text("数据源", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Open-Meteo 免费且无需 Key；其余源需要自备密钥，密钥加密存放于本机。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            SectionCard("天气服务") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        WeatherSourceId.OPEN_METEO,
                        WeatherSourceId.OPEN_WEATHER_MAP,
                        WeatherSourceId.QWEATHER,
                    ).forEach { id ->
                        FilterChip(
                            selected = global.weatherSource == id,
                            onClick = { onUpdate(global.copy(weatherSource = id)) },
                            label = { Text(WeatherSourceId.label(id)) },
                        )
                    }
                }
                if (global.weatherSource != WeatherSourceId.OPEN_METEO) {
                    Spacer(Modifier.height(12.dp))
                    val masked = remember(global.weatherSource, keyState) {
                        SecureKeys.masked(context, global.weatherSource)
                    }
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text(if (masked != null) "API Key（已保存 $masked）" else "API Key") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    if (global.weatherSource == WeatherSourceId.QWEATHER) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = hostInput,
                            onValueChange = { hostInput = it },
                            label = { Text("API Host（如 abcxyz.re.qweatherapi.com）") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    keyState = "校验中…"
                                    val sourceId = global.weatherSource
                                    val error = withContext(Dispatchers.IO) {
                                        WeatherRepository.sourceFor(sourceId)
                                            .validate(keyInput, hostInput)
                                    }
                                    if (error == null) {
                                        SecureKeys.write(context, sourceId, keyInput)
                                        onUpdate(global.copy(qweatherHost = hostInput))
                                        keyState = "可用"
                                    } else {
                                        keyState = error
                                    }
                                }
                            },
                        ) { Text("校验并保存") }
                        if (keyState != null) {
                            Text(
                                keyState!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        item {
            SectionCard("城市") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("城市名、拼音或经纬度") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                searching = true
                                results = WeatherRepository.search(query)
                                searching = false
                            }
                        },
                    ) { Text(if (searching) "…" else "搜索") }
                }
                results.forEach { city ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(city.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                city.region,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = {
                            scope.launch {
                                val updated = (cities + city).distinctBy { it.id }
                                cities = updated
                                context.nookDataStore.editAll(StoreKeys.CITIES, City.listToJson(updated))
                                results = emptyList()
                                query = ""
                            }
                        }) { Text("添加") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (cities.isEmpty()) {
                    Text(
                        "还没有城市，先搜索并添加。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                cities.forEach { city ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(city.label, style = MaterialTheme.typography.bodyLarge)
                        }
                        TextButton(onClick = {
                            scope.launch {
                                val updated = cities - city
                                cities = updated
                                context.nookDataStore.editAll(StoreKeys.CITIES, City.listToJson(updated))
                                WeatherRepository.refresh(context, city)
                            }
                        }) { Text("刷新") }
                        TextButton(onClick = {
                            scope.launch {
                                val updated = cities - city
                                cities = updated
                                context.nookDataStore.editAll(StoreKeys.CITIES, City.listToJson(updated))
                            }
                        }) { Text("移除") }
                    }
                }
            }
        }
    }
}

@Composable
fun NewsScreen(context: Context) {
    val scope = rememberCoroutineScope()
    var feeds by remember { mutableStateOf<List<Feed>>(emptyList()) }
    var urlInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        feeds = NewsRepository.feeds(context)
    }

    ScreenContent {
        item {
            Text("订阅", style = MaterialTheme.typography.headlineMedium)
            Text(
                "只解析标题、摘要与时间，不抓取付费墙内容；已读状态仅存本机。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            SectionCard("添加订阅源") {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("显示名称（可选）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("RSS / Atom 地址") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                val url = urlInput.trim()
                                if (!url.startsWith("http")) {
                                    status = "请输入完整地址"
                                    return@launch
                                }
                                status = "正在抓取…"
                                val feed = Feed(
                                    id = url.hashCode().toString(),
                                    title = titleInput.ifBlank { url.substringAfter("//").substringBefore("/") },
                                    url = url,
                                )
                                val updated = feeds + feed
                                NewsRepository.saveFeeds(context, updated)
                                NewsRepository.refresh(context, feed.id)
                                feeds = NewsRepository.feeds(context)
                                urlInput = ""
                                titleInput = ""
                                status = "已添加"
                            }
                        },
                    ) { Text("添加并抓取") }
                    OutlinedButton(onClick = {
                        scope.launch {
                            status = "正在刷新…"
                            NewsRepository.refresh(context)
                            feeds = NewsRepository.feeds(context)
                            status = "已刷新 ${feeds.count { it.error == null }} 个源"
                        }
                    }) { Text("全部刷新") }
                }
                if (status != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        status!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            SectionCard("推荐源") {
                suggestedFeeds.forEach { feed ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(feed.title, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                feed.url,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(enabled = feeds.none { it.url == feed.url }, onClick = {
                            scope.launch {
                                NewsRepository.saveFeeds(context, feeds + feed)
                                NewsRepository.refresh(context, feed.id)
                                feeds = NewsRepository.feeds(context)
                            }
                        }) { Text(if (feeds.any { it.url == feed.url }) "已添加" else "添加") }
                    }
                }
            }
        }
        items(feeds) { feed ->
            SectionCard(feed.title) {
                Text(
                    feed.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_error),
                        contentDescription = null,
                        tint = if (feed.error == null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        feed.error ?: "正常",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        scope.launch {
                            NewsRepository.refresh(context, feed.id)
                            feeds = NewsRepository.feeds(context)
                        }
                    }) { Text("刷新") }
                    TextButton(onClick = {
                        scope.launch {
                            NewsRepository.saveFeeds(context, feeds - feed)
                            feeds = NewsRepository.feeds(context)
                        }
                    }) { Text("移除") }
                }
            }
        }
    }
}

private suspend fun androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>
    .editAll(key: androidx.datastore.preferences.core.Preferences.Key<String>, value: String) {
    edit { prefs -> prefs[key] = value }
}