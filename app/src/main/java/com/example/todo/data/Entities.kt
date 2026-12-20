package com.example.todo.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Priority { LOW, MEDIUM, HIGH }

enum class RecurrenceType { NONE, DAILY, WEEKLY, MONTHLY, CUSTOM_DAYS }

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val dueAt: Long? = null,          // epoch millis, date or date-time
    val hasTime: Boolean = false,
    val priority: Priority = Priority.MEDIUM,
    val category: String = "Personal",
    val categoryColor: Long = 0xFF3F6DF6, // ARGB
    val isCompleted: Boolean = false,
    val isPinned: Boolean = false,
    val recurrenceType: RecurrenceType = RecurrenceType.NONE,
    val recurrenceInterval: Int = 1,   // for CUSTOM_DAYS or every N
    val reminderEnabled: Boolean = false,
    val reminderAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "subtasks")
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    val done: Boolean = false,
    val position: Int = 0
)
