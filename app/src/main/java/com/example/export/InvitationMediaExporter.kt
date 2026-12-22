package com.example.export

import android.content.ClipData
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.EditableTextLayer
import com.example.model.InvitationTemplate
import com.example.model.TemplateLanguage
import com.example.model.TextLayerRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicInteger

interface InvitationMediaExporter {
  suspend fun saveToGallery(
    template: InvitationTemplate,
    layers: List<EditableTextLayer>,
    language: TemplateLanguage,
    format: ExportFormat,
  ): GalleryExportResult

  suspend fun prepareShare(
    template: InvitationTemplate,
    layers: List<EditableTextLayer>,
    language: TemplateLanguage,
    format: ExportFormat,
  ): SharePrepareResult
}

class AndroidInvitationMediaExporter(
  private val context: Context,
  private val renderer: InvitationBitmapRenderer = InvitationBitmapRenderer(context),
) : InvitationMediaExporter {

  private val exportCounter = AtomicInteger(0)

  override suspend fun saveToGallery(
    template: InvitationTemplate,
    layers: List<EditableTextLayer>,
    language: TemplateLanguage,
    format: ExportFormat,
  ): GalleryExportResult {
    val title = resolveTitle(template, layers, language)
    val bitmapResult = renderer.render(template, layers, language)
    val bitmap =
      bitmapResult.getOrElse { error ->
        return GalleryExportResult.Failure(
          error.message ?: context.getString(R.string.editor_export_failed),
        )
      }

    return withContext(Dispatchers.IO) {
      try {
        val displayName =
          ExportFileNamer.buildDisplayName(
            title = title,
            format = format,
            uniqueCounter = exportCounter.incrementAndGet(),
          )
        writeBitmapToMediaStore(
          contentResolver = context.contentResolver,
          bitmap = bitmap,
          displayName = displayName,
          format = format,
        )
      } finally {
        bitmap.recycle()
      }
    }
  }

  override suspend fun prepareShare(
    template: InvitationTemplate,
    layers: List<EditableTextLayer>,
    language: TemplateLanguage,
    format: ExportFormat,
  ): SharePrepareResult {
    val title = resolveTitle(template, layers, language)
    val bitmapResult = renderer.render(template, layers, language)
    val bitmap =
      bitmapResult.getOrElse { error ->
        return SharePrepareResult.Failure(
          error.message ?: context.getString(R.string.editor_share_failed),
        )
      }

    return withContext(Dispatchers.IO) {
      try {
        val shareDir = File(context.cacheDir, "shared_invites").apply { mkdirs() }
        // Keep cache tidy by removing stale temp share files older than 1 hour
        val cutoff = System.currentTimeMillis() - 3_600_000L
        shareDir.listFiles()?.forEach { file ->
          if (file.lastModified() < cutoff) file.delete()
        }

        val displayName =
          ExportFileNamer.buildDisplayName(
            title = title,
            format = format,
            uniqueCounter = exportCounter.incrementAndGet(),
          )
        val outFile = File(shareDir, displayName)
        FileOutputStream(outFile).use { stream ->
          val compressed = bitmap.compress(format.compressFormat, format.quality, stream)
          if (!compressed) {
            outFile.delete()
            return@withContext SharePrepareResult.Failure(
              context.getString(R.string.editor_share_failed),
            )
          }
          stream.flush()
        }

        val uri =
          FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile,
          )
        SharePrepareResult.Success(
          uri = uri,
          displayName = displayName,
          mimeType = format.mimeType,
          invitationTitle = title,
        )
      } catch (t: Throwable) {
        SharePrepareResult.Failure(
          t.message ?: context.getString(R.string.editor_share_failed),
        )
      } finally {
        bitmap.recycle()
      }
    }
  }

  private fun writeBitmapToMediaStore(
    contentResolver: ContentResolver,
    bitmap: Bitmap,
    displayName: String,
    format: ExportFormat,
  ): GalleryExportResult {
    val isQOrHigher = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    val values =
      ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
        if (isQOrHigher) {
          put(
            MediaStore.Images.Media.RELATIVE_PATH,
            "${Environment.DIRECTORY_PICTURES}/InviteCraft",
          )
          put(MediaStore.Images.Media.IS_PENDING, 1)
        }
      }

    var insertedUri: Uri? = null
    return try {
      insertedUri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
      val uri =
        insertedUri
          ?: return GalleryExportResult.Failure(context.getString(R.string.editor_export_failed))

      val stream: OutputStream =
        contentResolver.openOutputStream(uri)
          ?: run {
            runCatching { contentResolver.delete(uri, null, null) }
            return GalleryExportResult.Failure(context.getString(R.string.editor_export_failed))
          }

      val compressed =
        stream.use { out ->
          val ok = bitmap.compress(format.compressFormat, format.quality, out)
          out.flush()
          ok
        }

      if (!compressed) {
        runCatching { contentResolver.delete(uri, null, null) }
        return GalleryExportResult.Failure(context.getString(R.string.editor_export_failed))
      }

      if (isQOrHigher) {
        val publishValues = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
        contentResolver.update(uri, publishValues, null, null)
      }

      GalleryExportResult.Success(uri = uri, displayName = displayName, format = format)
    } catch (t: Throwable) {
      insertedUri?.let { uri -> runCatching { contentResolver.delete(uri, null, null) } }
      GalleryExportResult.Failure(t.message ?: context.getString(R.string.editor_export_failed))
    }
  }

  private fun resolveTitle(
    template: InvitationTemplate,
    layers: List<EditableTextLayer>,
    language: TemplateLanguage,
  ): String =
    layers
      .firstOrNull { it.role == TextLayerRole.TITLE }
      ?.textFor(language)
      ?.takeIf { it.isNotBlank() }
      ?: template.name

  companion object {
    fun buildShareChooserIntent(
      context: Context,
      result: SharePrepareResult.Success,
      occasionName: String,
    ): Intent {
      val subject = context.getString(R.string.share_invitation_subject, result.invitationTitle)
      val body = context.getString(R.string.share_invitation_text, occasionName)
      val sendIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = result.mimeType
          putExtra(Intent.EXTRA_STREAM, result.uri)
          putExtra(Intent.EXTRA_SUBJECT, subject)
          putExtra(Intent.EXTRA_TEXT, body)
          clipData = ClipData.newRawUri(result.invitationTitle, result.uri)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      return Intent.createChooser(sendIntent, context.getString(R.string.share_chooser_title))
    }
  }
}
