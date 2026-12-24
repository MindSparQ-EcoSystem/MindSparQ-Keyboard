package com.mindsparq.keyboard

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.view.inputmethod.InputMethod
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
        assertEquals("com.mindsparq.keyboard", context.packageName)

        val imeIntent = Intent(InputMethod.SERVICE_INTERFACE)
        val services = context.packageManager.queryIntentServices(imeIntent, PackageManager.GET_META_DATA)
        assertTrue(
            "Expected MindSparQInputMethodService to be registered in AndroidManifest",
            services.any { it.serviceInfo.name == "com.mindsparq.keyboard.ime.MindSparQInputMethodService" }
        )
    }

    @Test
    fun onboardingNavigatesToHomeDashboardAndPlayground() {
        composeRule.onNodeWithTag("skip_onboarding_button").assertIsDisplayed()
        composeRule.onNodeWithTag("skip_onboarding_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("playground_text_field").performScrollTo().assertIsDisplayed()
    }
}
