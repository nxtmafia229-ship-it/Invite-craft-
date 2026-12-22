package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import com.example.model.Occasion
import com.example.ui.InviteCraftApp
import com.example.ui.theme.InviteCraftTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InviteCraftHomeTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun homeScreenDisplaysAllCoreSectionsAndNavigatesCorrectly() {
    composeTestRule.setContent {
      InviteCraftTheme {
        InviteCraftApp()
      }
    }
    composeTestRule.waitForIdle()

    // Header & primary CTA
    composeTestRule.onNodeWithText("InviteCraft").assertIsDisplayed()
    composeTestRule.onNodeWithTag("create_invitation_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("header_settings_button").assertIsDisplayed()

    // Verify all 7 occasions exist inside LazyColumn
    Occasion.entries.forEach { occasion ->
      val tag = "occasion_card_${occasion.routeId}"
      composeTestRule
        .onNodeWithTag("home_lazy_column")
        .performScrollToNode(hasTestTag(tag))
      composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
    }

    // Verify empty state in Recent Designs
    composeTestRule
      .onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("create_first_design_button"))
    composeTestRule.onNodeWithTag("create_first_design_button").assertIsDisplayed()

    // Scroll back up to Wedding occasion -> tap -> verify placeholder screen -> navigate back
    composeTestRule
      .onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("occasion_card_wedding"))
    composeTestRule.onNodeWithTag("occasion_card_wedding").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Wedding Studio").assertIsDisplayed()

    composeTestRule.onNodeWithTag("occasion_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToIndex(0)
    composeTestRule.onNodeWithText("InviteCraft").assertIsDisplayed()

    // Navigate via BottomBar to My Designs and Settings and back
    composeTestRule.onNodeWithTag("nav_my_designs").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("No saved drafts yet").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_settings").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Studio Preferences").assertIsDisplayed()

    composeTestRule.onNodeWithTag("settings_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_lazy_column").performScrollToIndex(0)
    composeTestRule.onNodeWithText("InviteCraft").assertIsDisplayed()
  }
}
