package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.TrinkzeitScreen
import com.example.ui.TrinkzeitViewModel
import com.example.ui.theme.TrinkzeitTheme

class MainActivity : ComponentActivity() {

  private val viewModel: TrinkzeitViewModel by viewModels {
    val container = (application as TrinkzeitApplication).container
    TrinkzeitViewModel.factory(applicationContext, container.repository, container.scheduler)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    setContent {
      TrinkzeitTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        TrinkzeitScreen(
          uiState = uiState,
          onConfirmDrink = viewModel::onConfirmDrink,
          onToggleReminders = viewModel::onToggleReminders,
          onSelectInterval = viewModel::onSelectInterval,
          onSendTestNotification = viewModel::onSendTestNotification,
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.onResume()
  }
}
