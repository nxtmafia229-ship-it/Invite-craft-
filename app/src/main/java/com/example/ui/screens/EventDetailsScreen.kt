package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EventDateTimeFormatter
import com.example.model.EventDetailsDraft
import com.example.model.InvitationTemplate
import com.example.model.TemplateLanguage
import com.example.ui.components.InvitationCardCanvas
import com.example.ui.components.LanguageSwitchPill
import com.example.ui.components.StudioDatePickerDialog
import com.example.ui.components.StudioTimePickerDialog
import com.example.ui.components.TierBadge
import com.example.ui.theme.NotoSansDevanagariFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.containsDevanagari

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailsScreen(
  template: InvitationTemplate,
  draft: EventDetailsDraft,
  language: TemplateLanguage,
  onLanguageChange: (TemplateLanguage) -> Unit,
  onUpdateField: (
    eyebrow: String?,
    title: String?,
    subtitle: String?,
    dateTime: String?,
    venue: String?,
    hostNote: String?,
  ) -> Unit,
  onUpdateEventDateTime: (
    eventDateMillis: Long?,
    eventHour: Int?,
    eventMinute: Int?,
    use24HourFormat: Boolean,
  ) -> Unit,
  onContinueToEditor: () -> Unit,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showDatePicker by remember { mutableStateOf(false) }
  var showTimePicker by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize().imePadding(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = {
          Column {
            Text(
              text = stringResource(R.string.event_details_title),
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
            modifier = Modifier.testTag("event_details_back_button"),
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
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.testTag("event_details_bottom_bar"),
      ) {
        Column {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
          ) {
            Button(
              onClick = onContinueToEditor,
              shape = RoundedCornerShape(16.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .widthIn(max = 520.dp)
                  .heightIn(min = 48.dp)
                  .testTag("continue_to_editor_button"),
            ) {
              Text(
                text = stringResource(R.string.cta_continue_to_editor),
                style = MaterialTheme.typography.labelLarge,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 680.dp)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Selected Template Summary Card
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth().testTag("event_details_template_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            InvitationCardCanvas(
              template = template,
              textLayers = template.textLayers,
              language = language,
              cornerRadiusDp = 10,
              maxLinesPerLayer = 2,
              modifier = Modifier.width(72.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.event_details_selected_template).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text =
                  if (language == TemplateLanguage.HINDI) template.nameHi else template.name,
                style = MaterialTheme.typography.titleMedium,
                fontFamily =
                  if (language == TemplateLanguage.HINDI) NotoSansDevanagariFontFamily
                  else MaterialTheme.typography.titleMedium.fontFamily,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text =
                    "${stringResource(template.occasion.titleRes)} · ${stringResource(template.style.labelRes)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TierBadge(tier = template.tier)
              }
            }
          }
        }

        Column {
          Text(
            text = stringResource(R.string.event_details_form_heading),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.event_details_form_sub),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        EventDetailTextField(
          label = stringResource(R.string.field_eyebrow),
          value = draft.eyebrow,
          onValueChange = { onUpdateField(it, null, null, null, null, null) },
          testTag = "input_eyebrow",
        )

        EventDetailTextField(
          label = stringResource(R.string.field_title),
          value = draft.title,
          onValueChange = { onUpdateField(null, it, null, null, null, null) },
          testTag = "input_title",
        )

        EventDetailTextField(
          label = stringResource(R.string.field_subtitle),
          value = draft.subtitle,
          onValueChange = { onUpdateField(null, null, it, null, null, null) },
          singleLine = false,
          minLines = 2,
          testTag = "input_subtitle",
        )

        // Structured Event Date & Time Picker Card
        EventDateTimePickerSection(
          draft = draft,
          language = language,
          onPickDateClick = { showDatePicker = true },
          onPickTimeClick = { showTimePicker = true },
          onClockFormatChange = { use24Hour ->
            onUpdateEventDateTime(
              draft.eventDateMillis,
              draft.eventHour,
              draft.eventMinute,
              use24Hour,
            )
          },
        )

        EventDetailTextField(
          label = stringResource(R.string.field_venue),
          value = draft.venue,
          onValueChange = { onUpdateField(null, null, null, null, it, null) },
          testTag = "input_venue",
        )

        EventDetailTextField(
          label = stringResource(R.string.field_host_note),
          value = draft.hostNote,
          onValueChange = { onUpdateField(null, null, null, null, null, it) },
          testTag = "input_host_note",
        )
      }
    }
  }

  if (showDatePicker) {
    StudioDatePickerDialog(
      initialDateMillis = draft.eventDateMillis,
      onConfirmDate = { chosenMillis ->
        onUpdateEventDateTime(
          chosenMillis,
          draft.eventHour,
          draft.eventMinute,
          draft.use24HourFormat,
        )
      },
      onDismiss = { showDatePicker = false },
    )
  }

  if (showTimePicker) {
    StudioTimePickerDialog(
      initialHour = draft.eventHour,
      initialMinute = draft.eventMinute,
      is24Hour = draft.use24HourFormat,
      onConfirmTime = { hour, minute ->
        onUpdateEventDateTime(
          draft.eventDateMillis,
          hour,
          minute,
          draft.use24HourFormat,
        )
      },
      onDismiss = { showTimePicker = false },
    )
  }
}

@Composable
private fun EventDateTimePickerSection(
  draft: EventDetailsDraft,
  language: TemplateLanguage,
  onPickDateClick: () -> Unit,
  onPickTimeClick: () -> Unit,
  onClockFormatChange: (Boolean) -> Unit,
) {
  val dateDisplay =
    draft.eventDateMillis?.let { EventDateTimeFormatter.formatDate(it, language) }
      ?: stringResource(R.string.event_pick_date_placeholder)
  val timeDisplay =
    if (draft.eventHour != null && draft.eventMinute != null) {
      EventDateTimeFormatter.formatTime(
        draft.eventHour,
        draft.eventMinute,
        draft.use24HourFormat,
        language,
      )
    } else {
      stringResource(R.string.event_pick_time_placeholder)
    }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onPickDateClick,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 52.dp)
              .testTag("pick_event_date_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.event_date_label),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = dateDisplay,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        OutlinedButton(
          onClick = onPickTimeClick,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 52.dp)
              .testTag("pick_event_time_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.event_time_label),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = timeDisplay,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.event_time_format_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = !draft.use24HourFormat,
            onClick = { onClockFormatChange(false) },
            label = {
              Text(
                text = stringResource(R.string.time_format_12h),
                style = MaterialTheme.typography.labelMedium,
              )
            },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
            modifier = Modifier.heightIn(min = 48.dp).testTag("time_format_12h"),
          )
          FilterChip(
            selected = draft.use24HourFormat,
            onClick = { onClockFormatChange(true) },
            label = {
              Text(
                text = stringResource(R.string.time_format_24h),
                style = MaterialTheme.typography.labelMedium,
              )
            },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
            modifier = Modifier.heightIn(min = 48.dp).testTag("time_format_24h"),
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
          Text(
            text = stringResource(R.string.event_datetime_preview_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = draft.dateTime,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily =
              if (containsDevanagari(draft.dateTime)) NotoSansDevanagariFontFamily
              else PlusJakartaSansFontFamily,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("formatted_event_datetime_preview"),
          )
        }
      }
    }
  }
}

@Composable
private fun EventDetailTextField(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  testTag: String,
  singleLine: Boolean = true,
  minLines: Int = 1,
) {
  val textFamily =
    if (containsDevanagari(value)) NotoSansDevanagariFontFamily
    else PlusJakartaSansFontFamily

  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
      )
    },
    singleLine = singleLine,
    minLines = minLines,
    textStyle = LocalTextStyle.current.copy(fontFamily = textFamily),
    shape = RoundedCornerShape(14.dp),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  )
}
