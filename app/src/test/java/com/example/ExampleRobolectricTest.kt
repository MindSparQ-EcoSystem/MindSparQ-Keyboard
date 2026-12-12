package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.view.inputmethod.InputMethod
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appNameAndImeServiceAreRegistered() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("MindSparQ", context.getString(R.string.app_name))

        val imeIntent = Intent(InputMethod.SERVICE_INTERFACE)
        val services = context.packageManager.queryIntentServices(imeIntent, PackageManager.GET_META_DATA)
        assertTrue(
            "Expected MindSparQInputMethodService to be registered in AndroidManifest",
            services.any { it.serviceInfo.name.endsWith("MindSparQInputMethodService") }
        )
    }

    @Test
    fun onboardingNavigatesToHomeDashboardAndPlayground() {
        composeRule.onNodeWithText("MindSparQ AI Keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("continue_to_dashboard_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("playground_text_field").assertIsDisplayed()
    }
}
