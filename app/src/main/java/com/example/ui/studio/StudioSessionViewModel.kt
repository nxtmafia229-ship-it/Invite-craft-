package com.example.ui.studio

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.TemplateRepository
import com.example.data.local.DraftRepository
import com.example.data.local.InviteCraftDatabase
import com.example.data.local.RoomDraftRepository
import com.example.export.AndroidInvitationMediaExporter
import com.example.export.ExportFormat
import com.example.export.GalleryExportResult
import com.example.export.InvitationMediaExporter
import com.example.export.SharePrepareResult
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
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface EditorStatusFeedback {
  data class DraftSaved(val title: String) : EditorStatusFeedback

  data class ExportSuccess(val displayName: String) : EditorStatusFeedback

  data class Error(val message: String) : EditorStatusFeedback
}

data class StudioSessionUiState(
  val selectedTemplate: InvitationTemplate? = null,
  val currentDraftId: String? = null,
  val currentCreatedAtMillis: Long? = null,
  val language: TemplateLanguage = TemplateLanguage.ENGLISH,
  val eventDraft: EventDetailsDraft? = null,
  val editorLayers: List<EditableTextLayer> = emptyList(),
  val activeLayerId: String? = null,
  val savedDesigns: List<SavedInvitationCard> = emptyList(),
  val exportFormat: ExportFormat = ExportFormat.PNG,
  val isExporting: Boolean = false,
  val isSharing: Boolean = false,
  val statusFeedback: EditorStatusFeedback? = null,
  val pendingShareEvent: SharePrepareResult.Success? = null,
)

data class SavedInvitationCard(
  val design: InvitationDesign,
  val template: InvitationTemplate,
  val language: TemplateLanguage,
  val layers: List<EditableTextLayer>,
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
)

/**
 * Shared studio session ViewModel keeping the selected template,
 * persisted user drafts, editable layers, and export/share state consistent
 * across Home -> Gallery -> Preview -> Event Details -> Editor -> My Designs.
 */
