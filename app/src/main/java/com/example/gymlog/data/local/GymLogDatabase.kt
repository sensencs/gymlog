package com.example.gymlog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WorkoutEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class GymLogDatabase : RoomDatabase() {
    companion object {
        @Volatile
        private var instance: GymLogDatabase? = null

        fun getInstance(context: Context): GymLogDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GymLogDatabase::class.java,
                    "gymlog.db",
                ).build().also { instance = it }
            }
    }
}
