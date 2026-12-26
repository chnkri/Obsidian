package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DetectedAppEntity::class, DetectionEventEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ObsidianDatabase : RoomDatabase() {
    abstract fun obsidianDao(): ObsidianDao

    companion object {
        @Volatile
        private var instance: ObsidianDatabase? = null

        fun getInstance(context: Context): ObsidianDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ObsidianDatabase::class.java,
                    "obsidian_icons.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
        }
    }
}
