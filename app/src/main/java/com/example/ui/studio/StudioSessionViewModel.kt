package com.example.ui.studio

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextAlign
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
import com.example.model.EventDateTimeFormatter
import com.example.model.EventDetailsDraft
import com.example.model.InvitationDesign
import com.example.model.InvitationTemplate
import com.example.model.TemplateFontStyle
import com.example.model.TemplateLanguage
import com.example.model.TextLayerRole
import kotlinx.coroutines.CancellationException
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

private data class EditorSnapshot(
  val layers: List<EditableTextLayer>,
  val activeLayerId: String?,
)

data class StudioSessionUiState(
  val selectedTemplate: InvitationTemplate? = null,
  val currentDraftId: String? = null,
  val currentCreatedAtMillis: Long? = null,
  val language: TemplateLanguage = TemplateLanguage.ENGLISH,
  val eventDraft: EventDetailsDraft? = null,
  val editorLayers: List<EditableTextLayer> = emptyList(),
  val activeLayerId: String? = null,
  val recentColors: List<Color> = emptyList(),
  val canUndo: Boolean = false,
  val canRedo: Boolean = false,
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
  val eventDateMillis: Long? = null,
  val eventHour: Int? = null,
  val eventMinute: Int? = null,
  val use24HourFormat: Boolean = false,
)

/**
 * Shared studio session ViewModel keeping the selected template,
 * persisted user drafts, editable layers, undo/redo history, recent colors,
 * structured event date/time, and export/share state consistent.
 */
