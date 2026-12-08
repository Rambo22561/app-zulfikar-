package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.data.local.FacultyEntity
import com.example.data.local.RoomEntity
import com.example.data.local.SeedData
import com.example.data.local.TimetableSessionEntity
import com.example.domain.DayUtils
import com.example.domain.ScheduleConflict
import com.example.domain.SchedulingEngine
import com.example.ui.theme.SsoTimetableTheme
import com.example.ui.viewmodel.TimetableUiState

@Composable
fun TimetableScreen(
    state: TimetableUiState,
    onSelectDay: (Int) -> Unit,
    onToggleMyClasses: (Boolean) -> Unit,
    onSelectSemester: (String) -> Unit,
    onAutoOptimize: () -> Unit,
    onGenerateNextSemester: () -> Unit,
    onSessionClick: (TimetableSessionEntity) -> Unit,
    onOpenInsights: () -> Unit
) {
    val facultyMap = state.allFaculty.associateBy { it.id }
    val roomMap = state.rooms.associateBy { it.id }
    val currentFacId = state.signedInFaculty?.id

    val filteredByOwner = if (state.showOnlyMyClasses && currentFacId != null) {
        state.semesterSessions.filter { it.facultyId == currentFacId }
    } else {
        state.semesterSessions
    }

    val daySessions = filteredByOwner
        .filter { it.dayOfWeek == state.selectedDay }
        .sortedBy { it.startHour }

    val conflictingIds = state.conflicts.flatMap { listOfNotNull(it.primarySessionId, it.secondarySessionId) }.toSet()
    var showWeekGrid by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Summary Metrics Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricPillCard(
                        label = "Course Hours",
                        value = "${state.totalScheduledHours}h",
                        sub = state.activeSemester,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPillCard(
                        label = "Conflicts",
                        value = "${state.conflicts.size}",
                        sub = if (state.conflicts.isEmpty()) "All clear" else "Needs review",
                        isAlert = state.conflicts.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenInsights() }
                    )
                    MetricPillCard(
                        label = "Faculty",
                        value = "${state.allFaculty.size}",
                        sub = "${state.rooms.size} rooms",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. Semester & Auto-Update Controls
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.availableSemesters.forEach { sem ->
                                    FilterChip(
                                        selected = state.activeSemester == sem,
                                        onClick = { onSelectSemester(sem) },
                                        label = { Text(sem) },
                                        modifier = Modifier.testTag("semester_chip_${sem.replace(" ", "_").lowercase()}")
                                    )
                                }
                            }
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = state.showOnlyMyClasses,
                                onClick = { onToggleMyClasses(true) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                modifier = Modifier.testTag("filter_my_schedule")
                            ) {
                                Text("My Schedule")
                            }
                            SegmentedButton(
                                selected = !state.showOnlyMyClasses,
                                onClick = { onToggleMyClasses(false) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                modifier = Modifier.testTag("filter_all_institution")
                            ) {
                                Text("All Institution (${state.semesterSessions.size})")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onAutoOptimize,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("auto_update_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Auto-Update", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            FilledTonalButton(
                                onClick = onGenerateNextSemester,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("generate_spring_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Prep Spring '27", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // 3. Conflict Alert Banner (if conflicts exist)
            item {
                AnimatedVisibility(visible = state.conflicts.isNotEmpty()) {
                    ConflictAlertBanner(
                        conflicts = state.conflicts,
                        onAutoResolve = onAutoOptimize
                    )
                }
            }

            // 4. Day of Week Strip (Mon - Fri)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayUtils.days.forEach { (dayNum, label) ->
                        val count = filteredByOwner.count { it.dayOfWeek == dayNum && it.status != "Cancelled" }
                        val selected = state.selectedDay == dayNum
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onSelectDay(dayNum) }
                                .testTag("day_tab_$dayNum"),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$count cls",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 5. Day Header & Day/Week View Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (showWeekGrid) "Full Week Matrix" else "${DayUtils.dayFull(state.selectedDay)} Schedule",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (showWeekGrid) {
                                "${filteredByOwner.count { it.status != "Cancelled" }} classes • ${filteredByOwner.sumOf { if (it.status == "Cancelled") 0 else it.durationHours }}h total"
                            } else {
                                "${daySessions.sumOf { if (it.status == "Cancelled") 0 else it.durationHours }}h active"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { showWeekGrid = !showWeekGrid },
                        modifier = Modifier.testTag("toggle_week_grid_button")
                    ) {
                        Icon(
                            imageVector = if (showWeekGrid) Icons.Filled.ViewAgenda else Icons.Filled.ViewWeek,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (showWeekGrid) "Day Cards" else "Week Grid")
                    }
                }
            }

            // 6. Week Matrix OR Day Session Cards
            if (showWeekGrid) {
                item {
                    WeekOverviewGrid(
                        sessions = filteredByOwner,
                        roomMap = roomMap,
                        conflictingIds = conflictingIds,
                        onSessionClick = onSessionClick,
                        onSelectDayAndCloseGrid = { day ->
                            onSelectDay(day)
                            showWeekGrid = false
                        }
                    )
                }
            } else if (daySessions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "No classes scheduled",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Open Day — No Classes Scheduled",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tap + Add Class or switch to All Institution to view campus-wide slots.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(daySessions, key = { it.id }) { session ->
                    SessionCard(
                        session = session,
                        faculty = facultyMap[session.facultyId],
                        room = roomMap[session.roomId],
                        hasConflict = session.id in conflictingIds,
                        onClick = { onSessionClick(session) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekOverviewGrid(
    sessions: List<TimetableSessionEntity>,
    roomMap: Map<String, RoomEntity>,
    conflictingIds: Set<String>,
    onSessionClick: (TimetableSessionEntity) -> Unit,
    onSelectDayAndCloseGrid: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DayUtils.days.forEach { (dayNum, dayLabel) ->
            val dayList = sessions.filter { it.dayOfWeek == dayNum }.sortedBy { it.startHour }
            Card(
                modifier = Modifier.width(128.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectDayAndCloseGrid(dayNum) }
                    ) {
                        Text(
                            text = "$dayLabel (${dayList.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    if (dayList.isEmpty()) {
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                        )
                    } else {
                        dayList.forEach { session ->
                            val isConflict = session.id in conflictingIds
                            val isCancelled = session.status == "Cancelled"
                            val bg = when {
                                isCancelled -> MaterialTheme.colorScheme.surfaceVariant
                                isConflict -> MaterialTheme.colorScheme.errorContainer
                                session.status == "Auto-Updated" -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            }
                            Surface(
                                color = bg,
                                shape = RoundedCornerShape(8.dp),
                                border = if (isConflict) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSessionClick(session) }
                            ) {
                                Column(modifier = Modifier.padding(7.dp)) {
                                    Text(
                                        text = session.courseCode,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = if (isCancelled) TextDecoration.LineThrough else null,
                                        color = if (isConflict) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "%02d:00–%02d:00".format(session.startHour, session.startHour + session.durationHours),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = roomMap[session.roomId]?.code ?: session.roomId,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPillCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    isAlert: Boolean = false
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (isAlert) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            if (isAlert) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isAlert) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = if (isAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isAlert) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ConflictAlertBanner(
    conflicts: List<ScheduleConflict>,
    onAutoResolve: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Scheduling conflicts",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${conflicts.size} Conflict(s) Detected",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = conflicts.first().title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onAutoResolve,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("banner_auto_resolve_button")
            ) {
                Text("Fix Now")
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: TimetableSessionEntity,
    faculty: FacultyEntity?,
    room: RoomEntity?,
    hasConflict: Boolean,
    onClick: () -> Unit
) {
    val isCancelled = session.status == "Cancelled"
    val accentColor = when {
        isCancelled -> MaterialTheme.colorScheme.outline
        hasConflict -> MaterialTheme.colorScheme.error
        session.status == "Auto-Updated" -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onClick() }
            .testTag("session_card_${session.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isCancelled) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (hasConflict) 1.5.dp else 1.dp,
            color = if (hasConflict) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(112.dp)
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = accentColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = session.courseCode,
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = session.section,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val statusBadgeText = when {
                        isCancelled -> "CANCELLED"
                        hasConflict -> "CONFLICT"
                        session.status == "Auto-Updated" -> "AUTO-UPDATED"
                        else -> "${session.durationHours}H"
                    }
                    Surface(
                        color = if (hasConflict) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = statusBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasConflict) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = session.courseTitle,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (isCancelled) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = DayUtils.formatSlot(session.startHour, session.durationHours),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = room?.let { "${it.code} (${session.enrolledCount}/${it.capacity})" } ?: session.roomId,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = faculty?.name ?: session.facultyId,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Timetable Screen")
@Composable
fun TimetableScreenPreview() {
    val sessions = SeedData.sessions.filter { it.semester == "Fall 2026" }
    SsoTimetableTheme {
        TimetableScreen(
            state = TimetableUiState(
                isLoading = false,
                signedInFaculty = SeedData.faculty.first(),
                allFaculty = SeedData.faculty,
                rooms = SeedData.rooms,
                allSessions = SeedData.sessions,
                semesterSessions = sessions,
                conflicts = SchedulingEngine.detectConflicts(sessions, SeedData.faculty, SeedData.rooms),
                totalScheduledHours = sessions.sumOf { it.durationHours }
            ),
            onSelectDay = {},
            onToggleMyClasses = {},
            onSelectSemester = {},
            onAutoOptimize = {},
            onGenerateNextSemester = {},
            onSessionClick = {},
            onOpenInsights = {}
        )
    }
}
