package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CalcHistoryEntity::class,
        HiddenAppEntity::class,
        PrivateAppEntity::class,
        AppFolderEntity::class,
        AppPlacementEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CalculadoraDatabase : RoomDatabase() {
    abstract fun calcHistoryDao(): CalcHistoryDao
    abstract fun launcherDao(): LauncherDao

    companion object {
        @Volatile
        private var INSTANCE: CalculadoraDatabase? = null

        fun getInstance(context: Context): CalculadoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalculadoraDatabase::class.java,
                    "calculadora_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
