package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class MainActivityUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainScaffold_rendersFabAndChatbotModalBottomSheet_andSupportsSsoSwitch() {
        // Main Scaffold renders immediately with Chatbot FAB and Timetable content
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("fab_open_chatbot").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Course Hours").assertIsDisplayed()
        composeRule.onNodeWithTag("fab_add_class").assertIsDisplayed()
        composeRule.onNodeWithTag("fab_open_chatbot").assertIsDisplayed()

        // Tapping FAB opens Chatbot ModalBottomSheet within Main Scaffold
        composeRule.onNodeWithTag("fab_open_chatbot").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("chatbot_sheet_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Schedule Query Chatbot").assertIsDisplayed()
        composeRule.onNodeWithTag("chatbot_sheet_input").performTextInput("How many faculty members?")
        composeRule.onNodeWithTag("chatbot_sheet_send_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("8", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Close sheet and verify Insights screen renders
        composeRule.onNodeWithTag("chatbot_sheet_close_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_bar_insights").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_bar_insights").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("insights_subtab_0").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("insights_subtab_0").assertIsDisplayed()
        composeRule.onNodeWithTag("fab_open_chatbot").assertIsDisplayed()

        // Verify SSO Switch / Sign-Out and Sign-In back to Main Scaffold
        composeRule.onNodeWithTag("sign_out_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("sso_signin_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("sso_signin_button").assertIsDisplayed()
        composeRule.onNodeWithTag("sso_signin_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("fab_open_chatbot").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("fab_open_chatbot").assertIsDisplayed()
    }

    @Test
    fun allBundledFontsAndImages_loadCleanly() {
        val context = composeRule.activity
        val fonts = listOf(R.font.playfair_display, R.font.plus_jakarta_sans, R.font.jetbrains_mono)
        fonts.forEach { fontId ->
            context.resources.openRawResource(fontId).use { stream ->
                val header = ByteArray(4)
                val read = stream.read(header)
                org.junit.Assert.assertEquals(4, read)
            }
        }
        val drawables = listOf(
            R.drawable.img_sso_campus_banner,
            R.drawable.img_ai_scheduler_banner,
            R.drawable.ic_launcher_art
        )
        drawables.forEach { drawableId ->
            val bmp = android.graphics.BitmapFactory.decodeResource(context.resources, drawableId)
            org.junit.Assert.assertNotNull(bmp)
            org.junit.Assert.assertTrue(bmp.width > 0 && bmp.height > 0)
        }
    }
}
