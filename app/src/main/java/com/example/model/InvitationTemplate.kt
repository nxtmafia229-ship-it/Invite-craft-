package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import com.example.R
import com.example.ui.theme.CormorantGaramondFontFamily
import com.example.ui.theme.NotoSansDevanagariFontFamily
import com.example.ui.theme.NotoSerifDevanagariFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.containsDevanagari

enum class TemplateStyle(
  val routeId: String,
  @param:StringRes val labelRes: Int,
) {
  TRADITIONAL("traditional", R.string.style_traditional),
  ROYAL("royal", R.string.style_royal),
  FLORAL("floral", R.string.style_floral),
  MODERN("modern", R.string.style_modern),
  MINIMAL("minimal", R.string.style_minimal),
}

enum class TemplateTier(@param:StringRes val labelRes: Int) {
  FREE(R.string.tier_free),
  PREMIUM(R.string.tier_premium),
}

enum class TemplateLanguage(
  val code: String,
  @param:StringRes val labelRes: Int,
) {
  ENGLISH("en", R.string.lang_english),
  HINDI("hi", R.string.lang_hindi),
}

enum class TextLayerRole(
  @param:StringRes val labelRes: Int,
  val defaultBold: Boolean = false,
) {
  EYEBROW(R.string.layer_role_eyebrow, defaultBold = true),
  TITLE(R.string.layer_role_title, defaultBold = true),
  SUBTITLE(R.string.layer_role_subtitle, defaultBold = false),
  DATE_TIME(R.string.layer_role_date_time, defaultBold = true),
  VENUE(R.string.layer_role_venue, defaultBold = false),
  HOST_NOTE(R.string.layer_role_host_note, defaultBold = false),
}

enum class TemplateFontStyle(@param:StringRes val labelRes: Int) {
  EDITORIAL_SERIF(R.string.font_editorial_serif),
  DEVANAGARI_SERIF(R.string.font_devanagari_serif),
  MODERN_SANS(R.string.font_modern_sans);

  fun resolveFontFamily(text: String): FontFamily {
    val hasDevanagari = containsDevanagari(text)
    return when (this) {
      EDITORIAL_SERIF ->
        if (hasDevanagari) NotoSerifDevanagariFontFamily else CormorantGaramondFontFamily
      DEVANAGARI_SERIF -> NotoSerifDevanagariFontFamily
      MODERN_SANS ->
        if (hasDevanagari) NotoSansDevanagariFontFamily else PlusJakartaSansFontFamily
    }
  }
}

enum class OrnamentOverlay {
  NONE,
  ROYAL_DOUBLE_BORDER,
  GOLD_CORNER_LOTUS,
  MINIMAL_HAIRLINE,
  FESTIVE_MANDALA_RING,
  FLORAL_ARCH_RULE,
}

data class EditableTextLayer(
  val id: String,
  val role: TextLayerRole,
  val textEn: String,
  val textHi: String,
  val xFraction: Float = 0.5f,
  val yFraction: Float,
  val textColor: Color,
  val fontSizeSp: Float,
  val fontStyle: TemplateFontStyle,
  val textAlign: TextAlign = TextAlign.Center,
  val maxWidthFraction: Float = 0.78f,
  val isBold: Boolean = role.defaultBold,
  val isItalic: Boolean = false,
) {
  fun textFor(language: TemplateLanguage): String =
    if (language == TemplateLanguage.HINDI) textHi else textEn
}

data class InvitationTemplate(
  val id: String,
  val occasion: Occasion,
  val name: String,
  val nameHi: String,
  val description: String,
  val style: TemplateStyle,
  val tier: TemplateTier,
  @param:DrawableRes val backgroundRes: Int,
  val backgroundTint: Color = Color.Transparent,
  val scrimColor: Color = Color.Transparent,
  val ornamentOverlay: OrnamentOverlay = OrnamentOverlay.NONE,
  val accentColor: Color,
  val isDarkCanvas: Boolean = false,
  val textLayers: List<EditableTextLayer>,
) {
  val defaultTitle: String
    get() = textLayers.firstOrNull { it.role == TextLayerRole.TITLE }?.textEn.orEmpty()

  val defaultSubtitle: String
    get() = textLayers.firstOrNull { it.role == TextLayerRole.SUBTITLE }?.textEn.orEmpty()

  fun layerText(role: TextLayerRole, language: TemplateLanguage): String =
    textLayers.firstOrNull { it.role == role }?.textFor(language).orEmpty()
}

data class EventDetailsDraft(
  val templateId: String,
  val language: TemplateLanguage = TemplateLanguage.ENGLISH,
  val eyebrow: String,
  val title: String,
  val subtitle: String,
  val dateTime: String,
  val venue: String,
  val hostNote: String,
  val eventDateMillis: Long? = null,
  val eventHour: Int? = null,
  val eventMinute: Int? = null,
  val use24HourFormat: Boolean = false,
)
