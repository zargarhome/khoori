package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val daysCsv = intent.getStringExtra(DailyReminderScheduler.EXTRA_DAYS_CSV) ?: "0,1,2,3,4,5,6"
        val allowedDays = daysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        val todayIndex = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
        if (allowedDays.isEmpty() || todayIndex in allowedDays) {
            val slot = intent.getIntExtra(DailyReminderScheduler.EXTRA_SLOT_INDEX, 0)
            DailyReminderScheduler.showReminderNotification(context, slot)
        }
    }
}
