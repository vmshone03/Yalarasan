package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ArticleEntity::class, SavedItemEntity::class],
    version = 1,
    exportSchema = false
)
abstract class YalarasanDatabase : RoomDatabase() {
    abstract fun yalarasanDao(): YalarasanDao

    companion object {
        @Volatile
        private var instance: YalarasanDatabase? = null

        fun getInstance(context: Context): YalarasanDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    YalarasanDatabase::class.java,
                    "yalarasan_local.db"
                ).build().also { instance = it }
            }
        }
    }
}
