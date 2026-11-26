package com.mecburiders.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mecburiders.data.local.entity.QuestionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions WHERE sourceKey = :sourceKey")
    suspend fun getQuestionsForSource(sourceKey: String): List<QuestionEntity>

    @Query("SELECT COUNT(*) FROM questions WHERE sourceKey = :sourceKey")
    suspend fun countQuestionsForSource(sourceKey: String): Int

    @Query("SELECT COUNT(*) FROM questions")
    fun observeTotalQuestionCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(questions: List<QuestionEntity>)

    @Query("DELETE FROM questions WHERE sourceKey = :sourceKey")
    suspend fun deleteForSource(sourceKey: String)
}
