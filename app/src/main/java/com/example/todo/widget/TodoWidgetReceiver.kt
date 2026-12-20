package com.example.todo.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.example.todo.R
import com.example.todo.data.TodoDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TodoWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = TodoDatabase.get(context).taskDao()
                val tasks = dao.getAllEntities().filter { !it.isCompleted }
                    .sortedWith(compareByDescending<com.example.todo.data.TaskEntity> { it.isPinned }.thenBy { it.dueAt ?: Long.MAX_VALUE })
                    .take(5)
                val lines = if (tasks.isEmpty()) "No upcoming tasks" else tasks.joinToString("\n") { t ->
                    (if (t.isPinned) "📌 " else "• ") + t.title
                }
                appWidgetIds.forEach { id ->
                    val views = RemoteViews(context.packageName, R.layout.todo_widget)
                    views.setTextViewText(R.id.widget_title, "Todo")
                    views.setTextViewText(R.id.widget_list, lines)
                    appWidgetManager.updateAppWidget(id, views)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

object TodoWidgetUpdater {
    fun update(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, TodoWidgetReceiver::class.java))
        if (ids.isEmpty()) return
        CoroutineScope(Dispatchers.IO).launch {
            val dao = TodoDatabase.get(context).taskDao()
            val tasks = dao.getAllEntities().filter { !it.isCompleted }
                .sortedWith(compareByDescending<com.example.todo.data.TaskEntity> { it.isPinned }.thenBy { it.dueAt ?: Long.MAX_VALUE })
                .take(5)
            val lines = if (tasks.isEmpty()) "No upcoming tasks" else tasks.joinToString("\n") { t ->
                (if (t.isPinned) "📌 " else "• ") + t.title
            }
            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.todo_widget)
                views.setTextViewText(R.id.widget_title, "Todo")
                views.setTextViewText(R.id.widget_list, lines)
                mgr.updateAppWidget(id, views)
            }
        }
    }
}
