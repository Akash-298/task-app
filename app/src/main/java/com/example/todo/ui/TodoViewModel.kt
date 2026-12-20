package com.example.todo.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.todo.data.Priority
import com.example.todo.data.RecurrenceType
import com.example.todo.data.SettingsStore
import com.example.todo.data.SubtaskEntity
import com.example.todo.data.TaskEntity
import com.example.todo.data.TaskRepository
import com.example.todo.data.TaskWithSubtasks
import com.example.todo.data.TodoDatabase
import com.example.todo.notify.ReminderScheduler
import com.example.todo.widget.TodoWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

enum class SortOption { DUE_DATE, PRIORITY, CREATED_DATE, TITLE }
enum class FilterOption { ALL, ACTIVE, COMPLETED, PINNED }

data class TaskDraft(
    val id: Long = 0,
    val title: String = "",
    val notes: String = "",
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val priority: Priority = Priority.MEDIUM,
    val category: String = "Personal",
    val categoryColor: Long = 0xFF3F6DF6,
    val isPinned: Boolean = false,
    val recurrenceType: RecurrenceType = RecurrenceType.NONE,
    val recurrenceInterval: Int = 1,
    val reminderEnabled: Boolean = false,
    val reminderDate: LocalDate? = null,
    val reminderTime: LocalTime? = null,
    val subtasks: List<SubtaskEntity> = emptyList()
)

class TodoViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = TaskRepository(TodoDatabase.get(app).taskDao())
    private val settings = SettingsStore(app)
    private val ctx: Context = app.applicationContext

    val darkMode = settings.darkMode

    val query = MutableStateFlow("")
    val sort = MutableStateFlow(SortOption.DUE_DATE)
    val filter = MutableStateFlow(FilterOption.ALL)
    val categoryFilter = MutableStateFlow<String?>(null)

    val categories = repo.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskWithSubtasks>> = combine(
        repo.observeTasks(), query, sort, filter, categoryFilter
    ) { list, q, s, f, cat ->
        var items = list
        if (q.isNotBlank()) {
            val needle = q.trim().lowercase()
            items = items.filter {
                it.task.title.lowercase().contains(needle) ||
                    it.task.notes.lowercase().contains(needle) ||
                    it.task.category.lowercase().contains(needle) ||
                    it.subtasks.any { st -> st.title.lowercase().contains(needle) }
            }
        }
        items = when (f) {
            FilterOption.ALL -> items
            FilterOption.ACTIVE -> items.filter { !it.task.isCompleted }
            FilterOption.COMPLETED -> items.filter { it.task.isCompleted }
            FilterOption.PINNED -> items.filter { it.task.isPinned }
        }
        if (cat != null) items = items.filter { it.task.category == cat }
        items = when (s) {
            SortOption.DUE_DATE -> items.sortedWith(compareBy<TaskWithSubtasks> { it.task.isCompleted }.thenByDescending { it.task.isPinned }.thenBy { it.task.dueAt ?: Long.MAX_VALUE }.thenBy { priorityRank(it.task.priority) })
            SortOption.PRIORITY -> items.sortedWith(compareBy<TaskWithSubtasks> { it.task.isCompleted }.thenByDescending { it.task.isPinned }.thenBy { priorityRank(it.task.priority) }.thenBy { it.task.dueAt ?: Long.MAX_VALUE })
            SortOption.CREATED_DATE -> items.sortedWith(compareBy<TaskWithSubtasks> { it.task.isCompleted }.thenByDescending { it.task.isPinned }.thenByDescending { it.task.createdAt })
            SortOption.TITLE -> items.sortedWith(compareBy<TaskWithSubtasks> { it.task.isCompleted }.thenByDescending { it.task.isPinned }.thenBy { it.task.title.lowercase() })
        }
        items
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setDarkMode(enabled: Boolean) = viewModelScope.launch { settings.setDarkMode(enabled) }

    fun toggleComplete(task: TaskEntity) = viewModelScope.launch(Dispatchers.IO) {
        val nowCompleted = !task.isCompleted
        repo.setCompleted(task.id, nowCompleted)
        if (nowCompleted) {
            ReminderScheduler.cancel(ctx, task.id)
            handleRecurrence(task)
        } else {
            val fresh = repo.getEntity(task.id)
            if (fresh != null) ReminderScheduler.schedule(ctx, fresh)
        }
        TodoWidgetUpdater.update(ctx)
    }

    private suspend fun handleRecurrence(task: TaskEntity) {
        if (task.recurrenceType == RecurrenceType.NONE) return
        val base = task.dueAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDateTime() }
            ?: LocalDateTime.now()
        val next = when (task.recurrenceType) {
            RecurrenceType.DAILY -> base.plusDays(task.recurrenceInterval.toLong().coerceAtLeast(1))
            RecurrenceType.WEEKLY -> base.plusWeeks(task.recurrenceInterval.toLong().coerceAtLeast(1))
            RecurrenceType.MONTHLY -> base.plusMonths(task.recurrenceInterval.toLong().coerceAtLeast(1))
            RecurrenceType.CUSTOM_DAYS -> base.plusDays(task.recurrenceInterval.toLong().coerceAtLeast(1))
            RecurrenceType.NONE -> base
        }
        val nextDue = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val nextReminder = if (task.reminderEnabled && task.reminderAt != null && task.dueAt != null) {
            val delta = task.reminderAt - task.dueAt
            nextDue + delta
        } else null
        val copy = task.copy(
            id = 0,
            isCompleted = false,
            dueAt = nextDue,
            reminderAt = nextReminder,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        val newId = repo.upsert(copy)
        val saved = repo.getEntity(newId)
        if (saved != null) ReminderScheduler.schedule(ctx, saved)
    }

    fun togglePin(task: TaskEntity) = viewModelScope.launch(Dispatchers.IO) {
        repo.setPinned(task.id, !task.isPinned)
        TodoWidgetUpdater.update(ctx)
    }

    fun deleteTask(task: TaskEntity) = viewModelScope.launch(Dispatchers.IO) {
        ReminderScheduler.cancel(ctx, task.id)
        repo.delete(task)
        TodoWidgetUpdater.update(ctx)
    }

    fun restoreTask(task: TaskEntity, subtasks: List<SubtaskEntity>) = viewModelScope.launch(Dispatchers.IO) {
        val newId = repo.upsert(task.copy(id = 0, updatedAt = System.currentTimeMillis()))
        subtasks.forEachIndexed { i, s -> repo.upsertSubtask(s.copy(id = 0, taskId = newId, position = i)) }
        val saved = repo.getEntity(newId)
        if (saved != null) ReminderScheduler.schedule(ctx, saved)
        TodoWidgetUpdater.update(ctx)
    }

    fun saveDraft(draft: TaskDraft) = viewModelScope.launch(Dispatchers.IO) {
        val dueAt = draft.dueDate?.let { d ->
            val t = draft.dueTime ?: LocalTime.of(9, 0)
            LocalDateTime.of(d, t).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
        val reminderAt = if (draft.reminderEnabled) {
            when {
                draft.reminderDate != null -> {
                    val t = draft.reminderTime ?: LocalTime.of(9, 0)
                    LocalDateTime.of(draft.reminderDate, t).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
                dueAt != null -> dueAt
                else -> null
            }
        } else null

        val entity = TaskEntity(
            id = draft.id,
            title = draft.title.trim(),
            notes = draft.notes.trim(),
            dueAt = dueAt,
            hasTime = draft.dueTime != null,
            priority = draft.priority,
            category = draft.category.ifBlank { "Personal" },
            categoryColor = draft.categoryColor,
            isPinned = draft.isPinned,
            recurrenceType = draft.recurrenceType,
            recurrenceInterval = draft.recurrenceInterval.coerceAtLeast(1),
            reminderEnabled = draft.reminderEnabled && reminderAt != null,
            reminderAt = reminderAt,
            updatedAt = System.currentTimeMillis()
        )
        val id = repo.upsert(entity)
        val existing = repo.getTask(id)?.subtasks ?: emptyList()
        existing.forEach { repo.deleteSubtask(it) }
        draft.subtasks.filter { it.title.isNotBlank() }.forEachIndexed { i, s ->
            repo.upsertSubtask(s.copy(id = 0, taskId = id, position = i))
        }
        val saved = repo.getEntity(id)
        if (saved != null) ReminderScheduler.schedule(ctx, saved) else ReminderScheduler.cancel(ctx, id)
        TodoWidgetUpdater.update(ctx)
    }

    fun toggleSubtask(subtask: SubtaskEntity) = viewModelScope.launch(Dispatchers.IO) {
        repo.upsertSubtask(subtask.copy(done = !subtask.done))
        TodoWidgetUpdater.update(ctx)
    }

    fun exportJson(uri: Uri) = viewModelScope.launch(Dispatchers.IO) { repo.exportJson(ctx, uri) }
    fun exportCsv(uri: Uri) = viewModelScope.launch(Dispatchers.IO) { repo.exportCsv(ctx, uri) }
    fun importJson(uri: Uri, onDone: (Int) -> Unit = {}) = viewModelScope.launch(Dispatchers.IO) {
        val n = repo.importJson(ctx, uri)
        repo.getTasksWithReminders().forEach { ReminderScheduler.schedule(ctx, it) }
        TodoWidgetUpdater.update(ctx)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { onDone(n) }
    }

    private fun priorityRank(p: Priority) = when (p) { Priority.HIGH -> 0; Priority.MEDIUM -> 1; Priority.LOW -> 2 }
}

class TodoViewModelFactory(private val app: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TodoViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TodoViewModel(app) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
