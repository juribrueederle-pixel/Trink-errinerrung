package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.TrinkzeitApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    if (
      intent.action != Intent.ACTION_BOOT_COMPLETED &&
        intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
    ) {
      return
    }
    val app = context.applicationContext as? TrinkzeitApplication ?: return
    val repository = app.container.repository
    val scheduler = app.container.scheduler
    val pendingResult = goAsync()

    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        val state = repository.ensureTodayNormalized()
        if (state.isRemindersActive) {
          val now = System.currentTimeMillis()
          val savedNext = state.nextReminderAtMillis
          val nextTrigger =
            if (savedNext != null && savedNext > now) {
              savedNext
            } else {
              val refreshed = repository.setRemindersActive(true, now)
              refreshed.nextReminderAtMillis ?: (now + state.intervalMinutes * 60_000L)
            }
          scheduler.scheduleNextReminder(nextTrigger)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
