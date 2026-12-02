package com.nook.widgets.data

import android.content.Context
import com.nook.widgets.data.StoreKeys.WEATHER_CACHE
import com.nook.widgets.widget.WeatherIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

object WeatherSourceId {
    const val OPEN_METEO = "open_meteo"
    const val OPEN_WEATHER_MAP = "openweathermap"
    const val QWEATHER = "qweather"

    fun label(id: String): String = when (id) {
        OPEN_WEATHER_MAP -> "OpenWeatherMap"
        QWEATHER -> "和风天气"
        else -> "Open-Meteo"
    }

    fun requiresKey(id: String): Boolean = id != OPEN_METEO
}

/** Unified sky condition, mapped from every provider's own code space. */
enum class Sky(val label: String, val icon: WeatherIcon) {
    CLEAR("晴", WeatherIcon.SUN),
    PARTLY("多云", WeatherIcon.PARTLY),
    CLOUDY("阴天", WeatherIcon.CLOUD),
    OVERCAST("阴", WeatherIcon.CLOUD),
    FOG("雾", WeatherIcon.FOG),
    DRIZZLE("小雨", WeatherIcon.RAIN),
    RAIN("有雨", WeatherIcon.RAIN),
    SHOWERS("阵雨", WeatherIcon.RAIN),
    THUNDER("雷雨", WeatherIcon.THUNDER),
    SNOW("有雪", WeatherIcon.SNOW),
    SLEET("雨夹雪", WeatherIcon.SNOW),
}

data class City(
    val id: String,
    val name: String,
    val region: String,
    val lat: Double,
    val lon: Double,
) {
    val label: String get() = if (region.isBlank()) name else "$name · $region"

    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name).put("region", region)
        .put("lat", lat).put("lon", lon)

    companion object {
        fun fromJson(json: JSONObject) = City(
            id = json.optString("id"),
            name = json.optString("name"),
            region = json.optString("region"),
            lat = json.optDouble("lat"),
            lon = json.optDouble("lon"),
        )

        fun listFromJson(raw: String?): List<City> = runCatching {
            val array = JSONArray(raw ?: "[]")
            (0 until array.length()).map { fromJson(array.getJSONObject(it)) }
        }.getOrDefault(emptyList())

        fun listToJson(cities: List<City>): String {
            val array = JSONArray()
            cities.forEach { array.put(it.toJson()) }
            return array.toString()
        }
    }
}

data class WeatherHour(val epochSeconds: Long, val tempC: Int, val sky: Sky)
data class WeatherDay(val epochSeconds: Long, val highC: Int, val lowC: Int, val sky: Sky)

data class WeatherSnapshot(
    val cityId: String,
    val cityName: String,
    val sourceId: String,
    val fetchedAt: Long,
    val tempC: Int,
    val feelsLikeC: Int,
    val sky: Sky,
    val highC: Int,
    val lowC: Int,
    val humidity: Int,
    val windKph: Int,
    val hours: List<WeatherHour>,
    val days: List<WeatherDay>,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("cityId", cityId)
        put("cityName", cityName)
        put("sourceId", sourceId)
        put("fetchedAt", fetchedAt)
        put("tempC", tempC)
        put("feelsLikeC", feelsLikeC)
        put("sky", sky.name)
        put("highC", highC)
        put("lowC", lowC)
        put("humidity", humidity)
        put("windKph", windKph)
        put("hours", JSONArray().apply {
            hours.forEach { hour ->
                put(JSONObject().put("t", hour.epochSeconds).put("v", hour.tempC).put("s", hour.sky.name))
            }
        })
        put("days", JSONArray().apply {
            days.forEach { day ->
                put(
                    JSONObject().put("t", day.epochSeconds).put("h", day.highC)
                        .put("l", day.lowC).put("s", day.sky.name)
                )
            }
        })
    }

    companion object {
        fun fromJson(json: JSONObject): WeatherSnapshot? = runCatching {
            WeatherSnapshot(
                cityId = json.getString("cityId"),
                cityName = json.optString("cityName"),
                sourceId = json.optString("sourceId"),
                fetchedAt = json.optLong("fetchedAt"),
                tempC = json.getInt("tempC"),
                feelsLikeC = json.optInt("feelsLikeC", json.getInt("tempC")),
                sky = runCatching { Sky.valueOf(json.getString("sky")) }.getOrDefault(Sky.CLEAR),
                highC = json.optInt("highC", json.getInt("tempC")),
                lowC = json.optInt("lowC", json.getInt("tempC")),
                humidity = json.optInt("humidity", 0),
                windKph = json.optInt("windKph", 0),
                hours = json.optJSONArray("hours")?.let { array ->
                    (0 until array.length()).map { index ->
                        val item = array.getJSONObject(index)
                        WeatherHour(
                            epochSeconds = item.getLong("t"),
                            tempC = item.getInt("v"),
                            sky = runCatching { Sky.valueOf(item.getString("s")) }.getOrDefault(Sky.CLEAR),
                        )
                    }
                } ?: emptyList(),
                days = json.optJSONArray("days")?.let { array ->
                    (0 until array.length()).map { index ->
                        val item = array.getJSONObject(index)
                        WeatherDay(
                            epochSeconds = item.getLong("t"),
                            highC = item.getInt("h"),
                            lowC = item.getInt("l"),
                            sky = runCatching { Sky.valueOf(item.getString("s")) }.getOrDefault(Sky.CLEAR),
                        )
                    }
                } ?: emptyList(),
            )
        }.getOrNull()
    }
}

