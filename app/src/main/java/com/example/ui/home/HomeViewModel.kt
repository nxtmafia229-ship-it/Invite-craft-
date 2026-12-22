package com.example.ui.home

import androidx.lifecycle.ViewModel
import com.example.model.InvitationDesign
import com.example.model.Occasion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class HomeUiState(
  val occasions: List<Occasion> = Occasion.entries,
  val recentDesigns: List<InvitationDesign> = emptyList(),
)

class HomeViewModel : ViewModel() {
  private val _uiState = MutableStateFlow(HomeUiState())
  val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
}
