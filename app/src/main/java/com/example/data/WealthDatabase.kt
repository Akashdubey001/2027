package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChallengeDayEntity::class,
        MutualFundEntryEntity::class,
        SavingsGoalEntity::class,
        GoalContributionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WealthDatabase : RoomDatabase() {
    abstract fun wealthDao(): WealthDao

    companion object {
        @Volatile
        private var INSTANCE: WealthDatabase? = null

        fun getInstance(context: Context): WealthDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WealthDatabase::class.java,
                    "wealth_2027_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
