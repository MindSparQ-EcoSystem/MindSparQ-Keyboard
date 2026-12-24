package com.mindsparq.keyboard

import com.mindsparq.keyboard.core.data.DeveloperInfo
import com.mindsparq.keyboard.core.security.PrivacyGuard
import com.mindsparq.keyboard.core.update.AppUpdateCoordinator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnterpriseProductionAuditTest {

    @Test
    fun productionPackageIdAndConfigAreHardened() {
        assertEquals("com.mindsparq.keyboard", BuildConfig.APPLICATION_ID)
        assertTrue(BuildConfig.GITHUB_RELEASES_API_URL.startsWith("https://api.github.com/repos/MindSparQ-EcoSystem/MindSparQ-Keyboard/"))
        assertTrue(BuildConfig.GITHUB_RELEASES_WEB_URL.startsWith("https://github.com/MindSparQ-EcoSystem/MindSparQ-Keyboard/"))
    }

    @Test
    fun semverComparisonHandlesPrefixesAndEdgeCases() {
        assertTrue(AppUpdateCoordinator.isNewerVersionName("v1.0.1", "1.0.0"))
        assertTrue(AppUpdateCoordinator.isNewerVersionName("1.2.0", "1.1.9"))
        assertTrue(AppUpdateCoordinator.isNewerVersionName("2.0", "1.9.9"))
        assertTrue(AppUpdateCoordinator.isNewerVersionName("V1.0.10", "1.0.2"))

        assertFalse(AppUpdateCoordinator.isNewerVersionName("1.0.0", "1.0.0"))
        assertFalse(AppUpdateCoordinator.isNewerVersionName("v1.0.0", "1.0.0"))
        assertFalse(AppUpdateCoordinator.isNewerVersionName("0.9.9", "1.0.0"))
        assertFalse(AppUpdateCoordinator.isNewerVersionName("invalid", "1.0.0"))
        assertFalse(AppUpdateCoordinator.isNewerVersionName("", "1.0.0"))
    }

    @Test
    fun gitHubReleaseParserIgnoresDraftsAndPrereleasesAndSanitizesUrls() {
        val validJson = """
            {
              "tag_name": "v1.2.0",
              "name": "MindSparQ v1.2.0",
              "body": "Reactive auto-update and security hardening.",
              "html_url": "https://github.com/MindSparQ-EcoSystem/MindSparQ-Keyboard/releases/tag/v1.2.0",
              "draft": false,
              "prerelease": false
            }
        """.trimIndent()
        val parsed = AppUpdateCoordinator.parseGitHubReleaseJson(validJson)
        assertNotNull(parsed)
        assertEquals("1.2.0", parsed!!.versionName)
        assertTrue(parsed.releaseNotes.contains("security hardening"))
        assertEquals(
            "https://github.com/MindSparQ-EcoSystem/MindSparQ-Keyboard/releases/tag/v1.2.0",
            AppUpdateCoordinator.sanitizeStoreUrl(parsed.storeUrl, BuildConfig.APPLICATION_ID)
        )

        val draftJson = validJson.replace("\"draft\": false", "\"draft\": true")
        assertNull(AppUpdateCoordinator.parseGitHubReleaseJson(draftJson))

        val preJson = validJson.replace("\"prerelease\": false", "\"prerelease\": true")
        assertNull(AppUpdateCoordinator.parseGitHubReleaseJson(preJson))

        assertEquals(
            "https://play.google.com/store/apps/details?id=com.mindsparq.keyboard",
            AppUpdateCoordinator.sanitizeStoreUrl("https://evil.example/fake.apk", BuildConfig.APPLICATION_ID)
        )
        assertEquals(
            "https://mindsparqeducation.com.np/releases",
            AppUpdateCoordinator.sanitizeStoreUrl("https://mindsparqeducation.com.np/releases", BuildConfig.APPLICATION_ID)
        )
    }

    @Test
    fun onlineReconnectThrottlePreventsApiSpamWhileAllowingFirstCheck() {
        val now = 1_800_000_000_000L
        assertTrue(AppUpdateCoordinator.isOnlineReconnectCheckDue(0L, now))
        assertFalse(AppUpdateCoordinator.isOnlineReconnectCheckDue(now - 60_000L, now))
        assertTrue(AppUpdateCoordinator.isOnlineReconnectCheckDue(now - AppUpdateCoordinator.ONLINE_RECONNECT_THROTTLE_MS, now))
    }

    @Test
    fun developerInfoAndDonationHelpersContainVerifiedDetails() {
        assertEquals("MindSparQ Education and Technology", DeveloperInfo.ORGANIZATION)
        assertEquals("Samay Budhathoki Chhetri", DeveloperInfo.FOUNDER)
        assertEquals("Butwal-11, Kalikanagar, Nepal", DeveloperInfo.LOCATION)
        assertEquals("9857058666", DeveloperInfo.ESEWA_RAW_ID)
        assertEquals("+977 9857058666", DeveloperInfo.ESEWA_NUMBER)
        assertEquals("+977 9857058666", DeveloperInfo.PHONE_DISPLAY)
        assertEquals("merokhoj@gmail.com", DeveloperInfo.EMAIL)
        assertEquals("https://mindsparqeducation.com.np", DeveloperInfo.WEBSITE_URL)
        assertEquals("com.f1soft.esewa", DeveloperInfo.ESEWA_PACKAGE)

        val share = DeveloperInfo.buildDonationShareText(500)
        assertTrue(share.contains("9857058666"))
        assertTrue(share.contains("NPR 500"))
        assertTrue(share.contains("Samay Budhathoki Chhetri"))

        val inquiryUrl = DeveloperInfo.buildWhatsAppInquiryUrl("Keyboard Support / Bug")
        assertTrue(inquiryUrl.startsWith("https://wa.me/9779857058666?text="))
        assertTrue(inquiryUrl.contains("Keyboard"))

        val donateWaUrl = DeveloperInfo.buildDonationWhatsAppUrl(250)
        assertTrue(donateWaUrl.startsWith("https://wa.me/9779857058666?text="))
        assertTrue(donateWaUrl.contains("250"))
    }

    @Test
    fun privacyGuardBlocksNonHttpsAndPrivateNetworks() {
        assertTrue(runCatching { PrivacyGuard.validatePublicHttpsUrl("http://mindsparqeducation.com.np") }.isFailure)
        assertTrue(runCatching { PrivacyGuard.validatePublicHttpsUrl("https://127.0.0.1/api") }.isFailure)
        assertTrue(runCatching { PrivacyGuard.validatePublicHttpsUrl("https://192.168.1.10/api") }.isFailure)
        assertEquals("https://api.openai.com/v1", PrivacyGuard.validatePublicHttpsUrl("https://api.openai.com/v1/"))
    }
}
