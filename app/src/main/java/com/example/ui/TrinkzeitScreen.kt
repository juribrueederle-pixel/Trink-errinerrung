package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HydrationState
import com.example.notification.NotificationHelper
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.GlassBorderTop
import com.example.ui.theme.LavenderBright
import com.example.ui.theme.MagentaOrchid
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MistWhite
import com.example.ui.theme.PlumElevated
import com.example.ui.theme.PlumSurface
import com.example.ui.theme.PlumVoid
import com.example.ui.theme.VioletPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlinx.coroutines.launch

@Composable
fun TrinkzeitScreen(
  uiState: TrinkzeitUiState,
  onConfirmDrink: () -> Unit,
  onToggleReminders: (Boolean) -> Unit,
  onSelectInterval: (Int) -> Unit,
  onSendTestNotification: () -> Unit,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var hasNotificationPermission by remember {
    mutableStateOf(NotificationHelper.hasNotificationPermission(context))
  }
  var permissionDeniedOnce by remember { mutableStateOf(false) }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotificationPermission = granted
      if (!granted) {
        permissionDeniedOnce = true
      } else {
        onToggleReminders(true)
      }
    }

  LaunchedEffect(uiState.hydration.isRemindersActive) {
    hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)
  }

  val feedbackMsg = stringResource(R.string.feedback_confirmed)
  val testSentMsg = stringResource(R.string.feedback_test_sent)

  val openExactAlarmSettings: () -> Unit = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val intent =
        Intent(
          Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
          Uri.parse("package:${context.packageName}"),
        )
      runCatching { context.startActivity(intent) }.onFailure {
        val fallback =
          Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
          )
        context.startActivity(fallback)
      }
    }
  }

  val sendTestWithFeedback: () -> Unit = {
    if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      onSendTestNotification()
      scope.launch {
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(testSentMsg)
      }
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    AmbientGlassBackdrop(isActive = uiState.hydration.isRemindersActive)

    Scaffold(
      modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = {
        SnackbarHost(hostState = snackbarHostState) { data ->
          GlassCard(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            cornerRadius = 18.dp,
            highlighted = true,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MintSuccess,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MistWhite,
              )
            }
          }
        }
      },
    ) { innerPadding ->
      BoxWithConstraints(
        modifier =
          Modifier.fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.TopCenter,
      ) {
        val isWide = maxWidth >= 720.dp

        Column(
          modifier = Modifier.fillMaxWidth().widthIn(max = if (isWide) 820.dp else 540.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          HeaderBar(isActive = uiState.hydration.isRemindersActive)

          AnimatedVisibility(visible = !hasNotificationPermission) {
            NotificationPermissionCard(
              deniedOnce = permissionDeniedOnce,
              onRequestPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
              },
              onOpenSettings = {
                val intent =
                  Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                  }
                runCatching { context.startActivity(intent) }.onFailure {
                  val fallback =
                    Intent(
                      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                      Uri.fromParts("package", context.packageName, null),
                    )
                  context.startActivity(fallback)
                }
              },
            )
          }

          AnimatedVisibility(
            visible =
              hasNotificationPermission &&
                uiState.hydration.isRemindersActive &&
                !uiState.canScheduleExactAlarms &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
          ) {
            ExactAlarmPermissionCard(onRequestExactAlarm = openExactAlarmSettings)
          }

          if (isWide) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(16.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Column(
                modifier = Modifier.weight(1.1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
              ) {
                DailyOverviewCard(
                  hydration = uiState.hydration,
                  nowMillis = uiState.nowMillis,
                )
                WatchTestCard(onTestClick = sendTestWithFeedback)
              }
              Column(
                modifier = Modifier.weight(0.9f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
              ) {
                ConfirmDrinkButton(
                  onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirmDrink()
                    scope.launch {
                      snackbarHostState.currentSnackbarData?.dismiss()
                      snackbarHostState.showSnackbar(feedbackMsg)
                    }
                  }
                )
                DayControlCard(
                  isActive = uiState.hydration.isRemindersActive,
                  intervalMinutes = uiState.hydration.intervalMinutes,
                  onToggle = { checked ->
                    if (
                      checked &&
                        !hasNotificationPermission &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ) {
                      permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                      onToggleReminders(checked)
                    }
                  },
                )
                IntervalMenuCard(
                  selectedInterval = uiState.hydration.intervalMinutes,
                  onSelectInterval = onSelectInterval,
                )
              }
            }
          } else {
            DayControlCard(
              isActive = uiState.hydration.isRemindersActive,
              intervalMinutes = uiState.hydration.intervalMinutes,
              onToggle = { checked ->
                if (
                  checked &&
                    !hasNotificationPermission &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ) {
                  permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  onToggleReminders(checked)
                }
              },
            )

            DailyOverviewCard(
              hydration = uiState.hydration,
              nowMillis = uiState.nowMillis,
            )

            ConfirmDrinkButton(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onConfirmDrink()
                scope.launch {
                  snackbarHostState.currentSnackbarData?.dismiss()
                  snackbarHostState.showSnackbar(feedbackMsg)
                }
              }
            )

            IntervalMenuCard(
              selectedInterval = uiState.hydration.intervalMinutes,
              onSelectInterval = onSelectInterval,
            )

            WatchTestCard(onTestClick = sendTestWithFeedback)
          }

          Spacer(modifier = Modifier.height(8.dp))
        }
      }
    }
  }
}

