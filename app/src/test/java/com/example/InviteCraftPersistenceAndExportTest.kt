package com.example

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.TemplateRepository
import com.example.data.local.DraftEntity
import com.example.data.local.DraftJsonCodec
import com.example.data.local.InviteCraftDatabase
import com.example.data.local.RoomDraftRepository
import com.example.export.AndroidInvitationMediaExporter
import com.example.export.ExportFileNamer
import com.example.export.ExportFormat
import com.example.export.GalleryExportResult
import com.example.export.InvitationBitmapRenderer
import com.example.export.InvitationMediaExporter
import com.example.export.SharePrepareResult
import com.example.model.EditableTextLayer
import com.example.model.InvitationTemplate
import com.example.model.TemplateFontStyle
import com.example.model.TemplateLanguage
import com.example.model.TextLayerRole
import com.example.ui.studio.EditorStatusFeedback
import com.example.ui.studio.StudioSessionViewModel
import com.example.ui.theme.DeepMaroonInk
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver
import java.io.FileNotFoundException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InviteCraftPersistenceAndExportTest {

  private lateinit var appContext: Application
  private lateinit var database: InviteCraftDatabase
  private lateinit var draftRepository: RoomDraftRepository

  @Before
  fun setUp() {
    appContext = ApplicationProvider.getApplicationContext()
    database =
      Room.inMemoryDatabaseBuilder(appContext, InviteCraftDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    draftRepository = RoomDraftRepository(database.draftDao())
  }

  @After
  fun tearDown() {
    database.close()
  }

  private fun noopExporter(
    exportResult: GalleryExportResult = GalleryExportResult.Failure("Not expected"),
    shareResult: SharePrepareResult = SharePrepareResult.Failure("Not expected"),
  ): InvitationMediaExporter =
    object : InvitationMediaExporter {
      override suspend fun saveToGallery(
        template: InvitationTemplate,
        layers: List<EditableTextLayer>,
        language: TemplateLanguage,
        format: ExportFormat,
      ): GalleryExportResult = exportResult

      override suspend fun prepareShare(
        template: InvitationTemplate,
        layers: List<EditableTextLayer>,
        language: TemplateLanguage,
        format: ExportFormat,
      ): SharePrepareResult = shareResult
    }

  private suspend fun waitUntilCondition(
    timeoutMs: Long = 5_000L,
    condition: () -> Boolean,
  ) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (!condition()) {
      Shadows.shadowOf(appContext.mainLooper).idle()
      if (System.currentTimeMillis() > deadline) {
        break
      }
      delay(20L)
    }
    Shadows.shadowOf(appContext.mainLooper).idle()
  }

  @Test
  fun saveMultipleDraftsAndReloadAfterViewModelRecreationPreservesExactLayers() =
    runBlocking {
      val wedding = TemplateRepository.findById("wedding_royal_darbar")!!
      val birthday = TemplateRepository.findById("birthday_modern_utsav")!!

      val vm1 = StudioSessionViewModel(draftRepository, noopExporter())

      // Draft 1: Hindi wedding with custom layer styles
      vm1.selectTemplate(wedding, TemplateLanguage.HINDI)
      val titleLayerId = vm1.uiState.value.activeLayerId!!
      vm1.updateActiveLayerText("रवि एवं प्रिया")
      vm1.updateActiveLayerFontSize(31f)
      vm1.updateActiveLayerYPosition(0.42f)
      vm1.updateActiveLayerColor(DeepMaroonInk)
      vm1.updateActiveLayerFontStyle(TemplateFontStyle.MODERN_SANS)
      vm1.saveCurrentDesign()
      waitUntilCondition { vm1.uiState.value.savedDesigns.size == 1 }

      // Draft 2: English birthday
      vm1.selectTemplate(birthday, TemplateLanguage.ENGLISH)
      vm1.updateActiveLayerText("Aarav Turns Five!")
      vm1.saveCurrentDesign()
      waitUntilCondition { vm1.uiState.value.savedDesigns.size == 2 }

      assertEquals(2, vm1.uiState.value.savedDesigns.size)

      // Recreate ViewModel reading from the same Room database
      val vm2 = StudioSessionViewModel(draftRepository, noopExporter())
      waitUntilCondition { vm2.uiState.value.savedDesigns.size == 2 }

      val reloaded = vm2.uiState.value.savedDesigns
      assertEquals(2, reloaded.size)
      val reloadedWedding = reloaded.first { it.template.id == wedding.id }
      assertEquals(TemplateLanguage.HINDI, reloadedWedding.language)

      vm2.openSavedDesign(reloadedWedding)
      val restoredTitleLayer = vm2.uiState.value.editorLayers.first { it.id == titleLayerId }
      assertEquals("रवि एवं प्रिया", restoredTitleLayer.textHi)
      assertEquals(31f, restoredTitleLayer.fontSizeSp, 0.01f)
      assertEquals(0.42f, restoredTitleLayer.yFraction, 0.001f)
      assertEquals(DeepMaroonInk, restoredTitleLayer.textColor)
      assertEquals(TemplateFontStyle.MODERN_SANS, restoredTitleLayer.fontStyle)
    }

  @Test
  fun updatingExistingDraftDoesNotCreateDuplicateRecords() =
    runBlocking {
      val template = TemplateRepository.findById("engagement_royal_kundan")!!
      val vm = StudioSessionViewModel(draftRepository, noopExporter())

      vm.selectTemplate(template, TemplateLanguage.ENGLISH)
      vm.updateActiveLayerText("Meera & Kabir Roka")
      vm.saveCurrentDesign()
      waitUntilCondition { vm.uiState.value.savedDesigns.size == 1 }

      assertEquals(1, vm.uiState.value.savedDesigns.size)
      val firstDraftId = vm.uiState.value.savedDesigns.first().design.id

      // Edit the same draft again and re-save
      vm.updateActiveLayerText("Meera & Kabir Ring Ceremony")
      vm.saveCurrentDesign()
      waitUntilCondition {
        vm.uiState.value.savedDesigns.firstOrNull()?.design?.title == "Meera & Kabir Ring Ceremony"
      }

      assertEquals(1, vm.uiState.value.savedDesigns.size)
      assertEquals(firstDraftId, vm.uiState.value.savedDesigns.first().design.id)
      assertEquals(
        "Meera & Kabir Ring Ceremony",
        vm.uiState.value.savedDesigns.first().design.title,
      )
    }

  @Test
  fun missingOrInvalidTemplateRecordIsSafelyIgnored() {
    val invalidEntity =
      DraftEntity(
        id = "orphan-1",
        templateId = "non_existent_template_xyz",
        occasionRouteId = "wedding",
        title = "Orphan Draft",
        languageCode = "en",
        layersJson = "[]",
        createdAtMillis = 1_000L,
        updatedAtMillis = 2_000L,
      )
    assertNull(DraftJsonCodec.toSavedCardOrNull(invalidEntity))
  }

  @Test
  fun exportFormatFilenameAndMimeTypesAreCorrect() {
    val pngName1 =
      ExportFileNamer.buildDisplayName(
        title = "Rohan & Ananya Wedding!",
        format = ExportFormat.PNG,
        timestampMillis = 1_700_000_000_000L,
        uniqueCounter = 1,
      )
    val pngName2 =
      ExportFileNamer.buildDisplayName(
        title = "Rohan & Ananya Wedding!",
        format = ExportFormat.PNG,
        timestampMillis = 1_700_000_000_000L,
        uniqueCounter = 2,
      )
    val jpgName =
      ExportFileNamer.buildDisplayName(
        title = "शुभ विवाह",
        format = ExportFormat.JPG,
        timestampMillis = 1_700_000_000_000L,
        uniqueCounter = 3,
      )

    assertTrue(pngName1.endsWith(".png"))
    assertTrue(pngName1.startsWith("InviteCraft_Rohan_Ananya_Wedding"))
    assertTrue(pngName1 != pngName2)
    assertTrue(jpgName.endsWith(".jpg"))
    assertTrue(jpgName.startsWith("InviteCraft_Invitation_"))
    assertEquals("image/png", ExportFormat.PNG.mimeType)
    assertEquals("image/jpeg", ExportFormat.JPG.mimeType)
  }

  @Test
  fun bitmapRendererProduces3By4PortraitBitmapWithBilingualLayers() =
    runBlocking {
      val template = TemplateRepository.findById("festival_traditional_deepavali")!!
      val renderer = InvitationBitmapRenderer(appContext)
      val hindiLayers =
        template.textLayers.map { layer ->
          if (layer.role == TextLayerRole.TITLE) {
            layer.copy(textHi = "शुभ दीपावली महापर्व")
          } else {
            layer
          }
        }

      val result = renderer.render(template, hindiLayers, TemplateLanguage.HINDI)
      assertTrue(result.isSuccess)
      val bitmap = result.getOrThrow()
      try {
        assertEquals(InvitationBitmapRenderer.EXPORT_WIDTH_PX, bitmap.width)
        assertEquals(InvitationBitmapRenderer.EXPORT_HEIGHT_PX, bitmap.height)
        assertEquals(3, bitmap.width / 400)
        assertEquals(4, bitmap.height / 400)
      } finally {
        bitmap.recycle()
      }
    }

  @Test
  fun mediaStoreFailureCleansUpPendingRowAndShowsErrorInsteadOfSuccess() =
    runBlocking {
      val provider = FailingOpenStreamMediaProvider()
      ShadowContentResolver.registerProviderInternal("media", provider)

      val realExporter = AndroidInvitationMediaExporter(appContext)
      val template = TemplateRepository.findById("wedding_floral_mogra")!!
      val vm = StudioSessionViewModel(draftRepository, realExporter)

      vm.selectTemplate(template, TemplateLanguage.ENGLISH)
      vm.setExportFormat(ExportFormat.JPG)
      assertEquals(ExportFormat.JPG, vm.uiState.value.exportFormat)

      vm.exportToGallery()
      waitUntilCondition { !vm.uiState.value.isExporting && vm.uiState.value.statusFeedback != null }

      assertTrue("Expected MediaStore insert to be attempted", provider.insertCalled)
      assertTrue("Expected pending MediaStore row to be deleted on failure", provider.deleteCalled)
      val feedback = vm.uiState.value.statusFeedback
      assertTrue(
        "Expected Error feedback on MediaStore failure, got $feedback",
        feedback is EditorStatusFeedback.Error,
      )
    }

  @Test
  fun prepareShareProducesFileProviderUriAndValidShareChooserIntent() =
    runBlocking {
      val template = TemplateRepository.findById("anniversary_minimal_aurelia")!!
      val exporter = AndroidInvitationMediaExporter(appContext)
      val shareResult =
        exporter.prepareShare(
          template = template,
          layers = template.textLayers,
          language = TemplateLanguage.ENGLISH,
          format = ExportFormat.PNG,
        )

      assertTrue("Expected share success, got $shareResult", shareResult is SharePrepareResult.Success)
      val success = shareResult as SharePrepareResult.Success
      assertEquals("image/png", success.mimeType)
      assertEquals("content", success.uri.scheme)
      assertEquals("${appContext.packageName}.fileprovider", success.uri.authority)
      assertTrue(success.displayName.endsWith(".png"))

      val chooser =
        AndroidInvitationMediaExporter.buildShareChooserIntent(
          context = appContext,
          result = success,
          occasionName = "Anniversary",
        )
      assertEquals(Intent.ACTION_CHOOSER, chooser.action)
      @Suppress("DEPRECATION")
      val targetIntent = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
      assertNotNull(targetIntent)
      assertEquals(Intent.ACTION_SEND, targetIntent!!.action)
      assertEquals("image/png", targetIntent.type)
      assertTrue(
        (targetIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) ==
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
      @Suppress("DEPRECATION")
      val streamUri = targetIntent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
      assertEquals(success.uri, streamUri)
      assertTrue(
        targetIntent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().isNotBlank(),
      )
    }
}

private class FailingOpenStreamMediaProvider : ContentProvider() {
  var insertCalled = false
  var deleteCalled = false

  override fun onCreate(): Boolean = true

  override fun insert(uri: Uri, values: ContentValues?): Uri {
    insertCalled = true
    return Uri.withAppendedPath(uri, "999")
  }

  override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
    throw FileNotFoundException("Simulated gallery write failure")
  }

  override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
    deleteCalled = true
    return 1
  }

  override fun update(
    uri: Uri,
    values: ContentValues?,
    selection: String?,
    selectionArgs: Array<out String>?,
  ): Int = 1

  override fun query(
    uri: Uri,
    projection: Array<out String>?,
    selection: String?,
    selectionArgs: Array<out String>?,
    sortOrder: String?,
  ): Cursor? = null

  override fun getType(uri: Uri): String = "image/jpeg"
}
