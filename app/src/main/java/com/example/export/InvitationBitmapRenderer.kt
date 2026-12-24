package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.EditableTextLayer
import com.example.model.InvitationTemplate
import com.example.model.OrnamentOverlay
import com.example.model.TemplateFontStyle
import com.example.model.TemplateLanguage
import com.example.model.TextLayerRole
import com.example.ui.theme.containsDevanagari
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Renders an [InvitationTemplate] and its editable [EditableTextLayer] list onto
 * a high-resolution 3:4 portrait [Bitmap] off the main thread, preserving layer order,
 * position, font family, bold/italic styles, alignment, and exact ARGB ink color.
 */
class InvitationBitmapRenderer(
  private val context: Context,
) {
  companion object {
    const val EXPORT_WIDTH_PX = 1200
    const val EXPORT_HEIGHT_PX = 1600
    private const val REFERENCE_CARD_DP = 320f
  }

  suspend fun render(
    template: InvitationTemplate,
    layers: List<EditableTextLayer>,
    language: TemplateLanguage,
  ): Result<Bitmap> =
    withContext(Dispatchers.Default) {
      try {
        require(layers.isNotEmpty() || template.textLayers.isNotEmpty()) {
          "Template has no renderable content."
        }
        val bitmap =
          Bitmap.createBitmap(EXPORT_WIDTH_PX, EXPORT_HEIGHT_PX, Bitmap.Config.ARGB_8888)
        try {
          val canvas = Canvas(bitmap)
          val pxPerRefDp = EXPORT_WIDTH_PX / REFERENCE_CARD_DP

          // 1. Background Artwork Layer (center-cropped to preserve 3:4 aspect ratio)
          drawBackgroundArtwork(canvas, template.backgroundRes)

          // 2. Optional Studio Tint & Readability Veil
          if (template.backgroundTint != Color.Transparent) {
            canvas.drawColor(template.backgroundTint.toArgb())
          }
          if (template.scrimColor != Color.Transparent) {
            canvas.drawColor(template.scrimColor.toArgb())
          }

          // 3. Vector Ornament Overlay Layer
          drawOrnaments(
            canvas = canvas,
            ornament = template.ornamentOverlay,
            accentColor = template.accentColor.toArgb(),
            pxPerRefDp = pxPerRefDp,
          )

          // 4. Separate Editable Text Layers (rendered in exact layer order)
          val activeLayers = layers.ifEmpty { template.textLayers }
          activeLayers.forEach { layer ->
            val text = layer.textFor(language)
            if (text.isNotBlank()) {
              drawTextLayer(
                canvas = canvas,
                layer = layer,
                text = text,
                pxPerRefDp = pxPerRefDp,
              )
            }
          }

          Result.success(bitmap)
        } catch (t: Throwable) {
          bitmap.recycle()
          if (t is kotlinx.coroutines.CancellationException) throw t
          Result.failure(t)
        }
      } catch (t: Throwable) {
        if (t is kotlinx.coroutines.CancellationException) throw t
        Result.failure(t)
      }
    }

  private fun drawBackgroundArtwork(canvas: Canvas, resId: Int) {
    val decoded = BitmapFactory.decodeResource(context.resources, resId)
    if (decoded != null) {
      try {
        val srcRect = centerCropRect(decoded.width, decoded.height, EXPORT_WIDTH_PX, EXPORT_HEIGHT_PX)
        val dstRect = Rect(0, 0, EXPORT_WIDTH_PX, EXPORT_HEIGHT_PX)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(decoded, srcRect, dstRect, paint)
      } finally {
        decoded.recycle()
      }
      return
    }

    val drawable =
      ContextCompat.getDrawable(context, resId)
        ?: error("Background resource $resId could not be loaded.")
    drawable.setBounds(0, 0, EXPORT_WIDTH_PX, EXPORT_HEIGHT_PX)
    drawable.draw(canvas)
  }

  private fun centerCropRect(srcW: Int, srcH: Int, dstW: Int, dstH: Int): Rect {
    if (srcW <= 0 || srcH <= 0) return Rect(0, 0, dstW, dstH)
    val srcRatio = srcW.toFloat() / srcH.toFloat()
    val dstRatio = dstW.toFloat() / dstH.toFloat()
    return if (srcRatio > dstRatio) {
      val cropW = (srcH * dstRatio).roundToInt().coerceIn(1, srcW)
      val left = (srcW - cropW) / 2
      Rect(left, 0, left + cropW, srcH)
    } else {
      val cropH = (srcW / dstRatio).roundToInt().coerceIn(1, srcH)
      val top = (srcH - cropH) / 2
      Rect(0, top, srcW, top + cropH)
    }
  }

  private fun drawOrnaments(
    canvas: Canvas,
    ornament: OrnamentOverlay,
    accentColor: Int,
    pxPerRefDp: Float,
  ) {
    if (ornament == OrnamentOverlay.NONE) return
    val w = EXPORT_WIDTH_PX.toFloat()
    val h = EXPORT_HEIGHT_PX.toFloat()
    val strokeWidth = (1.1f * pxPerRefDp).coerceAtLeast(2f)

    fun strokePaint(alpha: Float): Paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        this.strokeWidth = strokeWidth
        color = applyAlpha(accentColor, alpha)
      }

    when (ornament) {
      OrnamentOverlay.NONE -> Unit
      OrnamentOverlay.ROYAL_DOUBLE_BORDER -> {
        val inset = 14f * pxPerRefDp
        val innerInset = 20f * pxPerRefDp
        canvas.drawRoundRect(
          RectF(inset, inset, w - inset, h - inset),
          12f * pxPerRefDp,
          12f * pxPerRefDp,
          strokePaint(0.55f),
        )
        canvas.drawRoundRect(
          RectF(innerInset, innerInset, w - innerInset, h - innerInset),
          8f * pxPerRefDp,
          8f * pxPerRefDp,
          strokePaint(0.30f).apply { this.strokeWidth = strokeWidth * 0.8f },
        )
      }
      OrnamentOverlay.MINIMAL_HAIRLINE -> {
        val mInset = 18f * pxPerRefDp
        canvas.drawRect(
          RectF(mInset, mInset, w - mInset, h - mInset),
          strokePaint(0.35f),
        )
      }
      OrnamentOverlay.GOLD_CORNER_LOTUS -> {
        val r = 10f * pxPerRefDp
        val cornerOffset = 22f * pxPerRefDp
        val ringPaint = strokePaint(0.45f)
        val dotPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = applyAlpha(accentColor, 0.65f)
          }
        listOf(
          cornerOffset to cornerOffset,
          (w - cornerOffset) to cornerOffset,
          cornerOffset to (h - cornerOffset),
          (w - cornerOffset) to (h - cornerOffset),
        ).forEach { (cx, cy) ->
          canvas.drawCircle(cx, cy, r, ringPaint)
          canvas.drawCircle(cx, cy, r * 0.35f, dotPaint)
        }
      }
      OrnamentOverlay.FESTIVE_MANDALA_RING -> {
        val dash = 8f * pxPerRefDp
        val gap = 6f * pxPerRefDp
        val paint =
          strokePaint(0.22f).apply {
            pathEffect = DashPathEffect(floatArrayOf(dash, gap), 0f)
          }
        canvas.drawCircle(w / 2f, h * 0.49f, min(w, h) * 0.34f, paint)
      }
      OrnamentOverlay.FLORAL_ARCH_RULE -> {
        val paint = strokePaint(0.45f)
        val lineYTop = h * 0.32f
        val lineYBot = h * 0.72f
        val halfW = w * 0.16f
        canvas.drawLine(w / 2f - halfW, lineYTop, w / 2f + halfW, lineYTop, paint)
        canvas.drawLine(w / 2f - halfW, lineYBot, w / 2f + halfW, lineYBot, paint)
      }
    }
  }

  private fun drawTextLayer(
    canvas: Canvas,
    layer: EditableTextLayer,
    text: String,
    pxPerRefDp: Float,
  ) {
    val textSizePx = (layer.fontSizeSp * pxPerRefDp).coerceAtLeast(18f)
    val resolvedTypeface = resolveTypeface(layer.fontStyle, layer.isBold, layer.isItalic, text)

    val textPaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        color = layer.textColor.toArgb()
        textSize = textSizePx
        typeface = resolvedTypeface
        if (layer.isBold && !resolvedTypeface.isBold) {
          isFakeBoldText = true
        }
        if (layer.isItalic && !resolvedTypeface.isItalic) {
          textSkewX = -0.22f
        }
        if (layer.role == TextLayerRole.EYEBROW) {
          letterSpacing = 0.08f
        }
      }

    val maxBoxWidthPx =
      (EXPORT_WIDTH_PX * layer.maxWidthFraction).roundToInt().coerceIn(200, EXPORT_WIDTH_PX - 64)
    val alignment =
      when (layer.textAlign) {
        TextAlign.Start,
        TextAlign.Left -> Layout.Alignment.ALIGN_NORMAL
        TextAlign.End,
        TextAlign.Right -> Layout.Alignment.ALIGN_OPPOSITE
        else -> Layout.Alignment.ALIGN_CENTER
      }

    val staticLayout =
      StaticLayout.Builder.obtain(text, 0, text.length, textPaint, maxBoxWidthPx)
        .setAlignment(alignment)
        .setLineSpacing(0f, 1.24f)
        .setIncludePad(false)
        .build()

    val safeMargin = 32f
    val boxLeft = (EXPORT_WIDTH_PX * layer.xFraction) - (maxBoxWidthPx / 2f)
    val maxLeft = (EXPORT_WIDTH_PX - maxBoxWidthPx - safeMargin).coerceAtLeast(safeMargin)
    val clampedLeft = boxLeft.coerceIn(safeMargin, maxLeft)
    val targetTop = (EXPORT_HEIGHT_PX * layer.yFraction) - (staticLayout.height / 2f)
    val maxTop = (EXPORT_HEIGHT_PX - staticLayout.height - safeMargin).coerceAtLeast(safeMargin)
    val clampedTop = targetTop.coerceIn(safeMargin, maxTop)

    canvas.save()
    canvas.translate(clampedLeft, clampedTop)
    staticLayout.draw(canvas)
    canvas.restore()
  }

  private fun resolveTypeface(
    fontStyle: TemplateFontStyle,
    isBold: Boolean,
    isItalic: Boolean,
    text: String,
  ): Typeface {
    val hasDevanagari = containsDevanagari(text)
    val fontRes =
      when (fontStyle) {
        TemplateFontStyle.EDITORIAL_SERIF ->
          if (hasDevanagari) R.font.noto_serif_devanagari else R.font.cormorant_garamond
        TemplateFontStyle.DEVANAGARI_SERIF -> R.font.noto_serif_devanagari
        TemplateFontStyle.MODERN_SANS ->
          if (hasDevanagari) R.font.noto_sans_devanagari else R.font.plus_jakarta_sans
      }
    val base =
      runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull()
        ?: when (fontStyle) {
          TemplateFontStyle.EDITORIAL_SERIF,
          TemplateFontStyle.DEVANAGARI_SERIF -> Typeface.SERIF
          TemplateFontStyle.MODERN_SANS -> Typeface.SANS_SERIF
        }

    val styleFlag =
      when {
        isBold && isItalic -> Typeface.BOLD_ITALIC
        isBold -> Typeface.BOLD
        isItalic -> Typeface.ITALIC
        else -> Typeface.NORMAL
      }
    return Typeface.create(base, styleFlag)
  }

  private fun applyAlpha(argb: Int, alpha: Float): Int {
    val a = ((android.graphics.Color.alpha(argb) * alpha).roundToInt()).coerceIn(0, 255)
    return android.graphics.Color.argb(
      a,
      android.graphics.Color.red(argb),
      android.graphics.Color.green(argb),
      android.graphics.Color.blue(argb),
    )
  }
}