interface WeatherSource {
    val id: String
    suspend fun fetch(city: City, key: String?, host: String?): WeatherSnapshot
    suspend fun validate(key: String?, host: String?): String?
}

private fun skyFromWmo(code: Int): Sky = when (code) {
    0 -> Sky.CLEAR
    1, 2 -> Sky.PARTLY
    3 -> Sky.OVERCAST
    45, 48 -> Sky.FOG
    51, 53, 55 -> Sky.DRIZZLE
    56, 57, 66, 67 -> Sky.SLEET
    61, 63, 65 -> Sky.RAIN
    71, 73, 75, 77, 85, 86 -> Sky.SNOW
    80, 81, 82 -> Sky.SHOWERS
    95, 96, 99 -> Sky.THUNDER
    else -> Sky.CLOUDY
}

private fun skyFromOwm(code: Int): Sky = when {
    code in 200..232 -> Sky.THUNDER
    code in 300..321 -> Sky.DRIZZLE
    code in 500..531 -> Sky.RAIN
    code in 600..622 -> Sky.SNOW
    code in 700..781 -> Sky.FOG
    code == 800 -> Sky.CLEAR
    code == 801 || code == 802 -> Sky.PARTLY
    code == 803 -> Sky.CLOUDY
    else -> Sky.OVERCAST
}

private fun skyFromQWeather(code: String): Sky = when (code.toIntOrNull() ?: 100) {
    100, 150 -> Sky.CLEAR
    101, 102, 103, 151, 152, 153 -> Sky.PARTLY
    104 -> Sky.CLOUDY
    in 300..399 -> if (code.toIntOrNull() in listOf(302, 303, 304)) Sky.THUNDER else Sky.RAIN
    in 400..499 -> Sky.SNOW
    in 500..515 -> Sky.FOG
    else -> Sky.CLOUDY
}

object OpenMeteoSource : WeatherSource {
    override val id = WeatherSourceId.OPEN_METEO

