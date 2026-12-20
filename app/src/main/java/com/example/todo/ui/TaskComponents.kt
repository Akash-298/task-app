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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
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

@Composable
fun SectionHeader(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 4.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskRow(
    item: TaskWithSubtasks,
    onToggle: () -> Unit,
    onPin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSubtaskToggle: (SubtaskEntity) -> Unit
) {
    val task = item.task
    val dismissState = rememberSwipeToDismissBoxState(confirmValueChange = { value ->
        when (value) {
            SwipeToDismissBoxValue.EndToStart -> { onDelete(); false } // let list update drive removal
            SwipeToDismissBoxValue.StartToEnd -> { onToggle(); false }
            else -> false
        }
    })

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val color = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> Color(0xFF2E7D32)
                SwipeToDismissBoxValue.EndToStart -> Color(0xFFC62828)
                else -> Color.Transparent
            }
            val label = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> if (task.isCompleted) "Mark active" else "Complete"
                SwipeToDismissBoxValue.EndToStart -> "Delete"
                else -> ""
            }
            Box(
                Modifier.fillMaxWidth().height(1.dp).padding(vertical = 0.dp)
                    .background(color, RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp),
                contentAlignment = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
            ) { Text(label, color = Color.White, fontWeight = FontWeight.Medium) }
        }
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().clickable { onEdit() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Checkbox(checked = task.isCompleted, onCheckedChange = { onToggle() })
                    Column(Modifier.weight(1f).padding(top = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                task.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (task.isPinned) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Filled.PushPin, contentDescription = "Pinned", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (task.notes.isNotBlank()) {
                            Text(task.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            CategoryPill(task.category, Color(task.categoryColor.toInt()))
                            PriorityPill(task.priority)
                            if (task.dueAt != null) DuePill(task.dueAt, task.hasTime, task.isCompleted)
                            if (task.recurrenceType != RecurrenceType.NONE) AssistChip(onClick = {}, label = { Text(recurrenceLabel(task.recurrenceType, task.recurrenceInterval)) })
                            if (task.reminderEnabled) Icon(Icons.Default.Notifications, contentDescription = "Reminder", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
                        }
                        if (item.subtasks.isNotEmpty()) {
                            val done = item.subtasks.count { it.done }
                            Spacer(Modifier.height(6.dp))
                            Text("Subtasks $done/${item.subtasks.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            item.subtasks.take(3).forEach { st ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onSubtaskToggle(st) }) {
                                    Checkbox(checked = st.done, onCheckedChange = { onSubtaskToggle(st) }, modifier = Modifier.size(32.dp))
                                    Text(st.title, style = MaterialTheme.typography.bodySmall, textDecoration = if (st.done) TextDecoration.LineThrough else null, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (item.subtasks.size > 3) Text("+${item.subtasks.size - 3} more", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Column {
                        IconButton(onClick = onPin) { Icon(if (task.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin, contentDescription = "Pin") }
                        IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryPill(name: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.background(color.copy(alpha = 0.15f), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(name, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
fun PriorityPill(p: Priority) {
    val (label, color) = when (p) {
        Priority.HIGH -> "High" to Color(0xFFD84315)
        Priority.MEDIUM -> "Medium" to Color(0xFFF9A825)
        Priority.LOW -> "Low" to Color(0xFF2E7D32)
    }
    Text(label, style = MaterialTheme.typography.labelSmall, color = color, modifier = Modifier.background(color.copy(alpha = 0.12f), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 3.dp))
}

@Composable
fun DuePill(dueAt: Long, hasTime: Boolean, completed: Boolean) {
    val dt = Instant.ofEpochMilli(dueAt).atZone(ZoneId.systemDefault()).toLocalDateTime()
    val overdue = !completed && dt.isBefore(java.time.LocalDateTime.now())
    val fmt = if (hasTime) DateTimeFormatter.ofPattern("MMM d, h:mm a") else DateTimeFormatter.ofPattern("MMM d, yyyy")
    val color = if (overdue) Color(0xFFD84315) else MaterialTheme.colorScheme.onSurfaceVariant
    Text(dt.format(fmt), style = MaterialTheme.typography.labelSmall, color = color, modifier = Modifier.background(color.copy(alpha = 0.1f), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 3.dp))
}

fun recurrenceLabel(type: RecurrenceType, interval: Int): String = when (type) {
    RecurrenceType.NONE -> ""
    RecurrenceType.DAILY -> if (interval <= 1) "Daily" else "Every $interval days"
    RecurrenceType.WEEKLY -> if (interval <= 1) "Weekly" else "Every $interval weeks"
    RecurrenceType.MONTHLY -> if (interval <= 1) "Monthly" else "Every $interval months"
    RecurrenceType.CUSTOM_DAYS -> "Every $interval days"
}
