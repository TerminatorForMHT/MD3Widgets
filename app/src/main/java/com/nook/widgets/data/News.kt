package com.nook.widgets.data

import android.content.Context
import android.util.Xml
import com.nook.widgets.data.StoreKeys.FEEDS
import com.nook.widgets.data.StoreKeys.NEWS_CACHE
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

data class Feed(
    val id: String,
    val title: String,
    val url: String,
    val etag: String? = null,
    val lastModified: String? = null,
    val lastFetch: Long = 0L,
    val error: String? = null,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("title", title).put("url", url)
        .put("etag", etag ?: "").put("lastModified", lastModified ?: "")
        .put("lastFetch", lastFetch).put("error", error ?: "")

    companion object {
        fun listFromJson(raw: String?): List<Feed> = runCatching {
            val array = JSONArray(raw ?: "[]")
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                Feed(
                    id = item.optString("id"),
                    title = item.optString("title"),
                    url = item.optString("url"),
                    etag = item.optString("etag").takeIf { it.isNotBlank() },
                    lastModified = item.optString("lastModified").takeIf { it.isNotBlank() },
                    lastFetch = item.optLong("lastFetch"),
                    error = item.optString("error").takeIf { it.isNotBlank() },
                )
            }
        }.getOrDefault(emptyList())

        fun listToJson(feeds: List<Feed>): String {
            val array = JSONArray()
            feeds.forEach { array.put(it.toJson()) }
            return array.toString()
        }
    }
}

data class Article(
    val feedId: String,
    val feedTitle: String,
    val title: String,
    val summary: String,
    val link: String,
    val publishedAt: Long,
    val read: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("feedId", feedId).put("feedTitle", feedTitle).put("title", title)
        .put("summary", summary).put("link", link).put("publishedAt", publishedAt)
        .put("read", read)

    companion object {
        fun listFromJson(raw: String?): List<Article> = runCatching {
            val array = JSONArray(raw ?: "[]")
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                Article(
                    feedId = item.optString("feedId"),
                    feedTitle = item.optString("feedTitle"),
                    title = item.optString("title"),
                    summary = item.optString("summary"),
                    link = item.optString("link"),
                    publishedAt = item.optLong("publishedAt"),
                    read = item.optBoolean("read"),
                )
            }
        }.getOrDefault(emptyList())

        fun listToJson(articles: List<Article>): String {
            val array = JSONArray()
            articles.forEach { array.put(it.toJson()) }
            return array.toString()
        }
    }
}

/** Minimal RSS 2.0 / Atom reader. Only title, summary, link and time are kept. */
object FeedParser {

    data class RawItem(
        var title: String = "",
        var summary: String = "",
        var link: String = "",
        var published: Long = 0L,
    )

    fun parse(xml: String): Pair<String, List<RawItem>> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        var channelTitle = ""
        val items = mutableListOf<RawItem>()
        var current: RawItem? = null
        var inEntry = false
        var textTarget: String? = null
        var depthInEntry = 0

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name.lowercase()
                    when {
                        name == "item" || name == "entry" -> {
                            current = RawItem()
                            inEntry = true
                            depthInEntry = parser.depth
                        }
                        name == "title" -> textTarget = "title"
                        name == "link" -> {
                            if (inEntry) {
                                val href = parser.getAttributeValue(null, "href")
                                if (!href.isNullOrBlank()) current?.link = href
                                else textTarget = "link"
                            } else {
                                textTarget = "channel-link"
                            }
                        }
                        name == "description" || name == "summary" || name == "content" ->
                            textTarget = if (inEntry) "summary" else null
                        name == "pubdate" || name == "published" || name == "updated" || name == "date" ->
                            textTarget = if (inEntry) "published" else null
                        else -> textTarget = null
                    }
                }

                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim().orEmpty()
                    if (text.isEmpty()) {
                        event = parser.next()
                        continue
                    }
                    when (textTarget) {
                        "title" -> if (inEntry) {
                            current?.title = (current?.title.orEmpty() + text).trim()
                        } else if (channelTitle.isEmpty()) {
                            channelTitle = text
                        }
                        "summary" -> current?.summary = (current?.summary.orEmpty() + " " + text).trim()
                        "link" -> current?.link = text
                        "published" -> current?.published = parseDate(text)
                        else -> Unit
                    }
                }

                XmlPullParser.END_TAG -> {
                    val name = parser.name.lowercase()
                    if ((name == "item" || name == "entry") && inEntry) {
                        current?.let { item ->
                            if (item.title.isNotBlank()) items += item
                        }
                        current = null
                        inEntry = false
                    }
                    textTarget = null
                }
            }
            event = parser.next()
        }
        return channelTitle to items
    }

    private fun parseDate(raw: String): Long {
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "EEE, dd MMM yyyy HH:mm zzz",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd",
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                val format = java.text.SimpleDateFormat(pattern, java.util.Locale.US)
                format.isLenient = true
                format.parse(raw)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return System.currentTimeMillis()
    }

    fun stripHtml(raw: String): String = raw
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace(Regex("\\s+"), " ")
        .trim()
}

