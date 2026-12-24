package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldBright
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.DeepMaroonInk
import com.example.ui.theme.ForestEmeraldInk
import com.example.ui.theme.IvoryPrintInk
import com.example.ui.theme.MidnightIndigoInk
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.WarmBronzeInk
import kotlin.math.roundToInt

val StudioInkPalette: List<Color> =
  listOf(
    CharcoalInk,
    RoyalPlum,
    AntiqueGold,
    AntiqueGoldBright,
    IvoryPrintInk,
    DeepMaroonInk,
    ForestEmeraldInk,
    MidnightIndigoInk,
    WarmBronzeInk,
    Color(0xFFC83E2B), // Kumkum Vermilion
    Color(0xFFB83A63), // Lotus Rose
    Color(0xFF0E6E74), // Peacock Teal
    Color(0xFFD9C7A7), // Warm Sandstone
    Color(0xFF141218), // Obsidian Ink
    Color(0xFFFFFFFF), // Pure Chalk White
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InkColorPickerSheet(
  currentColor: Color,
  recentColors: List<Color>,
  onColorSelected: (Color) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val initialHsv = remember(currentColor) {
    FloatArray(3).also { android.graphics.Color.colorToHSV(currentColor.toArgb(), it) }
  }
  var hue by remember(currentColor) { mutableFloatStateOf(initialHsv[0]) }
  var saturation by remember(currentColor) { mutableFloatStateOf(initialHsv[1]) }
  var value by remember(currentColor) { mutableFloatStateOf(initialHsv[2]) }
  var alpha by remember(currentColor) { mutableFloatStateOf(currentColor.alpha.coerceIn(0.25f, 1f)) }

  val customColor =
    remember(hue, saturation, value, alpha) {
      Color.hsv(hue.coerceIn(0f, 360f), saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
        .copy(alpha = alpha.coerceIn(0.25f, 1f))
    }

  var hexInput by
    remember(currentColor) {
      mutableStateOf(formatArgbHex(currentColor.toArgb()))
    }
  var hexInvalid by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Palette,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = stringResource(R.string.editor_color_palette_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      if (recentColors.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.editor_recent_colors_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("recent_colors_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            recentColors.forEachIndexed { index, swatch ->
              ColorSwatchCircle(
                color = swatch,
                selected = swatch.toArgb() == currentColor.toArgb(),
                onClick = {
                  onColorSelected(swatch)
                  onDismiss()
                },
                testTag = "recent_color_swatch_$index",
              )
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.editor_text_color),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .testTag("studio_palette_row"),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StudioInkPalette.forEachIndexed { index, swatch ->
            ColorSwatchCircle(
              color = swatch,
              selected = swatch.toArgb() == currentColor.toArgb(),
              onClick = {
                onColorSelected(swatch)
                onDismiss()
              },
              testTag = "palette_color_swatch_$index",
            )
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.editor_custom_color_title),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(28.dp)
                    .clip(CircleShape)
                    .background(customColor)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .testTag("custom_color_preview_dot"),
              )
              Text(
                text = formatArgbHex(customColor.toArgb()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          OutlinedTextField(
            value = hexInput,
            onValueChange = { raw ->
              val cleaned = raw.trim().uppercase()
              hexInput = cleaned
              val parsed = parseArgbHexOrNull(cleaned)
              if (parsed != null) {
                hexInvalid = false
                val hsv = FloatArray(3)
                android.graphics.Color.colorToHSV(parsed.toArgb(), hsv)
                hue = hsv[0]
                saturation = hsv[1]
                value = hsv[2]
                alpha = parsed.alpha.coerceIn(0.25f, 1f)
              } else {
                hexInvalid = true
              }
            },
            isError = hexInvalid,
            label = { Text(stringResource(R.string.editor_custom_hex_label)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
              ),
            modifier = Modifier.fillMaxWidth().testTag("custom_color_hex_input"),
          )

          // Rainbow hue gradient indicator strip
          Canvas(
            modifier =
              Modifier.fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp)),
          ) {
            drawRoundRect(
              brush =
                Brush.horizontalGradient(
                  colors =
                    listOf(
                      Color.Red,
                      Color.Yellow,
                      Color.Green,
                      Color.Cyan,
                      Color.Blue,
                      Color.Magenta,
                      Color.Red,
                    ),
                ),
              cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            )
          }

          LabeledColorSlider(
            label = "${stringResource(R.string.editor_hue_label)} (${hue.roundToInt()}°)",
            value = hue,
            range = 0f..360f,
            onValueChange = {
              hue = it
              hexInput = formatArgbHex(
                Color.hsv(it, saturation, value).copy(alpha = alpha).toArgb(),
              )
              hexInvalid = false
            },
            accent = Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f),
            testTag = "custom_color_hue_slider",
          )

          LabeledColorSlider(
            label = "${stringResource(R.string.editor_saturation_label)} (${(saturation * 100).roundToInt()}%)",
            value = saturation,
            range = 0f..1f,
            onValueChange = {
              saturation = it
              hexInput = formatArgbHex(
                Color.hsv(hue, it, value).copy(alpha = alpha).toArgb(),
              )
              hexInvalid = false
            },
            accent = customColor.copy(alpha = 1f),
            testTag = "custom_color_sat_slider",
          )

          LabeledColorSlider(
            label = "${stringResource(R.string.editor_brightness_label)} (${(value * 100).roundToInt()}%)",
            value = value,
            range = 0f..1f,
            onValueChange = {
              value = it
              hexInput = formatArgbHex(
                Color.hsv(hue, saturation, it).copy(alpha = alpha).toArgb(),
              )
              hexInvalid = false
            },
            accent = customColor.copy(alpha = 1f),
            testTag = "custom_color_val_slider",
          )

          LabeledColorSlider(
            label = "${stringResource(R.string.editor_opacity_label)} (${(alpha * 100).roundToInt()}%)",
            value = alpha,
            range = 0.25f..1f,
            onValueChange = {
              alpha = it
              hexInput = formatArgbHex(
                Color.hsv(hue, saturation, value).copy(alpha = it).toArgb(),
              )
              hexInvalid = false
            },
            accent = customColor.copy(alpha = 1f),
            testTag = "custom_color_alpha_slider",
          )

          Button(
            onClick = {
              onColorSelected(customColor)
              onDismiss()
            },
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            modifier =
              Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("apply_custom_color_button"),
          ) {
            Text(
              text = stringResource(R.string.cta_apply_color),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun ColorSwatchCircle(
  color: Color,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val checkTint = if (color.luminance() > 0.55f) CharcoalInk else Color.White
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .size(36.dp)
        .clip(CircleShape)
        .background(color)
        .border(
          width = if (selected) 2.5.dp else 1.dp,
          color =
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline,
          shape = CircleShape,
        )
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    if (selected) {
      Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = null,
        tint = checkTint,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
private fun LabeledColorSlider(
  label: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  accent: Color,
  testTag: String,
) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = range,
      colors =
        SliderDefaults.colors(
          thumbColor = accent,
          activeTrackColor = accent,
        ),
      modifier = Modifier.testTag(testTag),
    )
  }
}

internal fun formatArgbHex(argb: Int): String =
  String.format("#%08X", argb)

internal fun parseArgbHexOrNull(raw: String): Color? {
  val clean = raw.removePrefix("#").trim()
  if (clean.length != 6 && clean.length != 8) return null
  val parsedLong = clean.toLongOrNull(16) ?: return null
  val argb =
    if (clean.length == 6) {
      (0xFF000000L or parsedLong).toInt()
    } else {
      parsedLong.toInt()
    }
  return Color(argb)
}
