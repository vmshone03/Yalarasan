package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_items")
data class SavedItemEntity(
    @PrimaryKey val url: String,
    val title: String,
    val excerpt: String,
    val contentPlain: String,
    val imageUrl: String?,
    val category: String,
    val author: String,
    val publishedAt: String,
    val isArticle: Boolean,
    val savedAt: Long = System.currentTimeMillis()
)
