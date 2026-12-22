package com.example.ui.studio

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.example.data.TemplateRepository
import com.example.model.EditableTextLayer
import com.example.model.EventDetailsDraft
import com.example.model.InvitationDesign
import com.example.model.InvitationTemplate
import com.example.model.TemplateFontStyle
import com.example.model.TemplateLanguage
import com.example.model.TextLayerRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class StudioSessionUiState(
  val selectedTemplate: InvitationTemplate? = null,
  val language: TemplateLanguage = TemplateLanguage.ENGLISH,
  val eventDraft: EventDetailsDraft? = null,
  val editorLayers: List<EditableTextLayer> = emptyList(),
  val activeLayerId: String? = null,
  val savedDesigns: List<SavedInvitationCard> = emptyList(),
  val lastSavedMessage: String? = null,
)

data class SavedInvitationCard(
  val design: InvitationDesign,
  val template: InvitationTemplate,
  val language: TemplateLanguage,
  val layers: List<EditableTextLayer>,
)

/**
 * Shared studio session ViewModel keeping the selected template,
 * user's event details, and editor layers consistent across
 * Template Gallery -> Template Preview -> Use Template -> Event Details -> Editor.
 */
class StudioSessionViewModel : ViewModel() {
  private val _uiState = MutableStateFlow(StudioSessionUiState())
  val uiState: StateFlow<StudioSessionUiState> = _uiState.asStateFlow()

  fun selectTemplate(
    template: InvitationTemplate,
    preferredLanguage: TemplateLanguage = TemplateLanguage.ENGLISH,
  ) {
    _uiState.update { state ->
      val draft = buildDefaultDraft(template, preferredLanguage)
      state.copy(
        selectedTemplate = template,
        language = preferredLanguage,
        eventDraft = draft,
        editorLayers = template.textLayers,
        activeLayerId = template.textLayers.firstOrNull { it.role == TextLayerRole.TITLE }?.id
          ?: template.textLayers.firstOrNull()?.id,
        lastSavedMessage = null,
      )
    }
  }

  fun ensureTemplateLoaded(templateId: String?) {
    val current = _uiState.value.selectedTemplate
    if (current == null || current.id != templateId) {
      TemplateRepository.findById(templateId)?.let { found ->
        selectTemplate(found, _uiState.value.language)
      }
    }
  }

  fun setLanguage(language: TemplateLanguage) {
    _uiState.update { state ->
      val template = state.selectedTemplate ?: return@update state.copy(language = language)
      val currentDraft = state.eventDraft
      val previousLang = state.language
      // If fields still match the previous language's defaults, switch smoothly to new language defaults
      val updatedDraft =
        if (currentDraft == null) {
          buildDefaultDraft(template, language)
        } else {
          currentDraft.copy(
            language = language,
            eyebrow =
              if (currentDraft.eyebrow == template.layerText(TextLayerRole.EYEBROW, previousLang)) {
                template.layerText(TextLayerRole.EYEBROW, language)
              } else {
                currentDraft.eyebrow
              },
            title =
              if (currentDraft.title == template.layerText(TextLayerRole.TITLE, previousLang)) {
                template.layerText(TextLayerRole.TITLE, language)
              } else {
                currentDraft.title
              },
            subtitle =
              if (currentDraft.subtitle == template.layerText(TextLayerRole.SUBTITLE, previousLang)) {
                template.layerText(TextLayerRole.SUBTITLE, language)
              } else {
                currentDraft.subtitle
              },
            dateTime =
              if (currentDraft.dateTime == template.layerText(TextLayerRole.DATE_TIME, previousLang)) {
                template.layerText(TextLayerRole.DATE_TIME, language)
              } else {
                currentDraft.dateTime
              },
            venue =
              if (currentDraft.venue == template.layerText(TextLayerRole.VENUE, previousLang)) {
                template.layerText(TextLayerRole.VENUE, language)
              } else {
                currentDraft.venue
              },
            hostNote =
              if (currentDraft.hostNote == template.layerText(TextLayerRole.HOST_NOTE, previousLang)) {
                template.layerText(TextLayerRole.HOST_NOTE, language)
              } else {
                currentDraft.hostNote
              },
          )
        }
      state.copy(
        language = language,
        eventDraft = updatedDraft,
      )
    }
  }

  fun updateDraftField(
    eyebrow: String? = null,
    title: String? = null,
    subtitle: String? = null,
    dateTime: String? = null,
    venue: String? = null,
    hostNote: String? = null,
  ) {
    _uiState.update { state ->
      val draft = state.eventDraft ?: return@update state
      state.copy(
        eventDraft =
          draft.copy(
            eyebrow = eyebrow ?: draft.eyebrow,
            title = title ?: draft.title,
            subtitle = subtitle ?: draft.subtitle,
            dateTime = dateTime ?: draft.dateTime,
            venue = venue ?: draft.venue,
            hostNote = hostNote ?: draft.hostNote,
          )
      )
    }
  }

  fun applyDraftToEditor() {
    _uiState.update { state ->
      val template = state.selectedTemplate ?: return@update state
      val draft = state.eventDraft ?: buildDefaultDraft(template, state.language)
      val lang = state.language
      val syncedLayers =
        state.editorLayers.ifEmpty { template.textLayers }.map { layer ->
          val newValue =
            when (layer.role) {
              TextLayerRole.EYEBROW -> draft.eyebrow
              TextLayerRole.TITLE -> draft.title
              TextLayerRole.SUBTITLE -> draft.subtitle
              TextLayerRole.DATE_TIME -> draft.dateTime
              TextLayerRole.VENUE -> draft.venue
              TextLayerRole.HOST_NOTE -> draft.hostNote
            }
          if (lang == TemplateLanguage.HINDI) {
            layer.copy(textHi = newValue)
          } else {
            layer.copy(textEn = newValue)
          }
        }
      state.copy(
        editorLayers = syncedLayers,
        activeLayerId =
          state.activeLayerId
            ?: syncedLayers.firstOrNull { it.role == TextLayerRole.TITLE }?.id,
      )
    }
  }

