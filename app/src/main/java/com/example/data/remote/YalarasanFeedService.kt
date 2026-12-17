package com.example.data.remote

import android.util.Xml
import androidx.core.text.HtmlCompat
import com.example.data.local.ArticleEntity
import com.example.model.YalarasanUrls
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.concurrent.TimeUnit

sealed interface FeedFetchResult {
    data class Success(val articles: List<ArticleEntity>) : FeedFetchResult
    data class Unavailable(val reason: String) : FeedFetchResult
}

class YalarasanFeedService {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun fetchLatestArticles(): FeedFetchResult = withContext(Dispatchers.IO) {
        val wpResult = runCatching { fetchWordPressJson() }.getOrNull()
        if (!wpResult.isNullOrEmpty()) {
            return@withContext FeedFetchResult.Success(wpResult)
        }

        val rssResult = runCatching { fetchRssFeed() }.getOrNull()
        if (!rssResult.isNullOrEmpty()) {
            return@withContext FeedFetchResult.Success(rssResult)
        }

        FeedFetchResult.Unavailable(
            "www.yalarasan.lk did not return a WordPress JSON or RSS feed."
        )
    }

    private fun fetchWordPressJson(): List<ArticleEntity> {
        val request = Request.Builder()
            .url(YalarasanUrls.WP_POSTS_API)
            .header("Accept", "application/json")
            .header("User-Agent", "YalarasanAndroid/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string()?.trim() ?: return emptyList()
            if (!body.startsWith("[")) return emptyList()

            val array = JSONArray(body)
            val now = System.currentTimeMillis()
            val result = mutableListOf<ArticleEntity>()

            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optLong("id", i.toLong()).toString()
                val link = YalarasanUrls.normalizeHttpsUrl(obj.optString("link", ""))
                val rawTitle = obj.optJSONObject("title")?.optString("rendered").orEmpty()
                val rawExcerpt = obj.optJSONObject("excerpt")?.optString("rendered").orEmpty()
                val rawContent = obj.optJSONObject("content")?.optString("rendered").orEmpty()
                val date = obj.optString("date", "").take(10)

                val embedded = obj.optJSONObject("_embedded")
                val imageUrl = extractFeaturedImage(embedded) ?: extractFirstImgSrc(rawContent)
                val category = extractFirstCategory(embedded)
                val author = extractAuthor(embedded)

                val title = htmlToPlainText(rawTitle)
                if (title.isBlank() || link.isBlank()) continue

                val excerpt = htmlToPlainText(rawExcerpt).ifBlank {
                    htmlToPlainText(rawContent).take(180)
                }
                val contentPlain = htmlToPlainText(rawContent).ifBlank { excerpt }

                result.add(
                    ArticleEntity(
                        id = "wp_$id",
                        title = title,
                        excerpt = excerpt,
                        contentPlain = contentPlain,
                        url = link,
                        imageUrl = imageUrl,
                        category = category,
                        author = author,
                        publishedAt = date,
                        fetchedAt = now - i
                    )
                )
            }
            return result
        }
    }

    private fun fetchRssFeed(): List<ArticleEntity> {
        val request = Request.Builder()
            .url(YalarasanUrls.RSS_FEED_URL)
            .header("Accept", "application/rss+xml, application/xml, text/xml")
            .header("User-Agent", "YalarasanAndroid/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string()?.trim() ?: return emptyList()
            if (!body.contains("<item", ignoreCase = true)) return emptyList()
            return parseRssXml(body)
        }
    }

    private fun parseRssXml(xml: String): List<ArticleEntity> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        val items = mutableListOf<ArticleEntity>()
        val now = System.currentTimeMillis()
        var insideItem = false
        var title = ""
        var link = ""
        var pubDate = ""
        var description = ""
        var contentEncoded = ""
        var category = ""
        var creator = ""
        var mediaUrl: String? = null

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            val tagName = parser.name?.lowercase().orEmpty()
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (tagName == "item") {
                        insideItem = true
                        title = ""
                        link = ""
                        pubDate = ""
                        description = ""
                        contentEncoded = ""
                        category = ""
                        creator = ""
                        mediaUrl = null
                    } else if (insideItem) {
                        when (tagName) {
                            "title" -> title = parser.nextText().orEmpty()
                            "link" -> link = parser.nextText().orEmpty()
                            "pubdate" -> pubDate = parser.nextText().orEmpty()
                            "description" -> description = parser.nextText().orEmpty()
                            "content:encoded" -> contentEncoded = parser.nextText().orEmpty()
                            "category" -> if (category.isBlank()) category = parser.nextText().orEmpty()
                            "dc:creator" -> creator = parser.nextText().orEmpty()
                            "media:content", "enclosure" -> {
                                val attrUrl = parser.getAttributeValue(null, "url")
                                if (!attrUrl.isNullOrBlank() && mediaUrl == null) {
                                    mediaUrl = attrUrl
                                }
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    if (tagName == "item" && insideItem) {
                        insideItem = false
                        val cleanTitle = htmlToPlainText(title)
                        val cleanLink = YalarasanUrls.normalizeHttpsUrl(link)
                        if (cleanTitle.isNotBlank() && cleanLink.isNotBlank()) {
                            val rawBody = contentEncoded.ifBlank { description }
                            val plainBody = htmlToPlainText(rawBody)
                            val plainExcerpt = htmlToPlainText(description).ifBlank {
                                plainBody.take(180)
                            }
                            val resolvedImg = mediaUrl ?: extractFirstImgSrc(rawBody)
                            items.add(
                                ArticleEntity(
                                    id = "rss_${cleanLink.hashCode()}",
                                    title = cleanTitle,
                                    excerpt = plainExcerpt,
                                    contentPlain = plainBody.ifBlank { plainExcerpt },
                                    url = cleanLink,
                                    imageUrl = resolvedImg,
                                    category = htmlToPlainText(category).ifBlank { "News" },
                                    author = htmlToPlainText(creator).ifBlank { "Yalarasan" },
                                    publishedAt = pubDate.take(16),
                                    fetchedAt = now - items.size
                                )
                            )
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return items
    }

    private fun extractFeaturedImage(embedded: JSONObject?): String? {
        val mediaArray = embedded?.optJSONArray("wp:featuredmedia") ?: return null
        val firstMedia = mediaArray.optJSONObject(0) ?: return null
        val url = firstMedia.optString("source_url", "")
        return url.takeIf { it.isNotBlank() }?.let(YalarasanUrls::normalizeHttpsUrl)
    }

    private fun extractFirstCategory(embedded: JSONObject?): String {
        val terms = embedded?.optJSONArray("wp:term") ?: return "News"
        val categories = terms.optJSONArray(0) ?: return "News"
        val first = categories.optJSONObject(0) ?: return "News"
        return htmlToPlainText(first.optString("name", "")).ifBlank { "News" }
    }

    private fun extractAuthor(embedded: JSONObject?): String {
        val authors = embedded?.optJSONArray("author") ?: return "Yalarasan"
        val first = authors.optJSONObject(0) ?: return "Yalarasan"
        return htmlToPlainText(first.optString("name", "")).ifBlank { "Yalarasan" }
    }

    private fun extractFirstImgSrc(html: String): String? {
        val match = IMG_SRC_REGEX.find(html) ?: return null
        val url = match.groupValues.getOrNull(1)?.trim().orEmpty()
        return url.takeIf { it.startsWith("http") }?.let(YalarasanUrls::normalizeHttpsUrl)
    }

    private fun htmlToPlainText(raw: String): String {
        if (raw.isBlank()) return ""
        return HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_COMPACT)
            .toString()
            .replace("\uFFFC", "")
            .replace(Regex("[ \t]+"), " ")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    companion object {
        private val IMG_SRC_REGEX = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    }
}
