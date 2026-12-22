package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun InviteCraftHeader(
  onSettingsClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val emblemDesc = stringResource(R.string.cd_brand_emblem)

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primary,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
          modifier =
            Modifier.size(44.dp).semantics {
              contentDescription = emblemDesc
            },
        ) {
          val goldColor = MaterialTheme.colorScheme.secondary
          val ivoryColor = MaterialTheme.colorScheme.onPrimary
          Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(24.dp)) {
              val w = size.width
              val h = size.height
              val cx = w / 2f
              // Minimal lotus-envelope crest
              val centerPetal =
                Path().apply {
                  moveTo(cx, h * 0.14f)
                  quadraticTo(w * 0.72f, h * 0.44f, cx, h * 0.78f)
                  quadraticTo(w * 0.28f, h * 0.44f, cx, h * 0.14f)
                  close()
                }
              drawPath(centerPetal, color = goldColor)

              val leftPetal =
                Path().apply {
                  moveTo(cx, h * 0.78f)
                  quadraticTo(w * 0.14f, h * 0.62f, w * 0.18f, h * 0.34f)
                  quadraticTo(w * 0.36f, h * 0.46f, cx, h * 0.78f)
                  close()
                }
              drawPath(leftPetal, color = ivoryColor.copy(alpha = 0.9f))

              val rightPetal =
                Path().apply {
                  moveTo(cx, h * 0.78f)
                  quadraticTo(w * 0.86f, h * 0.62f, w * 0.82f, h * 0.34f)
                  quadraticTo(w * 0.64f, h * 0.46f, cx, h * 0.78f)
                  close()
                }
              drawPath(rightPetal, color = ivoryColor.copy(alpha = 0.9f))

              drawLine(
                color = goldColor,
                start = Offset(w * 0.22f, h * 0.86f),
                end = Offset(w * 0.78f, h * 0.86f),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round,
              )
              drawCircle(
                color = goldColor,
                radius = w * 0.05f,
                center = Offset(cx, h * 0.08f),
                style = Stroke(width = 1.6f),
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.studio_tagline).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
      }

      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        IconButton(
          onClick = onSettingsClick,
          modifier = Modifier.testTag("header_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Settings,
            contentDescription = stringResource(R.string.cd_settings_button),
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Text(
      text = stringResource(R.string.home_welcome_message),
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(end = 16.dp),
    )
  }
}
