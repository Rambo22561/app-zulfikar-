package com.example.data.repository

import com.example.data.local.FacultyEntity
import com.example.data.local.HistoricalPatternEntity
import com.example.data.local.RoomEntity
import com.example.data.local.TimetableSessionEntity
import com.example.domain.ChatMessage
import com.example.domain.ChatMetricTile
import com.example.domain.DayUtils
import com.example.domain.SchedulingEngine
import com.example.domain.TimetableRecommendation
import kotlinx.coroutines.delay

/**
 * Unified AI interface for natural-language chatbot control and intelligent timetable recommendations.
 * Because Firebase setup was declined, this is backed by [PlaceholderAiRepository] which performs
 * local institutional queries and scheduling commands with clearly labeled sample AI responses.
 */
interface AiRepository {
    val isCloudAiConnected: Boolean
    suspend fun getRecommendations(
        sessions: List<TimetableSessionEntity>,
        faculty: List<FacultyEntity>,
        rooms: List<RoomEntity>,
        history: List<HistoricalPatternEntity>
    ): List<TimetableRecommendation>

    suspend fun processNaturalLanguageCommand(
        query: String,
        activeSemester: String,
        currentFaculty: FacultyEntity?,
        sessions: List<TimetableSessionEntity>,
        faculty: List<FacultyEntity>,
        rooms: List<RoomEntity>,
        history: List<HistoricalPatternEntity>
    ): ChatMessage
}

