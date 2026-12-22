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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EventDetailsDraft
import com.example.model.InvitationTemplate
import com.example.model.TemplateLanguage
import com.example.ui.components.InvitationCardCanvas
import com.example.ui.components.LanguageSwitchPill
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
  onContinueToEditor: () -> Unit,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier.fillMaxSize(),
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
      ) {
        Column {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
          ) {
            Button(
              onClick = onContinueToEditor,
              shape = RoundedCornerShape(16.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .widthIn(max = 520.dp)
                  .heightIn(min = 52.dp)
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
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Selected Template Summary Card (keeps selected template visible)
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

        EventDetailTextField(
          label = stringResource(R.string.field_date_time),
          value = draft.dateTime,
          onValueChange = { onUpdateField(null, null, null, it, null, null) },
          testTag = "input_date_time",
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

        Spacer(modifier = Modifier.height(8.dp))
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
