package com.example.ui.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TemplateRepository
import com.example.model.InvitationTemplate
import com.example.model.Occasion
import com.example.model.TemplateLanguage
import com.example.model.TemplateStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TemplateGalleryUiState(
  val occasion: Occasion = Occasion.WEDDING,
  val searchQuery: String = "",
  val selectedStyle: TemplateStyle? = null,
  val previewLanguage: TemplateLanguage = TemplateLanguage.ENGLISH,
  val allOccasionTemplates: List<InvitationTemplate> = emptyList(),
  val filteredTemplates: List<InvitationTemplate> = emptyList(),
  val isLoading: Boolean = false,
)

class TemplateGalleryViewModel : ViewModel() {
  private val _uiState = MutableStateFlow(TemplateGalleryUiState())
  val uiState: StateFlow<TemplateGalleryUiState> = _uiState.asStateFlow()

  fun loadOccasion(occasion: Occasion) {
    val templates = TemplateRepository.templatesForOccasion(occasion)
    // Reset filters smoothly when entering a new occasion
    _uiState.update { current ->
      if (current.occasion == occasion && current.allOccasionTemplates.isNotEmpty()) {
        current
      } else {
        current.copy(
          occasion = occasion,
          searchQuery = "",
          selectedStyle = null,
          allOccasionTemplates = templates,
          filteredTemplates = templates,
          isLoading = true,
        )
      }
    }

    if (_uiState.value.isLoading) {
      viewModelScope.launch {
        delay(120L)
        _uiState.update { it.copy(isLoading = false) }
      }
    }
  }

  fun onSearchQueryChange(query: String) {
    _uiState.update { state ->
      val next = state.copy(searchQuery = query)
      next.copy(filteredTemplates = applyFilters(next))
    }
  }

  fun onStyleSelected(style: TemplateStyle?) {
    _uiState.update { state ->
      val next = state.copy(selectedStyle = style)
      next.copy(filteredTemplates = applyFilters(next))
    }
  }

  fun onLanguageToggle(language: TemplateLanguage) {
    _uiState.update { it.copy(previewLanguage = language) }
  }

  fun resetFilters() {
    _uiState.update { state ->
      val next = state.copy(searchQuery = "", selectedStyle = null)
      next.copy(filteredTemplates = applyFilters(next))
    }
  }

  private fun applyFilters(state: TemplateGalleryUiState): List<InvitationTemplate> {
    val query = state.searchQuery.trim().lowercase()
    return state.allOccasionTemplates.filter { template ->
      val matchesStyle = state.selectedStyle == null || template.style == state.selectedStyle
      val matchesQuery =
        query.isEmpty() ||
          template.name.lowercase().contains(query) ||
          template.nameHi.lowercase().contains(query) ||
          template.description.lowercase().contains(query) ||
          template.style.name.lowercase().contains(query) ||
          template.defaultTitle.lowercase().contains(query)
      matchesStyle && matchesQuery
    }
  }
}