  fun selectActiveLayer(layerId: String) {
    _uiState.update { it.copy(activeLayerId = layerId) }
  }

  fun updateActiveLayerText(newText: String) {
    _uiState.update { state ->
      val activeId = state.activeLayerId ?: return@update state
      val lang = state.language
      val updated =
        state.editorLayers.map { layer ->
          if (layer.id == activeId) {
            if (lang == TemplateLanguage.HINDI) layer.copy(textHi = newText)
            else layer.copy(textEn = newText)
          } else {
            layer
          }
        }
      state.copy(editorLayers = updated)
    }
  }

  fun updateActiveLayerFontSize(sizeSp: Float) {
    _uiState.update { state ->
      val activeId = state.activeLayerId ?: return@update state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) {
              layer.copy(fontSizeSp = sizeSp.coerceIn(9f, 44f))
            } else {
              layer
            }
          }
      )
    }
  }

  fun updateActiveLayerYPosition(yFraction: Float) {
    _uiState.update { state ->
      val activeId = state.activeLayerId ?: return@update state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) {
              layer.copy(yFraction = yFraction.coerceIn(0.15f, 0.85f))
            } else {
              layer
            }
          }
      )
    }
  }

  fun updateActiveLayerColor(color: Color) {
    _uiState.update { state ->
      val activeId = state.activeLayerId ?: return@update state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) layer.copy(textColor = color) else layer
          }
      )
    }
  }

  fun updateActiveLayerFontStyle(fontStyle: TemplateFontStyle) {
    _uiState.update { state ->
      val activeId = state.activeLayerId ?: return@update state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) layer.copy(fontStyle = fontStyle) else layer
          }
      )
    }
  }

  fun resetActiveLayerPosition() {
    _uiState.update { state ->
      val activeId = state.activeLayerId ?: return@update state
      val defaultLayer =
        state.selectedTemplate?.textLayers?.firstOrNull { it.id == activeId } ?: return@update state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) {
              layer.copy(
                yFraction = defaultLayer.yFraction,
                fontSizeSp = defaultLayer.fontSizeSp,
                textColor = defaultLayer.textColor,
              )
            } else {
              layer
            }
          }
      )
    }
  }

  fun saveCurrentDesign(): SavedInvitationCard? {
    val state = _uiState.value
    val template = state.selectedTemplate ?: return null
    val titleLayer =
      state.editorLayers.firstOrNull { it.role == TextLayerRole.TITLE }?.textFor(state.language)
        ?.takeIf { it.isNotBlank() }
        ?: template.name
    val saved =
      SavedInvitationCard(
        design =
          InvitationDesign(
            id = UUID.randomUUID().toString(),
            title = titleLayer,
            occasion = template.occasion,
            updatedAtLabel = "Just now",
          ),
        template = template,
        language = state.language,
        layers = state.editorLayers,
      )
    _uiState.update { current ->
      current.copy(
        savedDesigns = listOf(saved) + current.savedDesigns,
        lastSavedMessage = titleLayer,
      )
    }
    return saved
  }

  fun openSavedDesign(saved: SavedInvitationCard) {
    _uiState.update { state ->
      state.copy(
        selectedTemplate = saved.template,
        language = saved.language,
        editorLayers = saved.layers,
        eventDraft =
          EventDetailsDraft(
            templateId = saved.template.id,
            language = saved.language,
            eyebrow =
              saved.layers.firstOrNull { it.role == TextLayerRole.EYEBROW }?.textFor(saved.language)
                .orEmpty(),
            title =
              saved.layers.firstOrNull { it.role == TextLayerRole.TITLE }?.textFor(saved.language)
                .orEmpty(),
            subtitle =
              saved.layers.firstOrNull { it.role == TextLayerRole.SUBTITLE }?.textFor(saved.language)
                .orEmpty(),
            dateTime =
              saved.layers.firstOrNull { it.role == TextLayerRole.DATE_TIME }?.textFor(saved.language)
                .orEmpty(),
            venue =
              saved.layers.firstOrNull { it.role == TextLayerRole.VENUE }?.textFor(saved.language)
                .orEmpty(),
            hostNote =
              saved.layers.firstOrNull { it.role == TextLayerRole.HOST_NOTE }?.textFor(saved.language)
                .orEmpty(),
          ),
        activeLayerId = saved.layers.firstOrNull { it.role == TextLayerRole.TITLE }?.id,
        lastSavedMessage = null,
      )
    }
  }

  fun clearSavedMessage() {
    _uiState.update { it.copy(lastSavedMessage = null) }
  }

  private fun buildDefaultDraft(
    template: InvitationTemplate,
    language: TemplateLanguage,
  ): EventDetailsDraft =
    EventDetailsDraft(
      templateId = template.id,
      language = language,
      eyebrow = template.layerText(TextLayerRole.EYEBROW, language),
      title = template.layerText(TextLayerRole.TITLE, language),
      subtitle = template.layerText(TextLayerRole.SUBTITLE, language),
      dateTime = template.layerText(TextLayerRole.DATE_TIME, language),
      venue = template.layerText(TextLayerRole.VENUE, language),
      hostNote = template.layerText(TextLayerRole.HOST_NOTE, language),
    )
}