@Composable
private fun HeaderBar(isActive: Boolean) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
              Brush.linearGradient(
                colors =
                  listOf(VioletPrimary.copy(alpha = 0.34f), MagentaOrchid.copy(alpha = 0.24f))
              )
            )
            .border(1.dp, LavenderBright.copy(alpha = 0.42f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.WaterDrop,
          contentDescription = null,
          tint = LavenderBright,
          modifier = Modifier.size(24.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.headlineMedium,
          color = MistWhite,
        )
        Text(
          text = stringResource(R.string.tagline),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Spacer(modifier = Modifier.width(8.dp))

    StatusGlassPill(
      isActive = isActive,
      activeText = stringResource(R.string.status_active),
      pausedText = stringResource(R.string.status_paused),
    )
  }
}

@Composable
private fun NotificationPermissionCard(
  deniedOnce: Boolean,
  onRequestPermission: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.permission_banner_title),
          style = MaterialTheme.typography.titleMedium,
          color = AmberNotice,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text =
            if (deniedOnce) stringResource(R.string.permission_denied_note)
            else stringResource(R.string.permission_banner_body),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      TextButton(
        onClick = if (deniedOnce) onOpenSettings else onRequestPermission,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(
          text =
            if (deniedOnce) stringResource(R.string.open_settings)
            else stringResource(R.string.permission_banner_action),
          style = MaterialTheme.typography.labelLarge,
          color = LavenderBright,
        )
      }
    }
  }
}

@Composable
private fun ExactAlarmPermissionCard(onRequestExactAlarm: () -> Unit) {
  GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.exact_alarm_banner_title),
          style = MaterialTheme.typography.titleMedium,
          color = AmberNotice,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.exact_alarm_banner_body),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      TextButton(
        onClick = onRequestExactAlarm,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("exact_alarm_button"),
      ) {
        Text(
          text = stringResource(R.string.exact_alarm_banner_action),
          style = MaterialTheme.typography.labelLarge,
          color = LavenderBright,
        )
      }
    }
  }
}

