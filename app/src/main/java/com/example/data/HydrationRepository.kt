package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hydrationDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "trinkzeit_prefs")

class HydrationRepository(
  private val context: Context,
  private val timeProvider: () -> Long = { System.currentTimeMillis() },
) {

  private object Keys {
    val IS_ACTIVE = booleanPreferencesKey("is_reminders_active")
    val INTERVAL_MINUTES = intPreferencesKey("interval_minutes")
    val TODAY_COUNT = intPreferencesKey("today_count")
    val LAST_CONFIRMED_AT = longPreferencesKey("last_confirmed_at_millis")
    val NEXT_REMINDER_AT = longPreferencesKey("next_reminder_at_millis")
    val DAY_KEY = stringPreferencesKey("current_day_key")
  }

  val state: Flow<HydrationState> =
    context.hydrationDataStore.data.map { prefs -> mapPreferences(prefs, timeProvider()) }

  suspend fun ensureTodayNormalized(nowMillis: Long = timeProvider()): HydrationState {
    var updated = HydrationState()
    context.hydrationDataStore.edit { prefs ->
      val today = formatDayKey(nowMillis)
      val storedDay = prefs[Keys.DAY_KEY]
      if (storedDay != today) {
        prefs[Keys.DAY_KEY] = today
        prefs[Keys.TODAY_COUNT] = 0
        prefs.remove(Keys.LAST_CONFIRMED_AT)
      }
      updated = mapPreferences(prefs, nowMillis)
    }
    return updated
  }

  suspend fun confirmDrink(nowMillis: Long = timeProvider()): HydrationState {
    var updated = HydrationState()
    context.hydrationDataStore.edit { prefs ->
      val today = formatDayKey(nowMillis)
      val storedDay = prefs[Keys.DAY_KEY]
      val currentCount = if (storedDay == today) prefs[Keys.TODAY_COUNT] ?: 0 else 0
      val interval = prefs[Keys.INTERVAL_MINUTES] ?: 60
      val isActive = prefs[Keys.IS_ACTIVE] ?: false

      prefs[Keys.DAY_KEY] = today
      prefs[Keys.TODAY_COUNT] = currentCount + 1
      prefs[Keys.LAST_CONFIRMED_AT] = nowMillis
      if (isActive) {
        prefs[Keys.NEXT_REMINDER_AT] = nowMillis + interval * MILLIS_PER_MINUTE
      } else {
        prefs.remove(Keys.NEXT_REMINDER_AT)
      }
      updated = mapPreferences(prefs, nowMillis)
    }
    return updated
  }

  suspend fun setRemindersActive(
    active: Boolean,
    nowMillis: Long = timeProvider(),
  ): HydrationState {
    var updated = HydrationState()
    context.hydrationDataStore.edit { prefs ->
      val today = formatDayKey(nowMillis)
      if (prefs[Keys.DAY_KEY] != today) {
        prefs[Keys.DAY_KEY] = today
        prefs[Keys.TODAY_COUNT] = 0
        prefs.remove(Keys.LAST_CONFIRMED_AT)
      }
      val interval = prefs[Keys.INTERVAL_MINUTES] ?: 60
      prefs[Keys.IS_ACTIVE] = active
      if (active) {
        prefs[Keys.NEXT_REMINDER_AT] = nowMillis + interval * MILLIS_PER_MINUTE
      } else {
        prefs.remove(Keys.NEXT_REMINDER_AT)
      }
      updated = mapPreferences(prefs, nowMillis)
    }
    return updated
  }

  suspend fun setIntervalMinutes(
    minutes: Int,
    nowMillis: Long = timeProvider(),
  ): HydrationState {
    var updated = HydrationState()
    context.hydrationDataStore.edit { prefs ->
      val today = formatDayKey(nowMillis)
      if (prefs[Keys.DAY_KEY] != today) {
        prefs[Keys.DAY_KEY] = today
        prefs[Keys.TODAY_COUNT] = 0
        prefs.remove(Keys.LAST_CONFIRMED_AT)
      }
      prefs[Keys.INTERVAL_MINUTES] = minutes
      val isActive = prefs[Keys.IS_ACTIVE] ?: false
      if (isActive) {
        prefs[Keys.NEXT_REMINDER_AT] = nowMillis + minutes * MILLIS_PER_MINUTE
      }
      updated = mapPreferences(prefs, nowMillis)
    }
    return updated
  }

  suspend fun onReminderFired(nowMillis: Long = timeProvider()): HydrationState {
    var updated = HydrationState()
    context.hydrationDataStore.edit { prefs ->
      val today = formatDayKey(nowMillis)
      if (prefs[Keys.DAY_KEY] != today) {
        prefs[Keys.DAY_KEY] = today
        prefs[Keys.TODAY_COUNT] = 0
        prefs.remove(Keys.LAST_CONFIRMED_AT)
      }
      val isActive = prefs[Keys.IS_ACTIVE] ?: false
      val interval = prefs[Keys.INTERVAL_MINUTES] ?: 60
      if (isActive) {
        prefs[Keys.NEXT_REMINDER_AT] = nowMillis + interval * MILLIS_PER_MINUTE
      } else {
        prefs.remove(Keys.NEXT_REMINDER_AT)
      }
      updated = mapPreferences(prefs, nowMillis)
    }
    return updated
  }

  internal suspend fun clearAll() {
    context.hydrationDataStore.edit { it.clear() }
  }

  private fun mapPreferences(prefs: Preferences, nowMillis: Long): HydrationState {
    val today = formatDayKey(nowMillis)
    val storedDay = prefs[Keys.DAY_KEY]
    val isSameDay = storedDay == today
    val isActive = prefs[Keys.IS_ACTIVE] ?: false
    return HydrationState(
      isRemindersActive = isActive,
      intervalMinutes = prefs[Keys.INTERVAL_MINUTES] ?: 60,
      todayCount = if (isSameDay) prefs[Keys.TODAY_COUNT] ?: 0 else 0,
      lastConfirmedAtMillis = if (isSameDay) prefs[Keys.LAST_CONFIRMED_AT] else null,
      nextReminderAtMillis = if (isActive) prefs[Keys.NEXT_REMINDER_AT] else null,
      currentDayKey = today,
    )
  }

  private fun formatDayKey(millis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return formatter.format(Date(millis))
  }

  companion object {
    const val MILLIS_PER_MINUTE = 60_000L
  }
}
