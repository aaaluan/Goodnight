package com.jinye.haomian.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SleepRecordDao {
    @Query("SELECT * FROM sleep_records ORDER BY sleepDay DESC")
    fun observeAll(): Flow<List<SleepRecordEntity>>

    @Query("SELECT * FROM sleep_records WHERE sleepDay = :day LIMIT 1")
    suspend fun getByDay(day: String): SleepRecordEntity?

    @Query("SELECT * FROM sleep_records WHERE sleepDay = :day LIMIT 1")
    fun observeByDay(day: String): Flow<SleepRecordEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: SleepRecordEntity)

    @Query("DELETE FROM sleep_records WHERE sleepDay = :day")
    suspend fun deleteByDay(day: String)

    @Query("DELETE FROM sleep_records")
    suspend fun clearAll()
}
