package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FacultyEntity
import com.example.data.local.HistoricalPatternEntity
import com.example.data.local.RoomEntity
import com.example.data.local.ScheduleAuditLogEntity
import com.example.data.local.SeedData
import com.example.data.local.TimetableSessionEntity
import com.example.data.repository.AiRepository
import com.example.data.repository.TimetableRepository
import com.example.domain.ChatMessage
import com.example.domain.ChatMetricTile
import com.example.domain.FacultyWorkload
import com.example.domain.RoomAvailabilityItem
import com.example.domain.ScheduleConflict
import com.example.domain.SchedulingEngine
import com.example.domain.TimetableRecommendation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TimetableUiState(
    val isLoading: Boolean = true,
    val signedInFaculty: FacultyEntity? = null,
    val allFaculty: List<FacultyEntity> = emptyList(),
    val rooms: List<RoomEntity> = emptyList(),
    val activeSemester: String = "Fall 2026",
    val availableSemesters: List<String> = listOf("Fall 2026", "Spring 2027"),
    val showOnlyMyClasses: Boolean = true,
    val selectedDay: Int = 1,
    val roomCheckDay: Int = 1,
    val roomCheckHour: Int = 10,
    val allSessions: List<TimetableSessionEntity> = emptyList(),
    val semesterSessions: List<TimetableSessionEntity> = emptyList(),
    val conflicts: List<ScheduleConflict> = emptyList(),
    val workloads: List<FacultyWorkload> = emptyList(),
    val roomStatuses: List<RoomAvailabilityItem> = emptyList(),
    val recommendations: List<TimetableRecommendation> = emptyList(),
    val historicalPatterns: List<HistoricalPatternEntity> = emptyList(),
    val auditLogs: List<ScheduleAuditLogEntity> = emptyList(),
    val totalScheduledHours: Int = 0,
    val bannerMessage: String? = null,
    val isCloudAiConnected: Boolean = false
)

data class ChatbotUiState(
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            id = "welcome",
            isUser = false,
            text = "[Sample Local Assistant] Welcome to the Universal SSO Timetable Assistant. Ask me about faculty counts, available or occupied rooms, total course hours, or ask me to schedule, cancel, auto-resolve conflicts, or generate Spring 2027.",
            metrics = listOf(
                ChatMetricTile("Mode", "Local Sample"),
                ChatMetricTile("Commands", "Natural Language")
            ),
            isSampleAiBadge = true
        )
    ),
    val isProcessing: Boolean = false
)

