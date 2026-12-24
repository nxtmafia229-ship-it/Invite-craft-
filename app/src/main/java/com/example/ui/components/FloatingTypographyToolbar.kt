package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EditableTextLayer
import com.example.model.TemplateFontStyle
import com.example.model.TextLayerRole
import kotlin.math.roundToInt

/**
 * Floating contextual typography studio toolbar displayed whenever a text layer is selected.
 * Keeps the selection indicator and color picker clearly visible without horizontal scrolling
 * or truncation, while organizing typography, alignment, layer ordering, and date/time pickers cleanly.
 */
@Composable
fun FloatingTypographyToolbar(
  activeLayer: EditableTextLayer,
  canBringForward: Boolean,
  canSendBackward: Boolean,
  onEditTextClick: () -> Unit,
  onSelectFontStyle: (TemplateFontStyle) -> Unit,
  onDecreaseFontSize: () -> Unit,
  onIncreaseFontSize: () -> Unit,
  onToggleBold: () -> Unit,
  onToggleItalic: () -> Unit,
  onSelectAlign: (TextAlign) -> Unit,
  onOpenColorPicker: () -> Unit,
  onBringForward: () -> Unit,
  onSendBackward: () -> Unit,
  onResetPosition: () -> Unit,
  onPickDateClick: (() -> Unit)? = null,
  onPickTimeClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var showFontMenu by remember { mutableStateOf(false) }
  val roleTitle = stringResource(activeLayer.role.labelRes)

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 4.dp,
    shadowElevation = 6.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth().testTag("floating_typography_toolbar"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      // Row 1: Uncluttered selection status pill + Edit + Reset
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f).padding(end = 6.dp),
        ) {
          Box(
            modifier =
              Modifier.size(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
          )
          Text(
            text = stringResource(R.string.editor_active_layer, roleTitle),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("toolbar_selected_label"),
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          TextButton(
            onClick = onEditTextClick,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("toolbar_edit_text"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.action_edit),
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              softWrap = false,
            )
          }

          TextButton(
            onClick = onResetPosition,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("toolbar_reset_position"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.editor_reset_layer_cd),
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.editor_reset_layer),
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

      // Row 2: Pinned always-visible Ink Color button + scrollable formatting & layer controls
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Always-visible Ink Color Control (never hidden off-screen)
        FilterChip(
          selected = true,
          onClick = onOpenColorPicker,
          label = {
            Text(
              text = stringResource(R.string.editor_text_color),
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              softWrap = false,
            )
          },
          leadingIcon = {
            Box(
              modifier =
                Modifier.size(16.dp)
                  .clip(CircleShape)
                  .background(activeLayer.textColor)
                  .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
            )
          },
          trailingIcon = {
            Icon(
              imageVector = Icons.Rounded.Palette,
              contentDescription = stringResource(R.string.editor_color_palette_cd),
              modifier = Modifier.size(16.dp),
            )
          },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
              selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
              selectedTrailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
          modifier = Modifier.heightIn(min = 48.dp).testTag("toolbar_color_palette_button"),
        )

        Row(
          modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          // 1. Font Family Selector
          Box {
            FilterChip(
              selected = true,
              onClick = { showFontMenu = true },
              label = {
                Text(
                  text = stringResource(activeLayer.fontStyle.labelRes),
                  style = MaterialTheme.typography.labelMedium,
                  maxLines = 1,
                  softWrap = false,
                )
              },
              trailingIcon = {
                Icon(
                  imageVector = Icons.Rounded.KeyboardArrowDown,
                  contentDescription = stringResource(R.string.editor_font_family_cd),
                  modifier = Modifier.size(16.dp),
                )
              },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
              modifier = Modifier.heightIn(min = 48.dp).testTag("toolbar_font_family_button"),
            )

            DropdownMenu(
              expanded = showFontMenu,
              onDismissRequest = { showFontMenu = false },
            ) {
              TemplateFontStyle.entries.forEach { style ->
                DropdownMenuItem(
                  text = {
                    Text(
                      text = stringResource(style.labelRes),
                      style = MaterialTheme.typography.bodyMedium,
                    )
                  },
                  onClick = {
                    showFontMenu = false
                    onSelectFontStyle(style)
                  },
                  modifier = Modifier.testTag("font_option_${style.name.lowercase()}"),
                )
              }
            }
          }

          // 2. Font Size Step Controls
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = onDecreaseFontSize,
                modifier = Modifier.testTag("toolbar_font_size_decrease"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Remove,
                  contentDescription = stringResource(R.string.editor_font_size_decrease_cd),
                  modifier = Modifier.size(18.dp),
                )
              }
              Text(
                text =
                  stringResource(
                    R.string.editor_font_size_short,
                    activeLayer.fontSizeSp.roundToInt(),
                  ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("toolbar_font_size_label"),
              )
              IconButton(
                onClick = onIncreaseFontSize,
                modifier = Modifier.testTag("toolbar_font_size_increase"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = stringResource(R.string.editor_font_size_increase_cd),
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }

          // 3. Bold / Italic Toggles
          FilledIconToggleButton(
            checked = activeLayer.isBold,
            onCheckedChange = { onToggleBold() },
            colors =
              IconButtonDefaults.filledIconToggleButtonColors(
                checkedContainerColor = MaterialTheme.colorScheme.primary,
                checkedContentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.testTag("toolbar_bold_toggle"),
          ) {
            Icon(
              imageVector = Icons.Rounded.FormatBold,
              contentDescription = stringResource(R.string.editor_bold_cd),
              modifier = Modifier.size(18.dp),
            )
          }

          FilledIconToggleButton(
            checked = activeLayer.isItalic,
            onCheckedChange = { onToggleItalic() },
            colors =
              IconButtonDefaults.filledIconToggleButtonColors(
                checkedContainerColor = MaterialTheme.colorScheme.primary,
                checkedContentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.testTag("toolbar_italic_toggle"),
          ) {
            Icon(
              imageVector = Icons.Rounded.FormatItalic,
              contentDescription = stringResource(R.string.editor_italic_cd),
              modifier = Modifier.size(18.dp),
            )
          }

          // 4. Text Alignment Controls
          AlignToggleButton(
            icon = Icons.AutoMirrored.Rounded.FormatAlignLeft,
            contentDescription = stringResource(R.string.editor_align_start_cd),
            selected =
              activeLayer.textAlign == TextAlign.Start || activeLayer.textAlign == TextAlign.Left,
            onClick = { onSelectAlign(TextAlign.Start) },
            testTag = "toolbar_align_start",
          )
          AlignToggleButton(
            icon = Icons.Rounded.FormatAlignCenter,
            contentDescription = stringResource(R.string.editor_align_center_cd),
            selected = activeLayer.textAlign == TextAlign.Center,
            onClick = { onSelectAlign(TextAlign.Center) },
            testTag = "toolbar_align_center",
          )
          AlignToggleButton(
            icon = Icons.AutoMirrored.Rounded.FormatAlignRight,
            contentDescription = stringResource(R.string.editor_align_end_cd),
            selected =
              activeLayer.textAlign == TextAlign.End || activeLayer.textAlign == TextAlign.Right,
            onClick = { onSelectAlign(TextAlign.End) },
            testTag = "toolbar_align_end",
          )

          // 5. Layer Ordering Controls
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = onSendBackward,
                enabled = canSendBackward,
                modifier = Modifier.testTag("toolbar_layer_down"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ArrowDownward,
                  contentDescription = stringResource(R.string.editor_send_backward_cd),
                  modifier = Modifier.size(18.dp),
                )
              }
              IconButton(
                onClick = onBringForward,
                enabled = canBringForward,
                modifier = Modifier.testTag("toolbar_layer_up"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ArrowUpward,
                  contentDescription = stringResource(R.string.editor_bring_forward_cd),
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }

          // 6. Native Date & Time Picker shortcuts when DATE_TIME layer is selected
          if (activeLayer.role == TextLayerRole.DATE_TIME &&
            onPickDateClick != null &&
            onPickTimeClick != null
          ) {
            FilterChip(
              selected = false,
              onClick = onPickDateClick,
              label = {
                Text(
                  text = stringResource(R.string.editor_pick_date_short),
                  style = MaterialTheme.typography.labelMedium,
                  maxLines = 1,
                  softWrap = false,
                )
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.CalendarMonth,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              modifier = Modifier.heightIn(min = 48.dp).testTag("editor_pick_date_button"),
            )

            FilterChip(
              selected = false,
              onClick = onPickTimeClick,
              label = {
                Text(
                  text = stringResource(R.string.editor_pick_time_short),
                  style = MaterialTheme.typography.labelMedium,
                  maxLines = 1,
                  softWrap = false,
                )
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Schedule,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              modifier = Modifier.heightIn(min = 48.dp).testTag("editor_pick_time_button"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AlignToggleButton(
  icon: ImageVector,
  contentDescription: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  FilledIconToggleButton(
    checked = selected,
    onCheckedChange = { onClick() },
    colors =
      IconButtonDefaults.filledIconToggleButtonColors(
        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      ),
    modifier = Modifier.testTag(testTag),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      modifier = Modifier.size(18.dp),
    )
  }
}
