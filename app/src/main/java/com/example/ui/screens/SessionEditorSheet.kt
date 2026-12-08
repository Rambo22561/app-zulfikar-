package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.FacultyEntity
import com.example.data.local.RoomEntity
import com.example.data.local.TimetableSessionEntity
import com.example.domain.DayUtils
import com.example.domain.SchedulingEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionEditorSheet(
    initialSession: TimetableSessionEntity?,
    activeSemester: String,
    defaultFacultyId: String,
    allFaculty: List<FacultyEntity>,
    rooms: List<RoomEntity>,
    existingSemesterSessions: List<TimetableSessionEntity>,
    onDismiss: () -> Unit,
    onSave: (TimetableSessionEntity) -> Unit,
    onDelete: (TimetableSessionEntity) -> Unit,
    onToggleCancel: (TimetableSessionEntity) -> Unit
) {
    val isNew = initialSession == null
    var courseCode by remember { mutableStateOf(initialSession?.courseCode ?: "CS-250") }
    var courseTitle by remember { mutableStateOf(initialSession?.courseTitle ?: "Applied Computing") }
    var section by remember { mutableStateOf(initialSession?.section ?: "Sec A") }
    var facultyId by remember { mutableStateOf(initialSession?.facultyId ?: defaultFacultyId) }
    var roomId by remember { mutableStateOf(initialSession?.roomId ?: rooms.firstOrNull()?.id.orEmpty()) }
    var dayOfWeek by remember { mutableIntStateOf(initialSession?.dayOfWeek ?: 1) }
    var startHour by remember { mutableIntStateOf(initialSession?.startHour ?: 10) }
    var durationHours by remember { mutableIntStateOf(initialSession?.durationHours ?: 2) }
    var enrolledText by remember { mutableStateOf((initialSession?.enrolledCount ?: 40).toString()) }

    val selectedFaculty = allFaculty.firstOrNull { it.id == facultyId }
    val enrolledInt = enrolledText.toIntOrNull()?.coerceIn(1, 300) ?: 35

    val draftSession = TimetableSessionEntity(
        id = initialSession?.id ?: "draft_preview",
        semester = initialSession?.semester ?: activeSemester,
        courseCode = courseCode.trim().uppercase(),
        courseTitle = courseTitle.trim(),
        section = section.trim(),
        department = selectedFaculty?.department ?: "General",
        facultyId = facultyId,
        roomId = roomId,
        dayOfWeek = dayOfWeek,
        startHour = startHour,
        durationHours = durationHours,
        enrolledCount = enrolledInt,
        status = initialSession?.status ?: "Scheduled",
        notes = initialSession?.notes.orEmpty()
    )

    val previewConflicts = remember(draftSession, existingSemesterSessions) {
        val others = existingSemesterSessions.filter { it.id != initialSession?.id }
        SchedulingEngine.detectConflicts(others + draftSession, allFaculty, rooms)
            .filter { it.primarySessionId == draftSession.id || it.secondarySessionId == draftSession.id }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isNew) "Schedule New Class ($activeSemester)" else "Manage ${initialSession.courseCode}",
                style = MaterialTheme.typography.headlineSmall
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { courseCode = it },
                    label = { Text("Code") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_course_code_input")
                )
                OutlinedTextField(
                    value = section,
                    onValueChange = { section = it },
                    label = { Text("Section") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = enrolledText,
                    onValueChange = { enrolledText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Seats") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.7f)
                )
            }

            OutlinedTextField(
                value = courseTitle,
                onValueChange = { courseTitle = it },
                label = { Text("Course Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_course_title_input")
            )

            Text("Day of Week", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DayUtils.days.forEach { (dayNum, label) ->
                    FilterChip(
                        selected = dayOfWeek == dayNum,
                        onClick = { dayOfWeek = dayNum },
                        label = { Text(label) }
                    )
                }
            }

            Text("Start Time & Duration", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(8, 9, 10, 11, 13, 14, 15, 16).forEach { hr ->
                    FilterChip(
                        selected = startHour == hr,
                        onClick = { startHour = hr },
                        label = { Text("%02d:00".format(hr)) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2).forEach { dur ->
                    FilterChip(
                        selected = durationHours == dur,
                        onClick = { durationHours = dur },
                        label = { Text("${dur}h block") }
                    )
                }
            }

            Text("Assigned Faculty", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allFaculty.forEach { member ->
                    FilterChip(
                        selected = facultyId == member.id,
                        onClick = { facultyId = member.id },
                        label = { Text(member.name.substringAfter(" ")) }
                    )
                }
            }

            Text("Room", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rooms.forEach { rm ->
                    FilterChip(
                        selected = roomId == rm.id,
                        onClick = { roomId = rm.id },
                        label = { Text("${rm.code} (${rm.capacity})") }
                    )
                }
            }

            if (previewConflicts.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Conflict warning",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Live Conflict Check (${previewConflicts.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            previewConflicts.forEach { conflict ->
                                Text(
                                    text = "• ${conflict.title}: ${conflict.description}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val toSave = draftSession.copy(id = initialSession?.id ?: "")
                    onSave(toSave)
                },
                enabled = courseCode.isNotBlank() && courseTitle.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("editor_save_button")
            ) {
                Text(if (isNew) "Save Class to Timetable" else "Update Class")
            }

            if (initialSession != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onToggleCancel(initialSession) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("editor_toggle_cancel_button")
                    ) {
                        Icon(
                            imageVector = if (initialSession.status == "Cancelled") Icons.Filled.Restore else Icons.Filled.EventBusy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (initialSession.status == "Cancelled") "Restore" else "Cancel Class")
                    }

                    TextButton(
                        onClick = { onDelete(initialSession) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("editor_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete class",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
