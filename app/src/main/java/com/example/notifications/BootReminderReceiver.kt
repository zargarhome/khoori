package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.prefs.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferences(context).settings.first()
                if (prefs.reminderEnabled) {
                    DailyReminderScheduler.scheduleDaily(
                        context,
                        prefs.reminderHour,
                        prefs.reminderMinute,
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
