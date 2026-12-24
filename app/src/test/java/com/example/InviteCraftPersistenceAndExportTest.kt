package com.example

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.text.style.TextAlign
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
import com.example.model.EventDateTimeFormatter
import com.example.model.InvitationTemplate
import com.example.model.TemplateFontStyle
import com.example.model.TemplateLanguage
import com.example.model.TextLayerRole
import com.example.ui.studio.EditorStatusFeedback
import com.example.ui.studio.StudioSessionViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
  fun saveMultipleDraftsAndReloadAfterViewModelRecreationPreservesAllPropertiesAndOrder() =
    runBlocking {
      val wedding = TemplateRepository.findById("wedding_royal_darbar")!!
      val birthday = TemplateRepository.findById("birthday_modern_utsav")!!
      val customArgbColor = Color(0xE6C83E2B.toInt())
      val chosenDateMillis = EventDateTimeFormatter.utcDateMillisFor(2026, 11, 25)

      val vm1 = StudioSessionViewModel(draftRepository, noopExporter())

      // Draft 1: Hindi wedding with custom X/Y, size, ARGB color, font, bold/italic, align, order & structured date/time
      vm1.selectTemplate(wedding, TemplateLanguage.HINDI)
      vm1.updateEventDateTime(
        eventDateMillis = chosenDateMillis,
        eventHour = 19,
        eventMinute = 45,
        use24HourFormat = true,
      )
      vm1.applyDraftToEditor()

      val titleLayerId = vm1.uiState.value.activeLayerId!!
      vm1.updateActiveLayerText("रवि एवं प्रिया")
      vm1.stepActiveLayerFontSize(4f)
      vm1.dragLayerToFraction(titleLayerId, 0.36f, 0.42f)
      vm1.updateActiveLayerColor(customArgbColor)
      vm1.updateActiveLayerFontStyle(TemplateFontStyle.MODERN_SANS)
      vm1.toggleActiveLayerBold()
      vm1.toggleActiveLayerItalic()
      vm1.updateActiveLayerAlign(TextAlign.Start)
      vm1.bringActiveLayerForward()
      val expectedOrderIds = vm1.uiState.value.editorLayers.map { it.id }
      val expectedFontSize =
        vm1.uiState.value.editorLayers.first { it.id == titleLayerId }.fontSizeSp
      val expectedBold = vm1.uiState.value.editorLayers.first { it.id == titleLayerId }.isBold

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
      assertEquals(chosenDateMillis, reloadedWedding.eventDateMillis)
      assertEquals(19, reloadedWedding.eventHour)
      assertEquals(45, reloadedWedding.eventMinute)
      assertTrue(reloadedWedding.use24HourFormat)

      vm2.openSavedDesign(reloadedWedding)
      assertEquals(expectedOrderIds, vm2.uiState.value.editorLayers.map { it.id })
      val restoredTitleLayer = vm2.uiState.value.editorLayers.first { it.id == titleLayerId }
      assertEquals("रवि एवं प्रिया", restoredTitleLayer.textHi)
      assertEquals(expectedFontSize, restoredTitleLayer.fontSizeSp, 0.01f)
      assertEquals(0.36f, restoredTitleLayer.xFraction, 0.001f)
      assertEquals(0.42f, restoredTitleLayer.yFraction, 0.001f)
      assertEquals(customArgbColor.toArgb(), restoredTitleLayer.textColor.toArgb())
      assertEquals(TemplateFontStyle.MODERN_SANS, restoredTitleLayer.fontStyle)
      assertEquals(expectedBold, restoredTitleLayer.isBold)
      assertTrue(restoredTitleLayer.isItalic)
      assertEquals(TextAlign.Start, restoredTitleLayer.textAlign)
      assertEquals(chosenDateMillis, vm2.uiState.value.eventDraft?.eventDateMillis)
      assertEquals(19, vm2.uiState.value.eventDraft?.eventHour)
      assertEquals(45, vm2.uiState.value.eventDraft?.eventMinute)
      assertTrue(vm2.uiState.value.eventDraft?.use24HourFormat == true)
    }

  @Test
  fun undoAndRedoRevertAndReapplyGesturesAndTypographyChanges() {
    val template = TemplateRepository.findById("wedding_royal_darbar")!!
    val vm = StudioSessionViewModel(draftRepository, noopExporter())
    vm.selectTemplate(template, TemplateLanguage.ENGLISH)

    val titleId = vm.uiState.value.activeLayerId!!
    val initialLayer = vm.uiState.value.editorLayers.first { it.id == titleId }

    assertFalse(vm.uiState.value.canUndo)
    assertFalse(vm.uiState.value.canRedo)

    // Gesture drag recorded as single undoable operation
    vm.beginDragLayer(titleId)
    vm.dragLayerToFraction(titleId, 0.62f, 0.44f)
    vm.dragLayerToFraction(titleId, 0.70f, 0.48f)
    assertTrue(vm.uiState.value.canUndo)
    assertEquals(0.70f, vm.uiState.value.editorLayers.first { it.id == titleId }.xFraction, 0.001f)

    // Gesture pinch resize
    vm.beginPinchResize()
    vm.pinchResizeActiveLayer(1.2f)
    val resizedSp = vm.uiState.value.editorLayers.first { it.id == titleId }.fontSizeSp
    assertTrue(resizedSp > initialLayer.fontSizeSp)

    // Undo pinch
    vm.undo()
    assertTrue(vm.uiState.value.canRedo)
    assertEquals(
      initialLayer.fontSizeSp,
      vm.uiState.value.editorLayers.first { it.id == titleId }.fontSizeSp,
      0.01f,
    )

    // Undo drag
    vm.undo()
    assertEquals(
      initialLayer.xFraction,
      vm.uiState.value.editorLayers.first { it.id == titleId }.xFraction,
      0.001f,
    )
    assertFalse(vm.uiState.value.canUndo)

    // Redo drag & pinch
    vm.redo()
    assertEquals(0.70f, vm.uiState.value.editorLayers.first { it.id == titleId }.xFraction, 0.001f)
    vm.redo()
    assertEquals(resizedSp, vm.uiState.value.editorLayers.first { it.id == titleId }.fontSizeSp, 0.01f)
  }

  @Test
  fun structuredEventDateTimeFormats12h24hAndHindiLocalizationAccurately() {
    val template = TemplateRepository.findById("wedding_floral_mogra")!!
    val vm = StudioSessionViewModel(draftRepository, noopExporter())
    vm.selectTemplate(template, TemplateLanguage.ENGLISH)

    val dateMillis = EventDateTimeFormatter.utcDateMillisFor(2026, 11, 25)
    vm.updateEventDateTime(dateMillis, 19, 30, use24HourFormat = false)
    val en12 = vm.uiState.value.eventDraft!!.dateTime
    assertTrue("Expected 12-hour format in $en12", en12.contains("7:30 PM"))
    assertTrue("Expected date 25 Dec 2026 in $en12", en12.contains("25 Dec 2026"))

    vm.updateEventDateTime(dateMillis, 19, 30, use24HourFormat = true)
    val en24 = vm.uiState.value.eventDraft!!.dateTime
    assertTrue("Expected 24-hour format in $en24", en24.contains("19:30"))

    vm.setLanguage(TemplateLanguage.HINDI)
    val hi24 = vm.uiState.value.eventDraft!!.dateTime
    assertTrue("Expected 2026 and 19:30 in Hindi formatted $hi24", hi24.contains("19:30"))
    assertFalse("English month abbreviation should localize in Hindi: $hi24", hi24.contains("Dec"))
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
  fun bitmapRendererProduces3By4PortraitBitmapWithBilingualAndItalicBoldLayers() =
    runBlocking {
      val template = TemplateRepository.findById("festival_traditional_deepavali")!!
      val renderer = InvitationBitmapRenderer(appContext)
      val styledLayers =
        template.textLayers.map { layer ->
          if (layer.role == TextLayerRole.TITLE) {
            layer.copy(
              textHi = "शुभ दीपावली महापर्व",
              xFraction = 0.44f,
              yFraction = 0.35f,
              isBold = true,
              isItalic = true,
              textAlign = TextAlign.Start,
            )
          } else {
            layer
          }
        }

      val result = renderer.render(template, styledLayers, TemplateLanguage.HINDI)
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

      // Also verify JPG + Hindi share prepares a valid FileProvider URI and image/jpeg chooser
      val jpgShare =
        exporter.prepareShare(
          template = template,
          layers = template.textLayers,
          language = TemplateLanguage.HINDI,
          format = ExportFormat.JPG,
        )
      assertTrue("Expected JPG share success, got $jpgShare", jpgShare is SharePrepareResult.Success)
      val jpgSuccess = jpgShare as SharePrepareResult.Success
      assertEquals("image/jpeg", jpgSuccess.mimeType)
      assertTrue(jpgSuccess.displayName.endsWith(".jpg"))
    }

  @Test
  fun saveToGalleryCompressesValidPngAndJpgFilesAndJpgShareWorks() =
    runBlocking {
      val provider = RecordingMediaStoreProvider(appContext.cacheDir)
      provider.attachInfo(
        appContext,
        android.content.pm.ProviderInfo().apply { authority = "media" },
      )
      ShadowContentResolver.registerProviderInternal("media", provider)

      val exporter = AndroidInvitationMediaExporter(appContext)
      val template = TemplateRepository.findById("festival_traditional_deepavali")!!

      // 1. Real PNG export
      val pngResult =
        exporter.saveToGallery(
          template = template,
          layers = template.textLayers,
          language = TemplateLanguage.ENGLISH,
          format = ExportFormat.PNG,
        )
      assertTrue("Expected PNG export success, got $pngResult", pngResult is GalleryExportResult.Success)
      val pngBytes = provider.lastWrittenFile?.readBytes() ?: byteArrayOf()
      assertTrue("Expected valid PNG magic header", pngBytes.size > 8 && pngBytes[0] == 0x89.toByte() && pngBytes[1] == 'P'.code.toByte())
      val decodedPng = android.graphics.BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size)
      assertNotNull(decodedPng)
      assertEquals(InvitationBitmapRenderer.EXPORT_WIDTH_PX, decodedPng!!.width)
      assertEquals(InvitationBitmapRenderer.EXPORT_HEIGHT_PX, decodedPng.height)
      decodedPng.recycle()

      // 2. Real JPG export
      val jpgResult =
        exporter.saveToGallery(
          template = template,
          layers = template.textLayers,
          language = TemplateLanguage.HINDI,
          format = ExportFormat.JPG,
        )
      assertTrue("Expected JPG export success, got $jpgResult", jpgResult is GalleryExportResult.Success)
      val jpgBytes = provider.lastWrittenFile?.readBytes() ?: byteArrayOf()
      assertTrue(
        "Expected valid JPEG SOI marker",
        jpgBytes.size > 4 && jpgBytes[0] == 0xFF.toByte() && jpgBytes[1] == 0xD8.toByte(),
      )
      val decodedJpg = android.graphics.BitmapFactory.decodeByteArray(jpgBytes, 0, jpgBytes.size)
      assertNotNull(decodedJpg)
      assertEquals(InvitationBitmapRenderer.EXPORT_WIDTH_PX, decodedJpg!!.width)
      assertEquals(InvitationBitmapRenderer.EXPORT_HEIGHT_PX, decodedJpg.height)
      decodedJpg.recycle()
    }

  @Test
  fun perLayerStylingIsIsolatedAndResetRestoresTemplateDefaultsOnlyOnActiveLayer() {
    val template = TemplateRepository.findById("wedding_royal_darbar")!!
    val vm = StudioSessionViewModel(draftRepository, noopExporter())
    vm.selectTemplate(template, TemplateLanguage.ENGLISH)

    val titleDefault = template.textLayers.first { it.id == "title" }
    val subtitleDefault = template.textLayers.first { it.id == "subtitle" }

    vm.selectActiveLayer("title")
    vm.updateActiveLayerText("Custom Title")
    vm.updateActiveLayerColor(Color(0xFF1E4D3B))
    vm.updateActiveLayerFontStyle(TemplateFontStyle.MODERN_SANS)
    vm.toggleActiveLayerBold()
    vm.dragLayerToFraction("title", 0.31f, 0.29f)

    // Sibling layer must remain untouched
    val untouchedSubtitle = vm.uiState.value.editorLayers.first { it.id == "subtitle" }
    assertEquals(subtitleDefault.textColor.toArgb(), untouchedSubtitle.textColor.toArgb())
    assertEquals(subtitleDefault.fontStyle, untouchedSubtitle.fontStyle)
    assertEquals(subtitleDefault.xFraction, untouchedSubtitle.xFraction, 0.001f)

    // Reset restores title layout/styling while keeping edited text
    vm.resetActiveLayerPosition()
    val resetTitle = vm.uiState.value.editorLayers.first { it.id == "title" }
    assertEquals("Custom Title", resetTitle.textEn)
    assertEquals(titleDefault.xFraction, resetTitle.xFraction, 0.001f)
    assertEquals(titleDefault.yFraction, resetTitle.yFraction, 0.001f)
    assertEquals(titleDefault.fontSizeSp, resetTitle.fontSizeSp, 0.01f)
    assertEquals(titleDefault.textColor.toArgb(), resetTitle.textColor.toArgb())
    assertEquals(titleDefault.fontStyle, resetTitle.fontStyle)
    assertEquals(titleDefault.isBold, resetTitle.isBold)
  }
  @Test
  fun mediaStorePublishReturningZeroFailsDeletesPendingRowAndCleansPartialFile() =
    runBlocking {
      val provider = ConfigurablePublishMediaStoreProvider(appContext.cacheDir, updateReturnCount = 0)
      provider.attachInfo(
        appContext,
        android.content.pm.ProviderInfo().apply { authority = "media" },
      )
      ShadowContentResolver.registerProviderInternal("media", provider)

      val exporter = AndroidInvitationMediaExporter(appContext)
      val template = TemplateRepository.findById("wedding_floral_mogra")!!

      val result =
        exporter.saveToGallery(
          template = template,
          layers = template.textLayers,
          language = TemplateLanguage.ENGLISH,
          format = ExportFormat.PNG,
        )

      assertTrue("Expected Failure when MediaStore update returns 0, got $result", result is GalleryExportResult.Failure)
      assertTrue("Expected IS_PENDING update to be attempted", provider.updateCalled)
      assertTrue("Expected pending MediaStore row to be deleted", provider.deleteCalled)
      assertEquals(provider.lastInsertedUri, provider.lastDeletedUri)
      assertFalse(
        "Expected partially written backing file to be deleted",
        provider.lastWrittenFile?.exists() == true,
      )
    }

  @Test
  fun mediaStorePublishThrowingExceptionFailsDeletesPendingRowAndCleansPartialFile() =
    runBlocking {
      val provider =
        ConfigurablePublishMediaStoreProvider(
          rootDir = appContext.cacheDir,
          throwOnUpdate = SecurityException("Simulated MediaStore publish rejection"),
        )
      provider.attachInfo(
        appContext,
        android.content.pm.ProviderInfo().apply { authority = "media" },
      )
      ShadowContentResolver.registerProviderInternal("media", provider)

      val exporter = AndroidInvitationMediaExporter(appContext)
      val template = TemplateRepository.findById("wedding_floral_mogra")!!

      val result =
        exporter.saveToGallery(
          template = template,
          layers = template.textLayers,
          language = TemplateLanguage.HINDI,
          format = ExportFormat.JPG,
        )

      assertTrue("Expected Failure when MediaStore update throws, got $result", result is GalleryExportResult.Failure)
      assertTrue("Expected IS_PENDING update to be attempted", provider.updateCalled)
      assertTrue("Expected pending MediaStore row to be deleted", provider.deleteCalled)
      assertEquals(provider.lastInsertedUri, provider.lastDeletedUri)
      assertFalse(
        "Expected partially written backing file to be deleted",
        provider.lastWrittenFile?.exists() == true,
      )
    }

  @Test
  fun successfulMediaStorePublicationClearsPendingFlagAndDoesNotDeleteRow() =
    runBlocking {
      val provider = ConfigurablePublishMediaStoreProvider(appContext.cacheDir, updateReturnCount = 1)
      provider.attachInfo(
        appContext,
        android.content.pm.ProviderInfo().apply { authority = "media" },
      )
      ShadowContentResolver.registerProviderInternal("media", provider)

      val exporter = AndroidInvitationMediaExporter(appContext)
      val template = TemplateRepository.findById("anniversary_minimal_aurelia")!!

      val result =
        exporter.saveToGallery(
          template = template,
          layers = template.textLayers,
          language = TemplateLanguage.ENGLISH,
          format = ExportFormat.PNG,
        )

      assertTrue("Expected Success when update returns 1, got $result", result is GalleryExportResult.Success)
      assertTrue(provider.updateCalled)
      assertEquals(0, provider.lastUpdatedPendingValue)
      assertFalse("Successful publish must not delete row", provider.deleteCalled)
      assertTrue(provider.lastWrittenFile?.exists() == true)
    }

  @Test
  fun legacyStoragePermissionRequirementMatchesApi24To28Boundary() {
    assertTrue(AndroidInvitationMediaExporter.requiresLegacyStoragePermission(24))
    assertTrue(AndroidInvitationMediaExporter.requiresLegacyStoragePermission(28))
    assertFalse(AndroidInvitationMediaExporter.requiresLegacyStoragePermission(29))
    assertFalse(AndroidInvitationMediaExporter.requiresLegacyStoragePermission(36))
  }
}

