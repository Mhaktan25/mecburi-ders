package com.mecburiders.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.mecburiders.data.local.dao.LockedAppDao
import com.mecburiders.data.local.dao.QuestionDao
import com.mecburiders.data.local.dao.SessionDao
import com.mecburiders.data.local.dao.SessionLogDao
import com.mecburiders.data.local.dao.ShameMessageDao
import com.mecburiders.data.local.entity.LockedAppEntity
import com.mecburiders.data.local.entity.QuestionEntity
import com.mecburiders.data.local.entity.SessionLogEntity
import com.mecburiders.data.local.entity.ShameMessageEntity
import com.mecburiders.data.local.entity.StudySessionEntity

@Database(
    entities = [
        StudySessionEntity::class,
        SessionLogEntity::class,
        QuestionEntity::class,
        ShameMessageEntity::class,
        LockedAppEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun sessionLogDao(): SessionLogDao
    abstract fun questionDao(): QuestionDao
    abstract fun lockedAppDao(): LockedAppDao
    abstract fun shameMessageDao(): ShameMessageDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mecburi_ders.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
