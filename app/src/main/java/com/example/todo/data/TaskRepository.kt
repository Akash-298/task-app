package com.example.todo.data

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow

class TaskRepository(private val dao: TaskDao) {
    fun observeTasks(): Flow<List<TaskWithSubtasks>> = dao.observeAll()
    fun observeCategories(): Flow<List<String>> = dao.observeCategories()
    fun observeSubtasks(taskId: Long): Flow<List<SubtaskEntity>> = dao.observeSubtasks(taskId)

    suspend fun getTask(id: Long) = dao.getById(id)
    suspend fun getEntity(id: Long) = dao.getEntityById(id)

    suspend fun upsert(task: TaskEntity): Long = dao.upsertTask(task)
    suspend fun delete(task: TaskEntity) = dao.deleteTask(task)
    suspend fun deleteById(id: Long) = dao.deleteTaskById(id)
    suspend fun setCompleted(id: Long, completed: Boolean) = dao.setCompleted(id, completed)
    suspend fun setPinned(id: Long, pinned: Boolean) = dao.setPinned(id, pinned)

    suspend fun upsertSubtask(subtask: SubtaskEntity) = dao.upsertSubtask(subtask)
    suspend fun deleteSubtask(subtask: SubtaskEntity) = dao.deleteSubtask(subtask)
    suspend fun deleteSubtasksForTask(taskId: Long) = dao.deleteSubtasksForTask(taskId)

    suspend fun getTasksWithReminders() = dao.getTasksWithReminders()

    suspend fun exportJson(context: Context, uri: Uri) {
        val payload = BackupPayload(tasks = dao.getAllEntities(), subtasks = dao.getAllSubtasks())
        context.contentResolver.openOutputStream(uri)?.bufferedWriter().use { out ->
            out?.write(Gson().toJson(payload))
        }
    }

    suspend fun exportCsv(context: Context, uri: Uri) {
        val tasks = dao.getAllEntities()
        context.contentResolver.openOutputStream(uri)?.bufferedWriter().use { out ->
            out ?: return
            out.write("id,title,notes,dueAt,hasTime,priority,category,categoryColor,isCompleted,isPinned,recurrenceType,recurrenceInterval,reminderEnabled,reminderAt,createdAt,updatedAt\n")
            tasks.forEach { t ->
                out.write(listOf(
                    t.id, csv(t.title), csv(t.notes), t.dueAt ?: "", t.hasTime, t.priority.name,
                    csv(t.category), t.categoryColor, t.isCompleted, t.isPinned, t.recurrenceType.name,
                    t.recurrenceInterval, t.reminderEnabled, t.reminderAt ?: "", t.createdAt, t.updatedAt
                ).joinToString(","))
                out.write("\n")
            }
        }
    }

    suspend fun importJson(context: Context, uri: Uri): Int {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader().use { it?.readText() } ?: return 0
        val payload = Gson().fromJson(text, BackupPayload::class.java) ?: return 0
        val idMap = mutableMapOf<Long, Long>()
        payload.tasks.forEach { t ->
            val old = t.id
            val newId = dao.upsertTask(t.copy(id = 0))
            idMap[old] = newId
        }
        payload.subtasks.forEach { s ->
            val newTaskId = idMap[s.taskId] ?: return@forEach
            dao.upsertSubtask(s.copy(id = 0, taskId = newTaskId))
        }
        return payload.tasks.size
    }

    private fun csv(v: String): String = "\"" + v.replace("\"", "\"\"") + "\""
}

data class BackupPayload(
    val tasks: List<TaskEntity> = emptyList(),
    val subtasks: List<SubtaskEntity> = emptyList()
)