class StudioSessionViewModel(
  private val draftRepository: DraftRepository,
  private val mediaExporter: InvitationMediaExporter,
) : ViewModel() {

  private val _uiState = MutableStateFlow(StudioSessionUiState())
  val uiState: StateFlow<StudioSessionUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      draftRepository.observeSavedDesigns().collect { persistedDesigns ->
        _uiState.update { it.copy(savedDesigns = persistedDesigns) }
      }
    }
  }

  fun selectTemplate(
    template: InvitationTemplate,
    preferredLanguage: TemplateLanguage = TemplateLanguage.ENGLISH,
  ) {
    _uiState.update { state ->
      val draft = buildDefaultDraft(template, preferredLanguage)
      state.copy(
        selectedTemplate = template,
        currentDraftId = null,
        currentCreatedAtMillis = null,
        language = preferredLanguage,
        eventDraft = draft,
        editorLayers = template.textLayers,
        activeLayerId = template.textLayers.firstOrNull { it.role == TextLayerRole.TITLE }?.id
          ?: template.textLayers.firstOrNull()?.id,
        statusFeedback = null,
        pendingShareEvent = null,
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

  fun saveCurrentDesign() {
    val snapshot = _uiState.value
    val template = snapshot.selectedTemplate ?: return
    val layers = snapshot.editorLayers.ifEmpty { template.textLayers }
    val titleLayer =
      layers.firstOrNull { it.role == TextLayerRole.TITLE }?.textFor(snapshot.language)
        ?.takeIf { it.isNotBlank() }
        ?: template.name
    val stableDraftId = snapshot.currentDraftId ?: UUID.randomUUID().toString()
    val createdAt = snapshot.currentCreatedAtMillis

    // Lock draft ID synchronously so rapid taps or immediate updates reuse the same record.
    _uiState.update { it.copy(currentDraftId = stableDraftId) }

    viewModelScope.launch {
      try {
        val persisted =
          draftRepository.saveDraft(
            draftId = stableDraftId,
            template = template,
            title = titleLayer,
            language = snapshot.language,
            layers = layers,
            createdAtMillis = createdAt,
          )
        _uiState.update { current ->
          val updatedList =
            listOf(persisted) + current.savedDesigns.filterNot { it.design.id == persisted.design.id }
          current.copy(
            currentDraftId = persisted.design.id,
            currentCreatedAtMillis = persisted.createdAtMillis,
            savedDesigns = updatedList,
            statusFeedback = EditorStatusFeedback.DraftSaved(titleLayer),
          )
        }
      } catch (t: Throwable) {
        _uiState.update { current ->
          current.copy(
            statusFeedback =
              EditorStatusFeedback.Error(t.message ?: "Failed to save draft locally."),
          )
        }
      }
    }
  }

  fun openSavedDesign(saved: SavedInvitationCard) {
    _uiState.update { state ->
      state.copy(
        selectedTemplate = saved.template,
        currentDraftId = saved.design.id,
        currentCreatedAtMillis = saved.createdAtMillis,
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
        statusFeedback = null,
        pendingShareEvent = null,
      )
    }
  }

  fun setExportFormat(format: ExportFormat) {
    _uiState.update { it.copy(exportFormat = format) }
  }

  fun exportToGallery() {
    val snapshot = _uiState.value
    if (snapshot.isExporting || snapshot.isSharing) return
    val template = snapshot.selectedTemplate ?: return
    val layers = snapshot.editorLayers.ifEmpty { template.textLayers }

    _uiState.update { it.copy(isExporting = true, statusFeedback = null) }

    viewModelScope.launch {
      val result =
        mediaExporter.saveToGallery(
          template = template,
          layers = layers,
          language = snapshot.language,
          format = snapshot.exportFormat,
        )
      _uiState.update { current ->
        when (result) {
          is GalleryExportResult.Success ->
            current.copy(
              isExporting = false,
              statusFeedback = EditorStatusFeedback.ExportSuccess(result.displayName),
            )
          is GalleryExportResult.Failure ->
            current.copy(
              isExporting = false,
              statusFeedback = EditorStatusFeedback.Error(result.message),
            )
        }
      }
    }
  }

  fun prepareShare() {
    val snapshot = _uiState.value
    if (snapshot.isExporting || snapshot.isSharing) return
    val template = snapshot.selectedTemplate ?: return
    val layers = snapshot.editorLayers.ifEmpty { template.textLayers }

    _uiState.update {
      it.copy(isSharing = true, statusFeedback = null, pendingShareEvent = null)
    }

    viewModelScope.launch {
      when (
        val result =
          mediaExporter.prepareShare(
            template = template,
            layers = layers,
            language = snapshot.language,
            format = snapshot.exportFormat,
          )
      ) {
        is SharePrepareResult.Success ->
          _uiState.update { current ->
            current.copy(isSharing = false, pendingShareEvent = result)
          }
        is SharePrepareResult.Failure ->
          _uiState.update { current ->
            current.copy(
              isSharing = false,
              statusFeedback = EditorStatusFeedback.Error(result.message),
            )
          }
      }
    }
  }

  fun consumeShareEvent() {
    _uiState.update { it.copy(pendingShareEvent = null) }
  }

  fun onShareLaunchFailed(reason: String) {
    _uiState.update {
      it.copy(
        pendingShareEvent = null,
        statusFeedback = EditorStatusFeedback.Error(reason),
      )
    }
  }

  fun clearStatusFeedback() {
    _uiState.update { it.copy(statusFeedback = null) }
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

  companion object {
    fun factory(context: Context): ViewModelProvider.Factory {
      val appContext = context.applicationContext
      return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          val dao = InviteCraftDatabase.getInstance(appContext).draftDao()
          val repository = RoomDraftRepository(dao)
          val exporter = AndroidInvitationMediaExporter(appContext)
          return StudioSessionViewModel(
            draftRepository = repository,
            mediaExporter = exporter,
          ) as T
        }
      }
    }
  }
}