    override suspend fun fetch(city: City, key: String?, host: String?): WeatherSnapshot {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${city.lat}&longitude=${city.lon}" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
            "&hourly=temperature_2m,weather_code" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
            "&timezone=auto&forecast_days=7&forecast_hours=12"
        val response = Http.get(url, maxBytes = 64 * 1024)
        if (response.code !in 200..299) error("HTTP ${response.code}")
        val root = JSONObject(response.body)

        val current = root.getJSONObject("current")
        val currentTime = parseIso(current.optString("time")) ?: (System.currentTimeMillis() / 1000)
        val sky = skyFromWmo(current.optInt("weather_code"))
        val temp = current.optDouble("temperature_2m").roundToInt()

        val hourly = root.getJSONObject("hourly")
        val times = hourly.getJSONArray("time")
        val temps = hourly.getJSONArray("temperature_2m")
        val codes = hourly.getJSONArray("weather_code")
        val hours = mutableListOf<WeatherHour>()
        for (index in 0 until times.length()) {
            val epoch = parseIso(times.getString(index)) ?: continue
            if (epoch <= currentTime - 1800) continue
            hours += WeatherHour(
                epochSeconds = epoch,
                tempC = temps.optDouble(index).roundToInt(),
                sky = skyFromWmo(codes.optInt(index)),
            )
            if (hours.size >= 8) break
        }

        val daily = root.getJSONObject("daily")
        val dayTimes = daily.getJSONArray("time")
        val highs = daily.getJSONArray("temperature_2m_max")
        val lows = daily.getJSONArray("temperature_2m_min")
        val dayCodes = daily.getJSONArray("weather_code")
        val days = (0 until dayTimes.length()).map { index ->
            WeatherDay(
                epochSeconds = parseIso(dayTimes.getString(index)) ?: 0L,
                highC = highs.optDouble(index).roundToInt(),
                lowC = lows.optDouble(index).roundToInt(),
                sky = skyFromWmo(dayCodes.optInt(index)),
            )
        }

        return WeatherSnapshot(
            cityId = city.id,
            cityName = city.name,
            sourceId = id,
            fetchedAt = System.currentTimeMillis(),
            tempC = temp,
            feelsLikeC = current.optDouble("apparent_temperature").roundToInt(),
            sky = sky,
            highC = days.firstOrNull()?.highC ?: temp,
            lowC = days.firstOrNull()?.lowC ?: temp,
            humidity = current.optInt("relative_humidity_2m"),
            windKph = current.optDouble("wind_speed_10m").roundToInt(),
            hours = hours,
            days = days,
        )
    }

    override suspend fun validate(key: String?, host: String?): String? = null

    private fun parseIso(raw: String): Long? {
        if (raw.isBlank()) return null
        return runCatching {
            val normalized = if (raw.length <= 10) "${raw}T00:00" else raw
            val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm", java.util.Locale.US)
            format.timeZone = java.util.TimeZone.getDefault()
            format.parse(normalized)?.time?.div(1000L)
        }.getOrNull()
    }
}

object OpenWeatherMapSource : WeatherSource {
    override val id = WeatherSourceId.OPEN_WEATHER_MAP

    override suspend fun fetch(city: City, key: String?, host: String?): WeatherSnapshot {
        require(!key.isNullOrBlank()) { "缺少 API Key" }
        val url = "https://api.openweathermap.org/data/3.0/onecall" +
            "?lat=${city.lat}&lon=${city.lon}&exclude=minutely,alerts&units=metric&lang=zh_cn" +
            "&appid=$key"
        val response = Http.get(url, maxBytes = 96 * 1024)
        if (response.code == 401) error("Key 无效")
        if (response.code == 429) error("今日额度已用完")
        if (response.code !in 200..299) error("HTTP ${response.code}")
        val root = JSONObject(response.body)

        val current = root.getJSONObject("current")
        val temp = current.getDouble("temp").roundToInt()
        val daily = root.optJSONArray("daily")
        val days = mutableListOf<WeatherDay>()
        if (daily != null) {
            for (index in 0 until minOf(daily.length(), 7)) {
                val item = daily.getJSONObject(index)
                val sky = skyFromOwm(item.getJSONArray("weather").getJSONObject(0).getInt("id"))
                days += WeatherDay(
                    epochSeconds = item.getLong("dt"),
                    highC = item.getJSONObject("temp").getDouble("max").roundToInt(),
                    lowC = item.getJSONObject("temp").getDouble("min").roundToInt(),
                    sky = sky,
                )
            }
        }

        val hourly = root.optJSONArray("hourly")
        val hours = mutableListOf<WeatherHour>()
        if (hourly != null) {
            var index = 0
            while (index < hourly.length() && hours.size < 8) {
                val item = hourly.getJSONObject(index)
                hours += WeatherHour(
                    epochSeconds = item.getLong("dt"),
                    tempC = item.getDouble("temp").roundToInt(),
                    sky = skyFromOwm(item.getJSONArray("weather").getJSONObject(0).getInt("id")),
                )
                index++
            }
        }

        val sky = skyFromOwm(current.getJSONArray("weather").getJSONObject(0).getInt("id"))
        return WeatherSnapshot(
            cityId = city.id,
            cityName = city.name,
            sourceId = id,
            fetchedAt = System.currentTimeMillis(),
            tempC = temp,
            feelsLikeC = current.optDouble("feels_like", temp.toDouble()).roundToInt(),
            sky = sky,
            highC = days.firstOrNull()?.highC ?: temp,
            lowC = days.firstOrNull()?.lowC ?: temp,
            humidity = current.optInt("humidity"),
            windKph = (current.optDouble("wind_speed", 0.0) * 3.6).roundToInt(),
            hours = hours,
            days = days,
        )
    }

