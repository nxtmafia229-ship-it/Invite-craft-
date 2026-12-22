package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.export.ExportFormat
import com.example.model.EditableTextLayer
import com.example.model.InvitationTemplate
import com.example.model.TemplateFontStyle
import com.example.model.TemplateLanguage
import com.example.ui.components.InvitationCardCanvas
import com.example.ui.components.LanguageSwitchPill
import com.example.ui.studio.EditorStatusFeedback
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldBright
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.DeepMaroonInk
import com.example.ui.theme.ForestEmeraldInk
import com.example.ui.theme.IvoryPrintInk
import com.example.ui.theme.MidnightIndigoInk
import com.example.ui.theme.NotoSansDevanagariFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.containsDevanagari
import kotlin.math.roundToInt

private val EditorColorSwatches =
  listOf(
    CharcoalInk,
    RoyalPlum,
    AntiqueGold,
    AntiqueGoldBright,
    IvoryPrintInk,
    DeepMaroonInk,
    ForestEmeraldInk,
    MidnightIndigoInk,
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvitationEditorScreen(
  template: InvitationTemplate,
  layers: List<EditableTextLayer>,
  activeLayerId: String?,
  language: TemplateLanguage,
  exportFormat: ExportFormat,
  isExporting: Boolean,
  isSharing: Boolean,
  statusFeedback: EditorStatusFeedback?,
  onLanguageChange: (TemplateLanguage) -> Unit,
  onSelectLayer: (String) -> Unit,
  onUpdateLayerText: (String) -> Unit,
  onUpdateFontSize: (Float) -> Unit,
  onUpdateVerticalPosition: (Float) -> Unit,
  onUpdateColor: (Color) -> Unit,
  onUpdateFontStyle: (TemplateFontStyle) -> Unit,
  onResetLayerPosition: () -> Unit,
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

  val activeLayer = layers.firstOrNull { it.id == activeLayerId } ?: layers.firstOrNull()
  val isBusy = isExporting || isSharing

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = {
          Column {
            Text(
              text = stringResource(R.string.editor_title),
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = template.name,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            modifier = Modifier.padding(end = 12.dp),
          )
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
      )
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
      contentAlignment = Alignment.TopCenter,
    ) {
      val isWide = maxWidth >= 760.dp

      if (isWide) {
        Row(
          modifier =
            Modifier.fillMaxSize()
              .widthIn(max = 1040.dp)
              .padding(horizontal = 24.dp, vertical = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.weight(1f),
          ) {
            InvitationCardCanvas(
              template = template,
              textLayers = layers,
              language = language,
              selectedLayerId = activeLayer?.id,
              onLayerClick = { onSelectLayer(it.id) },
              cornerRadiusDp = 20,
              modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
            )
          }

          Column(
            modifier = Modifier.weight(1.1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            EditorControlsSection(
              layers = layers,
              activeLayer = activeLayer,
              language = language,
              onSelectLayer = onSelectLayer,
              onUpdateLayerText = onUpdateLayerText,
              onUpdateFontSize = onUpdateFontSize,
              onUpdateVerticalPosition = onUpdateVerticalPosition,
              onUpdateColor = onUpdateColor,
              onUpdateFontStyle = onUpdateFontStyle,
              onResetLayerPosition = onResetLayerPosition,
            )
          }
        }
      } else {
        Column(
          modifier =
            Modifier.fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 20.dp, vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Text(
            text = stringResource(R.string.editor_tap_layer_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
          )

          InvitationCardCanvas(
            template = template,
            textLayers = layers,
            language = language,
            selectedLayerId = activeLayer?.id,
            onLayerClick = { onSelectLayer(it.id) },
            cornerRadiusDp = 20,
            modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(0.86f),
          )

          EditorControlsSection(
            layers = layers,
            activeLayer = activeLayer,
            language = language,
            onSelectLayer = onSelectLayer,
            onUpdateLayerText = onUpdateLayerText,
            onUpdateFontSize = onUpdateFontSize,
            onUpdateVerticalPosition = onUpdateVerticalPosition,
            onUpdateColor = onUpdateColor,
            onUpdateFontStyle = onUpdateFontStyle,
            onResetLayerPosition = onResetLayerPosition,
            modifier = Modifier.widthIn(max = 560.dp),
          )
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
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    shadowElevation = 6.dp,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      if (isBusy) {
        LinearProgressIndicator(
          modifier = Modifier.fillMaxWidth().testTag("editor_export_progress"),
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .widthIn(max = 680.dp)
              .padding(horizontal = 16.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = onSaveDesign,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
              modifier =
                Modifier.weight(1.05f)
                  .heightIn(min = 48.dp)
                  .testTag("save_design_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.BookmarkAdded,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.cta_save_design),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Button(
              onClick = onExportImage,
              enabled = !isBusy,
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
              modifier =
                Modifier.weight(1.2f)
                  .heightIn(min = 48.dp)
                  .testTag("export_image_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.cta_export_image),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }

            FilledTonalButton(
              onClick = onShareInvitation,
              enabled = !isBusy,
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.filledTonalButtonColors(
                  containerColor = MaterialTheme.colorScheme.secondaryContainer,
                  contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
              modifier =
                Modifier.weight(0.9f)
                  .heightIn(min = 48.dp)
                  .testTag("share_invitation_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.cta_share_invitation),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EditorControlsSection(
  layers: List<EditableTextLayer>,
  activeLayer: EditableTextLayer?,
  language: TemplateLanguage,
  onSelectLayer: (String) -> Unit,
  onUpdateLayerText: (String) -> Unit,
  onUpdateFontSize: (Float) -> Unit,
  onUpdateVerticalPosition: (Float) -> Unit,
  onUpdateColor: (Color) -> Unit,
  onUpdateFontStyle: (TemplateFontStyle) -> Unit,
  onResetLayerPosition: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Layer Selector Chips
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      layers.forEach { layer ->
        val selected = layer.id == activeLayer?.id
        FilterChip(
          selected = selected,
          onClick = { onSelectLayer(layer.id) },
          label = {
            Text(
              text = stringResource(layer.role.labelRes),
              style = MaterialTheme.typography.labelMedium,
            )
          },
          shape = RoundedCornerShape(50),
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.heightIn(min = 48.dp).testTag("editor_chip_${layer.id}"),
        )
      }
    }

    if (activeLayer != null) {
      val layerText = activeLayer.textFor(language)
      val activeRoleLabel = stringResource(activeLayer.role.labelRes)
      val textFamily =
        if (containsDevanagari(layerText)) NotoSansDevanagariFontFamily
        else PlusJakartaSansFontFamily

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.editor_active_layer, activeRoleLabel),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            TextButton(
              onClick = onResetLayerPosition,
              modifier = Modifier.heightIn(min = 48.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.editor_reset_layer),
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }

          OutlinedTextField(
            value = layerText,
            onValueChange = onUpdateLayerText,
            label = { Text(stringResource(R.string.editor_text_label)) },
            textStyle = LocalTextStyle.current.copy(fontFamily = textFamily),
            shape = RoundedCornerShape(14.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
              ),
            modifier = Modifier.fillMaxWidth().testTag("editor_text_input"),
          )

          // Typeface Chips
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = stringResource(R.string.editor_font_style),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              TemplateFontStyle.entries.forEach { fontStyle ->
                val selected = activeLayer.fontStyle == fontStyle
                FilterChip(
                  selected = selected,
                  onClick = { onUpdateFontStyle(fontStyle) },
                  label = {
                    Text(
                      text = stringResource(fontStyle.labelRes),
                      style = MaterialTheme.typography.labelMedium,
                    )
                  },
                  modifier = Modifier.heightIn(min = 48.dp),
                )
              }
            }
          }

          // Ink Color Swatches
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = stringResource(R.string.editor_text_color),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              EditorColorSwatches.forEach { swatch ->
                val selected = activeLayer.textColor == swatch
                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .size(34.dp)
                      .clip(CircleShape)
                      .background(swatch)
                      .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color =
                          if (selected) MaterialTheme.colorScheme.primary
                          else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                      )
                      .clickable { onUpdateColor(swatch) },
                ) {
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint =
                        if (swatch == IvoryPrintInk || swatch == AntiqueGoldBright) CharcoalInk
                        else Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }

          // Font Size Slider
          Column {
            Text(
              text = stringResource(R.string.editor_font_size, activeLayer.fontSizeSp.roundToInt()),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
              value = activeLayer.fontSizeSp,
              onValueChange = onUpdateFontSize,
              valueRange = 9f..40f,
              colors =
                SliderDefaults.colors(
                  thumbColor = MaterialTheme.colorScheme.primary,
                  activeTrackColor = MaterialTheme.colorScheme.primary,
                ),
            )
          }

          // Vertical Placement Slider
          Column {
            Text(
              text = stringResource(R.string.editor_vertical_pos),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
              value = activeLayer.yFraction,
              onValueChange = onUpdateVerticalPosition,
              valueRange = 0.16f..0.84f,
              colors =
                SliderDefaults.colors(
                  thumbColor = MaterialTheme.colorScheme.secondary,
                  activeTrackColor = MaterialTheme.colorScheme.secondary,
                ),
            )
          }
        }
      }
    }
  }
}
