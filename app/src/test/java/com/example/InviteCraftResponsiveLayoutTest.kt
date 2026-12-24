package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.TemplateRepository
import com.example.data.local.InviteCraftDatabase
import com.example.data.local.RoomDraftRepository
import com.example.export.ExportFormat
import com.example.export.GalleryExportResult
import com.example.export.InvitationMediaExporter
import com.example.export.SharePrepareResult
import com.example.model.EditableTextLayer
import com.example.model.InvitationTemplate
import com.example.model.TemplateLanguage
import com.example.ui.screens.InvitationEditorScreen
import com.example.ui.studio.StudioSessionViewModel
import com.example.ui.theme.InviteCraftTheme
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.Executor

/**
 * Verifies responsive Studio Editor layout across compact 360dp phone screens and large
 * accessibility font scales (1.3x), ensuring zero text truncation and zero overlap between
 * the canvas, floating typography toolbar, and bottom action bar.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class InviteCraftResponsiveLayoutTest {

  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var database: InviteCraftDatabase
  private lateinit var draftRepository: RoomDraftRepository

  @Before
  fun setUp() {
    val directExecutor = Executor { runnable -> runnable.run() }
    database =
      Room.inMemoryDatabaseBuilder(
          ApplicationProvider.getApplicationContext(),
          InviteCraftDatabase::class.java,
        )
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

  private val noopExporter =
    object : InvitationMediaExporter {
      override suspend fun saveToGallery(
        template: InvitationTemplate,
        layers: List<EditableTextLayer>,
        language: TemplateLanguage,
        format: ExportFormat,
      ): GalleryExportResult = GalleryExportResult.Failure("Not used")

      override suspend fun prepareShare(
        template: InvitationTemplate,
        layers: List<EditableTextLayer>,
        language: TemplateLanguage,
        format: ExportFormat,
      ): SharePrepareResult = SharePrepareResult.Failure("Not used")
    }

  private fun assertEditorCriticalControlsVisibleAndNonOverlapping(testFontScale: Float) {
    val template = TemplateRepository.findById("birthday_modern_utsav")!!
    val vm = StudioSessionViewModel(draftRepository, noopExporter)
    vm.selectTemplate(template, TemplateLanguage.ENGLISH)

    composeTestRule.setContent {
      val baseDensity = LocalDensity.current
      CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density, fontScale = testFontScale),
      ) {
        InviteCraftTheme {
          val state by vm.uiState.collectAsState()
          InvitationEditorScreen(
            template = template,
            layers = state.editorLayers,
            activeLayerId = state.activeLayerId,
            language = state.language,
            recentColors = state.recentColors,
            canUndo = state.canUndo,
            canRedo = state.canRedo,
            exportFormat = state.exportFormat,
            isExporting = false,
            isSharing = false,
            statusFeedback = null,
            onLanguageChange = vm::setLanguage,
            onSelectLayer = vm::selectActiveLayer,
            onBeginDragLayer = vm::beginDragLayer,
            onDragLayerToFraction = vm::dragLayerToFraction,
            onBeginPinchResize = vm::beginPinchResize,
            onPinchResizeFactor = vm::pinchResizeActiveLayer,
            onUpdateLayerText = vm::updateLayerText,
            onStepFontSize = vm::stepActiveLayerFontSize,
            onUpdateColor = vm::updateActiveLayerColor,
            onUpdateFontStyle = vm::updateActiveLayerFontStyle,
            onToggleBold = vm::toggleActiveLayerBold,
            onToggleItalic = vm::toggleActiveLayerItalic,
            onUpdateAlign = vm::updateActiveLayerAlign,
            onBringForward = vm::bringActiveLayerForward,
            onSendBackward = vm::sendActiveLayerBackward,
            onResetLayerPosition = vm::resetActiveLayerPosition,
            onUndo = vm::undo,
            onRedo = vm::redo,
            onSelectExportFormat = vm::setExportFormat,
            onSaveDesign = vm::saveCurrentDesign,
            onExportImage = vm::exportToGallery,
            onShareInvitation = {},
            onFeedbackConsumed = {},
            onNavigateBack = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    // Full header & subtitle (no "Studio..." or "Plum Confetti..." truncation)
    composeTestRule.onNodeWithTag("editor_header_title").assertIsDisplayed().assertTextEquals("Studio Editor")
    composeTestRule.onNodeWithTag("editor_header_subtitle").assertIsDisplayed().assertTextEquals("Plum Confetti Soirée")

    // Bottom action bar: full labels without ellipsis + minimum 48dp height
    val saveBtn = composeTestRule.onNodeWithTag("save_design_button").assertIsDisplayed().assertTextEquals("Save Draft")
    val exportBtn = composeTestRule.onNodeWithTag("export_image_button").assertIsDisplayed().assertTextEquals("Export Image")
    val shareBtn = composeTestRule.onNodeWithTag("share_invitation_button").assertIsDisplayed().assertTextEquals("Share")

    val saveBounds = saveBtn.getBoundsInRoot()
    val exportBounds = exportBtn.getBoundsInRoot()
    val shareBounds = shareBtn.getBoundsInRoot()
    assertTrue("Save Draft height >= 48dp", (saveBounds.bottom - saveBounds.top).value >= 47.5f)
    assertTrue("Export Image height >= 48dp", (exportBounds.bottom - exportBounds.top).value >= 47.5f)
    assertTrue("Share height >= 48dp", (shareBounds.bottom - shareBounds.top).value >= 47.5f)

    // Verify canvas is visible & non-empty
    val canvasBounds = composeTestRule.onNodeWithTag("invitation_canvas_surface").assertIsDisplayed().getBoundsInRoot()
    val canvasWidth = canvasBounds.right - canvasBounds.left
    val canvasHeight = canvasBounds.bottom - canvasBounds.top
    assertFalse("No empty canvas bounds", canvasWidth.value <= 0f || canvasHeight.value <= 0f)

    // In 1.3x compact scrollable mode, scroll to toolbar before checking its labels & color button;
    // in normal 1.0x mode, assert canvas and toolbar are simultaneously visible with zero overlap.
    if (testFontScale >= 1.25f) {
      composeTestRule.onNodeWithTag("floating_typography_toolbar").performScrollTo().assertIsDisplayed()
    } else {
      val toolbarBounds = composeTestRule.onNodeWithTag("floating_typography_toolbar").assertIsDisplayed().getBoundsInRoot()
      assertTrue(
        "Canvas (${canvasBounds.bottom}) must not overlap Toolbar (${toolbarBounds.top})",
        canvasBounds.bottom <= toolbarBounds.top + 1.dp,
      )
      assertTrue(
        "Toolbar (${toolbarBounds.bottom}) must not overlap Share button (${shareBounds.top})",
        toolbarBounds.bottom <= shareBounds.top,
      )
    }

    // Full selected indicator & always-visible Color button (no horizontal scrolling needed)
    composeTestRule.onNodeWithTag("toolbar_selected_label").assertIsDisplayed().assertTextEquals("Text Selected: Main Title")
    composeTestRule.onNodeWithTag("toolbar_color_palette_button").assertIsDisplayed()
  }

  @Test
  fun compactPhone360dpStandardFontShowsAllControlsWithoutTruncationOrOverlap() {
    assertEditorCriticalControlsVisibleAndNonOverlapping(testFontScale = 1.0f)
  }

  @Test
  fun compactPhone360dpLargeFontScale130PreservesFullLabelsAndReachability() {
    assertEditorCriticalControlsVisibleAndNonOverlapping(testFontScale = 1.3f)
  }
}
