package com.example.data.repository

import com.example.data.local.FacultyEntity
import com.example.data.local.HistoricalPatternEntity
import com.example.data.local.RoomEntity
import com.example.data.local.ScheduleAuditLogEntity
import com.example.data.local.SeedData
import com.example.data.local.SessionPreferences
import com.example.data.local.TimetableDao
import com.example.data.local.TimetableSessionEntity
import com.example.domain.SchedulingEngine
import com.example.domain.TimetableRecommendation
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class TimetableRepository(
    private val dao: TimetableDao,
    private val prefs: SessionPreferences
) {
    val facultyFlow: Flow<List<FacultyEntity>> = dao.observeFaculty()
    val roomsFlow: Flow<List<RoomEntity>> = dao.observeRooms()
    val sessionsFlow: Flow<List<TimetableSessionEntity>> = dao.observeSessions()
    val historyFlow: Flow<List<HistoricalPatternEntity>> = dao.observeHistoricalPatterns()
    val auditLogsFlow: Flow<List<ScheduleAuditLogEntity>> = dao.observeAuditLogs()

    val signedInFacultyIdFlow: Flow<String?> = prefs.signedInFacultyId
    val activeSemesterFlow: Flow<String> = prefs.activeSemester

    suspend fun ensureSeeded() {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (dao.getFacultyCount() == 0) {
                dao.insertFaculty(SeedData.faculty)
                dao.insertRooms(SeedData.rooms)
                dao.insertSessions(SeedData.sessions)
                dao.insertHistoricalPatterns(SeedData.historicalPatterns)
                SeedData.initialAuditLogs.forEach { dao.insertAuditLog(it) }
            }
        }
    }

    suspend fun signInFaculty(facultyId: String) {
        prefs.setSignedInFaculty(facultyId)
    }

    suspend fun signOut() {
        prefs.setSignedInFaculty(null)
    }

    suspend fun setActiveSemester(semester: String) {
        prefs.setActiveSemester(semester)
    }

    suspend fun upsertSession(
        session: TimetableSessionEntity,
        actorName: String,
        source: String = "Manual"
    ) {
        val finalSession = if (session.id.isBlank()) {
            session.copy(id = "ses_${UUID.randomUUID().toString().take(8)}")
        } else {
            session
        }
        dao.insertSession(finalSession)
        dao.insertAuditLog(
            ScheduleAuditLogEntity(
                timestampMillis = System.currentTimeMillis(),
                actorName = actorName,
                actionSummary = "Saved ${finalSession.courseCode} (${finalSession.semester}) on Day ${finalSession.dayOfWeek} at ${finalSession.startHour}:00.",
                source = source
            )
        )
    }

    suspend fun deleteSession(session: TimetableSessionEntity, actorName: String, source: String = "Manual") {
        dao.deleteSessionById(session.id)
        dao.insertAuditLog(
            ScheduleAuditLogEntity(
                timestampMillis = System.currentTimeMillis(),
                actorName = actorName,
                actionSummary = "Removed ${session.courseCode} (${session.section}) from ${session.semester}.",
                source = source
            )
        )
    }

    suspend fun toggleCancelSession(session: TimetableSessionEntity, actorName: String, source: String = "Manual") {
        val nextStatus = if (session.status == "Cancelled") "Scheduled" else "Cancelled"
        dao.updateSession(session.copy(status = nextStatus))
        dao.insertAuditLog(
            ScheduleAuditLogEntity(
                timestampMillis = System.currentTimeMillis(),
                actorName = actorName,
                actionSummary = "Marked ${session.courseCode} as $nextStatus.",
                source = source
            )
        )
    }

    suspend fun applyRecommendation(
        rec: TimetableRecommendation,
        actorName: String,
        source: String = "Auto-Scheduler"
    ): Boolean {
        val sessions = dao.getSessionsBySemesterOnce("Fall 2026") + dao.getSessionsBySemesterOnce("Spring 2027")
        val target = sessions.firstOrNull { it.id == rec.targetSessionId } ?: return false
        val updated = target.copy(
            dayOfWeek = rec.recommendedDay,
            startHour = rec.recommendedStartHour,
            roomId = rec.recommendedRoomId,
            facultyId = rec.recommendedFacultyId,
            status = "Auto-Updated",
            notes = rec.rationale
        )
        dao.updateSession(updated)
        dao.insertAuditLog(
            ScheduleAuditLogEntity(
                timestampMillis = System.currentTimeMillis(),
                actorName = actorName,
                actionSummary = "Applied recommendation: ${rec.title}",
                source = source
            )
        )
        return true
    }

    suspend fun autoOptimizeSemester(
        semester: String,
        actorName: String,
        source: String = "Auto-Scheduler"
    ): Int {
        val sessions = dao.getSessionsBySemesterOnce(semester)
        val faculty = dao.getAllFacultyOnce()
        val rooms = dao.getAllRoomsOnce()
        val history = dao.getHistoricalPatternsOnce()
        val updates = SchedulingEngine.buildAutoOptimizeUpdates(sessions, faculty, rooms, history)
        updates.forEach { dao.updateSession(it) }
        if (updates.isNotEmpty()) {
            dao.insertAuditLog(
                ScheduleAuditLogEntity(
                    timestampMillis = System.currentTimeMillis(),
                    actorName = actorName,
                    actionSummary = "Auto-updated ${updates.size} session(s) in $semester to resolve conflicts and balance load.",
                    source = source
                )
            )
        }
        return updates.size
    }

    suspend fun generateSemesterFromHistory(
        targetSemester: String,
        actorName: String,
        source: String = "Auto-Scheduler"
    ): Int {
        val faculty = dao.getAllFacultyOnce()
        val rooms = dao.getAllRoomsOnce()
        val history = dao.getHistoricalPatternsOnce()
        val generated = SchedulingEngine.generateSemesterFromHistory(targetSemester, faculty, rooms, history)
        dao.deleteSessionsBySemester(targetSemester)
        dao.insertSessions(generated)
        prefs.setActiveSemester(targetSemester)
        dao.insertAuditLog(
            ScheduleAuditLogEntity(
                timestampMillis = System.currentTimeMillis(),
                actorName = actorName,
                actionSummary = "Auto-generated ${generated.size} conflict-free sessions for $targetSemester from historical data.",
                source = source
            )
        )
        return generated.size
    }
}
