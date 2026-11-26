package com.mecburiders.data.repository

import com.mecburiders.data.local.dao.SessionDao
import com.mecburiders.data.local.entity.StudySessionEntity
import com.mecburiders.service.SessionAlarmScheduler
import kotlinx.coroutines.flow.Flow

class SessionRepository(
    private val sessionDao: SessionDao,
    private val alarmScheduler: SessionAlarmScheduler
) {
    fun observeAllSessions(): Flow<List<StudySessionEntity>> = sessionDao.observeAllSessions()

    suspend fun getById(id: Long): StudySessionEntity? = sessionDao.getSessionById(id)

    suspend fun save(session: StudySessionEntity): Long {
        val savedId = if (session.id == 0L) {
            sessionDao.insertSession(session)
        } else {
            sessionDao.updateSession(session)
            session.id
        }
        val savedEntity = session.copy(id = savedId)
        if (savedEntity.isActive) {
            alarmScheduler.scheduleSession(savedEntity)
        } else {
            alarmScheduler.cancelSessionAlarms(savedId)
        }
        return savedId
    }

    suspend fun delete(session: StudySessionEntity) {
        alarmScheduler.cancelSessionAlarms(session.id)
        sessionDao.deleteSession(session)
    }

    suspend fun toggleActive(id: Long, active: Boolean) {
        sessionDao.setSessionActive(id, active)
        if (active) {
            sessionDao.getSessionById(id)?.let { alarmScheduler.scheduleSession(it) }
        } else {
            alarmScheduler.cancelSessionAlarms(id)
        }
    }
}
