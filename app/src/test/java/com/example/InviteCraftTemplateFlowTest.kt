package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.data.TemplateRepository
import com.example.model.Occasion
import com.example.model.TemplateStyle
import com.example.model.TemplateTier
import com.example.ui.InviteCraftApp
import com.example.ui.theme.InviteCraftTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InviteCraftTemplateFlowTest {

  @get:Rule val composeTestRule = createComposeRule()

  private fun waitForGalleryLoaded() {
    composeTestRule.waitUntil(timeoutMillis = 3_000L) {
      composeTestRule
        .onAllNodesWithTag("gallery_lazy_column")
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeTestRule.waitForIdle()
  }

  @Test
  fun repositoryContainsAtLeastTwoDistinctTemplatesPerOccasionAndAllStyles() {
    val all = TemplateRepository.allTemplates
    assertEquals(all.size, all.map { it.id }.distinct().size)

    Occasion.entries.forEach { occasion ->
      val templates = TemplateRepository.templatesForOccasion(occasion)
      assertTrue(
        "Expected >= 2 templates for ${occasion.name}, got ${templates.size}",
        templates.size >= 2,
      )
      templates.forEach { template ->
        assertTrue(template.textLayers.isNotEmpty())
        assertTrue(template.defaultTitle.isNotBlank())
        assertTrue(template.nameHi.isNotBlank())
      }
    }

    TemplateStyle.entries.forEach { style ->
      assertTrue(
        "Expected at least 1 template with style ${style.name}",
        all.any { it.style == style },
      )
    }
    assertTrue(all.any { it.tier == TemplateTier.FREE })
    assertTrue(all.any { it.tier == TemplateTier.PREMIUM })
  }

  @Test
  fun allSevenOccasionFlowsOpenTemplateGalleryAndReturnHome() {
    composeTestRule.setContent {
      InviteCraftTheme {
        InviteCraftApp()
      }
    }
    composeTestRule.waitForIdle()

    Occasion.entries.forEach { occasion ->
      val cardTag = "occasion_card_${occasion.routeId}"
      composeTestRule
        .onNodeWithTag("home_lazy_column")
        .performScrollToNode(hasTestTag(cardTag))
      composeTestRule.onNodeWithTag(cardTag).performClick()
      waitForGalleryLoaded()

      val templates = TemplateRepository.templatesForOccasion(occasion)
      val firstTemplate = templates.first()
      composeTestRule
        .onNodeWithTag("gallery_lazy_column")
        .performScrollToNode(hasTestTag("template_card_${firstTemplate.id}"))
      composeTestRule.onNodeWithTag("template_card_${firstTemplate.id}").assertIsDisplayed()

      composeTestRule.onNodeWithTag("occasion_back_button").performClick()
      composeTestRule.waitForIdle()
    }

    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToIndex(0)
    composeTestRule.onNodeWithText("InviteCraft").assertIsDisplayed()
  }

  @Test
  fun fullCreationFlowSearchFilterPreviewEventDetailsEditorAndHindiSupport() {
    composeTestRule.setContent {
      InviteCraftTheme {
        InviteCraftApp()
      }
    }
    composeTestRule.waitForIdle()

    // 1. Home -> Wedding Occasion
    composeTestRule
      .onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("occasion_card_wedding"))
    composeTestRule.onNodeWithTag("occasion_card_wedding").performClick()
    waitForGalleryLoaded()

    // 2. Gallery: Filter by Royal -> verify Rajwada Darbar -> Search "NoMatch" -> Reset Filters
    composeTestRule.onNodeWithTag("style_filter_royal").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("template_card_wedding_royal_darbar").assertIsDisplayed()

    composeTestRule.onNodeWithTag("gallery_search_input").performTextInput("zzznomatch")
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("gallery_reset_filters")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()

    // 3. Toggle Hindi in Gallery and open Rajwada Darbar Preview
    composeTestRule.onNodeWithTag("lang_toggle_hi").performClick()
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("gallery_lazy_column")
      .performScrollToNode(hasText("राजवाड़ा दरबार"))
    composeTestRule.onNodeWithText("राजवाड़ा दरबार").assertIsDisplayed()

    composeTestRule.onNodeWithTag("template_card_wedding_royal_darbar").performClick()
    composeTestRule.waitForIdle()

    // 4. Template Preview -> Use Template
    composeTestRule.onNodeWithTag("use_template_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // 5. Event Details: verify selected template is visible, enter Hindi title, Continue to Editor
    composeTestRule.onNodeWithTag("event_details_template_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("input_title").performScrollTo().performTextClearance()
    composeTestRule.onNodeWithTag("input_title").performTextInput("अर्जुन एवं काव्या")
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("continue_to_editor_button").performClick()
    composeTestRule.waitForIdle()

    // 6. Editor: verify updated Hindi title on canvas and save to My Designs
    composeTestRule
      .onNodeWithTag("canvas_layer_title")
      .assertIsDisplayed()
      .assertTextEquals("अर्जुन एवं काव्या")
    composeTestRule.onNodeWithTag("save_design_button").performClick()
    composeTestRule.waitForIdle()

    // 7. Navigate back cleanly step-by-step to Home
    composeTestRule.onNodeWithTag("editor_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("event_details_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("preview_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("occasion_back_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToIndex(0)
    composeTestRule.onNodeWithText("InviteCraft").assertIsDisplayed()
  }
}
