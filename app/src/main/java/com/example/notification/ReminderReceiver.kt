package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.TrinkzeitApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val app = context.applicationContext as? TrinkzeitApplication ?: return
    val repository = app.container.repository
    val scheduler = app.container.scheduler
    val pendingResult = goAsync()

    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        when (intent.action) {
          NotificationHelper.ACTION_DRINK_REMINDER -> {
            val state = repository.onReminderFired()
            if (state.isRemindersActive) {
              NotificationHelper.showDrinkReminderNotification(context)
              state.nextReminderAtMillis?.let { nextMillis ->
                scheduler.scheduleNextReminder(nextMillis)
              }
            } else {
              scheduler.cancelReminder()
            }
          }
          NotificationHelper.ACTION_CONFIRM_DRANK -> {
            val state = repository.confirmDrink()
            NotificationHelper.cancelReminderNotification(context)
            if (state.isRemindersActive) {
              state.nextReminderAtMillis?.let { nextMillis ->
                scheduler.scheduleNextReminder(nextMillis)
              }
            } else {
              scheduler.cancelReminder()
            }
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
