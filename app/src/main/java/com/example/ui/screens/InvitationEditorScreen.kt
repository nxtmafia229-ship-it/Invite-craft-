package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.R
import com.example.export.ExportFormat
import com.example.model.EditableTextLayer
import com.example.model.InvitationTemplate
import com.example.model.TemplateFontStyle
import com.example.model.TemplateLanguage
import com.example.model.TextLayerRole
import com.example.ui.components.FloatingTypographyToolbar
import com.example.ui.components.InkColorPickerSheet
import com.example.ui.components.InvitationCardCanvas
import com.example.ui.components.LanguageSwitchPill
import com.example.ui.components.StudioDatePickerDialog
import com.example.ui.components.StudioTimePickerDialog
import com.example.ui.studio.EditorStatusFeedback
import com.example.ui.theme.NotoSansDevanagariFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.containsDevanagari

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvitationEditorScreen(
  template: InvitationTemplate,
  layers: List<EditableTextLayer>,
  activeLayerId: String?,
  language: TemplateLanguage,
  recentColors: List<Color>,
  canUndo: Boolean,
  canRedo: Boolean,
  exportFormat: ExportFormat,
  isExporting: Boolean,
  isSharing: Boolean,
  statusFeedback: EditorStatusFeedback?,
  eventDateMillis: Long? = null,
  eventHour: Int? = null,
  eventMinute: Int? = null,
  use24HourFormat: Boolean = false,
  onLanguageChange: (TemplateLanguage) -> Unit,
  onSelectLayer: (String?) -> Unit,
  onBeginDragLayer: (String) -> Unit,
  onDragLayerToFraction: (String, Float, Float) -> Unit,
  onBeginPinchResize: () -> Unit,
  onPinchResizeFactor: (Float) -> Unit,
  onUpdateLayerText: (String, String) -> Unit,
  onUpdateEventDateTime: (
    eventDateMillis: Long?,
    eventHour: Int?,
    eventMinute: Int?,
    use24HourFormat: Boolean,
  ) -> Unit = { _, _, _, _ -> },
  onStepFontSize: (Float) -> Unit,
  onUpdateColor: (Color) -> Unit,
  onUpdateFontStyle: (TemplateFontStyle) -> Unit,
  onToggleBold: () -> Unit,
  onToggleItalic: () -> Unit,
  onUpdateAlign: (TextAlign) -> Unit,
  onBringForward: () -> Unit,
  onSendBackward: () -> Unit,
  onResetLayerPosition: () -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onSelectExportFormat: (ExportFormat) -> Unit,
  onSaveDesign: () -> Unit,
  onExportImage: () -> Unit,
  onShareInvitation: () -> Unit,
  onFeedbackConsumed: () -> Unit,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val savedBannerTemplate = stringResource(R.string.editor_saved_snackbar)
  val exportSuccessTemplate = stringResource(R.string.editor_export_success)

  var editingTextLayerId by remember { mutableStateOf<String?>(null) }
  var showColorPicker by remember { mutableStateOf(false) }
  var showDatePicker by remember { mutableStateOf(false) }
  var showTimePicker by remember { mutableStateOf(false) }

  LaunchedEffect(statusFeedback) {
    when (statusFeedback) {
      is EditorStatusFeedback.DraftSaved -> {
        snackbarHostState.showSnackbar(String.format(savedBannerTemplate, statusFeedback.title))
        onFeedbackConsumed()
      }
      is EditorStatusFeedback.ExportSuccess -> {
        snackbarHostState.showSnackbar(
          String.format(exportSuccessTemplate, statusFeedback.displayName),
        )
        onFeedbackConsumed()
      }
      is EditorStatusFeedback.Error -> {
        snackbarHostState.showSnackbar(statusFeedback.message)
        onFeedbackConsumed()
      }
      null -> Unit
    }
  }

  val activeLayerIndex = layers.indexOfFirst { it.id == activeLayerId }
  val activeLayer = if (activeLayerIndex >= 0) layers[activeLayerIndex] else null
  val isBusy = isExporting || isSharing
  val templateDisplayName =
    if (language == TemplateLanguage.HINDI) template.nameHi else template.name

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      Column {
        TopAppBar(
          windowInsets = WindowInsets(0, 0, 0, 0),
          title = {
            Column(modifier = Modifier.fillMaxWidth().padding(end = 6.dp)) {
              Text(
                text = stringResource(R.string.editor_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("editor_header_title"),
              )
              Text(
                text = templateDisplayName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily =
                  if (language == TemplateLanguage.HINDI) NotoSansDevanagariFontFamily
                  else MaterialTheme.typography.bodySmall.fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("editor_header_subtitle"),
              )
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onNavigateBack,
              modifier = Modifier.testTag("editor_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_navigate_back),
                tint = MaterialTheme.colorScheme.onBackground,
              )
            }
          },
          actions = {
            LanguageSwitchPill(
              selectedLanguage = language,
              onLanguageChange = onLanguageChange,
              modifier = Modifier.padding(end = 10.dp),
            )
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
            ),
        )

        // Dedicated Studio Command Strip keeps Undo/Redo immediately reachable
        // without crowding the header title and subtitle on compact phones.
        Surface(
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.editor_canvas_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
              )

              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = onUndo,
                  enabled = canUndo,
                  modifier = Modifier.testTag("editor_undo_button"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = stringResource(R.string.editor_undo_cd),
                  )
                }
                IconButton(
                  onClick = onRedo,
                  enabled = canRedo,
                  modifier = Modifier.testTag("editor_redo_button"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = stringResource(R.string.editor_redo_cd),
                  )
                }
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }
        }
      }
    },
    bottomBar = {
      EditorActionBottomBar(
        exportFormat = exportFormat,
        isExporting = isExporting,
        isSharing = isSharing,
        isBusy = isBusy,
        onSelectExportFormat = onSelectExportFormat,
        onSaveDesign = onSaveDesign,
        onExportImage = onExportImage,
        onShareInvitation = onShareInvitation,
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.Center,
    ) {
      val fontScale = LocalDensity.current.fontScale
      val stageWidth = maxWidth
      val stageHeight = maxHeight
      val isWide = stageWidth >= 760.dp
      val isCompactHeight = stageHeight < 340.dp || (stageHeight < 440.dp && fontScale >= 1.25f)

      if (isWide) {
        Row(
          modifier =
            Modifier.fillMaxSize()
              .widthIn(max = 1040.dp)
              .padding(horizontal = 24.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.weight(1f),
          ) {
            val wideCardWidth =
              min(stageWidth * 0.44f, (stageHeight - 24.dp) * 0.75f).coerceAtLeast(200.dp)
            InvitationCardCanvas(
              template = template,
              textLayers = layers,
              language = language,
              selectedLayerId = activeLayer?.id,
              onLayerClick = { onSelectLayer(it.id) },
              onLayerDoubleTap = {
                onSelectLayer(it.id)
                editingTextLayerId = it.id
              },
              onCanvasBackgroundTap = { onSelectLayer(null) },
              onLayerDragStart = onBeginDragLayer,
              onLayerDragToFraction = onDragLayerToFraction,
              onPinchResizeStart = onBeginPinchResize,
              onPinchResizeFactor = onPinchResizeFactor,
              showManipulationHandles = true,
              cornerRadiusDp = 20,
              maxLinesPerLayer = Int.MAX_VALUE,
              modifier = Modifier.width(min(wideCardWidth, 390.dp)),
            )
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            EditorContextualToolbarSlot(
              activeLayer = activeLayer,
              activeLayerIndex = activeLayerIndex,
              layersCount = layers.size,
              onEditTextClick = { selected -> editingTextLayerId = selected.id },
              onUpdateFontStyle = onUpdateFontStyle,
              onStepFontSize = onStepFontSize,
              onToggleBold = onToggleBold,
              onToggleItalic = onToggleItalic,
              onUpdateAlign = onUpdateAlign,
              onOpenColorPicker = { showColorPicker = true },
              onBringForward = onBringForward,
              onSendBackward = onSendBackward,
              onResetLayerPosition = onResetLayerPosition,
              onPickDateClick = { showDatePicker = true },
              onPickTimeClick = { showTimePicker = true },
            )
          }
        }
      } else if (isCompactHeight) {
        Column(
          modifier =
            Modifier.fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          InvitationCardCanvas(
            template = template,
            textLayers = layers,
            language = language,
            selectedLayerId = activeLayer?.id,
            onLayerClick = { onSelectLayer(it.id) },
            onLayerDoubleTap = {
              onSelectLayer(it.id)
              editingTextLayerId = it.id
            },
            onCanvasBackgroundTap = { onSelectLayer(null) },
            onLayerDragStart = onBeginDragLayer,
            onLayerDragToFraction = onDragLayerToFraction,
            onPinchResizeStart = onBeginPinchResize,
            onPinchResizeFactor = onPinchResizeFactor,
            showManipulationHandles = true,
            cornerRadiusDp = 20,
            maxLinesPerLayer = Int.MAX_VALUE,
            modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth(0.76f),
          )

          EditorContextualToolbarSlot(
            activeLayer = activeLayer,
            activeLayerIndex = activeLayerIndex,
            layersCount = layers.size,
            onEditTextClick = { selected -> editingTextLayerId = selected.id },
            onUpdateFontStyle = onUpdateFontStyle,
            onStepFontSize = onStepFontSize,
            onToggleBold = onToggleBold,
            onToggleItalic = onToggleItalic,
            onUpdateAlign = onUpdateAlign,
            onOpenColorPicker = { showColorPicker = true },
            onBringForward = onBringForward,
            onSendBackward = onSendBackward,
            onResetLayerPosition = onResetLayerPosition,
            onPickDateClick = { showDatePicker = true },
            onPickTimeClick = { showTimePicker = true },
            modifier = Modifier.widthIn(max = 560.dp),
          )
        }
      } else {
        // Standard portrait stage: centered proportionally scaled 3:4 canvas + docked contextual toolbar
        val reservedToolbarHeight = 148.dp
        val maxCanvasHeight = (maxHeight - reservedToolbarHeight - 20.dp).coerceAtLeast(220.dp)
        val proportionalWidth = min(maxWidth - 32.dp, maxCanvasHeight * 0.75f)
        val clampedCardWidth: Dp = min(proportionalWidth, 380.dp).coerceAtLeast(180.dp)

        Column(
          modifier =
            Modifier.fillMaxSize()
              .padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.weight(1f).fillMaxWidth(),
          ) {
            InvitationCardCanvas(
              template = template,
              textLayers = layers,
              language = language,
              selectedLayerId = activeLayer?.id,
              onLayerClick = { onSelectLayer(it.id) },
              onLayerDoubleTap = {
                onSelectLayer(it.id)
                editingTextLayerId = it.id
              },
              onCanvasBackgroundTap = { onSelectLayer(null) },
              onLayerDragStart = onBeginDragLayer,
              onLayerDragToFraction = onDragLayerToFraction,
              onPinchResizeStart = onBeginPinchResize,
              onPinchResizeFactor = onPinchResizeFactor,
              showManipulationHandles = true,
              cornerRadiusDp = 20,
              maxLinesPerLayer = Int.MAX_VALUE,
              modifier = Modifier.width(clampedCardWidth),
            )
          }

          EditorContextualToolbarSlot(
            activeLayer = activeLayer,
            activeLayerIndex = activeLayerIndex,
            layersCount = layers.size,
            onEditTextClick = { selected -> editingTextLayerId = selected.id },
            onUpdateFontStyle = onUpdateFontStyle,
            onStepFontSize = onStepFontSize,
            onToggleBold = onToggleBold,
            onToggleItalic = onToggleItalic,
            onUpdateAlign = onUpdateAlign,
            onOpenColorPicker = { showColorPicker = true },
            onBringForward = onBringForward,
            onSendBackward = onSendBackward,
            onResetLayerPosition = onResetLayerPosition,
            onPickDateClick = { showDatePicker = true },
            onPickTimeClick = { showTimePicker = true },
            modifier = Modifier.widthIn(max = 560.dp).padding(top = 8.dp, bottom = 2.dp),
          )
        }
      }
    }
  }

  val targetEditLayer = layers.firstOrNull { it.id == editingTextLayerId }
  if (targetEditLayer != null) {
    TextLayerEditDialog(
      layer = targetEditLayer,
      language = language,
      onPickDateClick =
        if (targetEditLayer.role == TextLayerRole.DATE_TIME) {
          {
            editingTextLayerId = null
            showDatePicker = true
          }
        } else {
          null
        },
      onPickTimeClick =
        if (targetEditLayer.role == TextLayerRole.DATE_TIME) {
          {
            editingTextLayerId = null
            showTimePicker = true
          }
        } else {
          null
        },
      onConfirm = { newText ->
        onUpdateLayerText(targetEditLayer.id, newText)
        editingTextLayerId = null
      },
      onDismiss = { editingTextLayerId = null },
    )
  }

  if (showColorPicker && activeLayer != null) {
    InkColorPickerSheet(
      currentColor = activeLayer.textColor,
      recentColors = recentColors,
      onColorSelected = onUpdateColor,
      onDismiss = { showColorPicker = false },
    )
  }

  if (showDatePicker) {
    StudioDatePickerDialog(
      initialDateMillis = eventDateMillis,
      onConfirmDate = { chosenMillis ->
        onUpdateEventDateTime(chosenMillis, eventHour, eventMinute, use24HourFormat)
      },
      onDismiss = { showDatePicker = false },
    )
  }

  if (showTimePicker) {
    StudioTimePickerDialog(
      initialHour = eventHour,
      initialMinute = eventMinute,
      is24Hour = use24HourFormat,
      onConfirmTime = { hour, minute ->
        onUpdateEventDateTime(eventDateMillis, hour, minute, use24HourFormat)
      },
      onDismiss = { showTimePicker = false },
    )
  }
}

