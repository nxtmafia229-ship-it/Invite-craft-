package com.example

import android.graphics.Insets
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.TemplateRepository
import com.example.model.EventDetailsDraft
import com.example.model.TemplateLanguage
import com.example.ui.InviteCraftApp
import com.example.ui.screens.EventDetailsScreen
import com.example.ui.theme.InviteCraftTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Verifies EventDetailsScreen keyboard & window-insets positioning across small (360x640dp)
 * and standard (411x891dp) screens, both standalone and hosted inside InviteCraftApp's
 * edge-to-edge Scaffold.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class EventDetailsKeyboardLayoutTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private fun dispatchWindowInsets(
    rootView: View,
    density: Density,
    statusBarDp: Dp = 24.dp,
    navBarDp: Dp = 24.dp,
    imeDp: Dp = 0.dp,
  ) {
    val statusPx = with(density) { statusBarDp.toPx().roundToInt() }
    val navPx = with(density) { navBarDp.toPx().roundToInt() }
    val imePx = with(density) { imeDp.toPx().roundToInt() }

    val windowInsets =
      WindowInsets.Builder()
        .setInsets(WindowInsets.Type.statusBars(), Insets.of(0, statusPx, 0, 0))
        .setInsets(WindowInsets.Type.navigationBars(), Insets.of(0, 0, 0, navPx))
        .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, imePx))
        .setInsets(
          WindowInsets.Type.systemBars(),
          Insets.of(0, statusPx, 0, navPx),
        )
        .setVisible(WindowInsets.Type.ime(), imePx > 0)
        .build()

    composeTestRule.runOnUiThread {
      rootView.dispatchApplyWindowInsets(windowInsets)
    }
    composeTestRule.waitForIdle()
  }

  @Test
  fun mainActivityUsesAdjustResizeForEdgeToEdgeIme() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val component = android.content.ComponentName(context, MainActivity::class.java)
    @Suppress("DEPRECATION")
    val activityInfo = context.packageManager.getActivityInfo(component, 0)
    val adjustMask = activityInfo.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST
    assertEquals(
      "MainActivity must declare windowSoftInputMode=adjustResize for edge-to-edge IME",
      WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE,
      adjustMask,
    )
  }

  @Test
  fun compactScreen360x640_standaloneEventDetails_keyboardOpenAndClosedHaveNoBlankGap() {
    val template = TemplateRepository.findById("wedding_royal_darbar")!!
    val hostNoteState = androidx.compose.runtime.mutableStateOf("")
    var continued = false
    lateinit var hostView: View
    lateinit var density: Density

    composeTestRule.setContent {
      hostView = LocalView.current
      density = LocalDensity.current
      InviteCraftTheme {
        EventDetailsScreen(
          template = template,
          draft =
            EventDetailsDraft(
              templateId = template.id,
              eyebrow = "Shubh Vivah",
              title = "Aarav & Meera",
              subtitle = "Together with their families",
              dateTime = "14 Dec 2026 · 7:30 PM",
              venue = "Jaipur Palace",
              hostNote = hostNoteState.value,
            ),
          language = TemplateLanguage.ENGLISH,
          onLanguageChange = {},
          onUpdateField = { _, _, _, _, _, hostNote ->
            if (hostNote != null) hostNoteState.value = hostNote
          },
          onUpdateEventDateTime = { _, _, _, _ -> },
          onContinueToEditor = { continued = true },
          onNavigateBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    val rootHeightDp = with(density) { hostView.height.toDp() }

    // 1. Keyboard closed: bottom bar anchored cleanly at bottom edge
    dispatchWindowInsets(hostView, density, statusBarDp = 0.dp, navBarDp = 0.dp, imeDp = 0.dp)
    val closedBottomBar =
      composeTestRule.onNodeWithTag("event_details_bottom_bar").assertIsDisplayed().getBoundsInRoot()
    val closedButton =
      composeTestRule.onNodeWithTag("continue_to_editor_button").assertIsDisplayed().getBoundsInRoot()
    assertTrue(
      "Continue button touch target >= 48dp",
      (closedButton.bottom - closedButton.top).value >= 47.5f,
    )
    assertTrue(
      "Bottom bar rests at screen bottom when keyboard closed (barBottom=${closedBottomBar.bottom}, root=$rootHeightDp)",
      abs((rootHeightDp - closedBottomBar.bottom).value) <= 2f,
    )

    // 2. Keyboard open (280dp): bottom bar sits flush above keyboard with ZERO blank space
    val imeHeight = 280.dp
    dispatchWindowInsets(hostView, density, statusBarDp = 0.dp, navBarDp = 0.dp, imeDp = imeHeight)

    composeTestRule.onNodeWithTag("input_host_note").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("input_host_note").performTextInput("Warmest regards, Sharma Family")
    composeTestRule.waitForIdle()

    val openBottomBar =
      composeTestRule.onNodeWithTag("event_details_bottom_bar").assertIsDisplayed().getBoundsInRoot()
    val hostNoteBounds =
      composeTestRule.onNodeWithTag("input_host_note").assertIsDisplayed().getBoundsInRoot()
    val expectedBarBottom = rootHeightDp - imeHeight
    assertTrue(
      "Zero blank gap between Continue button and keyboard (expectedBottom=$expectedBarBottom, actual=${openBottomBar.bottom})",
      abs((expectedBarBottom - openBottomBar.bottom).value) <= 2f,
    )
    assertTrue(
      "Host / Family Note field (${hostNoteBounds.bottom}) remains above bottom bar (${openBottomBar.top})",
      hostNoteBounds.bottom <= openBottomBar.top + 1.dp,
    )

    composeTestRule.onNodeWithTag("continue_to_editor_button").performClick()
    assertTrue("Continue button remains clickable with keyboard open", continued)
  }

  @Test
  fun fullAppNavigation_edgeToEdgeScaffold_doesNotDoubleCountImePaddingOnSmallScreen() {
    lateinit var hostView: View
    lateinit var density: Density

    composeTestRule.setContent {
      hostView = LocalView.current
      density = LocalDensity.current
      InviteCraftTheme {
        InviteCraftApp()
      }
    }
    composeTestRule.waitForIdle()

    // Navigate Home -> Wedding -> First Template Preview -> Use Template -> EventDetailsScreen
    composeTestRule
      .onNodeWithTag("home_lazy_column")
      .performScrollToNode(hasTestTag("occasion_card_wedding"))
    composeTestRule.onNodeWithTag("occasion_card_wedding").performClick()
    composeTestRule.waitUntil(3_000L) {
      composeTestRule.onAllNodesWithTag("gallery_lazy_column").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("template_card_wedding_royal_darbar").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("use_template_button").performClick()
    composeTestRule.waitForIdle()

    val rootHeightDp = with(density) { hostView.height.toDp() }

    // Keyboard closed with system bars: bottom bar rests flush on top of 24dp navigation bar
    dispatchWindowInsets(hostView, density, statusBarDp = 24.dp, navBarDp = 24.dp, imeDp = 0.dp)
    val closedBar =
      composeTestRule.onNodeWithTag("event_details_bottom_bar").assertIsDisplayed().getBoundsInRoot()
    assertTrue(
      "Closed keyboard barBottom (${closedBar.bottom}) aligns with navBar top (${rootHeightDp - 24.dp})",
      abs(((rootHeightDp - 24.dp) - closedBar.bottom).value) <= 2f,
    )

    // Keyboard open (280dp): consumeWindowInsets(innerPadding) prevents double IME padding (must be 280dp, NOT 560dp!)
    dispatchWindowInsets(hostView, density, statusBarDp = 24.dp, navBarDp = 24.dp, imeDp = 280.dp)
    composeTestRule.onNodeWithTag("input_host_note").performScrollTo().assertIsDisplayed()

    val openBar =
      composeTestRule.onNodeWithTag("event_details_bottom_bar").assertIsDisplayed().getBoundsInRoot()
    val hostNote =
      composeTestRule.onNodeWithTag("input_host_note").assertIsDisplayed().getBoundsInRoot()

    // Bounds are measured inside InviteCraftApp's content root (which starts below statusBar 24dp
    // and ends above IME 280dp because NavHost has .padding(innerPadding).consumeWindowInsets(innerPadding))
    assertTrue(
      "NavHost innerPadding already moved bottom bar flush against IME (expected=${rootHeightDp - 280.dp}, actual=${openBar.bottom})",
      abs(((rootHeightDp - 280.dp) - openBar.bottom).value) <= 2f,
    )
    assertTrue(
      "Host / Family Note (${hostNote.bottom}) does not overlap Continue bar (${openBar.top})",
      hostNote.bottom <= openBar.top + 1.dp,
    )
  }

  @Test
  @Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
  fun standardPhone411x891_floatingAndDockedImeSizesKeepButtonFlush() {
    val template = TemplateRepository.findById("birthday_modern_utsav")!!
    lateinit var hostView: View
    lateinit var density: Density

    composeTestRule.setContent {
      hostView = LocalView.current
      density = LocalDensity.current
      InviteCraftTheme {
        EventDetailsScreen(
          template = template,
          draft =
            EventDetailsDraft(
              templateId = template.id,
              eyebrow = "Birthday Bash",
              title = "Riya Turns 5",
              subtitle = "Cake & celebrations",
              dateTime = "20 Nov 2026 · 6:00 PM",
              venue = "Clubhouse",
              hostNote = "",
            ),
          language = TemplateLanguage.ENGLISH,
          onLanguageChange = {},
          onUpdateField = { _, _, _, _, _, _ -> },
          onUpdateEventDateTime = { _, _, _, _ -> },
          onContinueToEditor = {},
          onNavigateBack = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    val rootHeightDp = with(density) { hostView.height.toDp() }

    // Docked tall keyboard (320dp)
    dispatchWindowInsets(hostView, density, statusBarDp = 0.dp, navBarDp = 0.dp, imeDp = 320.dp)
    val tallImeBar =
      composeTestRule.onNodeWithTag("event_details_bottom_bar").assertIsDisplayed().getBoundsInRoot()
    assertTrue(
      "Flush with 320dp docked IME (expected=${rootHeightDp - 320.dp}, actual=${tallImeBar.bottom})",
      abs(((rootHeightDp - 320.dp) - tallImeBar.bottom).value) <= 2f,
    )

    // Floating / compact keyboard (0dp IME inset reported when keyboard floats)
    dispatchWindowInsets(hostView, density, statusBarDp = 0.dp, navBarDp = 0.dp, imeDp = 0.dp)
    val floatingImeBar =
      composeTestRule.onNodeWithTag("event_details_bottom_bar").assertIsDisplayed().getBoundsInRoot()
    assertTrue(
      "Flush at bottom when floating keyboard reports 0 IME inset (expected=$rootHeightDp, actual=${floatingImeBar.bottom})",
      abs((rootHeightDp - floatingImeBar.bottom).value) <= 2f,
    )
  }
}
