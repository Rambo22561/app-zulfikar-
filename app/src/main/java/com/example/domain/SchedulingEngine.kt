package com.example.domain

import com.example.data.local.FacultyEntity
import com.example.data.local.HistoricalPatternEntity
import com.example.data.local.RoomEntity
import com.example.data.local.TimetableSessionEntity
import kotlin.math.abs

object SchedulingEngine {

    private fun overlaps(a: TimetableSessionEntity, b: TimetableSessionEntity): Boolean {
        if (a.semester != b.semester || a.dayOfWeek != b.dayOfWeek) return false
        if (a.status == "Cancelled" || b.status == "Cancelled") return false
        val aEnd = a.startHour + a.durationHours
        val bEnd = b.startHour + b.durationHours
        return a.startHour < bEnd && b.startHour < aEnd
    }

    fun detectConflicts(
        sessions: List<TimetableSessionEntity>,
        faculty: List<FacultyEntity>,
        rooms: List<RoomEntity>
    ): List<ScheduleConflict> {
        val active = sessions.filter { it.status != "Cancelled" }
        val facultyMap = faculty.associateBy { it.id }
        val roomMap = rooms.associateBy { it.id }
        val conflicts = mutableListOf<ScheduleConflict>()
        val seenPairs = mutableSetOf<String>()

        for (i in active.indices) {
            val s1 = active[i]
            val room = roomMap[s1.roomId]
            if (room != null && s1.enrolledCount > room.capacity) {
                conflicts += ScheduleConflict(
                    id = "cap_${s1.id}",
                    type = ConflictType.OVER_CAPACITY,
                    primarySessionId = s1.id,
                    secondarySessionId = null,
                    title = "${s1.courseCode} exceeds ${room.code} capacity",
                    description = "${s1.enrolledCount} students enrolled, room ${room.code} seats ${room.capacity}.",
                    suggestedFix = "Move to a larger lecture hall."
                )
            }

            for (j in i + 1 until active.size) {
                val s2 = active[j]
                if (!overlaps(s1, s2)) continue
                val pairKey = listOf(s1.id, s2.id).sorted().joinToString("_")

                if (s1.roomId == s2.roomId && seenPairs.add("room_$pairKey")) {
                    val roomCode = roomMap[s1.roomId]?.code ?: s1.roomId
                    conflicts += ScheduleConflict(
                        id = "room_$pairKey",
                        type = ConflictType.ROOM_CLASH,
                        primarySessionId = s1.id,
                        secondarySessionId = s2.id,
                        title = "Room $roomCode double-booked (${DayUtils.dayShort(s1.dayOfWeek)})",
                        description = "${s1.courseCode} (${DayUtils.formatSlot(s1.startHour, s1.durationHours)}) clashes with ${s2.courseCode} (${DayUtils.formatSlot(s2.startHour, s2.durationHours)}).",
                        suggestedFix = "Shift ${s2.courseCode} to an open room or historical slot."
                    )
                }

                if (s1.facultyId == s2.facultyId && seenPairs.add("fac_$pairKey")) {
                    val facName = facultyMap[s1.facultyId]?.name ?: s1.facultyId
                    conflicts += ScheduleConflict(
                        id = "fac_$pairKey",
                        type = ConflictType.FACULTY_CLASH,
                        primarySessionId = s1.id,
                        secondarySessionId = s2.id,
                        title = "$facName double-booked (${DayUtils.dayShort(s1.dayOfWeek)})",
                        description = "${s1.courseCode} and ${s2.courseCode} overlap on ${DayUtils.dayFull(s1.dayOfWeek)}.",
                        suggestedFix = "Reassign or reschedule ${s2.courseCode}."
                    )
                }
            }
        }

        // Daily overload (> 6h in a single day for one faculty)
        active.groupBy { it.facultyId to it.dayOfWeek }.forEach { (key, daySessions) ->
            val total = daySessions.sumOf { it.durationHours }
            if (total > 6) {
                val facName = facultyMap[key.first]?.name ?: key.first
                conflicts += ScheduleConflict(
                    id = "overload_${key.first}_${key.second}",
                    type = ConflictType.DAILY_OVERLOAD,
                    primarySessionId = daySessions.last().id,
                    secondarySessionId = null,
                    title = "$facName overloaded on ${DayUtils.dayFull(key.second)}",
                    description = "$total teaching hours scheduled on ${DayUtils.dayShort(key.second)} (recommended max 6h/day).",
                    suggestedFix = "Move one ${DayUtils.dayShort(key.second)} session to a lighter day."
                )
            }
        }

        return conflicts
    }

