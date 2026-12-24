package com.example.data.local

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextAlign
import com.example.data.TemplateRepository
import com.example.model.EditableTextLayer
import com.example.model.InvitationDesign
import com.example.model.Occasion
import com.example.model.TemplateFontStyle
import com.example.model.TemplateLanguage
import com.example.model.TextLayerRole
import com.example.ui.studio.SavedInvitationCard
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DraftJsonCodec {

  fun encodeLayers(layers: List<EditableTextLayer>): String {
    val array = JSONArray()
    layers.forEachIndexed { index, layer ->
      val obj =
        JSONObject().apply {
          put("orderIndex", index)
          put("id", layer.id)
          put("role", layer.role.name)
          put("textEn", layer.textEn)
          put("textHi", layer.textHi)
          put("xFraction", layer.xFraction.toDouble())
          put("yFraction", layer.yFraction.toDouble())
          put("textColorArgb", layer.textColor.toArgb())
          put("fontSizeSp", layer.fontSizeSp.toDouble())
          put("fontStyle", layer.fontStyle.name)
          put("textAlign", layer.textAlign.toString())
          put("maxWidthFraction", layer.maxWidthFraction.toDouble())
          put("isBold", layer.isBold)
          put("isItalic", layer.isItalic)
        }
      array.put(obj)
    }
    return array.toString()
  }

  fun decodeLayers(
    layersJson: String,
    fallbackLayers: List<EditableTextLayer>,
  ): List<EditableTextLayer> {
    if (layersJson.isBlank()) return fallbackLayers
    return try {
      val array = JSONArray(layersJson)
      if (array.length() == 0) return fallbackLayers
      val decodedPairs =
        buildList {
          for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
            val orderIndex = if (obj.has("orderIndex")) obj.optInt("orderIndex", i) else i
            val fallback = fallbackLayers.firstOrNull { it.id == id }
            val role =
              runCatching { TextLayerRole.valueOf(obj.optString("role")) }
                .getOrElse { fallback?.role ?: TextLayerRole.TITLE }
            val fontStyle =
              runCatching { TemplateFontStyle.valueOf(obj.optString("fontStyle")) }
                .getOrElse { fallback?.fontStyle ?: TemplateFontStyle.MODERN_SANS }
            val textAlign =
              when (obj.optString("textAlign")) {
                "Left",
                "Start" -> TextAlign.Start
                "Right",
                "End" -> TextAlign.End
                "Center" -> TextAlign.Center
                else -> fallback?.textAlign ?: TextAlign.Center
              }
            val colorArgb =
              if (obj.has("textColorArgb")) {
                obj.optInt("textColorArgb")
              } else {
                (fallback?.textColor ?: Color.Black).toArgb()
              }
            val isBold =
              if (obj.has("isBold")) {
                obj.optBoolean("isBold")
              } else {
                fallback?.isBold ?: role.defaultBold
              }
            val isItalic =
              if (obj.has("isItalic")) {
                obj.optBoolean("isItalic")
              } else {
                fallback?.isItalic ?: false
              }

            add(
              orderIndex to
                EditableTextLayer(
                  id = id,
                  role = role,
                  textEn = obj.optString("textEn", fallback?.textEn.orEmpty()),
                  textHi = obj.optString("textHi", fallback?.textHi.orEmpty()),
                  xFraction =
                    obj.optDouble("xFraction", (fallback?.xFraction ?: 0.5f).toDouble()).toFloat(),
                  yFraction =
                    obj.optDouble("yFraction", (fallback?.yFraction ?: 0.5f).toDouble()).toFloat(),
                  textColor = Color(colorArgb),
                  fontSizeSp =
                    obj.optDouble("fontSizeSp", (fallback?.fontSizeSp ?: 14f).toDouble()).toFloat(),
                  fontStyle = fontStyle,
                  textAlign = textAlign,
                  maxWidthFraction =
                    obj.optDouble(
                        "maxWidthFraction",
                        (fallback?.maxWidthFraction ?: 0.78f).toDouble(),
                      )
                      .toFloat(),
                  isBold = isBold,
                  isItalic = isItalic,
                ),
            )
          }
        }
      decodedPairs.sortedBy { it.first }.map { it.second }.ifEmpty { fallbackLayers }
    } catch (_: Exception) {
      fallbackLayers
    }
  }

  fun toSavedCardOrNull(
    entity: DraftEntity,
    nowMillis: Long = System.currentTimeMillis(),
  ): SavedInvitationCard? {
    val template = TemplateRepository.findById(entity.templateId) ?: return null
    val language =
      TemplateLanguage.entries.firstOrNull { it.code == entity.languageCode }
        ?: TemplateLanguage.ENGLISH
    val occasion = Occasion.entries.firstOrNull { it.routeId == entity.occasionRouteId }
      ?: template.occasion
    val restoredLayers = decodeLayers(entity.layersJson, template.textLayers)
    val resolvedTitle =
      entity.title.takeIf { it.isNotBlank() }
        ?: restoredLayers.firstOrNull { it.role == TextLayerRole.TITLE }?.textFor(language)
          ?.takeIf { it.isNotBlank() }
        ?: template.name

    return SavedInvitationCard(
      design =
        InvitationDesign(
          id = entity.id,
          title = resolvedTitle,
          occasion = occasion,
          updatedAtLabel = formatRelativeTime(entity.updatedAtMillis, nowMillis),
        ),
      template = template,
      language = language,
      layers = restoredLayers,
      createdAtMillis = entity.createdAtMillis,
      updatedAtMillis = entity.updatedAtMillis,
      eventDateMillis = entity.eventDateMillis,
      eventHour = entity.eventHour,
      eventMinute = entity.eventMinute,
      use24HourFormat = entity.use24HourFormat,
    )
  }

  private fun formatRelativeTime(updatedAtMillis: Long, nowMillis: Long): String {
    val diff = (nowMillis - updatedAtMillis).coerceAtLeast(0L)
    return when {
      diff < 60_000L -> "Just now"
      diff < 3_600_000L -> "${diff / 60_000L}m ago"
      diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
      else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(updatedAtMillis))
    }
  }
}