@Composable
private fun WatchTestCard(onTestClick: () -> Unit) {
  GlassCard(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .clickable(onClick = onTestClick)
        .testTag("watch_test_button"),
    cornerRadius = 22.dp,
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .minimumInteractiveComponentSize()
          .padding(horizontal = 20.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.06f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Watch,
            contentDescription = null,
            tint = LavenderBright,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = stringResource(R.string.watch_test_title),
            style = MaterialTheme.typography.titleMedium,
            color = MistWhite,
          )
          Text(
            text = stringResource(R.string.watch_test_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = VioletPrimary.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, LavenderBright.copy(alpha = 0.36f)),
      ) {
        Text(
          text = stringResource(R.string.watch_test_action),
          style = MaterialTheme.typography.labelLarge,
          color = LavenderBright,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
    }
  }
}

@Composable
private fun DayControlCard(
  isActive: Boolean,
  intervalMinutes: Int,
  onToggle: (Boolean) -> Unit,
) {
  GlassCard(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .clickable { onToggle(!isActive) },
    cornerRadius = 24.dp,
    highlighted = isActive,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(CircleShape)
              .background(
                if (isActive) VioletPrimary.copy(alpha = 0.22f)
                else Color.White.copy(alpha = 0.06f)
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector =
              if (isActive) Icons.Rounded.NotificationsActive
              else Icons.Rounded.NotificationsOff,
            contentDescription = null,
            tint = if (isActive) LavenderBright else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column {
          Text(
            text = stringResource(R.string.day_toggle_label),
            style = MaterialTheme.typography.titleMedium,
            color = MistWhite,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (isActive) {
              Icon(
                imageVector = Icons.Rounded.Watch,
                contentDescription = null,
                tint = LavenderBright.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
              text =
                if (isActive) stringResource(R.string.day_toggle_desc_on, intervalMinutes)
                else stringResource(R.string.day_toggle_desc_off),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Switch(
        checked = isActive,
        onCheckedChange = onToggle,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("day_toggle_switch"),
        colors =
          SwitchDefaults.colors(
            checkedThumbColor = PlumVoid,
            checkedTrackColor = VioletPrimary,
            checkedBorderColor = LavenderBright,
            uncheckedThumbColor = MistWhite,
            uncheckedTrackColor = PlumElevated,
            uncheckedBorderColor = GlassBorderTop,
          ),
      )
    }
  }
}

@Composable
private fun DailyOverviewCard(hydration: HydrationState, nowMillis: Long) {
  val lastConfirmedLabel = formatTimeOrFallback(hydration.lastConfirmedAtMillis)
  val nextReminderInfo = formatNextReminder(hydration, nowMillis)

  GlassCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 30.dp,
    highlighted = hydration.isRemindersActive,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = stringResource(R.string.today_confirmed_label).uppercase(Locale.GERMAN),
        style = MaterialTheme.typography.labelMedium,
        color = LavenderBright.copy(alpha = 0.90f),
      )

      Spacer(modifier = Modifier.height(12.dp))

      Box(
        modifier =
          Modifier.size(132.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors =
                  listOf(
                    VioletPrimary.copy(alpha = 0.28f),
                    MagentaOrchid.copy(alpha = 0.14f),
                    Color.Transparent,
                  )
              )
            )
            .border(
              width = 1.5.dp,
              brush =
                Brush.linearGradient(
                  colors =
                    listOf(LavenderBright.copy(alpha = 0.60f), Color.White.copy(alpha = 0.14f))
                ),
              shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
      ) {
        AnimatedContent(
          targetState = hydration.todayCount,
          transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.86f)) togetherWith
              (fadeOut(tween(140)) + scaleOut(targetScale = 1.08f))
          },
          label = "today_count_anim",
        ) { count ->
          Text(
            text = stringResource(R.string.today_confirmed_value, count),
            style = MaterialTheme.typography.displayLarge,
            color = MistWhite,
            modifier = Modifier.testTag("today_count_text"),
          )
        }
      }

      Spacer(modifier = Modifier.height(22.dp))
      HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
      Spacer(modifier = Modifier.height(18.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OverviewSubTile(
          modifier = Modifier.weight(1f),
          label = stringResource(R.string.last_confirmed_label),
          value = lastConfirmedLabel ?: stringResource(R.string.last_confirmed_none),
          accent = if (lastConfirmedLabel != null) MintSuccess else null,
          subtext = null,
          valueTestTag = "last_confirmed_text",
        )

        OverviewSubTile(
          modifier = Modifier.weight(1f),
          label = stringResource(R.string.next_reminder_label),
          value = nextReminderInfo.primaryText,
          accent = if (hydration.isRemindersActive) LavenderBright else null,
          subtext = nextReminderInfo.relativeText,
          valueTestTag = "next_reminder_text",
        )
      }
    }
  }
}