@Composable
private fun EditorContextualToolbarSlot(
  activeLayer: EditableTextLayer?,
  activeLayerIndex: Int,
  layersCount: Int,
  onEditTextClick: (EditableTextLayer) -> Unit,
  onUpdateFontStyle: (TemplateFontStyle) -> Unit,
  onStepFontSize: (Float) -> Unit,
  onToggleBold: () -> Unit,
  onToggleItalic: () -> Unit,
  onUpdateAlign: (TextAlign) -> Unit,
  onOpenColorPicker: () -> Unit,
  onBringForward: () -> Unit,
  onSendBackward: () -> Unit,
  onResetLayerPosition: () -> Unit,
  onPickDateClick: () -> Unit,
  onPickTimeClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxWidth()) {
    AnimatedVisibility(
      visible = activeLayer != null,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      activeLayer?.let { selected ->
        FloatingTypographyToolbar(
          activeLayer = selected,
          canBringForward = activeLayerIndex in 0 until (layersCount - 1),
          canSendBackward = activeLayerIndex > 0,
          onEditTextClick = { onEditTextClick(selected) },
          onSelectFontStyle = onUpdateFontStyle,
          onDecreaseFontSize = { onStepFontSize(-2f) },
          onIncreaseFontSize = { onStepFontSize(2f) },
          onToggleBold = onToggleBold,
          onToggleItalic = onToggleItalic,
          onSelectAlign = onUpdateAlign,
          onOpenColorPicker = onOpenColorPicker,
          onBringForward = onBringForward,
          onSendBackward = onSendBackward,
          onResetPosition = onResetLayerPosition,
          onPickDateClick = onPickDateClick,
          onPickTimeClick = onPickTimeClick,
        )
      }
    }

    AnimatedVisibility(
      visible = activeLayer == null,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("editor_no_selection_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.TouchApp,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.editor_no_selection_prompt),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TextLayerEditDialog(
  layer: EditableTextLayer,
  language: TemplateLanguage,
  onPickDateClick: (() -> Unit)? = null,
  onPickTimeClick: (() -> Unit)? = null,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var draftText by
    remember(layer.id, language) {
      mutableStateOf(layer.textFor(language))
    }
  val textFamily =
    if (containsDevanagari(draftText)) NotoSansDevanagariFontFamily
    else PlusJakartaSansFontFamily

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text =
          stringResource(
            R.string.editor_edit_text_title,
            stringResource(layer.role.labelRes),
          ),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      if (onPickDateClick != null && onPickTimeClick != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onPickDateClick,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sheet_pick_date_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.CalendarMonth,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.editor_pick_date_short))
          }
          OutlinedButton(
            onClick = onPickTimeClick,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("sheet_pick_time_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.editor_pick_time_short))
          }
        }
      }

      OutlinedTextField(
        value = draftText,
        onValueChange = { draftText = it },
        label = { Text(stringResource(R.string.editor_text_label)) },
        textStyle = LocalTextStyle.current.copy(fontFamily = textFamily),
        maxLines = 4,
        shape = RoundedCornerShape(14.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
          ),
        modifier = Modifier.fillMaxWidth().testTag("editor_text_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.heightIn(min = 48.dp).testTag("dismiss_layer_text_button"),
        ) {
          Text(stringResource(R.string.action_cancel))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(
          onClick = { onConfirm(draftText) },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_layer_text_button"),
        ) {
          Text(stringResource(R.string.action_apply))
        }
      }
    }
  }
}

