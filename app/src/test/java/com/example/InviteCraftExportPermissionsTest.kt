package com.example

import android.Manifest
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.PackageManager
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.TemplateRepository
import com.example.data.local.InviteCraftDatabase
import com.example.data.local.RoomDraftRepository
import com.example.export.AndroidInvitationMediaExporter
import com.example.export.ExportFormat
import com.example.export.GalleryExportResult
import com.example.export.InvitationMediaExporter
import com.example.export.SharePrepareResult
import com.example.model.EditableTextLayer
import com.example.model.InvitationTemplate
import com.example.model.TemplateLanguage
import com.example.ui.InviteCraftApp
import com.example.ui.studio.EditorStatusFeedback
import com.example.ui.studio.StudioSessionViewModel
import com.example.ui.theme.InviteCraftTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileNotFoundException
import java.util.concurrent.Executor

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w411dp-h891dp-xxhdpi")
class InviteCraftLegacyApiExportPermissionTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private lateinit var appContext: Application
  private lateinit var database: InviteCraftDatabase
  private lateinit var draftRepository: RoomDraftRepository

  @Before
  fun setUp() {
    appContext = ApplicationProvider.getApplicationContext()
    val directExecutor = Executor { runnable -> runnable.run() }
    database =
      Room.inMemoryDatabaseBuilder(appContext, InviteCraftDatabase::class.java)
        .allowMainThreadQueries()
        .setQueryExecutor(directExecutor)
        .setTransactionExecutor(directExecutor)
        .build()
    draftRepository = RoomDraftRepository(database.draftDao())
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun api28RequestsWriteExternalStorageAndExportsWhenUserGrantsPermission() {
    Shadows.shadowOf(appContext).denyPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    val exportFormats = mutableListOf<ExportFormat>()
    val recordingExporter =
      object : InvitationMediaExporter {
        override suspend fun saveToGallery(
          template: InvitationTemplate,
          layers: List<EditableTextLayer>,
          language: TemplateLanguage,
          format: ExportFormat,
        ): GalleryExportResult {
          exportFormats += format
          return GalleryExportResult.Success(
            uri = Uri.parse("content://media/external/images/media/101"),
            displayName = "InviteCraft_Api28.png",
            format = format,
          )
        }

        override suspend fun prepareShare(
          template: InvitationTemplate,
          layers: List<EditableTextLayer>,
          language: TemplateLanguage,
          format: ExportFormat,
        ): SharePrepareResult = SharePrepareResult.Failure("Not used")
      }

    val vm = StudioSessionViewModel(draftRepository = draftRepository, mediaExporter = recordingExporter)
    composeTestRule.setContent {
      InviteCraftTheme {
        InviteCraftApp(studioViewModel = vm)
      }
    }
    navigateToEditor()

    // Tap Export Image on API 28 without permission -> must launch WRITE_EXTERNAL_STORAGE request
    composeTestRule.onNodeWithTag("export_image_button").performClick()
    composeTestRule.waitForIdle()

    val request = Shadows.shadowOf(composeTestRule.activity).lastRequestedPermission
    assertNotNull("Expected runtime WRITE_EXTERNAL_STORAGE permission prompt on API 28", request)
    assertTrue(request!!.requestedPermissions.contains(Manifest.permission.WRITE_EXTERNAL_STORAGE))
    assertTrue("Export must not run before permission is granted", exportFormats.isEmpty())

    // Simulate user granting permission
    Shadows.shadowOf(appContext).grantPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    composeTestRule.runOnUiThread {
      @Suppress("DEPRECATION")
      composeTestRule.activity.onRequestPermissionsResult(
        request.requestCode,
        request.requestedPermissions,
        intArrayOf(PackageManager.PERMISSION_GRANTED),
      )
    }
    composeTestRule.waitUntil(3_000L) { exportFormats.isNotEmpty() }
    composeTestRule.waitForIdle()

    assertEquals(listOf(ExportFormat.PNG), exportFormats)
    composeTestRule.onNodeWithText("Saved InviteCraft_Api28.png to Pictures/InviteCraft").assertIsDisplayed()
  }

  @Test
  fun api28DeniedWriteExternalStorageShowsLocalizedErrorAndSkipsExport() {
    Shadows.shadowOf(appContext).denyPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    var exportAttempted = false
    val guardExporter =
      object : InvitationMediaExporter {
        override suspend fun saveToGallery(
          template: InvitationTemplate,
          layers: List<EditableTextLayer>,
          language: TemplateLanguage,
          format: ExportFormat,
        ): GalleryExportResult {
          exportAttempted = true
          return GalleryExportResult.Success(
            uri = Uri.parse("content://media/external/images/media/102"),
            displayName = "ShouldNotExport.png",
            format = format,
          )
        }

        override suspend fun prepareShare(
          template: InvitationTemplate,
          layers: List<EditableTextLayer>,
          language: TemplateLanguage,
          format: ExportFormat,
        ): SharePrepareResult = SharePrepareResult.Failure("Not used")
      }

    val vm = StudioSessionViewModel(draftRepository = draftRepository, mediaExporter = guardExporter)
    composeTestRule.setContent {
      InviteCraftTheme {
        InviteCraftApp(studioViewModel = vm)
      }
    }
    navigateToEditor()

    composeTestRule.onNodeWithTag("export_image_button").performClick()
    composeTestRule.waitForIdle()

    val request = Shadows.shadowOf(composeTestRule.activity).lastRequestedPermission
    assertNotNull(request)

    // Simulate user denying permission
    composeTestRule.runOnUiThread {
      @Suppress("DEPRECATION")
      composeTestRule.activity.onRequestPermissionsResult(
        request!!.requestCode,
        request.requestedPermissions,
        intArrayOf(PackageManager.PERMISSION_DENIED),
      )
    }
    composeTestRule.waitForIdle()

    assertFalse("Export must not run when permission is denied", exportAttempted)
    val deniedMessage = appContext.getString(R.string.editor_export_storage_permission_denied)
    composeTestRule.onNodeWithText(deniedMessage).assertIsDisplayed()
  }

  @Test
  fun api28RealExporterEnforcesPermissionAndWritesPngAndJpgWhenGranted() =
    runBlocking {
      val provider = Api28TestMediaProvider(appContext.cacheDir).apply {
        attachInfo(appContext, ProviderInfo().apply { authority = "media" })
      }
      org.robolectric.shadows.ShadowContentResolver.registerProviderInternal("media", provider)
      val exporter = AndroidInvitationMediaExporter(appContext)
      val template = TemplateRepository.findById("wedding_royal_darbar")!!

      // Denied -> immediate Failure without MediaStore insert
      Shadows.shadowOf(appContext).denyPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
      val deniedResult =
        exporter.saveToGallery(template, template.textLayers, TemplateLanguage.ENGLISH, ExportFormat.PNG)
      assertTrue(deniedResult is GalleryExportResult.Failure)
      assertFalse(provider.insertCalled)

      // Granted -> PNG and JPG succeed cleanly
      Shadows.shadowOf(appContext).grantPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
      val pngOk =
        exporter.saveToGallery(template, template.textLayers, TemplateLanguage.ENGLISH, ExportFormat.PNG)
      val jpgOk =
        exporter.saveToGallery(template, template.textLayers, TemplateLanguage.HINDI, ExportFormat.JPG)
      assertTrue("Expected PNG export success on API 28, got $pngOk", pngOk is GalleryExportResult.Success)
      assertTrue("Expected JPG export success on API 28, got $jpgOk", jpgOk is GalleryExportResult.Success)
      assertTrue(provider.insertCalled)
    }

  private fun navigateToEditor() {
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("occasion_card_wedding"))
    composeTestRule.onNodeWithTag("occasion_card_wedding").performClick()
    composeTestRule.waitUntil(3_000L) {
      composeTestRule.onAllNodes(hasTestTag("gallery_lazy_column")).fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("template_card_wedding_royal_darbar").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("use_template_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("continue_to_editor_button").performClick()
    composeTestRule.waitForIdle()
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class InviteCraftScopedApiExportPermissionTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private lateinit var appContext: Application
  private lateinit var database: InviteCraftDatabase
  private lateinit var draftRepository: RoomDraftRepository

  @Before
  fun setUp() {
    appContext = ApplicationProvider.getApplicationContext()
    val directExecutor = Executor { runnable -> runnable.run() }
    database =
      Room.inMemoryDatabaseBuilder(appContext, InviteCraftDatabase::class.java)
        .allowMainThreadQueries()
        .setQueryExecutor(directExecutor)
        .setTransactionExecutor(directExecutor)
        .build()
    draftRepository = RoomDraftRepository(database.draftDao())
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun api29PlusDoesNotRequestLegacyStoragePermissionAndExportsDirectly() {
    Shadows.shadowOf(appContext).denyPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    val exportFormats = mutableListOf<ExportFormat>()
    val recordingExporter =
      object : InvitationMediaExporter {
        override suspend fun saveToGallery(
          template: InvitationTemplate,
          layers: List<EditableTextLayer>,
          language: TemplateLanguage,
          format: ExportFormat,
        ): GalleryExportResult {
          exportFormats += format
          return GalleryExportResult.Success(
            uri = Uri.parse("content://media/external/images/media/201"),
            displayName = "InviteCraft_Api36.jpg",
            format = format,
          )
        }

        override suspend fun prepareShare(
          template: InvitationTemplate,
          layers: List<EditableTextLayer>,
          language: TemplateLanguage,
          format: ExportFormat,
        ): SharePrepareResult = SharePrepareResult.Failure("Not used")
      }

    val vm = StudioSessionViewModel(draftRepository = draftRepository, mediaExporter = recordingExporter)
    composeTestRule.setContent {
      InviteCraftTheme {
        InviteCraftApp(studioViewModel = vm)
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("occasion_card_wedding"))
    composeTestRule.onNodeWithTag("occasion_card_wedding").performClick()
    composeTestRule.waitUntil(3_000L) {
      composeTestRule.onAllNodes(hasTestTag("gallery_lazy_column")).fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithTag("template_card_wedding_royal_darbar").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("use_template_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("continue_to_editor_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("format_chip_jpg").performClick()
    composeTestRule.onNodeWithTag("export_image_button").performClick()
    composeTestRule.waitUntil(3_000L) { exportFormats.isNotEmpty() }
    composeTestRule.waitForIdle()

    assertNull(
      "API 29+ must NEVER request legacy WRITE_EXTERNAL_STORAGE permission",
      Shadows.shadowOf(composeTestRule.activity).lastRequestedPermission,
    )
    assertEquals(listOf(ExportFormat.JPG), exportFormats)
    assertTrue(vm.uiState.value.statusFeedback is EditorStatusFeedback.ExportSuccess)
  }
}

private class Api28TestMediaProvider(
  private val rootDir: File,
) : ContentProvider() {
  var insertCalled = false
  private var lastFile: File? = null
  private var counter = 0

  override fun onCreate(): Boolean = true

  override fun insert(uri: Uri, values: ContentValues?): Uri {
    insertCalled = true
    val file = File(rootDir, "api28_export_${++counter}.tmp").apply { createNewFile() }
    lastFile = file
    return Uri.withAppendedPath(uri, counter.toString())
  }

  override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
    val file = lastFile ?: throw FileNotFoundException("No active export file")
    return ParcelFileDescriptor.open(
      file,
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
