package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.EditableTextLayer
import com.example.model.InvitationTemplate
import com.example.model.OrnamentOverlay
import com.example.model.TemplateLanguage
import com.example.model.TextLayerRole
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Renders an [InvitationTemplate] with strictly separate background artwork,
 * vector ornament overlay, and editable [textLayers] in preserved layer order.
 * Supports tap selection, double-tap editing, bounded drag repositioning, and
 * two-finger pinch-to-resize when interactive callbacks are provided.
 */
@Composable
fun InvitationCardCanvas(
  template: InvitationTemplate,
  textLayers: List<EditableTextLayer>,
  language: TemplateLanguage,
  modifier: Modifier = Modifier,
  selectedLayerId: String? = null,
  onLayerClick: ((EditableTextLayer) -> Unit)? = null,
  onLayerDoubleTap: ((EditableTextLayer) -> Unit)? = null,
  onCanvasBackgroundTap: (() -> Unit)? = null,
  onLayerDragStart: ((String) -> Unit)? = null,
  onLayerDragToFraction: ((layerId: String, xFraction: Float, yFraction: Float) -> Unit)? = null,
  onPinchResizeStart: (() -> Unit)? = null,
  onPinchResizeFactor: ((zoomFactor: Float) -> Unit)? = null,
  showManipulationHandles: Boolean = false,
  cornerRadiusDp: Int = 18,
  maxLinesPerLayer: Int = 3,
) {
  val shape = RoundedCornerShape(cornerRadiusDp.dp)
  val density = LocalDensity.current
  val layerSizes = remember(template.id) { mutableStateMapOf<String, IntSize>() }

  Surface(
    shape = shape,
    shadowElevation = 4.dp,
    border = BorderStroke(1.dp, template.accentColor.copy(alpha = 0.25f)),
    modifier = modifier.aspectRatio(3f / 4f),
  ) {
    val latestPinchStart by rememberUpdatedState(onPinchResizeStart)
    val latestPinchFactor by rememberUpdatedState(onPinchResizeFactor)
    val latestBgTap by rememberUpdatedState(onCanvasBackgroundTap)

    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .clip(shape)
          .then(
            if (onCanvasBackgroundTap != null) {
              Modifier.pointerInput("canvas_bg_tap") {
                detectTapGestures(onTap = { latestBgTap?.invoke() })
              }
            } else {
              Modifier
            },
          )
          .then(
            if (onPinchResizeFactor != null) {
              Modifier.pointerInput("canvas_pinch_resize") {
                awaitEachGesture {
                  awaitFirstDown(requireUnconsumed = false)
                  var gestureStarted = false
                  do {
                    val event = awaitPointerEvent()
                    val pressedCount = event.changes.count { it.pressed }
                    if (pressedCount >= 2) {
                      if (!gestureStarted) {
                        gestureStarted = true
                        latestPinchStart?.invoke()
                      }
                      val zoom = event.calculateZoom()
                      if (abs(zoom - 1f) > 0.002f) {
                        latestPinchFactor?.invoke(zoom)
                      }
                      event.changes.forEach { change ->
                        if (change.positionChanged()) change.consume()
                      }
                    }
                  } while (event.changes.any { it.pressed })
                }
              }
            } else {
              Modifier
            },
          )
          .testTag("invitation_canvas_surface"),
    ) {
      val cardWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
      val cardHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
      val edgeMarginPx = with(density) { 12.dp.toPx() }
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

      // 4. Separate Editable Text Layers rendered strictly in preserved list order
      textLayers.forEach { layer ->
        val displayText = layer.textFor(language)
        if (displayText.isNotBlank()) {
          val isSelected = selectedLayerId != null && selectedLayerId == layer.id
          val scaledFontSize = (layer.fontSizeSp * scaleFactor).coerceAtLeast(5.5f).sp
          val scaledLineHeight = (layer.fontSizeSp * 1.28f * scaleFactor).coerceAtLeast(7.5f).sp
          val fontWeight = if (layer.isBold) FontWeight.Bold else FontWeight.Normal
          val fontStyle = if (layer.isItalic) FontStyle.Italic else FontStyle.Normal

          val measuredSize = layerSizes[layer.id]
          val estimatedBoxWidthPx = cardWidthPx * layer.maxWidthFraction
          val estimatedBoxHeightPx = with(density) { scaledLineHeight.toPx() * 1.8f }
          val boxW = (measuredSize?.width?.toFloat() ?: estimatedBoxWidthPx).coerceAtLeast(1f)
          val boxH = (measuredSize?.height?.toFloat() ?: estimatedBoxHeightPx).coerceAtLeast(1f)

          val minLeft = edgeMarginPx
          val maxLeft = (cardWidthPx - boxW - edgeMarginPx).coerceAtLeast(edgeMarginPx)
          val minTop = edgeMarginPx
          val maxTop = (cardHeightPx - boxH - edgeMarginPx).coerceAtLeast(edgeMarginPx)

          val rawLeft = (cardWidthPx * layer.xFraction) - (boxW / 2f)
          val rawTop = (cardHeightPx * layer.yFraction) - (boxH / 2f)
          val clampedLeft = rawLeft.coerceIn(minLeft, maxLeft)
          val clampedTop = rawTop.coerceIn(minTop, maxTop)

          val latestLayer by rememberUpdatedState(layer)
          val latestLayerClick by rememberUpdatedState(onLayerClick)
          val latestLayerDoubleTap by rememberUpdatedState(onLayerDoubleTap)
          val latestDragStart by rememberUpdatedState(onLayerDragStart)
          val latestDragTo by rememberUpdatedState(onLayerDragToFraction)

          val isInteractive = onLayerClick != null || onLayerDragToFraction != null
          val boxTargetWidth =
            if (isInteractive && maxWidth >= 140.dp) {
              (maxWidth * layer.maxWidthFraction).coerceAtLeast(48.dp)
            } else {
              maxWidth * layer.maxWidthFraction
            }
          val roleLabel = stringResource(layer.role.labelRes)

          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.offset {
                  IntOffset(
                    x = clampedLeft.roundToInt(),
                    y = clampedTop.roundToInt(),
                  )
                }
                .onSizeChanged { layerSizes[layer.id] = it }
                .width(boxTargetWidth)
                .heightIn(min = if (isInteractive && maxHeight >= 160.dp) 48.dp else 0.dp)
                .semantics(mergeDescendants = true) {
                  if (isInteractive) {
                    selected = isSelected
                    contentDescription = "$roleLabel: $displayText"
                  }
                }
                .then(
                  if (isSelected) {
                    val accent = template.accentColor
                    Modifier.background(
                        color =
                          if (template.isDarkCanvas) {
                            Color.Black.copy(alpha = 0.28f)
                          } else {
                            Color.White.copy(alpha = 0.58f)
                          },
                        shape = RoundedCornerShape(8.dp),
                      )
                      .border(
                        width = 1.5.dp,
                        color = accent,
                        shape = RoundedCornerShape(8.dp),
                      )
                      .drawWithContent {
                        drawContent()
                        if (showManipulationHandles) {
                          val handleRadius = 4.5.dp.toPx()
                          val innerRadius = 2.5.dp.toPx()
                          val corners =
                            listOf(
                              Offset(0f, 0f),
                              Offset(size.width, 0f),
                              Offset(0f, size.height),
                              Offset(size.width, size.height),
                            )
                          corners.forEach { corner ->
                            drawCircle(
                              color = Color.White,
                              radius = handleRadius,
                              center = corner,
                            )
                            drawCircle(
                              color = accent,
                              radius = innerRadius,
                              center = corner,
                            )
                          }
                        }
                      }
                  } else {
                    Modifier
                  },
                )
                .then(
                  if (onLayerClick != null || onLayerDoubleTap != null) {
                    Modifier.pointerInput("tap_${layer.id}") {
                      detectTapGestures(
                        onTap = { latestLayerClick?.invoke(latestLayer) },
                        onDoubleTap = { latestLayerDoubleTap?.invoke(latestLayer) },
                      )
                    }
                  } else {
                    Modifier
                  },
                )
                .then(
                  if (onLayerDragToFraction != null) {
                    Modifier.pointerInput("drag_${layer.id}", cardWidthPx, cardHeightPx) {
                      awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var dragStarted = false
                        val dragChange =
                          awaitTouchSlopOrCancellation(down.id) { change, over ->
                            if (currentEvent.changes.count { it.pressed } <= 1) {
                              if (!dragStarted) {
                                dragStarted = true
                                latestDragStart?.invoke(latestLayer.id)
                              }
                              change.consume()
                              val currentMeasured = layerSizes[latestLayer.id]
                              val currentW =
                                (currentMeasured?.width?.toFloat() ?: estimatedBoxWidthPx)
                                  .coerceAtLeast(1f)
                              val currentH =
                                (currentMeasured?.height?.toFloat() ?: estimatedBoxHeightPx)
                                  .coerceAtLeast(1f)
                              val minCenterX =
                                ((currentW / 2f + edgeMarginPx) / cardWidthPx).coerceIn(0.08f, 0.5f)
                              val maxCenterX = (1f - minCenterX).coerceAtLeast(minCenterX)
                              val minCenterY =
                                ((currentH / 2f + edgeMarginPx) / cardHeightPx).coerceIn(0.08f, 0.5f)
                              val maxCenterY = (1f - minCenterY).coerceAtLeast(minCenterY)
                              val nextX =
                                (latestLayer.xFraction + (over.x / cardWidthPx))
                                  .coerceIn(minCenterX, maxCenterX)
                              val nextY =
                                (latestLayer.yFraction + (over.y / cardHeightPx))
                                  .coerceIn(minCenterY, maxCenterY)
                              latestDragTo?.invoke(latestLayer.id, nextX, nextY)
                            }
                          }
                        if (dragChange != null) {
                          if (!dragStarted) {
                            dragStarted = true
                            latestDragStart?.invoke(latestLayer.id)
                          }
                          drag(dragChange.id) { change ->
                            if (currentEvent.changes.count { it.pressed } > 1) return@drag
                            val dragDelta = change.position - change.previousPosition
                            change.consume()
                            val currentMeasured = layerSizes[latestLayer.id]
                            val currentW =
                              (currentMeasured?.width?.toFloat() ?: estimatedBoxWidthPx)
                                .coerceAtLeast(1f)
                            val currentH =
                              (currentMeasured?.height?.toFloat() ?: estimatedBoxHeightPx)
                                .coerceAtLeast(1f)
                            val minCenterX =
                              ((currentW / 2f + edgeMarginPx) / cardWidthPx).coerceIn(0.08f, 0.5f)
                            val maxCenterX = (1f - minCenterX).coerceAtLeast(minCenterX)
                            val minCenterY =
                              ((currentH / 2f + edgeMarginPx) / cardHeightPx).coerceIn(0.08f, 0.5f)
                            val maxCenterY = (1f - minCenterY).coerceAtLeast(minCenterY)
                            val nextX =
                              (latestLayer.xFraction + (dragDelta.x / cardWidthPx))
                                .coerceIn(minCenterX, maxCenterX)
                            val nextY =
                              (latestLayer.yFraction + (dragDelta.y / cardHeightPx))
                                .coerceIn(minCenterY, maxCenterY)
                            latestDragTo?.invoke(latestLayer.id, nextX, nextY)
                          }
                        }
                      }
                    }
                  } else {
                    Modifier
                  },
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("canvas_layer_${layer.id}"),
          ) {
            Text(
              text = displayText,
              color = layer.textColor,
              fontSize = scaledFontSize,
              lineHeight = scaledLineHeight,
              fontWeight = fontWeight,
              fontStyle = fontStyle,
              fontFamily = layer.fontStyle.resolveFontFamily(displayText),
              textAlign = layer.textAlign,
              style = TextStyle(fontSynthesis = FontSynthesis.All),
              maxLines = maxLinesPerLayer,
              overflow =
                if (maxLinesPerLayer == Int.MAX_VALUE) TextOverflow.Visible
                else TextOverflow.Ellipsis,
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