@Composable
private fun EditorActionBottomBar(
  exportFormat: ExportFormat,
  isExporting: Boolean,
  isSharing: Boolean,
  isBusy: Boolean,
  onSelectExportFormat: (ExportFormat) -> Unit,
  onSaveDesign: () -> Unit,
  onExportImage: () -> Unit,
  onShareInvitation: () -> Unit,
) {
  val fontScale = LocalDensity.current.fontScale

  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    shadowElevation = 6.dp,
  ) {
    Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      if (isBusy) {
        LinearProgressIndicator(
          modifier = Modifier.fillMaxWidth().testTag("editor_export_progress"),
          color = MaterialTheme.colorScheme.primary,
        )
      }

      BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth(),
      ) {
        val singleRowActionsFit = maxWidth >= 500.dp && fontScale < 1.15f

        Column(
          modifier =
            Modifier.fillMaxWidth()
              .widthIn(max = 680.dp)
              .padding(horizontal = 16.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (singleRowActionsFit) {
            // Wide layout: Format selector strip + 3 full-width action buttons in one row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text =
                  when {
                    isExporting -> stringResource(R.string.editor_exporting_progress)
                    isSharing -> stringResource(R.string.editor_sharing_progress)
                    else -> stringResource(R.string.editor_export_format_label)
                  },
                style = MaterialTheme.typography.labelMedium,
                color =
                  if (isBusy) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )

              FormatChipsRow(
                exportFormat = exportFormat,
                isBusy = isBusy,
                onSelectExportFormat = onSelectExportFormat,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              SaveDraftButton(
                onClick = onSaveDesign,
                modifier = Modifier.weight(1f),
              )
              ExportImageButton(
                enabled = !isBusy,
                onClick = onExportImage,
                modifier = Modifier.weight(1f),
              )
              ShareInvitationButton(
                enabled = !isBusy,
                onClick = onShareInvitation,
                modifier = Modifier.weight(0.85f),
              )
            }
          } else {
            // Standard & compact phones: Format chips + Share in Row 1, spacious Save Draft + Export Image in Row 2
            // Guarantees full untruncated labels ("Save Draft", "Export Image", "Share") on 360dp+ & large font scales.
            if (isBusy) {
              Text(
                text =
                  if (isExporting) stringResource(R.string.editor_exporting_progress)
                  else stringResource(R.string.editor_sharing_progress),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FormatChipsRow(
                exportFormat = exportFormat,
                isBusy = isBusy,
                onSelectExportFormat = onSelectExportFormat,
              )

              Spacer(modifier = Modifier.width(8.dp))

              ShareInvitationButton(
                enabled = !isBusy,
                onClick = onShareInvitation,
                modifier = Modifier.weight(1f, fill = false).widthIn(min = 104.dp),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              SaveDraftButton(
                onClick = onSaveDesign,
                modifier = Modifier.weight(1f),
              )
              ExportImageButton(
                enabled = !isBusy,
                onClick = onExportImage,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FormatChipsRow(
  exportFormat: ExportFormat,
  isBusy: Boolean,
  onSelectExportFormat: (ExportFormat) -> Unit,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ExportFormat.entries.forEach { format ->
      val selected = format == exportFormat
      val labelRes =
        if (format == ExportFormat.PNG) R.string.format_png else R.string.format_jpg
      FilterChip(
        selected = selected,
        onClick = { onSelectExportFormat(format) },
        enabled = !isBusy,
        label = {
          Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
          )
        },
        shape = RoundedCornerShape(50),
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
          ),
        modifier =
          Modifier.heightIn(min = 48.dp)
            .testTag("format_chip_${format.name.lowercase()}"),
      )
    }
  }
}

@Composable
private fun SaveDraftButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedButton(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    modifier = modifier.heightIn(min = 48.dp).testTag("save_design_button"),
  ) {
    Icon(
      imageVector = Icons.Rounded.BookmarkAdded,
      contentDescription = null,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = stringResource(R.string.cta_save_design),
      style = MaterialTheme.typography.labelLarge,
      maxLines = 2,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun ExportImageButton(
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(14.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    modifier = modifier.heightIn(min = 48.dp).testTag("export_image_button"),
  ) {
    Icon(
      imageVector = Icons.Rounded.Download,
      contentDescription = null,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = stringResource(R.string.cta_export_image),
      style = MaterialTheme.typography.labelLarge,
      maxLines = 2,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun ShareInvitationButton(
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FilledTonalButton(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(14.dp),
    colors =
      ButtonDefaults.filledTonalButtonColors(
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      ),
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    modifier = modifier.heightIn(min = 48.dp).testTag("share_invitation_button"),
  ) {
    Icon(
      imageVector = Icons.Rounded.Share,
      contentDescription = null,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = stringResource(R.string.cta_share_invitation),
      style = MaterialTheme.typography.labelLarge,
      maxLines = 2,
      textAlign = TextAlign.Center,
    )
  }
}
