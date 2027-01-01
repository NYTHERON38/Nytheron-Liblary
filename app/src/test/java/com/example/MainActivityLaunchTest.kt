package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class MainActivityLaunchTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivity_launchesWithoutCrash() {
        println("Firebase apps count: ${FirebaseApp.getApps(composeRule.activity).size}")
        composeRule.waitForIdle()
        val titleBounds = composeRule.onNodeWithText("Nytheron Library")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val signInBounds = composeRule.onNodeWithTag("google_sign_in_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val browseBounds = composeRule.onNodeWithTag("browse_catalog_button")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        assertTrue("Title width must be > 0", titleBounds.width > 0f && titleBounds.height > 0f)
        assertTrue("Sign-in button bounds must be > 0", signInBounds.width > 0f && signInBounds.height > 0f)
        assertTrue("Browse button bounds must be > 0", browseBounds.width > 0f && browseBounds.height > 0f)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp-night-xxhdpi")
    fun mainActivity_launchesVisiblyInDarkMode() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Nytheron Library").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeRule.onNodeWithTag("browse_catalog_button").assertIsDisplayed()
    }

    @Test
    fun mainActivity_browseCatalogOpensExploreWithoutCrash() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("browse_catalog_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("open_barcode_scanner_button")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("open_barcode_scanner_button").assertIsDisplayed()
        composeRule.onNodeWithTag("open_search_filters_button").assertIsDisplayed()
    }
}
