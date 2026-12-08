package com.example.data

data class HydrationState(
  val isRemindersActive: Boolean = false,
  val intervalMinutes: Int = 60,
  val todayCount: Int = 0,
  val lastConfirmedAtMillis: Long? = null,
  val nextReminderAtMillis: Long? = null,
  val currentDayKey: String = "",
) {
  companion object {
    val AVAILABLE_INTERVALS = listOf(30, 45, 60, 90, 120)
  }
}
