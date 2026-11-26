package com.mecburiders.data.repository

import com.mecburiders.data.local.dao.SessionDao
import com.mecburiders.data.local.entity.StudySessionEntity
import kotlinx.coroutines.flow.Flow

class SessionRepository(private val sessionDao: SessionDao) {
    fun observeAllSessions(): Flow<List<StudySessionEntity>> = sessionDao.observeAllSessions()

    suspend fun getById(id: Long): StudySessionEntity? = sessionDao.getSessionById(id)

    suspend fun save(session: StudySessionEntity): Long {
        return if (session.id == 0L) {
            sessionDao.insertSession(session)
        } else {
            sessionDao.updateSession(session)
            session.id
        }
    }

    suspend fun delete(session: StudySessionEntity) = sessionDao.deleteSession(session)

    suspend fun toggleActive(id: Long, active: Boolean) = sessionDao.setSessionActive(id, active)
}