    override suspend fun validate(key: String?, host: String?): String? {
        if (key.isNullOrBlank()) return "未填写 Key"
        val response = Http.get(
            "https://api.openweathermap.org/data/2.5/weather?q=Beijing&appid=$key",
            maxBytes = 8 * 1024
        )
        return when (response.code) {
            200 -> null
            401 -> "Key 无效"
            429 -> "今日额度已用完"
            else -> "HTTP ${response.code}"
        }
    }
}

object QWeatherSource : WeatherSource {
    override val id = WeatherSourceId.QWEATHER

    private fun base(host: String?): String {
        val cleaned = host?.trim()?.removePrefix("https://")?.removePrefix("http://")?.trimEnd('/')
        require(!cleaned.isNullOrBlank()) { "缺少 API Host" }
        return "https://$cleaned"
    }

    override suspend fun fetch(city: City, key: String?, host: String?): WeatherSnapshot {
        require(!key.isNullOrBlank()) { "缺少 API Key" }
        val location = "${city.lon.toString().take(7)},${city.lat.toString().take(7)}"
        val nowResponse = Http.get("${base(host)}/v7/weather/now?location=$location&key=$key", maxBytes = 16 * 1024)
        if (nowResponse.code == 401) error("Key 无效")
        if (nowResponse.code == 403) error("域名不符或额度用尽")
        if (nowResponse.code !in 200..299) error("HTTP ${nowResponse.code}")
        val now = JSONObject(nowResponse.body).getJSONObject("now")
        val temp = now.optString("temp").toIntOrNull() ?: 0

        val dailyResponse = Http.get("${base(host)}/v7/weather/7d?location=$location&key=$key", maxBytes = 32 * 1024)
        val days = mutableListOf<WeatherDay>()
        if (dailyResponse.code in 200..299) {
            val array = JSONObject(dailyResponse.body).optJSONArray("daily")
            if (array != null) {
                for (index in 0 until minOf(array.length(), 7)) {
                    val item = array.getJSONObject(index)
                    days += WeatherDay(
                        epochSeconds = parseDate(item.optString("fxDate")),
                        highC = item.optString("tempMax").toIntOrNull() ?: temp,
                        lowC = item.optString("tempMin").toIntOrNull() ?: temp,
                        sky = skyFromQWeather(item.optString("iconDay", "100")),
                    )
                }
            }
        }

        val hourlyResponse = Http.get("${base(host)}/v7/weather/24h?location=$location&key=$key", maxBytes = 32 * 1024)
        val hours = mutableListOf<WeatherHour>()
        if (hourlyResponse.code in 200..299) {
            val array = JSONObject(hourlyResponse.body).optJSONArray("hourly")
            if (array != null) {
                for (index in 0 until minOf(array.length(), 8)) {
                    val item = array.getJSONObject(index)
                    hours += WeatherHour(
                        epochSeconds = parseDateTime(item.optString("fxTime")),
                        tempC = item.optString("temp").toIntOrNull() ?: temp,
                        sky = skyFromQWeather(item.optString("icon", "100")),
                    )
                }
            }
        }

        return WeatherSnapshot(
            cityId = city.id,
            cityName = city.name,
            sourceId = id,
            fetchedAt = System.currentTimeMillis(),
            tempC = temp,
            feelsLikeC = now.optString("feelsLike").toIntOrNull() ?: temp,
            sky = skyFromQWeather(now.optString("icon", "100")),
            highC = days.firstOrNull()?.highC ?: temp,
            lowC = days.firstOrNull()?.lowC ?: temp,
            humidity = now.optString("humidity").toIntOrNull() ?: 0,
            windKph = now.optString("windSpeed").toIntOrNull() ?: 0,
            hours = hours,
            days = days,
        )
    }

