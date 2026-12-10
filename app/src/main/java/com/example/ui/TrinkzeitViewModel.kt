package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.HydrationRepository
import com.example.data.HydrationState
import com.example.notification.NotificationHelper
import com.example.notification.ReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TrinkzeitUiState(
  val hydration: HydrationState = HydrationState(),
  val nowMillis: Long = System.currentTimeMillis(),
  val confirmCounterPulse: Int = 0,
  val canScheduleExactAlarms: Boolean = true,
)

class TrinkzeitViewModel(
  private val appContext: Context,
  private val repository: HydrationRepository,
  private val scheduler: ReminderScheduler,
) : ViewModel() {

  private val clockMillis = MutableStateFlow(System.currentTimeMillis())
  private val confirmPulse = MutableStateFlow(0)
  private val exactAlarmAllowed = MutableStateFlow(scheduler.canScheduleExactAlarms())

  val uiState: StateFlow<TrinkzeitUiState> =
    combine(repository.state, clockMillis, confirmPulse, exactAlarmAllowed) {
        hydration,
        now,
        pulse,
        canExact ->
        TrinkzeitUiState(
          hydration = hydration,
          nowMillis = now,
          confirmCounterPulse = pulse,
          canScheduleExactAlarms = canExact,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrinkzeitUiState(canScheduleExactAlarms = scheduler.canScheduleExactAlarms()),
      )

  init {
    viewModelScope.launch {
      val state = repository.ensureTodayNormalized()
      if (state.isRemindersActive) {
        val now = System.currentTimeMillis()
        val next = state.nextReminderAtMillis
        if (next != null && next > now) {
          scheduler.scheduleNextReminder(next)
        } else {
          val refreshed = repository.setRemindersActive(true, now)
          refreshed.nextReminderAtMillis?.let { scheduler.scheduleNextReminder(it) }
        }
      }
    }
    viewModelScope.launch {
      while (true) {
        delay(15_000L)
        clockMillis.value = System.currentTimeMillis()
      }
    }
  }

  fun onResume() {
    viewModelScope.launch {
      clockMillis.value = System.currentTimeMillis()
      val exactNow = scheduler.canScheduleExactAlarms()
      exactAlarmAllowed.value = exactNow
      val state = repository.ensureTodayNormalized()
      if (state.isRemindersActive && state.nextReminderAtMillis != null) {
        val now = System.currentTimeMillis()
        if (state.nextReminderAtMillis > now) {
          scheduler.scheduleNextReminder(state.nextReminderAtMillis)
        } else {
          val refreshed = repository.setRemindersActive(true, now)
          refreshed.nextReminderAtMillis?.let { scheduler.scheduleNextReminder(it) }
        }
      }
    }
  }

  fun onConfirmDrink() {
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      clockMillis.value = now
      val updated = repository.confirmDrink(now)
      NotificationHelper.cancelReminderNotification(appContext)
      if (updated.isRemindersActive) {
        updated.nextReminderAtMillis?.let { nextMillis ->
          scheduler.scheduleNextReminder(nextMillis)
        }
      } else {
        scheduler.cancelReminder()
      }
      confirmPulse.value += 1
    }
  }

  fun onToggleReminders(active: Boolean) {
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      clockMillis.value = now
      val updated = repository.setRemindersActive(active, now)
      if (updated.isRemindersActive) {
        updated.nextReminderAtMillis?.let { nextMillis ->
          scheduler.scheduleNextReminder(nextMillis)
        }
      } else {
        scheduler.cancelReminder()
        NotificationHelper.cancelReminderNotification(appContext)
      }
    }
  }

  fun onSelectInterval(minutes: Int) {
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      clockMillis.value = now
      val updated = repository.setIntervalMinutes(minutes, now)
      if (updated.isRemindersActive) {
        updated.nextReminderAtMillis?.let { nextMillis ->
          scheduler.scheduleNextReminder(nextMillis)
        }
      }
    }
  }

  fun onSendTestNotification() {
    NotificationHelper.showDrinkReminderNotification(appContext)
  }

  companion object {
    fun factory(
      appContext: Context,
      repository: HydrationRepository,
      scheduler: ReminderScheduler,
    ): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return TrinkzeitViewModel(appContext.applicationContext, repository, scheduler) as T
        }
      }
  }
}
