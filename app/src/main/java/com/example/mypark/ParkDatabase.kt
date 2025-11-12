package com.example.mypark

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Park::class], version = 1)
abstract class ParkDatabase : RoomDatabase() {

    abstract fun parkDao(): ParkDao

    companion object {
        @Volatile
        private var INSTANCE: ParkDatabase? = null

        fun getDatabase(context: Context): ParkDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ParkDatabase::class.java,
                    "park_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
