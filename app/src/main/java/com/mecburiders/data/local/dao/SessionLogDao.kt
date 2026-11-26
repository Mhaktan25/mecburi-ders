package com.mecburiders.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.mecburiders.data.local.entity.SessionLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionLogDao {
    @Insert
    suspend fun insertLog(log: SessionLogEntity): Long

    @Query("SELECT * FROM session_logs ORDER BY endedAtMillis DESC LIMIT 50")
    fun observeRecentLogs(): Flow<List<SessionLogEntity>>
}
