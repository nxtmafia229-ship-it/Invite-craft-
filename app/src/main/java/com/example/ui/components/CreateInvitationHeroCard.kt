package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun CreateInvitationHeroCard(
  onCreateInvitationClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val surfaceColor = MaterialTheme.colorScheme.surface
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = surfaceColor,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    tonalElevation = 1.dp,
    shadowElevation = 2.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Box(
      modifier = Modifier.fillMaxWidth().heightIn(min = 216.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_hero_studio),
        contentDescription = stringResource(R.string.cd_hero_banner),
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )

      // Soft warm ivory gradient scrim on the left so editorial typography stays high-contrast
      Box(
        modifier =
          Modifier.matchParentSize()
            .background(
              Brush.horizontalGradient(
                0.0f to surfaceColor.copy(alpha = 0.96f),
                0.56f to surfaceColor.copy(alpha = 0.88f),
                0.82f to surfaceColor.copy(alpha = 0.42f),
                1.0f to Color.Transparent,
              )
            )
      )

      Column(
        modifier = Modifier.fillMaxWidth(0.78f).fillMaxHeight().padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.secondaryContainer,
          border =
            BorderStroke(
              1.dp,
              MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
            ),
        ) {
          Text(
            text = stringResource(R.string.hero_badge),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = stringResource(R.string.hero_headline),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = stringResource(R.string.hero_subcopy),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
          onClick = onCreateInvitationClick,
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
          modifier =
            Modifier.heightIn(min = 52.dp).testTag("create_invitation_button"),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.cta_create_invitation),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}
