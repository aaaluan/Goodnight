package com.jinye.haomian.data

import com.jinye.haomian.data.db.SleepRecordDao
import com.jinye.haomian.data.db.SleepRecordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class CheckInResult { SUCCESS, ALREADY_DONE }

class SleepRepository(private val dao: SleepRecordDao) {

    private val mutex = Mutex()

    fun observeAll(): Flow<List<SleepRecordEntity>> = dao.observeAll()

    fun observeByDay(day: String): Flow<SleepRecordEntity?> = dao.observeByDay(day)

    suspend fun getByDay(day: String): SleepRecordEntity? = dao.getByDay(day)

    suspend fun checkInBed(day: String, time: Long): CheckInResult = mutex.withLock {
        val existing = dao.getByDay(day)
        if (existing?.bedTime != null) return@withLock CheckInResult.ALREADY_DONE
        val base = existing ?: SleepRecordEntity(sleepDay = day)
        dao.upsert(base.copy(bedTime = time, updatedAt = System.currentTimeMillis()))
        CheckInResult.SUCCESS
    }

    suspend fun checkInPhoneDown(day: String, time: Long): CheckInResult = mutex.withLock {
        val existing = dao.getByDay(day)
        if (existing?.phoneDownTime != null) return@withLock CheckInResult.ALREADY_DONE
        val base = existing ?: SleepRecordEntity(sleepDay = day)
        dao.upsert(base.copy(phoneDownTime = time, updatedAt = System.currentTimeMillis()))
        CheckInResult.SUCCESS
    }

    suspend fun updateRecord(day: String, bedTime: Long?, phoneDownTime: Long?) = mutex.withLock {
        if (bedTime == null && phoneDownTime == null) {
            dao.deleteByDay(day)
        } else {
            dao.upsert(
                SleepRecordEntity(
                    sleepDay = day,
                    bedTime = bedTime,
                    phoneDownTime = phoneDownTime,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun deleteRecord(day: String) = mutex.withLock {
        dao.deleteByDay(day)
    }

    suspend fun clearAll() = mutex.withLock {
        dao.clearAll()
    }
}
