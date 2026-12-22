package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.ui.InviteCraftApp
import com.example.ui.home.HomeUiState
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.InviteCraftTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      InviteCraftTheme {
        InviteCraftApp()
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
fun InviteCraftHomePreview() {
  InviteCraftTheme {
    HomeScreen(
      uiState = HomeUiState(),
      onOccasionClick = {},
      onSettingsClick = {},
    )
  }
}
