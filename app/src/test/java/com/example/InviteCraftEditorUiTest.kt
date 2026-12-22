package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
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
import com.example.model.TemplateLanguage
import com.example.ui.InviteCraftApp
import com.example.ui.studio.StudioSessionViewModel
import com.example.ui.theme.InviteCraftTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.Executor

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InviteCraftEditorUiTest {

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

  private val stubExporter =
    object : InvitationMediaExporter {
      override suspend fun saveToGallery(
        template: InvitationTemplate,
        layers: List<EditableTextLayer>,
        language: TemplateLanguage,
        format: ExportFormat,
      ): GalleryExportResult = GalleryExportResult.Failure("Storage simulated error")

      override suspend fun prepareShare(
        template: InvitationTemplate,
        layers: List<EditableTextLayer>,
        language: TemplateLanguage,
        format: ExportFormat,
      ): SharePrepareResult = SharePrepareResult.Failure("Share simulated error")
    }

  @Test
  fun editorUiAllowsFormatSwitchSaveDraftPersistedToMyDesignsAndReopen() {
    val vm = StudioSessionViewModel(draftRepository = draftRepository, mediaExporter = stubExporter)

    composeTestRule.setContent {
      InviteCraftTheme {
        InviteCraftApp(studioViewModel = vm)
      }
    }
    composeTestRule.waitForIdle()

    // Navigate Home -> Wedding -> Royal Darbar -> Use Template -> Continue to Editor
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
    composeTestRule.onNodeWithTag("continue_to_editor_button").performClick()
    composeTestRule.waitForIdle()

    // Edit title layer & toggle export format PNG -> JPG
    composeTestRule.onNodeWithTag("editor_text_input").performScrollTo().performTextClearance()
    composeTestRule.onNodeWithTag("editor_text_input").performTextInput("Vikram & Nisha")
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("format_chip_png").assertIsDisplayed()
    composeTestRule.onNodeWithTag("format_chip_jpg").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertEquals(ExportFormat.JPG, vm.uiState.value.exportFormat)

    composeTestRule.onNodeWithTag("export_image_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("share_invitation_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_design_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.waitUntil(3_000L) {
      vm.uiState.value.savedDesigns.isNotEmpty() || vm.uiState.value.statusFeedback != null
    }
    check(vm.uiState.value.savedDesigns.isNotEmpty()) {
      "Expected savedDesigns not empty, statusFeedback=${vm.uiState.value.statusFeedback}"
    }

    val savedCardId = vm.uiState.value.savedDesigns.first().design.id

    // Navigate back to Home and open My Designs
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

    // Reopening from My Designs restores exact edited text on canvas
    composeTestRule
      .onNodeWithTag("canvas_layer_title")
      .assertIsDisplayed()
      .assertTextEquals("Vikram & Nisha")
  }
}
