package com.example.todo.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.todo.data.Priority
import com.example.todo.data.RecurrenceType
import com.example.todo.data.SubtaskEntity
import com.example.todo.data.TaskWithSubtasks
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
    initial: TaskWithSubtasks?,
    onDismiss: () -> Unit,
    onSave: (TaskDraft) -> Unit
) {
    val ctx = LocalContext.current
    val t = initial?.task
    var title by remember { mutableStateOf(t?.title ?: "") }
    var notes by remember { mutableStateOf(t?.notes ?: "") }
    var priority by remember { mutableStateOf(t?.priority ?: Priority.MEDIUM) }
    var category by remember { mutableStateOf(t?.category ?: "Personal") }
    var categoryColor by remember { mutableStateOf(t?.categoryColor ?: 0xFF3F6DF6) }
    var pinned by remember { mutableStateOf(t?.isPinned ?: false) }
    var dueDate by remember { mutableStateOf(t?.dueAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }) }
    var dueTime by remember { mutableStateOf(if (t?.hasTime == true) t.dueAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime() } else null) }
    var recurrence by remember { mutableStateOf(t?.recurrenceType ?: RecurrenceType.NONE) }
    var recurrenceInterval by remember { mutableStateOf((t?.recurrenceInterval ?: 1).toString()) }
    var reminderEnabled by remember { mutableStateOf(t?.reminderEnabled ?: false) }
    var reminderDate by remember { mutableStateOf(t?.reminderAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() } ?: dueDate) }
    var reminderTime by remember { mutableStateOf(t?.reminderAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime() } ?: dueTime) }
    val subtasks = remember { mutableStateListOf<SubtaskEntity>().also { it.addAll(initial?.subtasks ?: emptyList()) } }
    var newSubtask by remember { mutableStateOf("") }

    val dateFmt = DateTimeFormatter.ofPattern("MMM d, yyyy")
    val timeFmt = DateTimeFormatter.ofPattern("h:mm a")
    val colors = listOf(0xFF3F6DF6, 0xFF00A896, 0xFF7C4DFF, 0xFFE67E22, 0xFFD84315, 0xFF2E7D32, 0xFF546E7A)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(if (t == null) "New task" else "Edit task", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / description") }, modifier = Modifier.fillMaxWidth(), minLines = 3)

            Spacer(Modifier.height(14.dp))
            Text("Priority", fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Priority.entries.forEach { p ->
                    FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.name.lowercase().replaceFirstChar { it.uppercase() }) })
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category / tag") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                colors.forEach { c ->
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).background(Color(c)).clickable { categoryColor = c },
                        contentAlignment = Alignment.Center
                    ) { if (categoryColor == c) Box(Modifier.size(10.dp).clip(CircleShape).background(Color.White)) }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Due date & time", fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                OutlinedButton(onClick = {
                    val base = dueDate ?: LocalDate.now()
                    DatePickerDialog(ctx, { _, y, m, d -> dueDate = LocalDate.of(y, m + 1, d) }, base.year, base.monthValue - 1, base.dayOfMonth).show()
                }) { Text(dueDate?.format(dateFmt) ?: "Pick date") }
                OutlinedButton(onClick = {
                    val base = dueTime ?: LocalTime.of(9, 0)
                    TimePickerDialog(ctx, { _, h, min -> dueTime = LocalTime.of(h, min) }, base.hour, base.minute, false).show()
                }) { Text(dueTime?.format(timeFmt) ?: "Pick time") }
                if (dueDate != null || dueTime != null) IconButton(onClick = { dueDate = null; dueTime = null }) { Icon(Icons.Default.Close, "Clear") }
            }

            Spacer(Modifier.height(14.dp))
            Text("Recurrence", fontWeight = FontWeight.Medium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecurrenceType.entries.forEach { r ->
                    FilterChip(selected = recurrence == r, onClick = { recurrence = r }, label = { Text(r.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }) })
                }
            }
            if (recurrence != RecurrenceType.NONE && recurrence != RecurrenceType.MONTHLY) {
                OutlinedTextField(value = recurrenceInterval, onValueChange = { recurrenceInterval = it.filter(Char::isDigit).take(2) }, label = { Text("Interval (days/weeks)") }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), singleLine = true)
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Reminder / notification", fontWeight = FontWeight.Medium)
                    Text("Get notified at the chosen time", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = reminderEnabled, onCheckedChange = {
                    reminderEnabled = it
                    if (it && reminderDate == null) reminderDate = dueDate ?: LocalDate.now()
                    if (it && reminderTime == null) reminderTime = dueTime ?: LocalTime.of(9, 0)
                })
            }
            if (reminderEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    OutlinedButton(onClick = {
                        val base = reminderDate ?: LocalDate.now()
                        DatePickerDialog(ctx, { _, y, m, d -> reminderDate = LocalDate.of(y, m + 1, d) }, base.year, base.monthValue - 1, base.dayOfMonth).show()
                    }) { Text(reminderDate?.format(dateFmt) ?: "Date") }
                    OutlinedButton(onClick = {
                        val base = reminderTime ?: LocalTime.of(9, 0)
                        TimePickerDialog(ctx, { _, h, min -> reminderTime = LocalTime.of(h, min) }, base.hour, base.minute, false).show()
                    }) { Text(reminderTime?.format(timeFmt) ?: "Time") }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Pin task", fontWeight = FontWeight.Medium); Text("Keep it at the top", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Switch(checked = pinned, onCheckedChange = { pinned = it })
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(Modifier.height(10.dp))
            Text("Subtasks / checklist", fontWeight = FontWeight.Medium)
            subtasks.forEachIndexed { index, st ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("• ${st.title}", modifier = Modifier.weight(1f))
                    IconButton(onClick = { subtasks.removeAt(index) }) { Icon(Icons.Default.Delete, contentDescription = "Remove") }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = newSubtask, onValueChange = { newSubtask = it }, label = { Text("Add subtask") }, modifier = Modifier.weight(1f), singleLine = true)
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = {
                    if (newSubtask.isNotBlank()) {
                        subtasks.add(SubtaskEntity(taskId = t?.id ?: 0, title = newSubtask.trim(), position = subtasks.size))
                        newSubtask = ""
                    }
                }) { Icon(Icons.Default.Add, contentDescription = "Add") }
            }

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(onClick = {
                    if (title.isBlank()) return@Button
                    onSave(TaskDraft(
                        id = t?.id ?: 0,
                        title = title,
                        notes = notes,
                        dueDate = dueDate,
                        dueTime = dueTime,
                        priority = priority,
                        category = category,
                        categoryColor = categoryColor,
                        isPinned = pinned,
                        recurrenceType = recurrence,
                        recurrenceInterval = recurrenceInterval.toIntOrNull() ?: 1,
                        reminderEnabled = reminderEnabled,
                        reminderDate = reminderDate,
                        reminderTime = reminderTime,
                        subtasks = subtasks.toList()
                    ))
                }, modifier = Modifier.weight(1f), enabled = title.isNotBlank()) { Text("Save") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