    fun computeFacultyWorkloads(
        sessions: List<TimetableSessionEntity>,
        faculty: List<FacultyEntity>
    ): List<FacultyWorkload> {
        val active = sessions.filter { it.status != "Cancelled" }
        return faculty.map { member ->
            val mine = active.filter { it.facultyId == member.id }
            val totalHours = mine.sumOf { it.durationHours }
            val maxDay = mine.groupBy { it.dayOfWeek }.maxOfOrNull { (_, list) -> list.sumOf { it.durationHours } } ?: 0
            val matched = if (mine.isEmpty()) 100 else {
                val hits = mine.count { matchesPreferredWindow(it.startHour, member.preferredWindow) }
                (hits * 100) / mine.size
            }
            FacultyWorkload(
                faculty = member,
                scheduledHours = totalHours,
                sessionCount = mine.size,
                maxDayHours = maxDay,
                preferredWindowMatchPercent = matched
            )
        }.sortedByDescending { it.utilizationRatio }
    }

    private fun matchesPreferredWindow(startHour: Int, window: String): Boolean = when (window) {
        "Morning" -> startHour in 8..11
        "Midday" -> startHour in 11..14
        "Afternoon" -> startHour in 13..17
        else -> true
    }

    fun computeRoomStatuses(
        sessions: List<TimetableSessionEntity>,
        rooms: List<RoomEntity>,
        dayOfWeek: Int,
        hour: Int
    ): List<RoomAvailabilityItem> {
        val active = sessions.filter { it.status != "Cancelled" }
        return rooms.map { room ->
            val occupying = active.firstOrNull { s ->
                s.roomId == room.id && s.dayOfWeek == dayOfWeek && hour in s.startHour until (s.startHour + s.durationHours)
            }
            val totalWeekly = active.filter { it.roomId == room.id }.sumOf { it.durationHours }
            RoomAvailabilityItem(
                room = room,
                occupyingSession = occupying,
                occupyingFacultyName = occupying?.facultyId,
                totalWeeklyBookedHours = totalWeekly
            )
        }
    }

