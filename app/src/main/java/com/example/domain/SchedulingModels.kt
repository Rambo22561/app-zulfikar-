package com.example.domain

import com.example.data.local.FacultyEntity
import com.example.data.local.RoomEntity
import com.example.data.local.TimetableSessionEntity

enum class ConflictType(val label: String) {
    ROOM_CLASH("Room Double-Booked"),
    FACULTY_CLASH("Faculty Overlap"),
    OVER_CAPACITY("Exceeds Room Capacity"),
    DAILY_OVERLOAD("Daily Overload (>6h)")
}

data class ScheduleConflict(
    val id: String,
    val type: ConflictType,
    val primarySessionId: String,
    val secondarySessionId: String?,
    val title: String,
    val description: String,
    val suggestedFix: String
)

data class FacultyWorkload(
    val faculty: FacultyEntity,
    val scheduledHours: Int,
    val sessionCount: Int,
    val maxDayHours: Int,
    val preferredWindowMatchPercent: Int
) {
    val utilizationRatio: Float
        get() = if (faculty.maxWeeklyHours > 0) scheduledHours.toFloat() / faculty.maxWeeklyHours else 0f

    val statusLabel: String
        get() = when {
            scheduledHours > faculty.maxWeeklyHours -> "Overloaded"
            scheduledHours >= (faculty.maxWeeklyHours * 0.75f) -> "Balanced"
            scheduledHours == 0 -> "Unassigned"
            else -> "Light Load"
        }
}

data class RoomAvailabilityItem(
    val room: RoomEntity,
    val occupyingSession: TimetableSessionEntity?,
    val occupyingFacultyName: String?,
    val totalWeeklyBookedHours: Int
) {
    val isAvailable: Boolean get() = occupyingSession == null
}

data class TimetableRecommendation(
    val id: String,
    val title: String,
    val rationale: String,
    val historicalEvidence: String,
    val impactBadge: String,
    val targetSessionId: String,
    val recommendedDay: Int,
    val recommendedStartHour: Int,
    val recommendedRoomId: String,
    val recommendedFacultyId: String
)

data class ChatMetricTile(
    val label: String,
    val value: String
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val metrics: List<ChatMetricTile> = emptyList(),
    val navigationTarget: String? = null,
    val navigationLabel: String? = null,
    val isSampleAiBadge: Boolean = false
)

object DayUtils {
    val days = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri")

    fun dayShort(day: Int): String = when (day) {
        1 -> "Mon"
        2 -> "Tue"
        3 -> "Wed"
        4 -> "Thu"
        5 -> "Fri"
        else -> "Day $day"
    }

    fun dayFull(day: Int): String = when (day) {
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        else -> "Day $day"
    }

    fun formatSlot(startHour: Int, durationHours: Int): String {
        val endHour = startHour + durationHours
        return "%02d:00 – %02d:00".format(startHour, endHour)
    }
}
