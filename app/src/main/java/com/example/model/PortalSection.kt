package com.example.model

import android.net.Uri
import androidx.annotation.StringRes
import com.example.R

data class PortalSection(
    val id: String,
    @StringRes val labelRes: Int,
    val url: String
)

object YalarasanUrls {
    const val BASE_URL = "https://www.yalarasan.lk"
    const val WP_POSTS_API = "https://www.yalarasan.lk/wp-json/wp/v2/posts?_embed=1&per_page=25"
    const val RSS_FEED_URL = "https://www.yalarasan.lk/feed/"

    val sections = listOf(
        PortalSection("home", R.string.section_home, BASE_URL),
        PortalSection("srilanka", R.string.section_sri_lanka, "$BASE_URL/category/srilanka/"),
        PortalSection("india", R.string.section_india, "$BASE_URL/category/india/"),
        PortalSection("world", R.string.section_world, "$BASE_URL/category/world/"),
        PortalSection("politics", R.string.section_politics, "$BASE_URL/category/politics/"),
        PortalSection("sports", R.string.section_sports, "$BASE_URL/category/sports/"),
        PortalSection("cinema", R.string.section_cinema, "$BASE_URL/category/cinema/"),
        PortalSection("stories", R.string.section_stories, "$BASE_URL/category/stories/"),
        PortalSection("obituaries", R.string.section_obituaries, "$BASE_URL/category/obituaries/")
    )

    fun isYalarasanHost(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val host = Uri.parse(url).host?.lowercase() ?: return false
        return host == "yalarasan.lk" || host.endsWith(".yalarasan.lk")
    }

    fun normalizeHttpsUrl(url: String): String {
        val trimmed = url.trim()
        return if (trimmed.startsWith("http://yalarasan.lk") ||
            trimmed.startsWith("http://www.yalarasan.lk")
        ) {
            "https://" + trimmed.removePrefix("http://")
        } else {
            trimmed
        }
    }
}
