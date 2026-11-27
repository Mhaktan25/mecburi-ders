package com.mecburiders.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mecburiders.data.local.entity.LockedAppEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LockedAppDao {
    @Query("SELECT * FROM locked_apps ORDER BY appName ASC")
    fun observeAll(): Flow<List<LockedAppEntity>>

    @Query("SELECT * FROM locked_apps WHERE isPenaltyTarget = 1")
    suspend fun getPenaltyTargets(): List<LockedAppEntity>

    @Query("SELECT * FROM locked_apps WHERE lockedUntilMillis > :nowMillis")
    suspend fun getCurrentlyLocked(nowMillis: Long): List<LockedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: LockedAppEntity)

    @Query("DELETE FROM locked_apps WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("UPDATE locked_apps SET lockedUntilMillis = :untilMillis WHERE isPenaltyTarget = 1")
    suspend fun lockAllTargetsUntil(untilMillis: Long): Int

    @Query("UPDATE locked_apps SET lockedUntilMillis = 0")
    suspend fun clearAllLocks()
}
