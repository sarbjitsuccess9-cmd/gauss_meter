package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedReadingEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GaussDatabase : RoomDatabase() {
    abstract fun savedReadingDao(): SavedReadingDao

    companion object {
        @Volatile
        private var INSTANCE: GaussDatabase? = null

        fun getInstance(context: Context): GaussDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GaussDatabase::class.java,
                    "gauss_power_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
