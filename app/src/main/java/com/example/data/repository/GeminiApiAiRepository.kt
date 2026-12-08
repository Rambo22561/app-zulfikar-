package com.example.data.repository

import android.util.Log
import com.example.BuildConfig
import com.example.data.local.FacultyEntity
import com.example.data.local.HistoricalPatternEntity
import com.example.data.local.RoomEntity
import com.example.data.local.TimetableSessionEntity
import com.example.domain.ChatMessage
import com.example.domain.ChatMetricTile
import com.example.domain.DayUtils
import com.example.domain.SchedulingEngine
import com.example.domain.TimetableRecommendation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiApiAiRepository(
    private val timetableRepository: TimetableRepository,
    private val localFallback: PlaceholderAiRepository = PlaceholderAiRepository(timetableRepository)
) : AiRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val apiKey: String
        get() = BuildConfig.GEMINI_API_KEY.trim()

    override val isCloudAiConnected: Boolean
        get() = apiKey.isNotEmpty() && apiKey != "MY_GEMINI_API_KEY"

    override suspend fun getRecommendations(
        sessions: List<TimetableSessionEntity>,
        faculty: List<FacultyEntity>,
        rooms: List<RoomEntity>,
        history: List<HistoricalPatternEntity>
    ): List<TimetableRecommendation> {
        return localFallback.getRecommendations(sessions, faculty, rooms, history)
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
        if (!isCloudAiConnected) {
            return localFallback.processNaturalLanguageCommand(
                query = query,
                activeSemester = activeSemester,
                currentFaculty = currentFaculty,
                sessions = sessions,
                faculty = faculty,
                rooms = rooms,
                history = history
            )
        }

        val lower = query.trim().lowercase()
        val isMutationCommand = listOf(
            "switch to ", "sign in as ", "login as ", "impersonate ",
            "switch semester", "show fall", "show spring", "open fall", "open spring",
            "resolve", "fix conflict", "optimize", "auto update", "auto-update", "rebalance",
            "generate", "next semester", "spring 2027", "new semester", "prepare timetable",
            "move ", "reschedule ", "shift ", "restore ", "uncancel ", "reinstate ",
            "schedule ", "add class", "add course", "book room", "create class",
            "cancel ", "remove ", "drop "
        ).any { it in lower }

        val localActionResult = if (isMutationCommand) {
            localFallback.processNaturalLanguageCommand(
                query = query,
                activeSemester = activeSemester,
                currentFaculty = currentFaculty,
                sessions = sessions,
                faculty = faculty,
                rooms = rooms,
                history = history
            )
        } else {
            null
        }

        val semesterSessions = sessions.filter { it.semester == activeSemester && it.status != "Cancelled" }
        val conflicts = SchedulingEngine.detectConflicts(semesterSessions, faculty, rooms)
        val totalHours = semesterSessions.sumOf { it.durationHours }
        val contextPrompt = buildPromptWithContext(
            userQuery = query,
            activeSemester = activeSemester,
            currentFaculty = currentFaculty,
            semesterSessions = semesterSessions,
            faculty = faculty,
            rooms = rooms,
            history = history,
            actionSummary = localActionResult?.text
        )

        return try {
            val geminiText = callGeminiWithFailover(contextPrompt)
            val metrics = localActionResult?.metrics?.ifEmpty { null } ?: buildContextMetrics(
                lower = lower,
                activeSemester = activeSemester,
                semesterSessions = semesterSessions,
                faculty = faculty,
                rooms = rooms,
                conflictsCount = conflicts.size,
                totalHours = totalHours
            )
            val navTarget = localActionResult?.navigationTarget ?: when {
                "conflict" in lower || "room" in lower || "workload" in lower || "recommend" in lower -> "insights"
                "timetable" in lower || "schedule" in lower -> "timetable"
                else -> null
            }
            val navLabel = localActionResult?.navigationLabel ?: when (navTarget) {
                "insights" -> "Open Analytics & Rooms"
                "timetable" -> "Open Timetable"
                else -> null
            }

            ChatMessage(
                id = "gem_${System.currentTimeMillis()}",
                isUser = false,
                text = geminiText,
                metrics = metrics,
                navigationTarget = navTarget,
                navigationLabel = navLabel,
                isSampleAiBadge = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini API request failed", e)
            val detail = e.localizedMessage ?: "Unknown network or API error"
            if (localActionResult != null) {
                localActionResult.copy(
                    text = "${localActionResult.text}\n\n(Gemini API note: $detail)"
                )
            } else {
                ChatMessage(
                    id = "err_${System.currentTimeMillis()}",
                    isUser = false,
                    text = "Gemini API error: $detail",
                    metrics = buildContextMetrics(
                        lower = lower,
                        activeSemester = activeSemester,
                        semesterSessions = semesterSessions,
                        faculty = faculty,
                        rooms = rooms,
                        conflictsCount = conflicts.size,
                        totalHours = totalHours
                    ),
                    isSampleAiBadge = false
                )
            }
        }
    }

    private suspend fun callGeminiWithFailover(prompt: String): String = withContext(Dispatchers.IO) {
        val models = listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite", "gemini-2.5-flash")
        var lastError: Exception? = null

        for (model in models) {
            try {
                return@withContext executeGeminiRequest(model, prompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: GeminiHttpException) {
                lastError = e
                // Fall back on model-not-found (404), rate-limit (429), or transient 5xx
                if (e.code == 404 || e.code == 429 || e.code >= 500) {
                    Log.w(TAG, "Model $model failed with HTTP ${e.code}, trying fallback")
                    continue
                }
                throw e
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Model $model failed: ${e.message}")
            }
        }
        throw lastError ?: IllegalStateException("All Gemini model attempts failed.")
    }

    private fun executeGeminiRequest(model: String, prompt: String): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val bodyJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put(
                            "parts",
                            JSONArray().put(
                                JSONObject().put("text", prompt)
                            )
                        )
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.2)
                    put("maxOutputTokens", 1024)
                }
            )
        }

        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiMsg = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                throw GeminiHttpException(
                    code = response.code,
                    message = if (apiMsg.isNotBlank()) "HTTP ${response.code}: $apiMsg" else "HTTP ${response.code}"
                )
            }
            val parsed = JSONObject(raw)
            val candidates = parsed.optJSONArray("candidates")
                ?: throw IllegalStateException("Empty Gemini response (no candidates).")
            if (candidates.length() == 0) {
                throw IllegalStateException("Gemini returned zero candidates.")
            }
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts")
                ?: throw IllegalStateException("Gemini candidate missing content parts.")
            val textBuilder = StringBuilder()
            for (i in 0 until parts.length()) {
                val t = parts.optJSONObject(i)?.optString("text").orEmpty()
                if (t.isNotEmpty()) textBuilder.append(t)
            }
            val result = textBuilder.toString().trim()
            if (result.isEmpty()) {
                throw IllegalStateException("Gemini returned blank text.")
            }
            return result
        }
    }

    private fun buildPromptWithContext(
        userQuery: String,
        activeSemester: String,
        currentFaculty: FacultyEntity?,
        semesterSessions: List<TimetableSessionEntity>,
        faculty: List<FacultyEntity>,
        rooms: List<RoomEntity>,
        history: List<HistoricalPatternEntity>,
        actionSummary: String?
    ): String {
        val workloads = SchedulingEngine.computeFacultyWorkloads(semesterSessions, faculty)
        val conflicts = SchedulingEngine.detectConflicts(semesterSessions, faculty, rooms)
        val roomSnapshot = SchedulingEngine.computeRoomStatuses(semesterSessions, rooms, 1, 10)
        val totalHours = semesterSessions.sumOf { it.durationHours }

        val facultySummary = workloads.joinToString("\n") {
            "- ${it.faculty.name} (${it.faculty.department}, ${it.faculty.ssoBadgeId}): ${it.scheduledHours}/${it.faculty.maxWeeklyHours}h, prefers ${it.faculty.preferredWindow}"
        }
        val roomSummary = roomSnapshot.joinToString("\n") {
            val status = if (it.isAvailable) "Available Mon 10:00" else "Occupied Mon 10:00 by ${it.occupyingSession?.courseCode}"
            "- ${it.room.code} (${it.room.building}, ${it.room.roomType}, cap ${it.room.capacity}): $status, ${it.totalWeeklyBookedHours}h/week"
        }
        val sessionSummary = semesterSessions.joinToString("\n") { s ->
            val facName = faculty.firstOrNull { it.id == s.facultyId }?.name ?: s.facultyId
            val rmCode = rooms.firstOrNull { it.id == s.roomId }?.code ?: s.roomId
            "- ${s.courseCode} ${s.courseTitle} | ${DayUtils.dayShort(s.dayOfWeek)} ${"%02d:00".format(s.startHour)} (${s.durationHours}h) | $facName | Room $rmCode | ${s.enrolledCount} seats"
        }
        val conflictSummary = if (conflicts.isEmpty()) {
            "None"
        } else {
            conflicts.joinToString("\n") { "- ${it.title}: ${it.description} (Suggested: ${it.suggestedFix})" }
        }

        return buildString {
            appendLine("You are the Universal Institutional SSO Timetable Assistant for a university scheduling app.")
            appendLine("Answer clearly, concisely, and accurately using ONLY the live institutional data below.")
            appendLine("Signed-in Faculty: ${currentFaculty?.name ?: "None"} (${currentFaculty?.department ?: ""})")
            appendLine("Active Semester: $activeSemester | Active Sessions: ${semesterSessions.size} | Total Course Hours: ${totalHours}h | Faculty Count: ${faculty.size} | Total Rooms: ${rooms.size} | Historical Benchmarks: ${history.size}")
            if (!actionSummary.isNullOrBlank()) {
                appendLine("Database Action Already Executed For This Request: $actionSummary")
                appendLine("Confirm this completed change clearly in your reply.")
            }
            appendLine("\nFACULTY (${faculty.size}):\n$facultySummary")
            appendLine("\nROOMS (${rooms.size}):\n$roomSummary")
            appendLine("\nCONFLICTS (${conflicts.size}):\n$conflictSummary")
            appendLine("\nACTIVE TIMETABLE SESSIONS ($activeSemester):\n$sessionSummary")
            appendLine("\nUSER QUERY: $userQuery")
        }
    }

    private fun buildContextMetrics(
        lower: String,
        activeSemester: String,
        semesterSessions: List<TimetableSessionEntity>,
        faculty: List<FacultyEntity>,
        rooms: List<RoomEntity>,
        conflictsCount: Int,
        totalHours: Int
    ): List<ChatMetricTile> {
        return when {
            "room" in lower -> {
                val statuses = SchedulingEngine.computeRoomStatuses(semesterSessions, rooms, 1, 10)
                val avail = statuses.count { it.isAvailable }
                listOf(
                    ChatMetricTile("Total Rooms", "${rooms.size}"),
                    ChatMetricTile("Available", "$avail"),
                    ChatMetricTile("Occupied", "${rooms.size - avail}")
                )
            }
            "faculty" in lower || "workload" in lower -> listOf(
                ChatMetricTile("Faculty", "${faculty.size}"),
                ChatMetricTile("Total Hours", "${totalHours}h"),
                ChatMetricTile("Conflicts", "$conflictsCount")
            )
            else -> listOf(
                ChatMetricTile("Semester", activeSemester),
                ChatMetricTile("Course Hours", "${totalHours}h"),
                ChatMetricTile("Conflicts", "$conflictsCount")
            )
        }
    }

    private class GeminiHttpException(val code: Int, message: String) : Exception(message)

    private companion object {
        const val TAG = "GeminiApiAiRepository"
    }
}
