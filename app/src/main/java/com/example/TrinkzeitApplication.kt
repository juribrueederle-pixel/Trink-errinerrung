package com.example

import android.app.Application
import com.example.data.HydrationRepository
import com.example.notification.NotificationHelper
import com.example.notification.ReminderScheduler

class AppContainer(application: Application) {
  val repository: HydrationRepository by lazy { HydrationRepository(application) }
  val scheduler: ReminderScheduler by lazy { ReminderScheduler(application) }
}

class TrinkzeitApplication : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    NotificationHelper.createNotificationChannel(this)
  }
}