@Composable
private fun OverviewSubTile(
  label: String,
  value: String,
  accent: Color?,
  subtext: String?,
  valueTestTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    color = Color.White.copy(alpha = 0.05f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = accent ?: MistWhite,
        modifier = Modifier.testTag(valueTestTag),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (subtext != null) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtext,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun ConfirmDrinkButton(onClick: () -> Unit) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.97f else 1f,
      animationSpec =
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
      label = "confirm_btn_scale",
    )

  Surface(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier =
      Modifier.fillMaxWidth()
        .height(84.dp)
        .scale(scale)
        .minimumInteractiveComponentSize()
        .testTag("confirm_drink_button"),
    shape = RoundedCornerShape(26.dp),
    color = Color.Transparent,
    border = BorderStroke(1.5.dp, LavenderBright.copy(alpha = 0.65f)),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.linearGradient(
              colors = listOf(VioletPrimary, DeepPurple, MagentaOrchid),
            )
          )
          .padding(horizontal = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(CircleShape)
              .background(PlumVoid.copy(alpha = 0.25f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = stringResource(R.string.btn_drank_cd),
            tint = MistWhite,
            modifier = Modifier.size(26.dp),
          )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column {
          Text(
            text = stringResource(R.string.btn_drank),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MistWhite,
          )
          Text(
            text = stringResource(R.string.btn_drank_subtext),
            style = MaterialTheme.typography.labelMedium,
            color = MistWhite.copy(alpha = 0.88f),
          )
        }
      }
    }
  }
}

@Composable
private fun IntervalMenuCard(
  selectedInterval: Int,
  onSelectInterval: (Int) -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }

  GlassCard(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .clickable { expanded = true }
        .testTag("interval_menu_button"),
    cornerRadius = 24.dp,
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.size(44.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              tint = LavenderBright,
              modifier = Modifier.size(22.dp),
            )
          }
          Spacer(modifier = Modifier.width(14.dp))
          Column {
            Text(
              text = stringResource(R.string.interval_section_title),
              style = MaterialTheme.typography.titleMedium,
              color = MistWhite,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = stringResource(R.string.interval_menu_label),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = VioletPrimary.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, LavenderBright.copy(alpha = 0.38f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.interval_minutes_short, selectedInterval),
              style = MaterialTheme.typography.labelLarge,
              color = LavenderBright,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              imageVector = Icons.Rounded.ExpandMore,
              contentDescription = null,
              tint = LavenderBright,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      DropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false },
        modifier =
          Modifier.background(PlumSurface)
            .border(1.dp, GlassBorderTop, RoundedCornerShape(12.dp)),
      ) {
        HydrationState.AVAILABLE_INTERVALS.forEach { minutes ->
          val isSelected = minutes == selectedInterval
          val label =
            when (minutes) {
              90 -> stringResource(R.string.interval_option_90_label)
              120 -> stringResource(R.string.interval_option_120_label)
              else -> stringResource(R.string.interval_minutes_long, minutes)
            }
          DropdownMenuItem(
            text = {
              Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isSelected) LavenderBright else MistWhite,
              )
            },
            trailingIcon = {
              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  tint = LavenderBright,
                )
              }
            },
            onClick = {
              expanded = false
              onSelectInterval(minutes)
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("interval_option_$minutes"),
          )
        }
      }
    }
  }
}

private data class NextReminderDisplay(
  val primaryText: String,
  val relativeText: String?,
)

@Composable
private fun formatTimeOrFallback(millis: Long?): String? {
  if (millis == null) return null
  val formatted =
    remember(millis) { SimpleDateFormat("HH:mm", Locale.GERMANY).format(Date(millis)) }
  return stringResource(R.string.time_with_suffix, formatted)
}

@Composable
private fun formatNextReminder(
  hydration: HydrationState,
  nowMillis: Long,
): NextReminderDisplay {
  val nextMillis = hydration.nextReminderAtMillis
  if (!hydration.isRemindersActive || nextMillis == null) {
    return NextReminderDisplay(
      primaryText = stringResource(R.string.next_reminder_paused),
      relativeText = null,
    )
  }
  val clockTime =
    remember(nextMillis) { SimpleDateFormat("HH:mm", Locale.GERMANY).format(Date(nextMillis)) }
  val diffMillis = nextMillis - nowMillis
  val relative =
    if (diffMillis <= 30_000L) {
      stringResource(R.string.next_reminder_due_soon)
    } else {
      val totalMinutes = ceil(diffMillis / 60_000.0).toInt().coerceAtLeast(1)
      if (totalMinutes >= 60) {
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        stringResource(R.string.next_reminder_in_hours_minutes, hours, mins)
      } else {
        stringResource(R.string.next_reminder_in_minutes, totalMinutes)
      }
    }
  return NextReminderDisplay(
    primaryText = stringResource(R.string.time_with_suffix, clockTime),
    relativeText = relative,
  )
}
