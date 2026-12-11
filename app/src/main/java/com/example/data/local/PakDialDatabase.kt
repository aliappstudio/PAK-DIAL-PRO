package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CallLogEntity::class, SavedContactEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PakDialDatabase : RoomDatabase() {
    abstract fun dialerDao(): DialerDao

    companion object {
        @Volatile
        private var INSTANCE: PakDialDatabase? = null

        fun getInstance(context: Context): PakDialDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PakDialDatabase::class.java,
                    "pakdial_pro.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
