package com.mecburiders.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mecburiders.data.local.entity.ShameMessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShameMessageDao {
    @Query("SELECT * FROM shame_messages ORDER BY id DESC")
    fun observeAll(): Flow<List<ShameMessageEntity>>

    @Query("SELECT * FROM shame_messages WHERE isActive = 1")
    suspend fun getActiveMessages(): List<ShameMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ShameMessageEntity): Long

    @Query("UPDATE shame_messages SET isActive = :isActive WHERE id = :id")
    suspend fun setActive(id: Long, isActive: Boolean)

    @Delete
    suspend fun delete(message: ShameMessageEntity)
}
