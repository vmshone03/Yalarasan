package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_articles")
data class ArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val excerpt: String,
    val contentPlain: String,
    val url: String,
    val imageUrl: String?,
    val category: String,
    val author: String,
    val publishedAt: String,
    val fetchedAt: Long
)
