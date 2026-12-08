package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SeedData
import com.example.domain.DayUtils
import com.example.domain.FacultyWorkload
import com.example.domain.RoomAvailabilityItem
import com.example.domain.SchedulingEngine
import com.example.domain.TimetableRecommendation
import com.example.ui.theme.SsoTimetableTheme
import com.example.ui.viewmodel.TimetableUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InsightsAndResourcesScreen(
    state: TimetableUiState,
    onApplyRecommendation: (TimetableRecommendation) -> Unit,
    onAutoOptimizeAll: () -> Unit,
    onSelectRoomCheckSlot: (Int, Int) -> Unit
) {
    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = AI Recs, 1 = Workload, 2 = Rooms & History
    val facultyMap = state.allFaculty.associateBy { it.id }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Recommendations", "Workloads", "Rooms & Logs").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = activeSubTab == idx,
                            onClick = { activeSubTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                            modifier = Modifier.testTag("insights_subtab_$idx")
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            when (activeSubTab) {
                0 -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column {
                                Image(
                                    painter = painterResource(id = R.drawable.img_ai_scheduler_banner),
                                    contentDescription = "Intelligent scheduling matrix illustration",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                )
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Historical & Conflict-Aware Recommendations",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = "Suggestions use prior semesters' attendance scores, conflict-free records, and faculty preferred time windows.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!state.isCloudAiConnected) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                            shape = MaterialTheme.shapes.small
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Info,
                                                    contentDescription = "Firebase AI notice",
                                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = stringResource(R.string.ai_firebase_notice),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                            }
                                        }
                                    }
                                    if (state.recommendations.isNotEmpty()) {
                                        Button(
                                            onClick = onAutoOptimizeAll,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("insights_apply_all_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Auto-Apply All (${state.recommendations.size})")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.recommendations.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Optimal timetable",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Timetable Balanced & Conflict-Free",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "${state.activeSemester} has zero overlapping rooms or faculty double-bookings.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(state.recommendations, key = { it.id }) { rec ->
                            RecommendationCard(
                                rec = rec,
                                onApply = { onApplyRecommendation(rec) }
                            )
                        }
                    }

                    item {
                        Text(
                            text = "Historical Semester Benchmarks (${state.historicalPatterns.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(state.historicalPatterns.take(5), key = { it.id }) { hist ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${hist.courseCode} • ${hist.courseTitle}",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${hist.semester} • ${DayUtils.dayShort(hist.preferredDay)} ${"%02d:00".format(hist.preferredStartHour)} • ${facultyMap[hist.facultyId]?.name ?: hist.facultyId}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${hist.attendanceScore}% att.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        WorkloadOverviewCard(workloads = state.workloads, totalHours = state.totalScheduledHours)
                    }
                    items(state.workloads, key = { it.faculty.id }) { item ->
                        FacultyWorkloadCard(item = item)
                    }
                }

                2 -> {
                    item {
                        RoomAvailabilityHeaderCard(
                            selectedDay = state.roomCheckDay,
                            selectedHour = state.roomCheckHour,
                            roomStatuses = state.roomStatuses,
                            onSelectSlot = onSelectRoomCheckSlot
                        )
                    }
                    items(state.roomStatuses, key = { it.room.id }) { item ->
                        RoomStatusCard(
                            item = item,
                            facultyName = item.occupyingFacultyName?.let { facultyMap[it]?.name ?: it }
                        )
                    }

                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Recent Auto-Update & Audit Log", style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    items(state.auditLogs.take(8), key = { it.id }) { log ->
                        val fmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${log.source} • ${log.actorName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = fmt.format(Date(log.timestampMillis)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(text = log.actionSummary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    rec: TimetableRecommendation,
    onApply: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = rec.impactBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "Sample Local Rec",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(text = rec.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = rec.rationale,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = rec.historicalEvidence,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Button(
                onClick = onApply,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("apply_rec_${rec.id}")
            ) {
                Text("Apply Recommendation")
            }
        }
    }
}

@Composable
private fun WorkloadOverviewCard(
    workloads: List<FacultyWorkload>,
    totalHours: Int
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.People,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Faculty Workload Distribution", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "${totalHours}h total",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Custom Canvas comparative workload bar chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((workloads.size * 22).coerceAtLeast(80).dp)
            ) {
                val barHeight = 12.dp.toPx()
                val step = size.height / workloads.size.coerceAtLeast(1)
                workloads.forEachIndexed { index, item ->
                    val y = index * step + (step - barHeight) / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(0f, y),
                        size = Size(size.width, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    val ratio = (item.utilizationRatio).coerceIn(0f, 1.3f) / 1.3f
                    val fillColor = when {
                        item.scheduledHours > item.faculty.maxWeeklyHours -> errorColor
                        item.scheduledHours >= (item.faculty.maxWeeklyHours * 0.75f) -> secondaryColor
                        else -> primaryColor
                    }
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(0f, y),
                        size = Size(size.width * ratio, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun FacultyWorkloadCard(item: FacultyWorkload) {
    val isOver = item.scheduledHours > item.faculty.maxWeeklyHours || item.maxDayHours > 6
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.faculty.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${item.faculty.department} • Prefers ${item.faculty.preferredWindow} (${item.preferredWindowMatchPercent}% match)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${item.sessionCount} sessions • Peak day: ${item.maxDayHours}h",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${item.scheduledHours} / ${item.faculty.maxWeeklyHours}h",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                Surface(
                    color = if (isOver) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = item.statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomAvailabilityHeaderCard(
    selectedDay: Int,
    selectedHour: Int,
    roomStatuses: List<RoomAvailabilityItem>,
    onSelectSlot: (Int, Int) -> Unit
) {
    val availableCount = roomStatuses.count { it.isAvailable }
    val occupiedCount = roomStatuses.size - availableCount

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.MeetingRoom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Room Availability Matrix", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "$availableCount free / $occupiedCount used",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DayUtils.days.forEach { (d, label) ->
                    FilterChip(
                        selected = selectedDay == d,
                        onClick = { onSelectSlot(d, selectedHour) },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(9, 10, 11, 13, 14, 15).forEach { hr ->
                    FilterChip(
                        selected = selectedHour == hr,
                        onClick = { onSelectSlot(selectedDay, hr) },
                        label = { Text("%02d:00".format(hr)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomStatusCard(
    item: RoomAvailabilityItem,
    facultyName: String?
) {
    val isFree = item.isAvailable
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.room.code} • ${item.room.building}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${item.room.roomType} (${item.room.capacity} seats) • ${item.room.equipment}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isFree && item.occupyingSession != null) {
                    Text(
                        text = "Occupied by ${item.occupyingSession.courseCode} (${facultyName ?: ""})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        text = "${item.totalWeeklyBookedHours}h booked this week",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isFree) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (isFree) "AVAILABLE" else "OCCUPIED",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFree) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Insights & Recommendations")
@Composable
fun InsightsAndResourcesScreenPreview() {
    val sessions = SeedData.sessions.filter { it.semester == "Fall 2026" }
    SsoTimetableTheme {
        InsightsAndResourcesScreen(
            state = TimetableUiState(
                isLoading = false,
                signedInFaculty = SeedData.faculty.first(),
                allFaculty = SeedData.faculty,
                rooms = SeedData.rooms,
                allSessions = SeedData.sessions,
                semesterSessions = sessions,
                recommendations = SchedulingEngine.generateRecommendations(
                    sessions,
                    SeedData.faculty,
                    SeedData.rooms,
                    SeedData.historicalPatterns
                ),
                historicalPatterns = SeedData.historicalPatterns,
                totalScheduledHours = sessions.sumOf { it.durationHours }
            ),
            onApplyRecommendation = {},
            onAutoOptimizeAll = {},
            onSelectRoomCheckSlot = { _, _ -> }
        )
    }
}
