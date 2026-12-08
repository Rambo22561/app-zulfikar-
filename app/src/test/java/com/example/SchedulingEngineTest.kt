package com.example

import com.example.data.local.SeedData
import com.example.domain.SchedulingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SchedulingEngineTest {

    @Test
    fun detectConflicts_findsSeededConflicts() {
        val conflicts = SchedulingEngine.detectConflicts(
            sessions = SeedData.sessions,
            faculty = SeedData.faculty,
            rooms = SeedData.rooms
        )
        assertTrue("Expected seeded timetable to have at least 2 conflicts", conflicts.size >= 2)
    }

    @Test
    fun autoOptimizeUpdates_clearsAllConflicts() {
        val updates = SchedulingEngine.buildAutoOptimizeUpdates(
            sessions = SeedData.sessions,
            faculty = SeedData.faculty,
            rooms = SeedData.rooms,
            history = SeedData.historicalPatterns
        )
        assertTrue("Expected auto-optimizer to produce updates", updates.isNotEmpty())

        val updateMap = updates.associateBy { it.id }
        val resolvedSessions = SeedData.sessions.map { updateMap[it.id] ?: it }
        val remainingConflicts = SchedulingEngine.detectConflicts(
            sessions = resolvedSessions,
            faculty = SeedData.faculty,
            rooms = SeedData.rooms
        )
        assertEquals("Expected zero remaining conflicts after auto-optimization", 0, remainingConflicts.size)
    }

    @Test
    fun generateSemesterFromHistory_createsConflictFreeSpringSchedule() {
        val springSessions = SchedulingEngine.generateSemesterFromHistory(
            targetSemester = "Spring 2027",
            faculty = SeedData.faculty,
            rooms = SeedData.rooms,
            history = SeedData.historicalPatterns
        )
        assertEquals(SeedData.historicalPatterns.size, springSessions.size)
        val conflicts = SchedulingEngine.detectConflicts(
            sessions = springSessions,
            faculty = SeedData.faculty,
            rooms = SeedData.rooms
        )
        assertEquals("Expected generated semester to be conflict-free", 0, conflicts.size)
    }

    @Test
    fun computeFacultyWorkloads_matchesTotalScheduledHours() {
        val workloads = SchedulingEngine.computeFacultyWorkloads(
            sessions = SeedData.sessions,
            faculty = SeedData.faculty
        )
        val expectedTotal = SeedData.sessions.sumOf { it.durationHours }
        val workloadSum = workloads.sumOf { it.scheduledHours }
        assertEquals(expectedTotal, workloadSum)
    }
}
