package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EventDateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioDatePickerDialog(
  initialDateMillis: Long?,
  onConfirmDate: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val datePickerState =
    rememberDatePickerState(
      initialSelectedDateMillis =
        initialDateMillis ?: EventDateTimeFormatter.utcDateMillisFor(2026, 11, 14),
    )
  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      TextButton(
        onClick = {
          datePickerState.selectedDateMillis?.let(onConfirmDate)
          onDismiss()
        },
        modifier = Modifier.heightIn(min = 48.dp).testTag("date_picker_confirm_button"),
      ) {
        Text(stringResource(R.string.action_confirm))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.heightIn(min = 48.dp).testTag("date_picker_dismiss_button"),
      ) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  ) {
    DatePicker(
      state = datePickerState,
      title = {
        Text(
          text = stringResource(R.string.event_date_picker_title),
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(start = 24.dp, top = 16.dp, end = 12.dp),
        )
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioTimePickerDialog(
  initialHour: Int?,
  initialMinute: Int?,
  is24Hour: Boolean,
  onConfirmTime: (hour: Int, minute: Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val timePickerState =
    rememberTimePickerState(
      initialHour = initialHour ?: 19,
      initialMinute = initialMinute ?: 30,
      is24Hour = is24Hour,
    )
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = stringResource(R.string.event_time_picker_title),
        style = MaterialTheme.typography.titleMedium,
      )
    },
    text = {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().testTag("material_time_picker_host"),
      ) {
        TimePicker(state = timePickerState)
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          onConfirmTime(timePickerState.hour, timePickerState.minute)
          onDismiss()
        },
        modifier = Modifier.heightIn(min = 48.dp).testTag("time_picker_confirm_button"),
      ) {
        Text(stringResource(R.string.action_confirm))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.heightIn(min = 48.dp).testTag("time_picker_dismiss_button"),
      ) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}
