package com.example.todo.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.todo.data.TodoDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = TodoDatabase.get(context).taskDao()
                dao.getTasksWithReminders().forEach { ReminderScheduler.schedule(context, it) }
            } finally { pending.finish() }
        }
    }
}
