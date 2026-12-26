package com.jinye.haomian.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sleep_records")
data class SleepRecordEntity(
    @PrimaryKey val sleepDay: String,
    val bedTime: Long? = null,
    val phoneDownTime: Long? = null,
    val updatedAt: Long = 0L,
) {
    val isComplete: Boolean
        get() = bedTime != null && phoneDownTime != null
}