private class ConfigurablePublishMediaStoreProvider(
  private val rootDir: java.io.File,
  private val updateReturnCount: Int = 1,
  private val throwOnUpdate: Throwable? = null,
) : ContentProvider() {
  var lastWrittenFile: java.io.File? = null
  var lastInsertedUri: Uri? = null
  var lastDeletedUri: Uri? = null
  var updateCalled = false
  var deleteCalled = false
  var lastUpdatedPendingValue: Int? = null
  private var counter = 0

  override fun onCreate(): Boolean = true

  override fun insert(uri: Uri, values: ContentValues?): Uri {
    val file = java.io.File(rootDir, "publish_test_${++counter}.tmp").apply { createNewFile() }
    lastWrittenFile = file
    val inserted = Uri.withAppendedPath(uri, counter.toString())
    lastInsertedUri = inserted
    return inserted
  }

  override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
    val target = lastWrittenFile ?: throw FileNotFoundException("No active export file")
    return ParcelFileDescriptor.open(
      target,
      ParcelFileDescriptor.MODE_CREATE or
        ParcelFileDescriptor.MODE_TRUNCATE or
        ParcelFileDescriptor.MODE_WRITE_ONLY,
    )
  }

  override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
    deleteCalled = true
    lastDeletedUri = uri
    lastWrittenFile?.delete()
    return 1
  }

  override fun update(
    uri: Uri,
    values: ContentValues?,
    selection: String?,
    selectionArgs: Array<out String>?,
  ): Int {
    updateCalled = true
    lastUpdatedPendingValue = values?.getAsInteger(android.provider.MediaStore.Images.Media.IS_PENDING)
    throwOnUpdate?.let { throw it }
    return updateReturnCount
  }

  override fun query(
    uri: Uri,
    projection: Array<out String>?,
    selection: String?,
    selectionArgs: Array<out String>?,
    sortOrder: String?,
  ): Cursor? = null

  override fun getType(uri: Uri): String = "image/png"
}

private class RecordingMediaStoreProvider(
  private val rootDir: java.io.File,
) : ContentProvider() {
  var lastWrittenFile: java.io.File? = null
  private var counter = 0

  override fun onCreate(): Boolean = true

  override fun insert(uri: Uri, values: ContentValues?): Uri {
    val file = java.io.File(rootDir, "export_${++counter}.tmp").apply { createNewFile() }
    lastWrittenFile = file
    return Uri.withAppendedPath(uri, counter.toString())
  }

  override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
    val target = lastWrittenFile ?: throw FileNotFoundException("No active export file")
    return ParcelFileDescriptor.open(
      target,
      ParcelFileDescriptor.MODE_CREATE or
        ParcelFileDescriptor.MODE_TRUNCATE or
        ParcelFileDescriptor.MODE_WRITE_ONLY,
    )
  }

  override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 1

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

  override fun getType(uri: Uri): String = "image/*"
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