class PlaceholderAiRepository(
    private val timetableRepository: TimetableRepository
) : AiRepository {

    override val isCloudAiConnected: Boolean = false

    override suspend fun getRecommendations(
        sessions: List<TimetableSessionEntity>,
        faculty: List<FacultyEntity>,
        rooms: List<RoomEntity>,
        history: List<HistoricalPatternEntity>
    ): List<TimetableRecommendation> {
        return SchedulingEngine.generateRecommendations(sessions, faculty, rooms, history)
    }

    override suspend fun processNaturalLanguageCommand(
        query: String,
        activeSemester: String,
        currentFaculty: FacultyEntity?,
        sessions: List<TimetableSessionEntity>,
        faculty: List<FacultyEntity>,
        rooms: List<RoomEntity>,
        history: List<HistoricalPatternEntity>
    ): ChatMessage {
        delay(220) // brief natural feel for local command processing
        val lower = query.trim().lowercase()
        val actorName = currentFaculty?.name ?: "SSO Assistant"
        val semesterSessions = sessions.filter { it.semester == activeSemester && it.status != "Cancelled" }
        val conflicts = SchedulingEngine.detectConflicts(semesterSessions, faculty, rooms)
        val totalHours = semesterSessions.sumOf { it.durationHours }

        // 1. Switch SSO faculty profile via natural language
        if (containsAny(lower, "switch to ", "sign in as ", "login as ", "impersonate ")) {
            val matchedFaculty = faculty.firstOrNull { member ->
                val lastName = member.name.lowercase().split(" ").last()
                lastName in lower || member.ssoBadgeId.lowercase() in lower
            }
            if (matchedFaculty != null) {
                timetableRepository.signInFaculty(matchedFaculty.id)
                return ChatMessage(
                    id = "bot_${System.currentTimeMillis()}",
                    isUser = false,
                    text = "[Sample Local Assistant] Switched active SSO session to ${matchedFaculty.name} (${matchedFaculty.department}, ${matchedFaculty.ssoBadgeId}).",
                    metrics = listOf(
                        ChatMetricTile("Faculty", matchedFaculty.name),
                        ChatMetricTile("Department", matchedFaculty.department)
                    ),
                    navigationTarget = "timetable",
                    navigationLabel = "Open My Schedule",
                    isSampleAiBadge = true
                )
            }
        }

        // 2. Switch semester via natural language
        if (containsAny(lower, "switch semester", "show fall", "show spring", "open fall", "open spring")) {
            val targetSem = if ("spring" in lower) "Spring 2027" else "Fall 2026"
            timetableRepository.setActiveSemester(targetSem)
            val count = sessions.count { it.semester == targetSem && it.status != "Cancelled" }
            return ChatMessage(
                id = "bot_${System.currentTimeMillis()}",
                isUser = false,
                text = "[Sample Local Assistant] Switched active timetable view to $targetSem ($count active sessions).",
                metrics = listOf(
                    ChatMetricTile("Semester", targetSem),
                    ChatMetricTile("Sessions", "$count")
                ),
                navigationTarget = "timetable",
                navigationLabel = "View $targetSem",
                isSampleAiBadge = true
            )
        }

        // 3. Auto-resolve / optimize conflicts command
        if (containsAny(lower, "resolve", "fix conflict", "optimize", "auto update", "auto-update", "rebalance")) {
            val fixedCount = timetableRepository.autoOptimizeSemester(
                semester = activeSemester,
                actorName = actorName,
                source = "Universal Chatbot"
            )
            val reply = if (fixedCount > 0) {
                "[Sample Local Assistant] Auto-updated $fixedCount session(s) in $activeSemester using historical timetable data and faculty preferences to clear scheduling conflicts."
            } else {
                "[Sample Local Assistant] $activeSemester already has zero scheduling conflicts across ${semesterSessions.size} active sessions."
            }
            return ChatMessage(
                id = "bot_${System.currentTimeMillis()}",
                isUser = false,
                text = reply,
                metrics = listOf(
                    ChatMetricTile("Updated Sessions", "$fixedCount"),
                    ChatMetricTile("Semester", activeSemester),
                    ChatMetricTile("Total Hours", "${totalHours}h")
                ),
                navigationTarget = "timetable",
                navigationLabel = "View Updated Timetable",
                isSampleAiBadge = true
            )
        }

        // 4. Generate next semester from historical data
        if (containsAny(lower, "generate", "next semester", "spring 2027", "new semester", "prepare timetable")) {
            val targetSem = if ("fall" in lower) "Fall 2026" else "Spring 2027"
            val created = timetableRepository.generateSemesterFromHistory(
                targetSemester = targetSem,
                actorName = actorName,
                source = "Universal Chatbot"
            )
            return ChatMessage(
                id = "bot_${System.currentTimeMillis()}",
                isUser = false,
                text = "[Sample Local Assistant] Generated $created conflict-free sessions for $targetSem based on historical attendance and faculty window patterns, and switched your active semester view.",
                metrics = listOf(
                    ChatMetricTile("Target Semester", targetSem),
                    ChatMetricTile("Sessions Created", "$created"),
                    ChatMetricTile("Conflicts", "0")
                ),
                navigationTarget = "timetable",
                navigationLabel = "Open $targetSem Timetable",
                isSampleAiBadge = true
            )
        }

        // 5. Move / Reschedule an existing class via natural language
        if (containsAny(lower, "move ", "reschedule ", "shift ")) {
            val codeMatch = extractCourseCode(query)
            val target = codeMatch?.let { code ->
                semesterSessions.firstOrNull { it.courseCode.equals(code, ignoreCase = true) }
            }
            if (target != null) {
                val newDay = parseDayFromText(lower) ?: target.dayOfWeek
                val newHour = parseHourFromText(lower) ?: target.startHour
                val matchedRoom = rooms.firstOrNull { room ->
                    room.code.lowercase() in lower || room.code.replace("-", "").lowercase() in lower
                } ?: rooms.firstOrNull { it.id == target.roomId } ?: rooms.first()

                val updated = target.copy(
                    dayOfWeek = newDay,
                    startHour = newHour,
                    roomId = matchedRoom.id,
                    status = "Auto-Updated",
                    notes = "Rescheduled via Universal Chatbot"
                )
                timetableRepository.upsertSession(updated, actorName, source = "Universal Chatbot")
                return ChatMessage(
                    id = "bot_${System.currentTimeMillis()}",
                    isUser = false,
                    text = "[Sample Local Assistant] Moved ${updated.courseCode} to ${DayUtils.dayFull(newDay)} at ${DayUtils.formatSlot(newHour, updated.durationHours)} in Room ${matchedRoom.code}.",
                    metrics = listOf(
                        ChatMetricTile("Course", updated.courseCode),
                        ChatMetricTile("New Slot", "${DayUtils.dayShort(newDay)} ${"%02d:00".format(newHour)}"),
                        ChatMetricTile("Room", matchedRoom.code)
                    ),
                    navigationTarget = "timetable",
                    navigationLabel = "Inspect Updated Slot",
                    isSampleAiBadge = true
                )
            }
        }

        // 6. Restore a cancelled class
        if (containsAny(lower, "restore ", "uncancel ", "reinstate ")) {
            val codeMatch = extractCourseCode(query)
            val target = codeMatch?.let { code ->
                sessions.firstOrNull {
                    it.semester == activeSemester &&
                        it.courseCode.equals(code, ignoreCase = true) &&
                        it.status == "Cancelled"
                }
            }
            if (target != null) {
                timetableRepository.toggleCancelSession(target, actorName, source = "Universal Chatbot")
                return ChatMessage(
                    id = "bot_${System.currentTimeMillis()}",
                    isUser = false,
                    text = "[Sample Local Assistant] Restored ${target.courseCode} to active schedule in $activeSemester.",
                    metrics = listOf(
                        ChatMetricTile("Course", target.courseCode),
                        ChatMetricTile("Status", "Scheduled")
                    ),
                    navigationTarget = "timetable",
                    navigationLabel = "View Timetable",
                    isSampleAiBadge = true
                )
            }
        }

        // 7. Schedule / Add a class via natural language
        if (containsAny(lower, "schedule ", "add class", "add course", "book room", "create class")) {
            val courseMatch = extractCourseCode(query) ?: "CS-299"
            val day = parseDayFromText(lower) ?: 3
            val hour = parseHourFromText(lower) ?: 10
            val matchedRoom = rooms.firstOrNull { room ->
                room.code.lowercase() in lower || room.code.replace("-", "").lowercase() in lower
            } ?: rooms.firstOrNull { rm ->
                semesterSessions.none { s ->
                    s.roomId == rm.id && s.dayOfWeek == day && hour in s.startHour until (s.startHour + s.durationHours)
                }
            } ?: rooms.first()

            val matchedFaculty = faculty.firstOrNull { member ->
                member.name.lowercase().split(" ").last() in lower
            } ?: currentFaculty ?: faculty.first()

            val newSession = TimetableSessionEntity(
                id = "",
                semester = activeSemester,
                courseCode = courseMatch,
                courseTitle = "Special Topics ($courseMatch)",
                section = "Sec A",
                department = matchedFaculty.department,
                facultyId = matchedFaculty.id,
                roomId = matchedRoom.id,
                dayOfWeek = day,
                startHour = hour,
                durationHours = 2,
                enrolledCount = minOf(35, matchedRoom.capacity),
                status = "Auto-Updated",
                notes = "Scheduled via Universal Chatbot"
            )
            timetableRepository.upsertSession(newSession, actorName, source = "Universal Chatbot")

            return ChatMessage(
                id = "bot_${System.currentTimeMillis()}",
                isUser = false,
                text = "[Sample Local Assistant] Scheduled $courseMatch with ${matchedFaculty.name} on ${DayUtils.dayFull(day)} at ${DayUtils.formatSlot(hour, 2)} in Room ${matchedRoom.code} ($activeSemester).",
                metrics = listOf(
                    ChatMetricTile("Course", courseMatch),
                    ChatMetricTile("Day & Time", "${DayUtils.dayShort(day)} ${"%02d:00".format(hour)}"),
                    ChatMetricTile("Room", matchedRoom.code)
                ),
                navigationTarget = "timetable",
                navigationLabel = "Inspect in Timetable",
                isSampleAiBadge = true
            )
        }

        // 8. Cancel or drop a course session
        if (containsAny(lower, "cancel ", "remove ", "drop ")) {
            val codeMatch = extractCourseCode(query)
            val target = if (codeMatch != null) {
                semesterSessions.firstOrNull { it.courseCode.equals(codeMatch, ignoreCase = true) }
            } else null

            return if (target != null) {
                timetableRepository.toggleCancelSession(target, actorName, source = "Universal Chatbot")
                ChatMessage(
                    id = "bot_${System.currentTimeMillis()}",
                    isUser = false,
                    text = "[Sample Local Assistant] Marked ${target.courseCode} (${DayUtils.dayShort(target.dayOfWeek)} ${"%02d:00".format(target.startHour)}) as Cancelled in $activeSemester.",
                    metrics = listOf(
                        ChatMetricTile("Course", target.courseCode),
                        ChatMetricTile("Status", "Cancelled")
                    ),
                    navigationTarget = "timetable",
                    navigationLabel = "View Timetable",
                    isSampleAiBadge = true
                )
            } else {
                ChatMessage(
                    id = "bot_${System.currentTimeMillis()}",
                    isUser = false,
                    text = "[Sample Local Assistant] Specify an active course code to cancel (for example: \"Cancel MA-204\").",
                    isSampleAiBadge = true
                )
            }
        }

        // 9. Query specific conflicts
        if (containsAny(lower, "conflict", "clash", "overlap", "double book")) {
            val details = if (conflicts.isEmpty()) {
                "Zero scheduling conflicts detected in $activeSemester."
            } else {
                conflicts.joinToString(" | ") { "${it.title}: ${it.suggestedFix}" }
            }
            return ChatMessage(
                id = "bot_${System.currentTimeMillis()}",
                isUser = false,
                text = "[Sample Local Assistant] $details",
                metrics = listOf(
                    ChatMetricTile("Conflicts", "${conflicts.size}"),
                    ChatMetricTile("Semester", activeSemester)
                ),
                navigationTarget = "insights",
                navigationLabel = "Open Recommendations",
                isSampleAiBadge = true
            )
        }

        // 10. Query specific faculty member OR total faculty workload
        val mentionedFaculty = faculty.firstOrNull { member ->
            member.name.lowercase().split(" ").last() in lower
        }
        if (mentionedFaculty != null) {
            val facSessions = semesterSessions.filter { it.facultyId == mentionedFaculty.id }
            val facHours = facSessions.sumOf { it.durationHours }
            val courseList = facSessions.joinToString(", ") {
                "${it.courseCode} (${DayUtils.dayShort(it.dayOfWeek)} ${"%02d:00".format(it.startHour)})"
            }.ifEmpty { "No classes assigned" }
            return ChatMessage(
                id = "bot_${System.currentTimeMillis()}",
                isUser = false,
                text = "[Sample Local Assistant] ${mentionedFaculty.name} (${mentionedFaculty.department}) teaches $facHours of ${mentionedFaculty.maxWeeklyHours}h max weekly in $activeSemester: $courseList.",
                metrics = listOf(
                    ChatMetricTile("Scheduled", "${facHours}h"),
                    ChatMetricTile("Max Load", "${mentionedFaculty.maxWeeklyHours}h"),
                    ChatMetricTile("Classes", "${facSessions.size}")
                ),
                navigationTarget = "insights",
                navigationLabel = "Open Workload Analytics",
                isSampleAiBadge = true
            )
        }

        if (containsAny(lower, "faculty", "professor", "teacher", "workload", "staff")) {
            val workloads = SchedulingEngine.computeFacultyWorkloads(semesterSessions, faculty)
            val overloaded = workloads.count { it.scheduledHours > it.faculty.maxWeeklyHours || it.maxDayHours > 6 }
            val avgHours = if (faculty.isNotEmpty()) totalHours.toFloat() / faculty.size else 0f
            val topFaculty = workloads.take(3).joinToString("; ") {
                "${it.faculty.name}: ${it.scheduledHours}/${it.faculty.maxWeeklyHours}h"
            }
            return ChatMessage(
                id = "bot_${System.currentTimeMillis()}",
                isUser = false,
                text = "[Sample Local Assistant] There are ${faculty.size} SSO faculty members registered across ${faculty.map { it.department }.distinct().size} departments. Top loads in $activeSemester: $topFaculty.",
                metrics = listOf(
                    ChatMetricTile("Faculty Members", "${faculty.size}"),
                    ChatMetricTile("Avg Weekly Load", "%.1fh".format(avgHours)),
                    ChatMetricTile("Overloaded", "$overloaded")
                ),
                navigationTarget = "insights",
                navigationLabel = "Open Workload Analytics",
                isSampleAiBadge = true
            )
        }

        // 11. Query: Rooms available vs occupied
        if (containsAny(lower, "room", "available", "occupied", "classroom", "lab")) {
            val queryDay = parseDayFromText(lower) ?: 1
            val queryHour = parseHourFromText(lower) ?: 10
            val statuses = SchedulingEngine.computeRoomStatuses(semesterSessions, rooms, queryDay, queryHour)
            val available = statuses.filter { it.isAvailable }
            val occupied = statuses.filterNot { it.isAvailable }
            val availableList = available.take(4).joinToString(", ") { it.room.code }
            return ChatMessage(
                id = "bot_${System.currentTimeMillis()}",
                isUser = false,
                text = "[Sample Local Assistant] For ${DayUtils.dayFull(queryDay)} at ${"%02d:00".format(queryHour)} ($activeSemester): ${available.size} of ${rooms.size} rooms are available ($availableList${if (available.size > 4) ", ..." else ""}) and ${occupied.size} are occupied.",
                metrics = listOf(
                    ChatMetricTile("Total Rooms", "${rooms.size}"),
                    ChatMetricTile("Available", "${available.size}"),
                    ChatMetricTile("Occupied", "${occupied.size}")
                ),
                navigationTarget = "insights",
                navigationLabel = "Open Room Matrix",
                isSampleAiBadge = true
            )
        }

        // 12. Query: Total course hours scheduled & general overview
        if (containsAny(lower, "hour", "total", "course", "summary", "overview", "status")) {
            val roomHoursUsed = semesterSessions.sumOf { it.durationHours }
            return ChatMessage(
                id = "bot_${System.currentTimeMillis()}",
                isUser = false,
                text = "[Sample Local Assistant] In $activeSemester, there are ${semesterSessions.size} active course sessions totaling $roomHoursUsed scheduled course hours across ${faculty.size} faculty members and ${rooms.size} rooms, with ${conflicts.size} active conflict(s).",
                metrics = listOf(
                    ChatMetricTile("Course Hours", "${roomHoursUsed}h"),
                    ChatMetricTile("Active Sessions", "${semesterSessions.size}"),
                    ChatMetricTile("Conflicts", "${conflicts.size}"),
                    ChatMetricTile("Faculty", "${faculty.size}")
                ),
                navigationTarget = if (conflicts.isNotEmpty()) "insights" else "timetable",
                navigationLabel = if (conflicts.isNotEmpty()) "Review Conflicts" else "View Timetable",
                isSampleAiBadge = true
            )
        }

        // 13. Navigation commands
        if (containsAny(lower, "open ", "go to ", "show ", "navigate")) {
            val target = when {
                containsAny(lower, "insight", "analytic", "recommendation", "workload", "room") -> "insights"
                else -> "timetable"
            }
            val label = if (target == "insights") "Open Analytics & Recommendations" else "Open Timetable"
            return ChatMessage(
                id = "bot_${System.currentTimeMillis()}",
                isUser = false,
                text = "[Sample Local Assistant] Ready to open the requested workspace section for $activeSemester.",
                navigationTarget = target,
                navigationLabel = label,
                isSampleAiBadge = true
            )
        }

        // Default institutional snapshot + command guide
        return ChatMessage(
            id = "bot_${System.currentTimeMillis()}",
            isUser = false,
            text = "[Sample Local Assistant] Here is the live $activeSemester snapshot. You can ask about faculty counts, available/occupied rooms, total course hours, or say \"Move CS-301 to Thu 14:00\", \"Cancel MA-204\", \"Auto-resolve conflicts\", \"Switch to Prof. Thorne\", or \"Generate Spring 2027\".",
            metrics = listOf(
                ChatMetricTile("Faculty", "${faculty.size}"),
                ChatMetricTile("Rooms", "${rooms.size}"),
                ChatMetricTile("Course Hours", "${totalHours}h"),
                ChatMetricTile("Conflicts", "${conflicts.size}")
            ),
            isSampleAiBadge = true
        )
    }

    private fun extractCourseCode(text: String): String? =
        Regex("\\b([A-Za-z]{2,4}-?\\d{3})\\b").find(text)?.value?.uppercase()
            ?.let { if ("-" in it) it else it.replaceFirst(Regex("([A-Z]+)(\\d+)"), "$1-$2") }

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { it in text }

    private fun parseDayFromText(text: String): Int? = when {
        "mon" in text -> 1
        "tue" in text -> 2
        "wed" in text -> 3
        "thu" in text -> 4
        "fri" in text -> 5
        else -> null
    }

    private fun parseHourFromText(text: String): Int? {
        val match = Regex("\\b(8|9|10|11|12|13|14|15|16|17|1|2|3|4|5)(?::00)?\\s*(am|pm)?\\b").find(text)
            ?: return null
        var h = match.groupValues[1].toIntOrNull() ?: return null
        val meridiem = match.groupValues[2]
        if (meridiem == "pm" && h < 12) h += 12
        else if (meridiem.isEmpty() && h in 1..5) h += 12
        return h.coerceIn(8, 17)
    }
}