    fun generateRecommendations(
        sessions: List<TimetableSessionEntity>,
        faculty: List<FacultyEntity>,
        rooms: List<RoomEntity>,
        history: List<HistoricalPatternEntity>
    ): List<TimetableRecommendation> {
        val active = sessions.filter { it.status != "Cancelled" }
        val conflicts = detectConflicts(active, faculty, rooms)
        val roomMap = rooms.associateBy { it.id }
        val facultyMap = faculty.associateBy { it.id }
        val histMap = history.associateBy { it.courseCode }
        val recommendations = mutableListOf<TimetableRecommendation>()
        val usedSessionIds = mutableSetOf<String>()

        conflicts.forEach { conflict ->
            val targetId = conflict.secondarySessionId ?: conflict.primarySessionId
            if (!usedSessionIds.add(targetId)) return@forEach
            val session = active.firstOrNull { it.id == targetId } ?: return@forEach
            val hist = histMap[session.courseCode]

            val candidate = findBestSlot(
                session = session,
                others = active.filter { it.id != session.id },
                rooms = rooms,
                faculty = faculty,
                hist = hist
            ) ?: return@forEach

            val (newDay, newHour, newRoomId, newFacultyId) = candidate
            val newRoomCode = roomMap[newRoomId]?.code ?: newRoomId
            val newFacName = facultyMap[newFacultyId]?.name ?: newFacultyId

            val evidence = if (hist != null) {
                "Historical ${hist.semester}: ${hist.attendanceScore}% attendance & ${hist.conflictFreeRate}% conflict-free rate."
            } else {
                "Matches ${facultyMap[newFacultyId]?.preferredWindow ?: "preferred"} faculty window & ${roomMap[newRoomId]?.capacity ?: 40}-seat capacity."
            }

            recommendations += TimetableRecommendation(
                id = "rec_${session.id}",
                title = "Reschedule ${session.courseCode} to ${DayUtils.dayShort(newDay)} ${"%02d:00".format(newHour)} ($newRoomCode)",
                rationale = "Resolves ${conflict.type.label.lowercase()} and assigns $newFacName with zero overlap.",
                historicalEvidence = evidence,
                impactBadge = "Resolves ${conflict.type.label}",
                targetSessionId = session.id,
                recommendedDay = newDay,
                recommendedStartHour = newHour,
                recommendedRoomId = newRoomId,
                recommendedFacultyId = newFacultyId
            )
        }

        // Also recommend workload balancing or historical window alignment if < 4 recs
        if (recommendations.size < 4) {
            val workloads = computeFacultyWorkloads(active, faculty)
            val overloaded = workloads.firstOrNull { it.maxDayHours > 4 || it.scheduledHours > it.faculty.maxWeeklyHours }
            if (overloaded != null) {
                val candidateSession = active
                    .filter { it.facultyId == overloaded.faculty.id && it.id !in usedSessionIds }
                    .maxByOrNull { s ->
                        active.filter { it.facultyId == overloaded.faculty.id && it.dayOfWeek == s.dayOfWeek }
                            .sumOf { it.durationHours }
                    }
                if (candidateSession != null) {
                    val hist = histMap[candidateSession.courseCode]
                    val slot = findBestSlot(
                        session = candidateSession,
                        others = active.filter { it.id != candidateSession.id },
                        rooms = rooms,
                        faculty = faculty,
                        hist = hist,
                        avoidDay = candidateSession.dayOfWeek
                    )
                    if (slot != null) {
                        usedSessionIds.add(candidateSession.id)
                        val newRoomCode = roomMap[slot.third]?.code ?: slot.third
                        val newFacName = facultyMap[slot.fourth]?.name ?: slot.fourth
                        recommendations += TimetableRecommendation(
                            id = "rec_bal_${candidateSession.id}",
                            title = "Rebalance ${candidateSession.courseCode} to ${DayUtils.dayShort(slot.first)} ${"%02d:00".format(slot.second)} ($newRoomCode)",
                            rationale = "Reduces ${overloaded.faculty.name}'s peak daily load (${overloaded.maxDayHours}h) and assigns $newFacName.",
                            historicalEvidence = hist?.let { "Based on ${it.semester} workload benchmark (${it.attendanceScore}% engagement)." }
                                ?: "Improves weekly teaching balance across ${overloaded.faculty.department}.",
                            impactBadge = "Balances Workload",
                            targetSessionId = candidateSession.id,
                            recommendedDay = slot.first,
                            recommendedStartHour = slot.second,
                            recommendedRoomId = slot.third,
                            recommendedFacultyId = slot.fourth
                        )
                    }
                }
            }
        }

        return recommendations
    }

    private data class SlotQuad(
        val first: Int,
        val second: Int,
        val third: String,
        val fourth: String
    )

    private fun findBestSlot(
        session: TimetableSessionEntity,
        others: List<TimetableSessionEntity>,
        rooms: List<RoomEntity>,
        faculty: List<FacultyEntity>,
        hist: HistoricalPatternEntity?,
        avoidDay: Int? = null
    ): SlotQuad? {
        val candidateFacultyIds = buildList {
            if (hist != null) add(hist.facultyId)
            add(session.facultyId)
            faculty.filter { it.department == session.department && it.id != session.facultyId }
                .forEach { add(it.id) }
        }.distinct()

        val candidateRooms = rooms
            .filter { it.capacity >= session.enrolledCount }
            .sortedBy { abs(it.capacity - session.enrolledCount) }

        val candidateDays = buildList {
            if (hist != null && hist.preferredDay != avoidDay) add(hist.preferredDay)
            for (d in 1..5) if (d != avoidDay) add(d)
        }.distinct()

        val candidateHours = buildList {
            if (hist != null) add(hist.preferredStartHour)
            addAll(listOf(9, 10, 11, 13, 14, 15, 8, 16))
        }.distinct()

        for (facId in candidateFacultyIds) {
            val facHours = others.filter { it.facultyId == facId }.sumOf { it.durationHours }
            val facMax = faculty.firstOrNull { it.id == facId }?.maxWeeklyHours ?: 14
            if (facHours + session.durationHours > facMax + 2) continue

            for (day in candidateDays) {
                val dayFacHours = others.filter { it.facultyId == facId && it.dayOfWeek == day }.sumOf { it.durationHours }
                if (dayFacHours + session.durationHours > 6) continue

                for (hour in candidateHours) {
                    val orderedRooms = if (hist != null) {
                        candidateRooms.sortedByDescending { it.id == hist.preferredRoomId }
                    } else {
                        candidateRooms
                    }
                    for (room in orderedRooms) {
                        val trial = session.copy(
                            facultyId = facId,
                            roomId = room.id,
                            dayOfWeek = day,
                            startHour = hour
                        )
                        val clash = others.any { other ->
                            overlaps(trial, other) && (other.roomId == trial.roomId || other.facultyId == trial.facultyId)
                        }
                        if (!clash) {
                            return SlotQuad(day, hour, room.id, facId)
                        }
                    }
                }
            }
        }
        return null
    }