    override suspend fun validate(key: String?, host: String?): String? {
        if (key.isNullOrBlank()) return "未填写 Key"
        val healthy = runCatching { base(host) }.getOrElse { return "未填写 API Host" }
        val response = Http.get("$healthy/v7/weather/now?location=116.41,39.92&key=$key", maxBytes = 16 * 1024)
        return when (response.code) {
            200 -> null
            401 -> "Key 无效"
            403 -> "域名不符或额度用尽"
            else -> "HTTP ${response.code}"
        }
    }

    private fun parseDate(raw: String): Long = runCatching {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(raw)?.time?.div(1000L) ?: 0L
    }.getOrDefault(0L)

    private fun parseDateTime(raw: String): Long = runCatching {
        val cleaned = raw.replace("+08:00", "").replace("Z", "")
        java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm", java.util.Locale.US).parse(cleaned)?.time?.div(1000L)
            ?: 0L
    }.getOrDefault(0L)
}

object WeatherRepository {

    fun sourceFor(id: String): WeatherSource = when (id) {
        WeatherSourceId.OPEN_WEATHER_MAP -> OpenWeatherMapSource
        WeatherSourceId.QWEATHER -> QWeatherSource
        else -> OpenMeteoSource
    }

    suspend fun cached(context: Context): Map<String, WeatherSnapshot> = withContext(Dispatchers.IO) {
        val raw = context.nookDataStore.data.firstString(WEATHER_CACHE) ?: "{}"
        runCatching {
            val root = JSONObject(raw)
            root.keys().asSequence().mapNotNull { key ->
                WeatherSnapshot.fromJson(root.getJSONObject(key))?.let { key to it }
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    suspend fun cachedFor(context: Context, cityId: String): WeatherSnapshot? =
        cached(context)[cityId]

    suspend fun refresh(context: Context, city: City): WeatherSnapshot? = withContext(Dispatchers.IO) {
        val global = NookStore.global(context)
        val key = SecureKeys.read(context, global.weatherSource)
        val source = sourceFor(global.weatherSource)
        val snapshot = runCatching {
            source.fetch(city, key, global.qweatherHost)
        }.getOrNull() ?: return@withContext null

        val current = cached(context).toMutableMap()
        current[city.id] = snapshot
        val root = JSONObject()
        current.forEach { (id, value) -> root.put(id, value.toJson()) }
        NookStore.putString(context, WEATHER_CACHE, root.toString())
        snapshot
    }

    suspend fun search(query: String): List<City> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val trimmed = query.trim()
        // Direct "lat,lon" input
        val pair = trimmed.split(',', '，').map { it.trim().toDoubleOrNull() }
        if (pair.size == 2 && pair[0] != null && pair[1] != null) {
            val lat = pair[0]!!
            val lon = pair[1]!!
            return@withContext listOf(
                City(
                    id = "geo:${lat}:${lon}",
                    name = "%.2f, %.2f".format(lat, lon),
                    region = "",
                    lat = lat,
                    lon = lon,
                )
            )
        }
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val response = Http.get(
            "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=zh&format=json",
            maxBytes = 32 * 1024
        )
        if (response.code !in 200..299) return@withContext emptyList()
        val results = JSONObject(response.body).optJSONArray("results") ?: return@withContext emptyList()
        (0 until results.length()).map { index ->
            val item = results.getJSONObject(index)
            City(
                id = "om:${item.optLong("id")}",
                name = item.optString("name"),
                region = listOfNotNull(
                    item.optString("admin1").takeIf { it.isNotBlank() },
                    item.optString("country").takeIf { it.isNotBlank() },
                ).joinToString(" · "),
                lat = item.optDouble("latitude"),
                lon = item.optDouble("longitude"),
            )
        }
    }

    fun ageLabel(fetchedAt: Long): String {
        val minutes = TimeUnit.MILLISECONDS.toMinutes(System.currentTimeMillis() - fetchedAt)
        return when {
            minutes < 1 -> "刚刚更新"
            minutes < 60 -> "${minutes} 分钟前"
            minutes < 60 * 24 -> "${minutes / 60} 小时前"
            else -> "${minutes / (60 * 24)} 天前"
        }
    }
}

internal suspend fun kotlinx.coroutines.flow.Flow<androidx.datastore.preferences.core.Preferences>
    .firstString(key: androidx.datastore.preferences.core.Preferences.Key<String>): String? =
    first()[key]

