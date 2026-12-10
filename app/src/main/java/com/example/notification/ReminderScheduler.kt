package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

class ReminderScheduler(private val context: Context) {

  private val alarmManager: AlarmManager
    get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

  fun canScheduleExactAlarms(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      alarmManager.canScheduleExactAlarms()
    } else {
      true
    }
  }

  fun scheduleNextReminder(triggerAtMillis: Long) {
    val pendingIntent = createReminderPendingIntent()
    if (canScheduleExactAlarms()) {
      alarmManager.setExactAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        triggerAtMillis,
        pendingIntent,
      )
    } else {
      alarmManager.setAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        triggerAtMillis,
        pendingIntent,
      )
    }
  }

  fun cancelReminder() {
    val pendingIntent = createReminderPendingIntent()
    alarmManager.cancel(pendingIntent)
  }

  private fun createReminderPendingIntent(): PendingIntent {
    val intent =
      Intent(context, ReminderReceiver::class.java).apply {
        action = NotificationHelper.ACTION_DRINK_REMINDER
      }
    return PendingIntent.getBroadcast(
      context,
      REQUEST_CODE_REMINDER,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  companion object {
    private const val REQUEST_CODE_REMINDER = 2001
  }
}