    fun buildAutoOptimizeUpdates(
        sessions: List<TimetableSessionEntity>,
        faculty: List<FacultyEntity>,
        rooms: List<RoomEntity>,
        history: List<HistoricalPatternEntity>
    ): List<TimetableSessionEntity> {
        val working = sessions.toMutableList()
        val updated = mutableListOf<TimetableSessionEntity>()
        val histMap = history.associateBy { it.courseCode }

        var guard = 0
        while (guard < 10) {
            guard++
            val conflicts = detectConflicts(working, faculty, rooms)
            if (conflicts.isEmpty()) break
            val targetId = conflicts.first().let { it.secondarySessionId ?: it.primarySessionId }
            val idx = working.indexOfFirst { it.id == targetId }
            if (idx < 0) break
            val target = working[idx]
            val slot = findBestSlot(
                session = target,
                others = working.filterIndexed { index, _ -> index != idx },
                rooms = rooms,
                faculty = faculty,
                hist = histMap[target.courseCode],
                avoidDay = if (conflicts.first().type == ConflictType.DAILY_OVERLOAD) target.dayOfWeek else null
            ) ?: break

            val fixed = target.copy(
                dayOfWeek = slot.first,
                startHour = slot.second,
                roomId = slot.third,
                facultyId = slot.fourth,
                status = "Auto-Updated",
                notes = "Auto-optimized from historical & workload data"
            )
            working[idx] = fixed
            updated.removeAll { it.id == fixed.id }
            updated.add(fixed)
        }
        return updated
    }

    fun generateSemesterFromHistory(
        targetSemester: String,
        faculty: List<FacultyEntity>,
        rooms: List<RoomEntity>,
        history: List<HistoricalPatternEntity>
    ): List<TimetableSessionEntity> {
        val generated = mutableListOf<TimetableSessionEntity>()
        history.forEachIndexed { index, pattern ->
            val base = TimetableSessionEntity(
                id = "gen_${targetSemester.replace(" ", "_").lowercase()}_$index",
                semester = targetSemester,
                courseCode = pattern.courseCode,
                courseTitle = pattern.courseTitle,
                section = "Sec A",
                department = pattern.department,
                facultyId = pattern.facultyId,
                roomId = pattern.preferredRoomId,
                dayOfWeek = pattern.preferredDay,
                startHour = pattern.preferredStartHour,
                durationHours = pattern.durationHours,
                enrolledCount = pattern.avgEnrolled,
                status = "Auto-Updated",
                notes = "Generated from ${pattern.semester} (${pattern.attendanceScore}% attendance)"
            )
            val roomCap = rooms.firstOrNull { it.id == base.roomId }?.capacity ?: 0
            val dayHours = generated.filter { it.facultyId == base.facultyId && it.dayOfWeek == base.dayOfWeek }
                .sumOf { it.durationHours }
            val clash = (base.enrolledCount > roomCap) ||
                (dayHours + base.durationHours > 6) ||
                generated.any { other ->
                    overlaps(base, other) && (other.roomId == base.roomId || other.facultyId == base.facultyId)
                }
            val finalSession = if (!clash) {
                base
            } else {
                val slot = findBestSlot(base, generated, rooms, faculty, pattern)
                if (slot != null) {
                    base.copy(
                        dayOfWeek = slot.first,
                        startHour = slot.second,
                        roomId = slot.third,
                        facultyId = slot.fourth
                    )
                } else {
                    base
                }
            }
            generated.add(finalSession)
        }
        return generated
    }
}
