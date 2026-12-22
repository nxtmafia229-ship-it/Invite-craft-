package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InvitationTemplate
import com.example.model.TemplateLanguage
import com.example.model.TemplateTier
import com.example.ui.theme.NotoSansDevanagariFontFamily
import com.example.ui.theme.SageTint

@Composable
fun TierBadge(
  tier: TemplateTier,
  modifier: Modifier = Modifier,
) {
  val isPremium = tier == TemplateTier.PREMIUM
  Surface(
    shape = RoundedCornerShape(50),
    color =
      if (isPremium) MaterialTheme.colorScheme.primary
      else SageTint,
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (isPremium) MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
          else MaterialTheme.colorScheme.outlineVariant,
      ),
    shadowElevation = if (isPremium) 2.dp else 0.dp,
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
      if (isPremium) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
      }
      Text(
        text = stringResource(tier.labelRes),
        style = MaterialTheme.typography.labelSmall,
        color =
          if (isPremium) MaterialTheme.colorScheme.onPrimary
          else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
fun LanguageSwitchPill(
  selectedLanguage: TemplateLanguage,
  onLanguageChange: (TemplateLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(3.dp),
    ) {
      TemplateLanguage.entries.forEach { lang ->
        val selected = lang == selectedLanguage
        val tag = if (lang == TemplateLanguage.HINDI) "lang_toggle_hi" else "lang_toggle_en"
        Surface(
          onClick = { onLanguageChange(lang) },
          shape = RoundedCornerShape(50),
          color =
            if (selected) MaterialTheme.colorScheme.primary
            else androidx.compose.ui.graphics.Color.Transparent,
          modifier = Modifier.heightIn(min = 38.dp).testTag(tag),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Text(
              text = if (lang == TemplateLanguage.ENGLISH) "EN" else "हिन्दी",
              style = MaterialTheme.typography.labelMedium,
              fontFamily =
                if (lang == TemplateLanguage.HINDI) NotoSansDevanagariFontFamily
                else MaterialTheme.typography.labelMedium.fontFamily,
              color =
                if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
fun TemplateGalleryCard(
  template: InvitationTemplate,
  language: TemplateLanguage,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 2.dp,
    modifier = modifier.fillMaxWidth().testTag("template_card_${template.id}"),
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Box(modifier = Modifier.fillMaxWidth()) {
        InvitationCardCanvas(
          template = template,
          textLayers = template.textLayers,
          language = language,
          cornerRadiusDp = 14,
          maxLinesPerLayer = 2,
          modifier = Modifier.fillMaxWidth(),
        )

        TierBadge(
          tier = template.tier,
          modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            if (language == TemplateLanguage.HINDI) template.nameHi else template.name,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          fontFamily =
            if (language == TemplateLanguage.HINDI) NotoSansDevanagariFontFamily
            else MaterialTheme.typography.titleSmall.fontFamily,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = stringResource(template.style.labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }

        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = template.description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
      )
    }
  }
}
