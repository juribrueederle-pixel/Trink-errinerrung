package com.example

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.example.notification.NotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationHelperTest {

  @Test
  fun `reminder notification is bridged to Wear OS with inline confirm action`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val shadowApp = shadowOf(context as android.app.Application)
    shadowApp.grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

    NotificationHelper.showDrinkReminderNotification(context)

    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val posted = shadowOf(manager).getNotification(NotificationHelper.NOTIFICATION_ID)
    assertNotNull(posted)
    posted!!

    // Must NOT be local-only so Wear OS / Galaxy Watch receives it automatically
    assertFalse(NotificationCompat.getLocalOnly(posted))
    assertEquals(Notification.VISIBILITY_PUBLIC, posted.visibility)

    val wearableExtender = NotificationCompat.WearableExtender(posted)
    assertEquals("trinkzeit_drink_reminder", wearableExtender.bridgeTag)
    assertEquals("trinkzeit_reminder_sync", wearableExtender.dismissalId)

    assertTrue(posted.actions.isNotEmpty())
    assertEquals(
      context.getString(R.string.notification_action_drank),
      posted.actions[0].title.toString(),
    )
  }
}
