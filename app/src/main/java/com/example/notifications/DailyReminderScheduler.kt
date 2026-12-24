package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object DailyReminderScheduler {

    const val CHANNEL_ID = "khuri_daily_reminder"
    private const val BASE_REQUEST_CODE = 4201
    const val NOTIFICATION_ID = 4202
    const val EXTRA_OPEN_PRACTICE = "open_practice"
    const val EXTRA_DAYS_CSV = "days_csv"
    const val EXTRA_SLOT_INDEX = "slot_index"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Schedules 1..3 spaced offline daily alarms and attaches allowed day-of-week indices.
     */
    fun scheduleDaily(
        context: Context,
        hour: Int,
        minute: Int,
        dailyCount: Int = 1,
        daysCsv: String = "0,1,2,3,4,5,6",
    ) {
        cancelDaily(context)
        ensureChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val count = dailyCount.coerceIn(1, 3)

        val hourOffsets = when (count) {
            1 -> listOf(0)
            2 -> listOf(0, 6)
            else -> listOf(0, 4, 8)
        }

        hourOffsets.forEachIndexed { idx, offset ->
            val targetHour = (hour + offset) % 24
            val intent = Intent(context, DailyReminderReceiver::class.java).apply {
                putExtra(EXTRA_DAYS_CSV, daysCsv)
                putExtra(EXTRA_SLOT_INDEX, idx)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                BASE_REQUEST_CODE + idx,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, targetHour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent,
            )
        }
    }

    fun cancelDaily(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        for (idx in 0 until 3) {
            val intent = Intent(context, DailyReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                BASE_REQUEST_CODE + idx,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarmManager.cancel(pendingIntent)
        }
    }

    fun showReminderNotification(context: Context, slotIndex: Int = 0) {
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PRACTICE, true)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID + slotIndex,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val messageBody = when (slotIndex) {
            1 -> "نوبت مرور دوم! فقط ۳ دقیقه تمرین فلش‌کارت خوری بزنید."
            2 -> "یادآور شبانه: آزمون کوتاه خوری‌آموز برای تثبیت حافظه آماده است."
            else -> context.getString(R.string.notification_body)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(messageBody)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID + slotIndex, notification)
        }
    }
}
