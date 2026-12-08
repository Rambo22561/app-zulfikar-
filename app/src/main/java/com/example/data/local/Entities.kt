package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "faculty")
data class FacultyEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String,
    val department: String,
    val roleTitle: String,
    val maxWeeklyHours: Int,
    val preferredWindow: String, // "Morning", "Midday", "Afternoon", "Flexible"
    val ssoBadgeId: String,
    val isCoordinator: Boolean = false
)

@Entity(tableName = "rooms")
data class RoomEntity(
    @PrimaryKey val id: String,
    val code: String,
    val building: String,
    val roomType: String, // "Lecture Hall", "Computer Lab", "Seminar Room", "Smart Studio"
    val capacity: Int,
    val equipment: String
)

@Entity(tableName = "timetable_sessions")
data class TimetableSessionEntity(
    @PrimaryKey val id: String,
    val semester: String, // e.g. "Fall 2026", "Spring 2027"
    val courseCode: String,
    val courseTitle: String,
    val section: String,
    val department: String,
    val facultyId: String,
    val roomId: String,
    val dayOfWeek: Int, // 1 = Mon .. 5 = Fri
    val startHour: Int, // 8 .. 17
    val durationHours: Int, // 1 or 2
    val enrolledCount: Int,
    val status: String = "Scheduled", // "Scheduled", "Auto-Updated", "Cancelled"
    val notes: String = ""
)

@Entity(tableName = "historical_patterns")
data class HistoricalPatternEntity(
    @PrimaryKey val id: String,
    val semester: String, // "Spring 2026", "Fall 2025", "Spring 2025"
    val courseCode: String,
    val courseTitle: String,
    val department: String,
    val facultyId: String,
    val preferredRoomId: String,
    val preferredDay: Int,
    val preferredStartHour: Int,
    val durationHours: Int,
    val avgEnrolled: Int,
    val attendanceScore: Int, // 0..100
    val conflictFreeRate: Int // 0..100
)

@Entity(tableName = "schedule_audit_logs")
data class ScheduleAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val actorName: String,
    val actionSummary: String,
    val source: String // "Manual", "Auto-Scheduler", "Universal Chatbot"
)
