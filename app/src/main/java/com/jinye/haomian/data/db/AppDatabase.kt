package com.jinye.haomian.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [SleepRecordEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sleepRecordDao(): SleepRecordDao
}