class StudioSessionViewModel(
  private val draftRepository: DraftRepository,
  private val mediaExporter: InvitationMediaExporter,
  private val defaultUse24HourFormat: Boolean = false,
) : ViewModel() {

  private val _uiState = MutableStateFlow(StudioSessionUiState())
  val uiState: StateFlow<StudioSessionUiState> = _uiState.asStateFlow()

  private val undoStack = ArrayDeque<EditorSnapshot>()
  private val redoStack = ArrayDeque<EditorSnapshot>()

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
    clearHistory()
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
        canUndo = false,
        canRedo = false,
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
          val formattedStructured =
            EventDateTimeFormatter.formatCombined(
              dateMillis = currentDraft.eventDateMillis,
              hourOfDay = currentDraft.eventHour,
              minute = currentDraft.eventMinute,
              use24HourFormat = currentDraft.use24HourFormat,
              language = language,
            )
          val nextDateTime =
            formattedStructured
              ?: if (currentDraft.dateTime == template.layerText(TextLayerRole.DATE_TIME, previousLang)) {
                template.layerText(TextLayerRole.DATE_TIME, language)
              } else {
                currentDraft.dateTime
              }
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
            dateTime = nextDateTime,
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

      // If structured date/time is set, keep DATE_TIME layer localized when switching language
      val syncedLayers =
        if (updatedDraft.eventDateMillis != null || (updatedDraft.eventHour != null && updatedDraft.eventMinute != null)) {
          state.editorLayers.map { layer ->
            if (layer.role == TextLayerRole.DATE_TIME) {
              if (language == TemplateLanguage.HINDI) layer.copy(textHi = updatedDraft.dateTime)
              else layer.copy(textEn = updatedDraft.dateTime)
            } else {
              layer
            }
          }
        } else {
          state.editorLayers
        }

      state.copy(
        language = language,
        eventDraft = updatedDraft,
        editorLayers = syncedLayers,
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
          ),
      )
    }
  }

  fun updateEventDateTime(
    eventDateMillis: Long?,
    eventHour: Int?,
    eventMinute: Int?,
    use24HourFormat: Boolean,
  ) {
    val formatted =
      EventDateTimeFormatter.formatCombined(
        dateMillis = eventDateMillis,
        hourOfDay = eventHour,
        minute = eventMinute,
        use24HourFormat = use24HourFormat,
        language = _uiState.value.language,
      )
    mutateWithUndo { state ->
      val draft = state.eventDraft ?: return@mutateWithUndo state
      val nextDateTimeText = formatted ?: draft.dateTime
      val updatedLayers =
        if (formatted != null) {
          state.editorLayers.map { layer ->
            if (layer.role == TextLayerRole.DATE_TIME) {
              if (state.language == TemplateLanguage.HINDI) {
                layer.copy(textHi = formatted)
              } else {
                layer.copy(textEn = formatted)
              }
            } else {
              layer
            }
          }
        } else {
          state.editorLayers
        }
      state.copy(
        eventDraft =
          draft.copy(
            eventDateMillis = eventDateMillis,
            eventHour = eventHour,
            eventMinute = eventMinute,
            use24HourFormat = use24HourFormat,
            dateTime = nextDateTimeText,
          ),
        editorLayers = updatedLayers,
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

  fun selectActiveLayer(layerId: String?) {
    _uiState.update { it.copy(activeLayerId = layerId) }
  }

  fun beginDragLayer(layerId: String) {
    _uiState.update { state ->
      pushUndoSnapshotLocked(state)
      state.copy(
        activeLayerId = layerId,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
      )
    }
  }

  fun dragLayerToFraction(layerId: String, xFraction: Float, yFraction: Float) {
    _uiState.update { state ->
      state.copy(
        activeLayerId = layerId,
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == layerId) {
              layer.copy(
                xFraction = xFraction.coerceIn(0.08f, 0.92f),
                yFraction = yFraction.coerceIn(0.08f, 0.92f),
              )
            } else {
              layer
            }
          },
      )
    }
  }

  fun beginPinchResize() {
    _uiState.update { state ->
      if (state.activeLayerId == null) return@update state
      pushUndoSnapshotLocked(state)
      state.copy(
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
      )
    }
  }

  fun pinchResizeActiveLayer(zoomFactor: Float) {
    _uiState.update { state ->
      val activeId = state.activeLayerId ?: return@update state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) {
              val scaled = (layer.fontSizeSp * zoomFactor).coerceIn(9f, 44f)
              layer.copy(fontSizeSp = scaled)
            } else {
              layer
            }
          },
      )
    }
  }

  fun updateLayerText(layerId: String, newText: String) {
    mutateWithUndo { state ->
      val lang = state.language
      state.copy(
        activeLayerId = layerId,
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == layerId) {
              if (lang == TemplateLanguage.HINDI) layer.copy(textHi = newText)
              else layer.copy(textEn = newText)
            } else {
              layer
            }
          },
      )
    }
  }

  fun updateActiveLayerText(newText: String) {
    val activeId = _uiState.value.activeLayerId ?: return
    updateLayerText(activeId, newText)
  }

  fun updateActiveLayerFontSize(sizeSp: Float) {
    mutateWithUndo { state ->
      val activeId = state.activeLayerId ?: return@mutateWithUndo state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) {
              layer.copy(fontSizeSp = sizeSp.coerceIn(9f, 44f))
            } else {
              layer
            }
          },
      )
    }
  }

  fun stepActiveLayerFontSize(deltaSp: Float) {
    mutateWithUndo { state ->
      val activeId = state.activeLayerId ?: return@mutateWithUndo state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) {
              layer.copy(fontSizeSp = (layer.fontSizeSp + deltaSp).coerceIn(9f, 44f))
            } else {
              layer
            }
          },
      )
    }
  }

  fun updateActiveLayerYPosition(yFraction: Float) {
    mutateWithUndo { state ->
      val activeId = state.activeLayerId ?: return@mutateWithUndo state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) {
              layer.copy(yFraction = yFraction.coerceIn(0.08f, 0.92f))
            } else {
              layer
            }
          },
      )
    }
  }

  fun updateActiveLayerColor(color: Color) {
    mutateWithUndo { state ->
      val activeId = state.activeLayerId ?: return@mutateWithUndo state
      val targetArgb = color.toArgb()
      val updatedRecents =
        (listOf(color) + state.recentColors.filterNot { it.toArgb() == targetArgb })
          .take(MAX_RECENT_COLORS)
      state.copy(
        recentColors = updatedRecents,
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) layer.copy(textColor = color) else layer
          },
      )
    }
  }

  fun updateActiveLayerFontStyle(fontStyle: TemplateFontStyle) {
    mutateWithUndo { state ->
      val activeId = state.activeLayerId ?: return@mutateWithUndo state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) layer.copy(fontStyle = fontStyle) else layer
          },
      )
    }
  }

  fun toggleActiveLayerBold() {
    mutateWithUndo { state ->
      val activeId = state.activeLayerId ?: return@mutateWithUndo state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) layer.copy(isBold = !layer.isBold) else layer
          },
      )
    }
  }

  fun toggleActiveLayerItalic() {
    mutateWithUndo { state ->
      val activeId = state.activeLayerId ?: return@mutateWithUndo state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) layer.copy(isItalic = !layer.isItalic) else layer
          },
      )
    }
  }

  fun updateActiveLayerAlign(textAlign: TextAlign) {
    mutateWithUndo { state ->
      val activeId = state.activeLayerId ?: return@mutateWithUndo state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) layer.copy(textAlign = textAlign) else layer
          },
      )
    }
  }

  fun bringActiveLayerForward() {
    mutateWithUndo { state ->
      val activeId = state.activeLayerId ?: return@mutateWithUndo state
      val idx = state.editorLayers.indexOfFirst { it.id == activeId }
      if (idx == -1 || idx >= state.editorLayers.lastIndex) return@mutateWithUndo state
      val mutable = state.editorLayers.toMutableList()
      val item = mutable.removeAt(idx)
      mutable.add(idx + 1, item)
      state.copy(editorLayers = mutable)
    }
  }

  fun sendActiveLayerBackward() {
    mutateWithUndo { state ->
      val activeId = state.activeLayerId ?: return@mutateWithUndo state
      val idx = state.editorLayers.indexOfFirst { it.id == activeId }
      if (idx <= 0) return@mutateWithUndo state
      val mutable = state.editorLayers.toMutableList()
      val item = mutable.removeAt(idx)
      mutable.add(idx - 1, item)
      state.copy(editorLayers = mutable)
    }
  }

  fun resetActiveLayerPosition() {
    mutateWithUndo { state ->
      val activeId = state.activeLayerId ?: return@mutateWithUndo state
      val defaultLayer =
        state.selectedTemplate?.textLayers?.firstOrNull { it.id == activeId }
          ?: return@mutateWithUndo state
      state.copy(
        editorLayers =
          state.editorLayers.map { layer ->
            if (layer.id == activeId) {
              layer.copy(
                xFraction = defaultLayer.xFraction,
                yFraction = defaultLayer.yFraction,
                fontSizeSp = defaultLayer.fontSizeSp,
                textColor = defaultLayer.textColor,
                fontStyle = defaultLayer.fontStyle,
                isBold = defaultLayer.isBold,
                isItalic = defaultLayer.isItalic,
                textAlign = defaultLayer.textAlign,
              )
            } else {
              layer
            }
          },
      )
    }
  }

  fun undo() {
    _uiState.update { state ->
      if (undoStack.isEmpty()) return@update state
      val previous = undoStack.removeLast()
      redoStack.addLast(EditorSnapshot(state.editorLayers, state.activeLayerId))
      state.copy(
        editorLayers = previous.layers,
        activeLayerId = previous.activeLayerId,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
      )
    }
  }

  fun redo() {
    _uiState.update { state ->
      if (redoStack.isEmpty()) return@update state
      val next = redoStack.removeLast()
      undoStack.addLast(EditorSnapshot(state.editorLayers, state.activeLayerId))
      state.copy(
        editorLayers = next.layers,
        activeLayerId = next.activeLayerId,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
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
    val eventDraft = snapshot.eventDraft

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
            eventDateMillis = eventDraft?.eventDateMillis,
            eventHour = eventDraft?.eventHour,
            eventMinute = eventDraft?.eventMinute,
            use24HourFormat = eventDraft?.use24HourFormat ?: false,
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
      } catch (ce: CancellationException) {
        throw ce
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
    clearHistory()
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
            eventDateMillis = saved.eventDateMillis,
            eventHour = saved.eventHour,
            eventMinute = saved.eventMinute,
            use24HourFormat = saved.use24HourFormat,
          ),
        activeLayerId = saved.layers.firstOrNull { it.role == TextLayerRole.TITLE }?.id,
        canUndo = false,
        canRedo = false,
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

  fun onStoragePermissionDenied(message: String) {
    _uiState.update {
      it.copy(
        isExporting = false,
        statusFeedback = EditorStatusFeedback.Error(message),
      )
    }
  }

  fun clearStatusFeedback() {
    _uiState.update { it.copy(statusFeedback = null) }
  }

  private inline fun mutateWithUndo(transform: (StudioSessionUiState) -> StudioSessionUiState) {
    _uiState.update { state ->
      val next = transform(state)
      if (next.editorLayers != state.editorLayers) {
        pushUndoSnapshotLocked(state)
      }
      next.copy(
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
      )
    }
  }

  private fun pushUndoSnapshotLocked(state: StudioSessionUiState) {
    undoStack.addLast(EditorSnapshot(state.editorLayers, state.activeLayerId))
    while (undoStack.size > MAX_HISTORY_STEPS) {
      undoStack.removeFirst()
    }
    redoStack.clear()
  }

  private fun clearHistory() {
    undoStack.clear()
    redoStack.clear()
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
      use24HourFormat = defaultUse24HourFormat,
    )

  companion object {
    private const val MAX_HISTORY_STEPS = 40
    private const val MAX_RECENT_COLORS = 8

    fun factory(context: Context): ViewModelProvider.Factory {
      val appContext = context.applicationContext
      return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          val dao = InviteCraftDatabase.getInstance(appContext).draftDao()
          val repository = RoomDraftRepository(dao)
          val exporter = AndroidInvitationMediaExporter(appContext)
          val is24Hour = runCatching { DateFormat.is24HourFormat(appContext) }.getOrDefault(false)
          return StudioSessionViewModel(
            draftRepository = repository,
            mediaExporter = exporter,
            defaultUse24HourFormat = is24Hour,
          ) as T
        }
      }
    }
  }
}
