package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface YalarasanDao {
    @Query("SELECT * FROM cached_articles ORDER BY fetchedAt DESC, id DESC")
    fun observeArticles(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM cached_articles WHERE id = :id LIMIT 1")
    fun observeArticleById(id: String): Flow<ArticleEntity?>

    @Query("SELECT COUNT(*) FROM cached_articles")
    fun observeCachedArticleCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArticles(articles: List<ArticleEntity>)

    @Query("DELETE FROM cached_articles")
    suspend fun clearArticles()

    @Query("SELECT * FROM saved_items ORDER BY savedAt DESC")
    fun observeSavedItems(): Flow<List<SavedItemEntity>>

    @Query("SELECT url FROM saved_items")
    fun observeSavedUrls(): Flow<List<String>>

    @Query("SELECT * FROM saved_items WHERE url = :url LIMIT 1")
    suspend fun getSavedItemByUrl(url: String): SavedItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedItem(item: SavedItemEntity)

    @Query("DELETE FROM saved_items WHERE url = :url")
    suspend fun deleteSavedItemByUrl(url: String)
}
