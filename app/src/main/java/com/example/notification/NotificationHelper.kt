package com.example.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
  const val CHANNEL_ID = "trinkzeit_reminders"
  const val NOTIFICATION_ID = 1001
  const val ACTION_DRINK_REMINDER = "com.example.ACTION_DRINK_REMINDER"
  const val ACTION_CONFIRM_DRANK = "com.example.ACTION_CONFIRM_DRANK"
  private const val PURPLE_ACCENT_COLOR = 0xFFA855F7.toInt()

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val name = context.getString(R.string.notification_channel_name)
      val descriptionText = context.getString(R.string.notification_channel_desc)
      val channel =
        NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_HIGH).apply {
          description = descriptionText
          enableVibration(true)
          enableLights(true)
          lightColor = PURPLE_ACCENT_COLOR
          lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
      val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      notificationManager.createNotificationChannel(channel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun showDrinkReminderNotification(
    context: Context,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    if (!hasNotificationPermission(context)) return
    createNotificationChannel(context)

    val notificationManager = NotificationManagerCompat.from(context)
    // Remove previous reminder so Wear OS / Galaxy Watch always treats this as a fresh alert
    notificationManager.cancelAll()

    val openAppIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val openAppPendingIntent =
      PendingIntent.getActivity(
        context,
        10,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val confirmIntent =
      Intent(context, ReminderReceiver::class.java).apply { action = ACTION_CONFIRM_DRANK }
    val confirmPendingIntent =
      PendingIntent.getBroadcast(
        context,
        11,
        confirmIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val confirmAction =
      NotificationCompat.Action.Builder(
          R.drawable.ic_water_drop,
          context.getString(R.string.notification_action_drank),
          confirmPendingIntent,
        )
        .setShowsUserInterface(false)
        .extend(
          NotificationCompat.Action.WearableExtender()
            .setAvailableOffline(true)
            .setHintDisplayActionInline(true)
            .setHintLaunchesActivity(false)
        )
        .build()

    val wearableExtender =
      NotificationCompat.WearableExtender()
        .setDismissalId("trinkzeit_$nowMillis")

    val title = context.getString(R.string.notification_title)
    val body = context.getString(R.string.notification_body)
    val uniqueNotificationId = ((nowMillis / 1000L) % Int.MAX_VALUE).toInt().coerceAtLeast(1001)

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_water_drop)
        .setColor(PURPLE_ACCENT_COLOR)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setWhen(nowMillis)
        .setShowWhen(true)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setLocalOnly(false)
        .setOnlyAlertOnce(false)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setContentIntent(openAppPendingIntent)
        .setAutoCancel(true)
        .addAction(confirmAction)
        .extend(wearableExtender)
        .build()

    notificationManager.notify(uniqueNotificationId, notification)
  }

  fun cancelReminderNotification(context: Context) {
    NotificationManagerCompat.from(context).cancelAll()
  }
}
