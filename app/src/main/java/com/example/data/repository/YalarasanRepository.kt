package com.example.data.repository

import com.example.data.local.ArticleEntity
import com.example.data.local.SavedItemEntity
import com.example.data.local.YalarasanDao
import com.example.data.remote.FeedFetchResult
import com.example.data.remote.YalarasanFeedService
import kotlinx.coroutines.flow.Flow

class YalarasanRepository(
    private val dao: YalarasanDao,
    private val feedService: YalarasanFeedService
) {
    val articlesFlow: Flow<List<ArticleEntity>> = dao.observeArticles()
    val savedItemsFlow: Flow<List<SavedItemEntity>> = dao.observeSavedItems()
    val savedUrlsFlow: Flow<List<String>> = dao.observeSavedUrls()
    val cachedArticleCountFlow: Flow<Int> = dao.observeCachedArticleCount()

    fun observeArticleById(id: String): Flow<ArticleEntity?> = dao.observeArticleById(id)

    suspend fun refreshFeed(): FeedFetchResult {
        val result = feedService.fetchLatestArticles()
        if (result is FeedFetchResult.Success && result.articles.isNotEmpty()) {
            dao.insertArticles(result.articles)
        }
        return result
    }

    suspend fun toggleBookmarkForArticle(article: ArticleEntity): Boolean {
        val existing = dao.getSavedItemByUrl(article.url)
        return if (existing != null) {
            dao.deleteSavedItemByUrl(article.url)
            false
        } else {
            dao.insertSavedItem(
                SavedItemEntity(
                    url = article.url,
                    title = article.title,
                    excerpt = article.excerpt,
                    contentPlain = article.contentPlain,
                    imageUrl = article.imageUrl,
                    category = article.category,
                    author = article.author,
                    publishedAt = article.publishedAt,
                    isArticle = true
                )
            )
            true
        }
    }

    suspend fun toggleBookmarkForWebPage(url: String, title: String): Boolean {
        val existing = dao.getSavedItemByUrl(url)
        return if (existing != null) {
            dao.deleteSavedItemByUrl(url)
            false
        } else {
            dao.insertSavedItem(
                SavedItemEntity(
                    url = url,
                    title = title.ifBlank { "Yalarasan Portal Page" },
                    excerpt = url,
                    contentPlain = "",
                    imageUrl = null,
                    category = "Web Portal",
                    author = "yalarasan.lk",
                    publishedAt = "",
                    isArticle = false
                )
            )
            true
        }
    }

    suspend fun removeSavedItem(url: String) {
        dao.deleteSavedItemByUrl(url)
    }

    suspend fun restoreSavedItem(item: SavedItemEntity) {
        dao.insertSavedItem(item)
    }

    suspend fun clearArticleCache() {
        dao.clearArticles()
    }
}
