package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.EditableTextLayer
import com.example.model.InvitationTemplate
import com.example.model.OrnamentOverlay
import com.example.model.TemplateLanguage
import com.example.model.TextLayerRole
import kotlin.math.roundToInt

/**
 * Renders an [InvitationTemplate] with strictly separate background artwork,
 * vector ornament overlay, and editable [textLayers].
 */
@Composable
fun InvitationCardCanvas(
  template: InvitationTemplate,
  textLayers: List<EditableTextLayer>,
  language: TemplateLanguage,
  modifier: Modifier = Modifier,
  selectedLayerId: String? = null,
  onLayerClick: ((EditableTextLayer) -> Unit)? = null,
  cornerRadiusDp: Int = 18,
  maxLinesPerLayer: Int = 3,
) {
  val shape = RoundedCornerShape(cornerRadiusDp.dp)

  Surface(
    shape = shape,
    shadowElevation = 4.dp,
    border = BorderStroke(1.dp, template.accentColor.copy(alpha = 0.25f)),
    modifier = modifier.aspectRatio(3f / 4f),
  ) {
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().clip(shape),
    ) {
      val cardWidthPx = constraints.maxWidth.toFloat()
      val cardHeightPx = constraints.maxHeight.toFloat()
      // Base design reference width is 320.dp so text scales cleanly from thumbnails to full canvas
      val scaleFactor = (maxWidth.value / 320f).coerceIn(0.42f, 1.35f)

      // 1. Background Artwork Layer (zero baked-in text)
      Image(
        painter = painterResource(id = template.backgroundRes),
        contentDescription = stringResource(R.string.cd_template_artwork, template.name),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )

      // 2. Optional Studio Tint & Readability Veil
      if (template.backgroundTint != Color.Transparent) {
        Box(modifier = Modifier.fillMaxSize().background(template.backgroundTint))
      }
      if (template.scrimColor != Color.Transparent) {
        Box(modifier = Modifier.fillMaxSize().background(template.scrimColor))
      }

      // 3. Vector Ornament Overlay Layer
      OrnamentLayer(
        ornament = template.ornamentOverlay,
        accentColor = template.accentColor,
        scaleFactor = scaleFactor,
        modifier = Modifier.fillMaxSize(),
      )

      // 4. Separate Editable Text Layers
      textLayers.forEach { layer ->
        val displayText = layer.textFor(language)
        if (displayText.isNotBlank()) {
          val isSelected = selectedLayerId != null && selectedLayerId == layer.id
          val scaledFontSize = (layer.fontSizeSp * scaleFactor).coerceAtLeast(5.5f).sp
          val scaledLineHeight = (layer.fontSizeSp * 1.28f * scaleFactor).coerceAtLeast(7.5f).sp
          val fontWeight =
            when (layer.role) {
              TextLayerRole.TITLE -> FontWeight.Bold
              TextLayerRole.EYEBROW,
              TextLayerRole.DATE_TIME -> FontWeight.SemiBold
              else -> FontWeight.Normal
            }

          val boxWidth = maxWidth * layer.maxWidthFraction
          val centerX = (cardWidthPx * layer.xFraction).roundToInt()
          val centerY = (cardHeightPx * layer.yFraction).roundToInt()

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.offset {
                  // Anchor centered around (centerX, centerY) using layout placement
                  IntOffset(
                    x = (centerX - (cardWidthPx * layer.maxWidthFraction / 2f)).roundToInt(),
                    y = (centerY - (scaledLineHeight.toPx() * 0.9f)).roundToInt(),
                  )
                }
                .widthIn(min = 48.dp, max = boxWidth)
                .fillMaxWidth(layer.maxWidthFraction)
                .then(
                  if (isSelected) {
                    Modifier.border(
                      width = 1.5.dp,
                      color = template.accentColor,
                      shape = RoundedCornerShape(8.dp),
                    ).background(
                      color =
                        if (template.isDarkCanvas) {
                          Color.Black.copy(alpha = 0.28f)
                        } else {
                          Color.White.copy(alpha = 0.55f)
                        },
                      shape = RoundedCornerShape(8.dp),
                    )
                  } else {
                    Modifier
                  }
                )
                .then(
                  if (onLayerClick != null) {
                    Modifier.clickable { onLayerClick(layer) }
                  } else {
                    Modifier
                  }
                )
                .padding(horizontal = 6.dp, vertical = 3.dp)
                .testTag("canvas_layer_${layer.id}"),
          ) {
            Text(
              text = displayText,
              color = layer.textColor,
              fontSize = scaledFontSize,
              lineHeight = scaledLineHeight,
              fontWeight = fontWeight,
              fontFamily = layer.fontStyle.resolveFontFamily(displayText),
              textAlign = layer.textAlign,
              maxLines = maxLinesPerLayer,
              overflow = TextOverflow.Ellipsis,
              letterSpacing =
                if (layer.role == TextLayerRole.EYEBROW) (1.2f * scaleFactor).sp else 0.sp,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OrnamentLayer(
  ornament: OrnamentOverlay,
  accentColor: Color,
  scaleFactor: Float,
  modifier: Modifier = Modifier,
) {
  if (ornament == OrnamentOverlay.NONE) return

  Canvas(modifier = modifier) {
    val inset = 14.dp.toPx() * scaleFactor
    val innerInset = 20.dp.toPx() * scaleFactor
    val stroke = (1.1.dp.toPx() * scaleFactor).coerceAtLeast(0.8f)

    when (ornament) {
      OrnamentOverlay.NONE -> Unit
      OrnamentOverlay.ROYAL_DOUBLE_BORDER -> {
        drawRoundRect(
          color = accentColor.copy(alpha = 0.55f),
          topLeft = Offset(inset, inset),
          size = Size(size.width - inset * 2, size.height - inset * 2),
          cornerRadius = CornerRadius(12f * scaleFactor, 12f * scaleFactor),
          style = Stroke(width = stroke),
        )
        drawRoundRect(
          color = accentColor.copy(alpha = 0.30f),
          topLeft = Offset(innerInset, innerInset),
          size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
          cornerRadius = CornerRadius(8f * scaleFactor, 8f * scaleFactor),
          style = Stroke(width = stroke * 0.8f),
        )
      }
      OrnamentOverlay.MINIMAL_HAIRLINE -> {
        val mInset = 18.dp.toPx() * scaleFactor
        drawRect(
          color = accentColor.copy(alpha = 0.35f),
          topLeft = Offset(mInset, mInset),
          size = Size(size.width - mInset * 2, size.height - mInset * 2),
          style = Stroke(width = stroke),
        )
      }
      OrnamentOverlay.GOLD_CORNER_LOTUS -> {
        val r = 10.dp.toPx() * scaleFactor
        val cornerOffset = 22.dp.toPx() * scaleFactor
        listOf(
          Offset(cornerOffset, cornerOffset),
          Offset(size.width - cornerOffset, cornerOffset),
          Offset(cornerOffset, size.height - cornerOffset),
          Offset(size.width - cornerOffset, size.height - cornerOffset),
        ).forEach { center ->
          drawCircle(
            color = accentColor.copy(alpha = 0.45f),
            radius = r,
            center = center,
            style = Stroke(width = stroke),
          )
          drawCircle(
            color = accentColor.copy(alpha = 0.65f),
            radius = r * 0.35f,
            center = center,
          )
        }
      }
      OrnamentOverlay.FESTIVE_MANDALA_RING -> {
        drawCircle(
          color = accentColor.copy(alpha = 0.22f),
          radius = size.minDimension * 0.34f,
          center = Offset(size.width / 2f, size.height * 0.49f),
          style =
            Stroke(
              width = stroke,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * scaleFactor, 6f * scaleFactor)),
            ),
        )
      }
      OrnamentOverlay.FLORAL_ARCH_RULE -> {
        val lineYTop = size.height * 0.32f
        val lineYBot = size.height * 0.72f
        val halfW = size.width * 0.16f
        drawLine(
          color = accentColor.copy(alpha = 0.45f),
          start = Offset(size.width / 2f - halfW, lineYTop),
          end = Offset(size.width / 2f + halfW, lineYTop),
          strokeWidth = stroke,
        )
        drawLine(
          color = accentColor.copy(alpha = 0.45f),
          start = Offset(size.width / 2f - halfW, lineYBot),
          end = Offset(size.width / 2f + halfW, lineYBot),
          strokeWidth = stroke,
        )
      }
    }
  }
}
