package com.nook.widgets.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nook.widgets.design.AppThemeMode
import com.nook.widgets.design.ColorMode
import com.nook.widgets.design.Density
import com.nook.widgets.design.SurfaceStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.nookDataStore: DataStore<Preferences> by preferencesDataStore(name = "nook")

/** Global appearance + data settings, shared by the app and every widget. */
data class GlobalConfig(
    val colorMode: ColorMode = ColorMode.WALLPAPER,
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.LIGHT,
    val refreshMinutes: Int = 30,
    val weatherSource: String = WeatherSourceId.OPEN_METEO,
    val qweatherHost: String = "",
    val clockSeconds: Boolean = false,
)

/** Per-instance overrides. Everything else falls back to [GlobalConfig]. */
data class WidgetConfig(
    val appWidgetId: Int,
    val global: GlobalConfig,
    val silhouette: String?,
    val density: Density,
    val cityId: String?,
    val feedIds: List<String>,
)

object StoreKeys {
    val COLOR_MODE = stringPreferencesKey("color_mode")
    val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
    val SURFACE_STYLE = stringPreferencesKey("surface_style")
    val REFRESH_MINUTES = intPreferencesKey("refresh_minutes")
    val WEATHER_SOURCE = stringPreferencesKey("weather_source")
    val QWEATHER_HOST = stringPreferencesKey("qweather_host")
    val CLOCK_SECONDS = booleanPreferencesKey("clock_seconds")

    val CITIES = stringPreferencesKey("cities")
    val FEEDS = stringPreferencesKey("feeds")
    val WEATHER_CACHE = stringPreferencesKey("weather_cache")
    val NEWS_CACHE = stringPreferencesKey("news_cache")

    fun silhouette(id: Int) = stringPreferencesKey("w:$id:silhouette")
    fun density(id: Int) = stringPreferencesKey("w:$id:density")
    fun city(id: Int) = stringPreferencesKey("w:$id:city")
    fun feeds(id: Int) = stringPreferencesKey("w:$id:feeds")

    fun allFor(id: Int) = listOf(silhouette(id), density(id), city(id), feeds(id))
}

object NookStore {

    private fun Preferences.toGlobal(): GlobalConfig = GlobalConfig(
        colorMode = this[StoreKeys.COLOR_MODE]?.let { ColorMode.entries.firstOrNull { m -> m.name == it } }
            ?: ColorMode.WALLPAPER,
        appThemeMode = this[StoreKeys.APP_THEME_MODE]
            ?.let { mode -> AppThemeMode.entries.firstOrNull { it.name == mode } } ?: AppThemeMode.SYSTEM,
        surfaceStyle = this[StoreKeys.SURFACE_STYLE]
            ?.let { s -> SurfaceStyle.entries.firstOrNull { it.name == s } } ?: SurfaceStyle.LIGHT,
        refreshMinutes = this[StoreKeys.REFRESH_MINUTES] ?: 30,
        weatherSource = this[StoreKeys.WEATHER_SOURCE] ?: WeatherSourceId.OPEN_METEO,
        qweatherHost = this[StoreKeys.QWEATHER_HOST] ?: "",
        clockSeconds = this[StoreKeys.CLOCK_SECONDS] ?: false,
    )

    fun globalFlow(context: Context): Flow<GlobalConfig> =
        context.nookDataStore.data.map { it.toGlobal() }

    suspend fun global(context: Context): GlobalConfig = context.nookDataStore.data.first().toGlobal()

    suspend fun updateGlobal(context: Context, block: (GlobalConfig) -> GlobalConfig) {
        context.nookDataStore.edit { prefs ->
            val updated = block(prefs.toGlobal())
            prefs[StoreKeys.COLOR_MODE] = updated.colorMode.name
            prefs[StoreKeys.APP_THEME_MODE] = updated.appThemeMode.name
            prefs[StoreKeys.SURFACE_STYLE] = updated.surfaceStyle.name
            prefs[StoreKeys.REFRESH_MINUTES] = updated.refreshMinutes
            prefs[StoreKeys.WEATHER_SOURCE] = updated.weatherSource
            prefs[StoreKeys.QWEATHER_HOST] = updated.qweatherHost
            prefs[StoreKeys.CLOCK_SECONDS] = updated.clockSeconds
        }
    }

    suspend fun widgetConfig(context: Context, appWidgetId: Int): WidgetConfig {
        val prefs = context.nookDataStore.data.first()
        return WidgetConfig(
            appWidgetId = appWidgetId,
            global = prefs.toGlobal(),
            silhouette = prefs[StoreKeys.silhouette(appWidgetId)],
            density = prefs[StoreKeys.density(appWidgetId)]
                ?.let { d -> Density.entries.firstOrNull { it.name == d } } ?: Density.STANDARD,
            cityId = prefs[StoreKeys.city(appWidgetId)],
            feedIds = prefs[StoreKeys.feeds(appWidgetId)]
                ?.split(',')?.filter { it.isNotBlank() } ?: emptyList(),
        )
    }

    suspend fun setWidgetAppearance(
        context: Context,
        appWidgetId: Int,
        silhouette: String?,
        density: Density,
    ) {
        context.nookDataStore.edit { prefs ->
            if (silhouette == null) prefs.remove(StoreKeys.silhouette(appWidgetId))
            else prefs[StoreKeys.silhouette(appWidgetId)] = silhouette
            prefs[StoreKeys.density(appWidgetId)] = density.name
        }
    }

    suspend fun setWidgetCity(context: Context, appWidgetId: Int, cityId: String?) {
        context.nookDataStore.edit { prefs ->
            if (cityId == null) prefs.remove(StoreKeys.city(appWidgetId))
            else prefs[StoreKeys.city(appWidgetId)] = cityId
        }
    }

    suspend fun setWidgetFeeds(context: Context, appWidgetId: Int, feedIds: List<String>) {
        context.nookDataStore.edit { prefs ->
            prefs[StoreKeys.feeds(appWidgetId)] = feedIds.joinToString(",")
        }
    }

    suspend fun clearWidget(context: Context, appWidgetId: Int) {
        context.nookDataStore.edit { prefs ->
            StoreKeys.allFor(appWidgetId).forEach { prefs.remove(it) }
        }
    }

    suspend fun raw(context: Context): Preferences = context.nookDataStore.data.first()

    suspend fun putString(context: Context, key: Preferences.Key<String>, value: String) {
        context.nookDataStore.edit { it[key] = value }
    }
}
