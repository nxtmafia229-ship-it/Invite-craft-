package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.text.style.TextAlign
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.InviteCraftDatabase
import com.example.data.local.RoomDraftRepository
import com.example.export.ExportFormat
import com.example.export.GalleryExportResult
import com.example.export.InvitationMediaExporter
import com.example.export.SharePrepareResult
import com.example.model.EditableTextLayer
import com.example.model.InvitationTemplate
import com.example.model.TemplateFontStyle
import com.example.model.TemplateLanguage
import com.example.ui.InviteCraftApp
import com.example.ui.studio.StudioSessionViewModel
import com.example.ui.theme.InviteCraftTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.Executor

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class InviteCraftEditorUiTest {

  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var database: InviteCraftDatabase
  private lateinit var draftRepository: RoomDraftRepository

  private val recordedExports = mutableListOf<ExportFormat>()
  private val recordedShares = mutableListOf<ExportFormat>()

  @Before
  fun setUp() {
    recordedExports.clear()
    recordedShares.clear()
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

  private val recordingExporter =
    object : InvitationMediaExporter {
      override suspend fun saveToGallery(
        template: InvitationTemplate,
        layers: List<EditableTextLayer>,
        language: TemplateLanguage,
        format: ExportFormat,
      ): GalleryExportResult {
        recordedExports += format
        val ext = if (format == ExportFormat.PNG) "png" else "jpg"
        return GalleryExportResult.Success(
          uri = android.net.Uri.parse("content://media/external/images/media/42"),
          displayName = "InviteCraft_Test.$ext",
          format = format,
        )
      }

      override suspend fun prepareShare(
        template: InvitationTemplate,
        layers: List<EditableTextLayer>,
        language: TemplateLanguage,
        format: ExportFormat,
      ): SharePrepareResult {
        recordedShares += format
        return SharePrepareResult.Failure("Chooser verified via unit test")
      }
    }

  @Test
  fun fullStudioUpgradeFlowPickersDirectGesturesFloatingToolbarColorPickerAndPersistence() {
    val vm = StudioSessionViewModel(draftRepository = draftRepository, mediaExporter = recordingExporter)

    composeTestRule.setContent {
      InviteCraftTheme {
        InviteCraftApp(studioViewModel = vm)
      }
    }
    composeTestRule.waitForIdle()

    // 1. Navigate Home -> Wedding -> Royal Darbar -> Use Template
    composeTestRule
      .onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("occasion_card_wedding"))
    composeTestRule.onNodeWithTag("occasion_card_wedding").performClick()
    composeTestRule.waitUntil(3_000L) {
      composeTestRule
        .onAllNodes(hasTestTag("gallery_lazy_column"))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeTestRule.onNodeWithTag("template_card_wedding_royal_darbar").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("use_template_button").performClick()
    composeTestRule.waitForIdle()

    // 2. Event Details: verify Material DatePicker, TimePicker, and 12h/24h formatting
    composeTestRule.onNodeWithTag("pick_event_date_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("date_picker_confirm_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("pick_event_time_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("material_time_picker_host").assertIsDisplayed()
    composeTestRule.onNodeWithTag("time_picker_confirm_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("time_format_24h").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertTrue(vm.uiState.value.eventDraft?.use24HourFormat == true)
    assertTrue(vm.uiState.value.eventDraft?.dateTime.orEmpty().contains("19:30"))

    composeTestRule.onNodeWithTag("continue_to_editor_button").performClick()
    composeTestRule.waitForIdle()

    // Verify clean untruncated header & always-visible Color control
    composeTestRule.onNodeWithTag("editor_header_title").assertIsDisplayed().assertTextEquals("Studio Editor")
    composeTestRule.onNodeWithTag("editor_header_subtitle").assertIsDisplayed().assertTextEquals("Rajwada Darbar")
    composeTestRule.onNodeWithTag("toolbar_selected_label").assertIsDisplayed().assertTextEquals("Text Selected: Main Title")
    composeTestRule.onNodeWithTag("toolbar_color_palette_button").assertIsDisplayed()

    // Test selecting different text layers updates indicator cleanly
    composeTestRule.onNodeWithTag("canvas_layer_subtitle").performClick()
    composeTestRule.mainClock.advanceTimeBy(400L)
    composeTestRule.waitForIdle()
    assertEquals("subtitle", vm.uiState.value.activeLayerId)
    composeTestRule.onNodeWithTag("toolbar_selected_label").assertTextEquals("Text Selected: Invitation Note")

    composeTestRule.onNodeWithTag("canvas_layer_date_time").performClick()
    composeTestRule.mainClock.advanceTimeBy(400L)
    composeTestRule.waitForIdle()
    assertEquals("date_time", vm.uiState.value.activeLayerId)
    composeTestRule.onNodeWithTag("toolbar_selected_label").assertTextEquals("Text Selected: Date & Time")

    // Verify Date & Time pickers work directly inside Studio Editor on DATE_TIME layer
    composeTestRule.onNodeWithTag("editor_pick_date_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("date_picker_confirm_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("editor_pick_time_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("time_picker_confirm_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    val dateTimeText = vm.uiState.value.editorLayers.first { it.id == "date_time" }.textEn
    assertFalse("Should not inject 'Date:' or 'Time:' prefix: $dateTimeText", dateTimeText.contains("Time:"))

    // Select title back for typography, drag, pinch & double-tap tests
    composeTestRule.onNodeWithTag("canvas_layer_title").performClick()
    composeTestRule.mainClock.advanceTimeBy(500L)
    composeTestRule.waitForIdle()

    // 3. Double-tap canvas text to edit content inline
    composeTestRule.onNodeWithTag("canvas_layer_title").performTouchInput { doubleClick() }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("editor_text_input").assertIsDisplayed().performTextClearance()
    composeTestRule.onNodeWithTag("editor_text_input").performTextInput("Vikram & Nisha")
    composeTestRule.onNodeWithTag("confirm_layer_text_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("canvas_layer_title")
      .assertIsDisplayed()
      .assertTextEquals("Vikram & Nisha")

    // 4. Drag selected text layer directly on canvas (and verify clamped bounds)
    val beforeX = vm.uiState.value.editorLayers.first { it.id == "title" }.xFraction
    composeTestRule.onNodeWithTag("canvas_layer_title").performTouchInput { swipeRight() }
    composeTestRule.waitForIdle()
    val afterDragX = vm.uiState.value.editorLayers.first { it.id == "title" }.xFraction
    assertNotEquals(beforeX, afterDragX)
    assertTrue(afterDragX in 0.08f..0.92f)

    // 5. Two-finger pinch on canvas to resize selected text
    val beforeFontSize = vm.uiState.value.editorLayers.first { it.id == "title" }.fontSizeSp
    composeTestRule.onNodeWithTag("invitation_canvas_surface").performTouchInput {
      val cx = centerX
      val cy = centerY
      pinch(
        start0 = Offset(cx - 25f, cy),
        end0 = Offset(cx - 95f, cy),
        start1 = Offset(cx + 25f, cy),
        end1 = Offset(cx + 95f, cy),
      )
    }
    composeTestRule.waitForIdle()
    val afterPinchSize = vm.uiState.value.editorLayers.first { it.id == "title" }.fontSizeSp
    assertTrue("Expected pinch to increase font size from $beforeFontSize", afterPinchSize > beforeFontSize)

    // 6. Floating typography toolbar controls + Bold + Font Size + Layer Order + Undo/Redo + Custom Color Picker
    composeTestRule.onNodeWithTag("floating_typography_toolbar").assertIsDisplayed()
    val subtitleStyleBefore = vm.uiState.value.editorLayers.first { it.id == "subtitle" }.fontStyle

    composeTestRule.onNodeWithTag("toolbar_font_family_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("font_option_modern_sans").performClick()
    composeTestRule.waitForIdle()
    assertEquals(TemplateFontStyle.MODERN_SANS, vm.uiState.value.editorLayers.first { it.id == "title" }.fontStyle)
    assertEquals(subtitleStyleBefore, vm.uiState.value.editorLayers.first { it.id == "subtitle" }.fontStyle)

    val sizeBeforeStep = vm.uiState.value.editorLayers.first { it.id == "title" }.fontSizeSp
    composeTestRule.onNodeWithTag("toolbar_font_size_decrease").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(sizeBeforeStep - 2f, vm.uiState.value.editorLayers.first { it.id == "title" }.fontSizeSp, 0.01f)
    composeTestRule.onNodeWithTag("toolbar_font_size_increase").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(sizeBeforeStep, vm.uiState.value.editorLayers.first { it.id == "title" }.fontSizeSp, 0.01f)

    val boldBefore = vm.uiState.value.editorLayers.first { it.id == "title" }.isBold
    composeTestRule.onNodeWithTag("toolbar_bold_toggle").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(!boldBefore, vm.uiState.value.editorLayers.first { it.id == "title" }.isBold)

    composeTestRule.onNodeWithTag("toolbar_italic_toggle").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("toolbar_align_start").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    // Layer ordering up/down
    val titleIndexBefore = vm.uiState.value.editorLayers.indexOfFirst { it.id == "title" }
    composeTestRule.onNodeWithTag("toolbar_layer_up").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(titleIndexBefore + 1, vm.uiState.value.editorLayers.indexOfFirst { it.id == "title" })

    // Verify Undo & Redo buttons work
    composeTestRule.onNodeWithTag("editor_undo_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(titleIndexBefore, vm.uiState.value.editorLayers.indexOfFirst { it.id == "title" })
    composeTestRule.onNodeWithTag("editor_redo_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(titleIndexBefore + 1, vm.uiState.value.editorLayers.indexOfFirst { it.id == "title" })

    // Always-visible Ink Color Palette button (no performScrollTo needed — pinned outside scroll!)
    composeTestRule.onNodeWithTag("toolbar_color_palette_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("custom_color_hex_input").performScrollTo().performTextClearance()
    composeTestRule.onNodeWithTag("custom_color_hex_input").performTextInput("#FFE84A5F")
    composeTestRule.onNodeWithTag("apply_custom_color_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    val appliedColorArgb = vm.uiState.value.editorLayers.first { it.id == "title" }.textColor.toArgb()
    assertEquals(Color(0xFFE84A5F).toArgb(), appliedColorArgb)

    // Reopen color picker directly to confirm Recently Used row shows the custom color
    composeTestRule.onNodeWithTag("toolbar_color_palette_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("recent_color_swatch_0").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Toggle Hindi & English in-editor and verify subtitle + canvas text switch
    composeTestRule.onNodeWithTag("lang_toggle_hi").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("editor_header_subtitle").assertTextEquals("राजवाड़ा दरबार")
    composeTestRule.onNodeWithTag("lang_toggle_en").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("editor_header_subtitle").assertTextEquals("Rajwada Darbar")

    // 7. Export PNG & JPG format switch + Share + Save Draft -> My Designs -> Reopen restores full state
    composeTestRule.onNodeWithTag("export_image_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertTrue(recordedExports.contains(ExportFormat.PNG))

    composeTestRule.onNodeWithTag("format_chip_jpg").performClick()
    composeTestRule.waitForIdle()
    assertEquals(ExportFormat.JPG, vm.uiState.value.exportFormat)
    composeTestRule.onNodeWithTag("export_image_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertTrue(recordedExports.contains(ExportFormat.JPG))

    composeTestRule.onNodeWithTag("save_design_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.waitUntil(3_000L) { vm.uiState.value.savedDesigns.isNotEmpty() }
    val savedCardId = vm.uiState.value.savedDesigns.first().design.id

    composeTestRule.onNodeWithTag("editor_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("event_details_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("preview_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("occasion_back_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("nav_my_designs").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("saved_design_card_$savedCardId").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("canvas_layer_title")
      .assertIsDisplayed()
      .assertTextEquals("Vikram & Nisha")
    val reopenedTitle = vm.uiState.value.editorLayers.first { it.id == "title" }
    assertEquals(Color(0xFFE84A5F).toArgb(), reopenedTitle.textColor.toArgb())
    assertEquals(TemplateFontStyle.MODERN_SANS, reopenedTitle.fontStyle)
    assertTrue(reopenedTitle.isItalic)
    assertEquals(TextAlign.Start, reopenedTitle.textAlign)

    // Verify Reset restores default typography/position while keeping user text
    composeTestRule.onNodeWithTag("canvas_layer_title").performClick()
    composeTestRule.mainClock.advanceTimeBy(400L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("toolbar_reset_position").performClick()
    composeTestRule.waitForIdle()
    val resetTitle = vm.uiState.value.editorLayers.first { it.id == "title" }
    val defaultTitle = vm.uiState.value.selectedTemplate!!.textLayers.first { it.id == "title" }
    assertEquals("Vikram & Nisha", resetTitle.textEn)
    assertEquals(defaultTitle.xFraction, resetTitle.xFraction, 0.001f)
    assertEquals(defaultTitle.yFraction, resetTitle.yFraction, 0.001f)
    assertEquals(defaultTitle.fontSizeSp, resetTitle.fontSizeSp, 0.01f)
    assertEquals(defaultTitle.fontStyle, resetTitle.fontStyle)
    assertEquals(defaultTitle.textColor.toArgb(), resetTitle.textColor.toArgb())
    assertEquals(defaultTitle.isBold, resetTitle.isBold)
    assertEquals(defaultTitle.isItalic, resetTitle.isItalic)
    assertEquals(defaultTitle.textAlign, resetTitle.textAlign)
  }
}
