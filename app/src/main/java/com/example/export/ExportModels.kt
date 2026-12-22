package com.example.export

import android.graphics.Bitmap
import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(
  val extension: String,
  val mimeType: String,
  val compressFormat: Bitmap.CompressFormat,
  val quality: Int,
) {
  PNG(
    extension = "png",
    mimeType = "image/png",
    compressFormat = Bitmap.CompressFormat.PNG,
    quality = 100,
  ),
  JPG(
    extension = "jpg",
    mimeType = "image/jpeg",
    compressFormat = Bitmap.CompressFormat.JPEG,
    quality = 95,
  ),
}

object ExportFileNamer {
  fun buildDisplayName(
    title: String,
    format: ExportFormat,
    timestampMillis: Long = System.currentTimeMillis(),
    uniqueCounter: Int = 0,
  ): String {
    val slug =
      title
        .trim()
        .replace(Regex("[^A-Za-z0-9]+"), "_")
        .trim('_')
        .take(28)
        .ifBlank { "Invitation" }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestampMillis))
    val suffix = if (uniqueCounter > 0) "_$uniqueCounter" else ""
    return "InviteCraft_${slug}_${stamp}${suffix}.${format.extension}"
  }
}

sealed interface GalleryExportResult {
  data class Success(
    val uri: Uri,
    val displayName: String,
    val format: ExportFormat,
  ) : GalleryExportResult

  data class Failure(val message: String) : GalleryExportResult
}

sealed interface SharePrepareResult {
  data class Success(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val invitationTitle: String,
  ) : SharePrepareResult

  data class Failure(val message: String) : SharePrepareResult
}