object NewsRepository {

    suspend fun feeds(context: Context): List<Feed> = withContext(Dispatchers.IO) {
        Feed.listFromJson(context.nookDataStore.data.firstString(FEEDS))
    }

    suspend fun saveFeeds(context: Context, feeds: List<Feed>) {
        withContext(Dispatchers.IO) {
            NookStore.putString(context, FEEDS, Feed.listToJson(feeds))
        }
    }

    suspend fun articles(context: Context): List<Article> = withContext(Dispatchers.IO) {
        Article.listFromJson(context.nookDataStore.data.firstString(NEWS_CACHE))
            .sortedByDescending { it.publishedAt }
    }

    /**
     * Refreshes one feed (or all when [feedId] is null) with conditional requests.
     * A failing feed never blocks the others; it just carries an error label.
     */
    suspend fun refresh(context: Context, feedId: String? = null): List<Article> =
        withContext(Dispatchers.IO) {
            val feeds = feeds(context).toMutableList()
            val existing = articles(context).toMutableList()
            val cutoff = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000

            for (index in feeds.indices) {
                val feed = feeds[index]
                if (feedId != null && feed.id != feedId) continue

                val headers = mutableMapOf<String, String>()
                feed.etag?.let { headers["If-None-Match"] = it }
                feed.lastModified?.let { headers["If-Modified-Since"] = it }

                val response = runCatching { Http.get(feed.url, headers, maxBytes = 40 * 1024) }
                    .getOrNull()

                when {
                    response == null -> feeds[index] = feed.copy(error = "源不可用", lastFetch = System.currentTimeMillis())
                    response.code == 304 -> feeds[index] = feed.copy(
                        error = null,
                        lastFetch = System.currentTimeMillis(),
                    )
                    response.code !in 200..299 -> feeds[index] = feed.copy(
                        error = "源不可用 · ${response.code}",
                        lastFetch = System.currentTimeMillis(),
                    )
                    else -> {
                        val parsed = runCatching { FeedParser.parse(response.body) }.getOrNull()
                        if (parsed == null) {
                            feeds[index] = feed.copy(error = "解析失败", lastFetch = System.currentTimeMillis())
                        } else {
                            val (channelTitle, items) = parsed
                            val title = channelTitle.ifBlank { feed.title }
                            existing.removeAll { it.feedId == feed.id }
                            items.take(20).forEach { item ->
                                existing += Article(
                                    feedId = feed.id,
                                    feedTitle = title,
                                    title = FeedParser.stripHtml(item.title),
                                    summary = FeedParser.stripHtml(item.summary).take(160),
                                    link = item.link,
                                    publishedAt = item.published,
                                )
                            }
                            feeds[index] = feed.copy(
                                title = title,
                                etag = response.etag,
                                lastModified = response.lastModified,
                                lastFetch = System.currentTimeMillis(),
                                error = null,
                            )
                        }
                    }
                }
            }

            val trimmed = existing
                .filter { it.publishedAt >= cutoff }
                .sortedByDescending { it.publishedAt }
                .take(50)
            saveFeeds(context, feeds)
            NookStore.putString(context, NEWS_CACHE, Article.listToJson(trimmed))
            trimmed
        }

    suspend fun markRead(context: Context, link: String) {
        withContext(Dispatchers.IO) {
            val articles = articles(context).map {
                if (it.link == link) it.copy(read = true) else it
            }
            NookStore.putString(context, NEWS_CACHE, Article.listToJson(articles))
        }
    }

    fun ageLabel(publishedAt: Long): String {
        val minutes = (System.currentTimeMillis() - publishedAt) / 60_000L
        return when {
            minutes < 1 -> "刚刚"
            minutes < 60 -> "${minutes} 分钟前"
            minutes < 60 * 24 -> "${minutes / 60} 小时前"
            minutes < 60 * 24 * 7 -> "${minutes / (60 * 24)} 天前"
            else -> {
                val format = java.text.SimpleDateFormat("M 月 d 日", java.util.Locale.getDefault())
                format.format(java.util.Date(publishedAt))
            }
        }
    }

    fun readingMinutes(article: Article): Int =
        (article.summary.length / 300).coerceAtLeast(1)
}

/** Suggested starter feeds, shown when the user has no subscriptions yet. */
val suggestedFeeds = listOf(
    Feed("sspai", "少数派", "https://sspai.com/feed"),
    Feed("36kr", "36氪", "https://36kr.com/feed"),
    Feed("hn", "Hacker News", "https://hnrss.org/frontpage"),
)
