package com.example.todo.notify

import android.Manifest
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.todo.R
import com.example.todo.TodoApp
import com.example.todo.data.TodoDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra("task_id", -1L)
        val title = intent.getStringExtra("task_title") ?: "Task reminder"
        if (taskId <= 0) return

        val notification = NotificationCompat.Builder(context, TodoApp.REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Task due")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(context).notify(taskId.toInt(), notification)
        }

        // Reschedule if recurring (handled by rescheduler worker/boot logic on next app open too)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = TodoDatabase.get(context)
                val task = db.taskDao().getEntityById(taskId)
                if (task != null && !task.isCompleted) {
                    // one-shot fired; keep record but do not repeat here (repeat handled on completion)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