class TimetableViewModel(
    private val repository: TimetableRepository,
    private val aiRepository: AiRepository
) : ViewModel() {

    private val selectedDayFlow = MutableStateFlow(1)
    private val showOnlyMineFlow = MutableStateFlow(true)
    private val roomCheckFilterFlow = MutableStateFlow(1 to 10)
    private val bannerMessageFlow = MutableStateFlow<String?>(null)

    private val _chatState = MutableStateFlow(
        ChatbotUiState(
            messages = listOf(
                ChatMessage(
                    id = "welcome",
                    isUser = false,
                    text = if (aiRepository.isCloudAiConnected) {
                        "Welcome to the Universal SSO Timetable Assistant powered by Gemini API. Ask me about faculty counts, available or occupied rooms, total course hours, or tell me to schedule, move, cancel, auto-resolve conflicts, or generate Spring 2027."
                    } else {
                        "[Sample Local Assistant] Welcome to the Universal SSO Timetable Assistant. Ask me about faculty counts, available or occupied rooms, total course hours, or ask me to schedule, cancel, auto-resolve conflicts, or generate Spring 2027."
                    },
                    metrics = listOf(
                        ChatMetricTile("Mode", if (aiRepository.isCloudAiConnected) "Gemini API" else "Local Sample"),
                        ChatMetricTile("Commands", "Natural Language")
                    ),
                    isSampleAiBadge = !aiRepository.isCloudAiConnected
                )
            )
        )
    )
    val chatState: StateFlow<ChatbotUiState> = _chatState

    private val seedingDoneFlow = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            try {
                repository.ensureSeeded()
            } catch (e: Exception) {
                Log.e("TimetableVM", "Database seeding error", e)
                bannerMessageFlow.value = "Failed to initialize local database: ${e.localizedMessage ?: "unknown error"}"
            } finally {
                seedingDoneFlow.value = true
            }
        }
    }

    private data class BaseData(
        val faculty: List<FacultyEntity>,
        val rooms: List<RoomEntity>,
        val sessions: List<TimetableSessionEntity>,
        val history: List<HistoricalPatternEntity>,
        val logs: List<ScheduleAuditLogEntity>
    )

    private data class FilterData(
        val signedInId: String?,
        val activeSemester: String,
        val selectedDay: Int,
        val showOnlyMine: Boolean,
        val roomCheck: Pair<Int, Int>,
        val banner: String?
    )

    private val baseDataFlow = combine(
        repository.facultyFlow,
        repository.roomsFlow,
        repository.sessionsFlow,
        repository.historyFlow,
        repository.auditLogsFlow
    ) { faculty, rooms, sessions, history, logs ->
        BaseData(faculty, rooms, sessions, history, logs)
    }

    private val filterDataFlow = combine(
        repository.signedInFacultyIdFlow,
        repository.activeSemesterFlow,
        selectedDayFlow,
        showOnlyMineFlow,
        roomCheckFilterFlow,
        bannerMessageFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        FilterData(
            signedInId = arr[0] as String?,
            activeSemester = arr[1] as String,
            selectedDay = arr[2] as Int,
            showOnlyMine = arr[3] as Boolean,
            roomCheck = arr[4] as Pair<Int, Int>,
            banner = arr[5] as String?
        )
    }

    val uiState: StateFlow<TimetableUiState> = combine(
        baseDataFlow,
        filterDataFlow,
        seedingDoneFlow
    ) { base, filter, seedingDone ->
        val effectiveFaculty = base.faculty.ifEmpty { SeedData.faculty }
        val effectiveRooms = base.rooms.ifEmpty { SeedData.rooms }
        val effectiveSessions = if (base.sessions.isEmpty() && !seedingDone) SeedData.sessions else base.sessions
        val effectiveHistory = if (base.history.isEmpty() && !seedingDone) SeedData.historicalPatterns else base.history
        val signedInFaculty = effectiveFaculty.firstOrNull { it.id == filter.signedInId }
        val semesterSessions = effectiveSessions.filter { it.semester == filter.activeSemester }
        val activeSemesterSessions = semesterSessions.filter { it.status != "Cancelled" }
        val conflicts = SchedulingEngine.detectConflicts(activeSemesterSessions, effectiveFaculty, effectiveRooms)
        val workloads = SchedulingEngine.computeFacultyWorkloads(activeSemesterSessions, effectiveFaculty)
        val roomStatuses = SchedulingEngine.computeRoomStatuses(
            activeSemesterSessions,
            effectiveRooms,
            filter.roomCheck.first,
            filter.roomCheck.second
        )
        val recommendations = SchedulingEngine.generateRecommendations(
            activeSemesterSessions,
            effectiveFaculty,
            effectiveRooms,
            effectiveHistory
        )
        val semesters = (listOf("Fall 2026", "Spring 2027") + effectiveSessions.map { it.semester }).distinct()

        TimetableUiState(
            isLoading = false,
            signedInFaculty = signedInFaculty,
            allFaculty = effectiveFaculty,
            rooms = effectiveRooms,
            activeSemester = filter.activeSemester,
            availableSemesters = semesters,
            showOnlyMyClasses = filter.showOnlyMine,
            selectedDay = filter.selectedDay,
            roomCheckDay = filter.roomCheck.first,
            roomCheckHour = filter.roomCheck.second,
            allSessions = effectiveSessions,
            semesterSessions = semesterSessions,
            conflicts = conflicts,
            workloads = workloads,
            roomStatuses = roomStatuses,
            recommendations = recommendations,
            historicalPatterns = effectiveHistory,
            auditLogs = base.logs,
            totalScheduledHours = activeSemesterSessions.sumOf { it.durationHours },
            bannerMessage = filter.banner,
            isCloudAiConnected = aiRepository.isCloudAiConnected
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = run {
            val defaultFaculty = SeedData.faculty.firstOrNull()
            val defaultSessions = SeedData.sessions.filter { it.semester == "Fall 2026" }
            TimetableUiState(
                isLoading = false,
                signedInFaculty = defaultFaculty,
                allFaculty = SeedData.faculty,
                rooms = SeedData.rooms,
                allSessions = SeedData.sessions,
                semesterSessions = defaultSessions,
                conflicts = SchedulingEngine.detectConflicts(defaultSessions, SeedData.faculty, SeedData.rooms),
                workloads = SchedulingEngine.computeFacultyWorkloads(defaultSessions, SeedData.faculty),
                roomStatuses = SchedulingEngine.computeRoomStatuses(defaultSessions, SeedData.rooms, 1, 10),
                recommendations = SchedulingEngine.generateRecommendations(
                    defaultSessions,
                    SeedData.faculty,
                    SeedData.rooms,
                    SeedData.historicalPatterns
                ),
                historicalPatterns = SeedData.historicalPatterns,
                totalScheduledHours = defaultSessions.sumOf { it.durationHours }
            )
        }
    )

    fun signInWithSso(facultyId: String) {
        viewModelScope.launch {
            repository.signInFaculty(facultyId)
            bannerMessageFlow.value = null
        }
    }

    fun signInByEmailOrBadge(input: String): Boolean {
        val clean = input.trim().lowercase()
        val match = uiState.value.allFaculty.firstOrNull {
            it.email.lowercase() == clean ||
                it.ssoBadgeId.lowercase() == clean ||
                it.name.lowercase().contains(clean)
        }
        return if (match != null) {
            signInWithSso(match.id)
            true
        } else {
            false
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
        }
    }

    fun selectDay(day: Int) {
        selectedDayFlow.value = day
    }

    fun toggleMyClassesFilter(onlyMine: Boolean) {
        showOnlyMineFlow.value = onlyMine
    }

    fun setActiveSemester(semester: String) {
        viewModelScope.launch {
            repository.setActiveSemester(semester)
        }
    }

    fun setRoomCheckSlot(day: Int, hour: Int) {
        roomCheckFilterFlow.value = day to hour
    }

    fun dismissBanner() {
        bannerMessageFlow.value = null
    }

    fun saveSession(session: TimetableSessionEntity) {
        viewModelScope.launch {
            val actor = uiState.value.signedInFaculty?.name ?: "Faculty User"
            repository.upsertSession(session, actorName = actor, source = "Manual")
            bannerMessageFlow.value = "Saved ${session.courseCode} to ${session.semester}."
        }
    }

    fun deleteSession(session: TimetableSessionEntity) {
        viewModelScope.launch {
            val actor = uiState.value.signedInFaculty?.name ?: "Faculty User"
            repository.deleteSession(session, actorName = actor, source = "Manual")
            bannerMessageFlow.value = "Removed ${session.courseCode}."
        }
    }

    fun toggleCancelSession(session: TimetableSessionEntity) {
        viewModelScope.launch {
            val actor = uiState.value.signedInFaculty?.name ?: "Faculty User"
            repository.toggleCancelSession(session, actorName = actor, source = "Manual")
        }
    }

    fun applyRecommendation(rec: TimetableRecommendation) {
        viewModelScope.launch {
            val actor = uiState.value.signedInFaculty?.name ?: "Faculty User"
            val ok = repository.applyRecommendation(rec, actorName = actor, source = "Auto-Scheduler")
            if (ok) {
                bannerMessageFlow.value = "Applied: ${rec.title}"
            }
        }
    }

    fun autoOptimizeCurrentSemester() {
        viewModelScope.launch {
            val state = uiState.value
            val actor = state.signedInFaculty?.name ?: "Faculty User"
            val updated = repository.autoOptimizeSemester(state.activeSemester, actorName = actor)
            bannerMessageFlow.value = if (updated > 0) {
                "Auto-updated $updated session(s) to resolve conflicts & balance workload."
            } else {
                "No conflicts found in ${state.activeSemester}."
            }
        }
    }

    fun generateNextSemesterFromHistory(targetSemester: String = "Spring 2027") {
        viewModelScope.launch {
            val state = uiState.value
            val actor = state.signedInFaculty?.name ?: "Faculty User"
            val count = repository.generateSemesterFromHistory(targetSemester, actorName = actor)
            bannerMessageFlow.value = "Generated $count conflict-free sessions for $targetSemester from historical data."
        }
    }

    fun sendChatCommand(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        val userMsg = ChatMessage(
            id = "usr_${System.currentTimeMillis()}",
            isUser = true,
            text = trimmed
        )
        _chatState.update { it.copy(messages = it.messages + userMsg, isProcessing = true) }

        viewModelScope.launch {
            val state = uiState.value
            val response = aiRepository.processNaturalLanguageCommand(
                query = trimmed,
                activeSemester = state.activeSemester,
                currentFaculty = state.signedInFaculty,
                sessions = state.allSessions,
                faculty = state.allFaculty,
                rooms = state.rooms,
                history = state.historicalPatterns
            )
            _chatState.update {
                it.copy(messages = it.messages + response, isProcessing = false)
            }
        }
    }
}
