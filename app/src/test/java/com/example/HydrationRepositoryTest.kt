package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.HydrationRepository
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HydrationRepositoryTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    runBlocking { HydrationRepository(context).clearAll() }
  }

  @Test
  fun `confirm drink increments count and resets active timer`() = runTest {
    var fakeNow = 1_700_000_000_000L
    val repo = HydrationRepository(context, timeProvider = { fakeNow })

    repo.setIntervalMinutes(60, fakeNow)
    val activeState = repo.setRemindersActive(true, fakeNow)
    assertTrue(activeState.isRemindersActive)
    assertEquals(fakeNow + 60 * 60_000L, activeState.nextReminderAtMillis)

    fakeNow += 25 * 60_000L
    val afterConfirm = repo.confirmDrink(fakeNow)
    assertEquals(1, afterConfirm.todayCount)
    assertEquals(fakeNow, afterConfirm.lastConfirmedAtMillis)
    assertEquals(fakeNow + 60 * 60_000L, afterConfirm.nextReminderAtMillis)
  }

  @Test
  fun `changing interval recalculates next reminder when active`() = runTest {
    var fakeNow = 1_700_000_000_000L
    val repo = HydrationRepository(context, timeProvider = { fakeNow })

    repo.setRemindersActive(true, fakeNow)
    fakeNow += 10_000L
    val updated = repo.setIntervalMinutes(90, fakeNow)
    assertEquals(90, updated.intervalMinutes)
    assertEquals(fakeNow + 90 * 60_000L, updated.nextReminderAtMillis)

    val paused = repo.setRemindersActive(false, fakeNow)
    assertNull(paused.nextReminderAtMillis)
  }

  @Test
  fun `new day resets count while preserving active flag`() = runTest {
    var fakeNow = 1_700_000_000_000L
    val repo = HydrationRepository(context, timeProvider = { fakeNow })

    repo.setRemindersActive(true, fakeNow)
    val dayOne = repo.confirmDrink(fakeNow)
    assertEquals(1, dayOne.todayCount)
    assertNotNull(dayOne.lastConfirmedAtMillis)

    val nextDayNow = fakeNow + 24 * 60 * 60_000L
    val dayTwo = repo.ensureTodayNormalized(nextDayNow)
    assertEquals(0, dayTwo.todayCount)
    assertNull(dayTwo.lastConfirmedAtMillis)
    assertTrue(dayTwo.isRemindersActive)
  }
}
