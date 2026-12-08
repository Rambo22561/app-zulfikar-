package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TimetableDao {
    @Query("SELECT * FROM faculty ORDER BY name ASC")
    fun observeFaculty(): Flow<List<FacultyEntity>>

    @Query("SELECT * FROM faculty ORDER BY name ASC")
    suspend fun getAllFacultyOnce(): List<FacultyEntity>

    @Query("SELECT * FROM rooms ORDER BY code ASC")
    fun observeRooms(): Flow<List<RoomEntity>>

    @Query("SELECT * FROM rooms ORDER BY code ASC")
    suspend fun getAllRoomsOnce(): List<RoomEntity>

    @Query("SELECT * FROM timetable_sessions ORDER BY dayOfWeek ASC, startHour ASC, courseCode ASC")
    fun observeSessions(): Flow<List<TimetableSessionEntity>>

    @Query("SELECT * FROM timetable_sessions WHERE semester = :semester ORDER BY dayOfWeek ASC, startHour ASC")
    suspend fun getSessionsBySemesterOnce(semester: String): List<TimetableSessionEntity>

    @Query("SELECT * FROM historical_patterns ORDER BY attendanceScore DESC")
    fun observeHistoricalPatterns(): Flow<List<HistoricalPatternEntity>>

    @Query("SELECT * FROM historical_patterns ORDER BY attendanceScore DESC")
    suspend fun getHistoricalPatternsOnce(): List<HistoricalPatternEntity>

    @Query("SELECT * FROM schedule_audit_logs ORDER BY timestampMillis DESC LIMIT 40")
    fun observeAuditLogs(): Flow<List<ScheduleAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFaculty(items: List<FacultyEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRooms(items: List<RoomEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(items: List<TimetableSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(item: TimetableSessionEntity)

    @Update
    suspend fun updateSession(item: TimetableSessionEntity)

    @Query("DELETE FROM timetable_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: String)

    @Query("DELETE FROM timetable_sessions WHERE semester = :semester")
    suspend fun deleteSessionsBySemester(semester: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoricalPatterns(items: List<HistoricalPatternEntity>)

    @Insert
    suspend fun insertAuditLog(log: ScheduleAuditLogEntity)

    @Query("SELECT COUNT(*) FROM faculty")
    suspend fun getFacultyCount(): Int
}
