package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.text.style.TextOverflow
import com.example.R
import com.example.model.Occasion
import com.example.ui.components.CreateInvitationHeroCard
import com.example.ui.components.InvitationCardCanvas
import com.example.ui.components.InviteCraftHeader
import com.example.ui.components.OccasionCard
import com.example.ui.components.OccasionPickerBottomSheet
import com.example.ui.components.RecentDesignsEmptyState
import com.example.ui.home.HomeUiState
import com.example.ui.studio.SavedInvitationCard

@Composable
fun HomeScreen(
  uiState: HomeUiState,
  onOccasionClick: (Occasion) -> Unit,
  onSettingsClick: () -> Unit,
  modifier: Modifier = Modifier,
  savedDesigns: List<SavedInvitationCard> = emptyList(),
  onSavedDesignClick: (SavedInvitationCard) -> Unit = {},
) {
  var showOccasionPicker by remember { mutableStateOf(false) }

  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    val columns =
      when {
        maxWidth >= 840.dp -> 4
        maxWidth >= 600.dp -> 3
        else -> 2
      }
    val occasionRows = remember(uiState.occasions, columns) { uiState.occasions.chunked(columns) }

    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 880.dp).testTag("home_lazy_column"),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      item(key = "header") {
        InviteCraftHeader(
          onSettingsClick = onSettingsClick,
        )
      }

      item(key = "hero_action") {
        CreateInvitationHeroCard(
          onCreateInvitationClick = { showOccasionPicker = true },
        )
      }

      item(key = "occasions_header") {
        Column(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = stringResource(R.string.section_occasions_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.section_occasions_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      items(
        items = occasionRows,
        key = { row -> row.joinToString("_") { it.routeId } },
      ) { rowOccasions ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          rowOccasions.forEach { occasion ->
            OccasionCard(
              occasion = occasion,
              onClick = { onOccasionClick(occasion) },
              modifier = Modifier.weight(1f),
            )
          }
          val remainingSlots = columns - rowOccasions.size
          repeat(remainingSlots) {
            Box(modifier = Modifier.weight(1f))
          }
        }
      }

      item(key = "recent_designs_section") {
        Column(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = stringResource(R.string.section_recent_designs_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(12.dp))
          if (savedDesigns.isEmpty() && uiState.recentDesigns.isEmpty()) {
            RecentDesignsEmptyState(
              onCreateFirstDesignClick = { showOccasionPicker = true },
            )
          } else {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              savedDesigns.forEach { saved ->
                Surface(
                  onClick = { onSavedDesignClick(saved) },
                  shape = RoundedCornerShape(18.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  shadowElevation = 2.dp,
                  modifier =
                    Modifier.width(156.dp).testTag("recent_design_${saved.design.id}"),
                ) {
                  Column(modifier = Modifier.padding(10.dp)) {
                    InvitationCardCanvas(
                      template = saved.template,
                      textLayers = saved.layers,
                      language = saved.language,
                      cornerRadiusDp = 12,
                      maxLinesPerLayer = 2,
                      modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                      text = saved.design.title,
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = stringResource(saved.design.occasion.titleRes),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }
      }

      item(key = "bottom_breathing_room") {
        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }

  if (showOccasionPicker) {
    OccasionPickerBottomSheet(
      occasions = uiState.occasions,
      onOccasionSelected = { occasion ->
        showOccasionPicker = false
        onOccasionClick(occasion)
      },
      onDismiss = { showOccasionPicker = false },
    )
  }
}
