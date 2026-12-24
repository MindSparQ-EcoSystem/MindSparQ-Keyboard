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

    @Test
    fun geminiRankerPrioritizesModernAndNamedGenerationsOverLegacy() {
        val ranker = com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker
        fun gm(id: String, name: String = id, ctx: Int = 1_048_576) =
            com.mindsparq.keyboard.core.data.AiModelCacheEntity(
                compositeId = "GEMINI_BYOK:$id",
                providerId = "GEMINI_BYOK",
                modelId = id,
                displayName = name,
                contextLength = ctx,
                isFree = id.contains("flash"),
                supportsStreaming = true,
                capabilities = ""
            )

        val mixed = listOf(
            gm("gemini-2.0-flash", "Gemini 2.0 Flash", 1_048_576),
            gm("gemini-2.5-pro", "Gemini 2.5 Pro", 1_048_576),
            gm("gemini-3.5-flash", "Gemini 3.5 Flash", 1_048_576),
            gm("gemini-3.8-pro", "Gemini 3.8 Pro", 2_000_000),
            gm("gemini-4-argon", "Gemini 4 Argon", 2_000_000),
            gm("gemini-4-carbon", "Gemini 4 Carbon", 2_000_000),
            gm("gemini-4-neon", "Gemini 4 Neon", 2_000_000),
            gm("gemini-4-hydrogen", "Gemini 4 Hydrogen", 2_000_000),
            gm("gemini-4-helium", "Gemini 4 Helium", 2_000_000),
            gm("gemini-6-pro", "Gemini 6 Pro", 2_000_000)
        )

        val modernOnly = ranker.rankGeminiModels(mixed, includeLegacy = false)
        assertFalse(modernOnly.any { it.modelId == "gemini-2.0-flash" })
        assertFalse(modernOnly.any { it.modelId == "gemini-2.5-pro" })
        assertEquals("gemini-6-pro", modernOnly.first().modelId)
        assertEquals("gemini-4-helium", modernOnly[1].modelId)
        assertEquals("gemini-4-hydrogen", modernOnly[2].modelId)
        assertEquals("gemini-4-neon", modernOnly[3].modelId)
        assertEquals("gemini-4-carbon", modernOnly[4].modelId)
        assertEquals("gemini-4-argon", modernOnly[5].modelId)
        assertEquals("gemini-3.8-pro", modernOnly[6].modelId)
        assertEquals("gemini-3.5-flash", modernOnly[7].modelId)

        // Graceful fallback: if only legacy models exist, do not return an empty list
        val legacyOnly = listOf(gm("gemini-2.5-pro"), gm("gemini-2.0-flash"))
        assertEquals(2, ranker.rankGeminiModels(legacyOnly, includeLegacy = false).size)
    }

    @Test
    fun openRouterRankerOrdersFreeThenLatestThenHighestContextTokens() {
        val ranker = com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker
        val nowSec = 1_800_000_000L
        val recentSec = nowSec - (10L * 24L * 3600L)
        val oldSec = nowSec - (300L * 24L * 3600L)

        fun om(id: String, free: Boolean, ctx: Int, created: Long) =
            com.mindsparq.keyboard.core.data.AiModelCacheEntity(
                compositeId = "OPENROUTER:$id",
                providerId = "OPENROUTER",
                modelId = id,
                displayName = id,
                contextLength = ctx,
                isFree = free,
                supportsStreaming = true,
                capabilities = "",
                releasedAtEpoch = created
            )

        val raw = listOf(
            om("paid/huge-new", false, 2_000_000, recentSec),
            om("free/old-huge", true, 1_000_000, oldSec),
            om("free/new-small", true, 32_000, recentSec),
            om("free/new-huge", true, 1_000_000, recentSec),
            om("free/new-mid", true, 256_000, recentSec),
            om("free/new-base", true, 128_000, recentSec),
            om("openrouter/free", true, 128_000, 0L)
        )

        val ranked = ranker.rankOpenRouterModels(raw, nowEpochSec = nowSec)
        assertEquals(
            listOf(
                "free/new-huge",
                "free/new-mid",
                "free/new-base",
                "free/new-small",
                "free/old-huge",
                "openrouter/free",
                "paid/huge-new"
            ),
            ranked.map { it.modelId }
        )

        assertEquals("1M tok", ranker.formatContextTokens(1_000_000))
        assertEquals("256K tok", ranker.formatContextTokens(256_000))
        assertEquals("128K tok", ranker.formatContextTokens(128_000))
        assertEquals("32K tok", ranker.formatContextTokens(32_000))

        assertTrue(ranker.isModelSyncDue(0L, nowSec * 1000L))
        assertFalse(ranker.isModelSyncDue((nowSec - 3600L) * 1000L, nowSec * 1000L))
        assertTrue(ranker.isModelSyncDue((nowSec - 90_000L) * 1000L, nowSec * 1000L))
    }

    @Test
    fun devanagariComposingTokensVoicePunctuationAndLocaleSafeMathWork() {
        // Nepali matras, halanta, chandrabindu, and conjuncts stay inside composing word
        assertTrue(com.mindsparq.keyboard.ime.isComposingWordToken("क"))
        assertTrue(com.mindsparq.keyboard.ime.isComposingWordToken("ा"))
        assertTrue(com.mindsparq.keyboard.ime.isComposingWordToken("्"))
        assertTrue(com.mindsparq.keyboard.ime.isComposingWordToken("ँ"))
        assertTrue(com.mindsparq.keyboard.ime.isComposingWordToken("क्ष"))
        assertTrue(com.mindsparq.keyboard.ime.isComposingWordToken("त्र"))
        assertTrue(com.mindsparq.keyboard.ime.isComposingWordToken("ज्ञ"))
        assertTrue(com.mindsparq.keyboard.ime.isComposingWordToken("a"))
        assertFalse(com.mindsparq.keyboard.ime.isComposingWordToken(" "))
        assertFalse(com.mindsparq.keyboard.ime.isComposingWordToken("."))
        assertFalse(com.mindsparq.keyboard.ime.isComposingWordToken("1"))
        assertFalse(com.mindsparq.keyboard.ime.isComposingWordToken("@"))
        assertFalse(com.mindsparq.keyboard.ime.isComposingWordToken(""))

        // Voice full stop adapts cleanly to English vs Nepali/Hindi
        val voice = com.mindsparq.keyboard.engine.voice.VoiceInputController
        assertEquals(". ", voice.fullStopForContext("en-US", "en", "hello"))
        assertEquals(". ", voice.fullStopForContext("auto", "en", "hello world"))
        assertEquals("। ", voice.fullStopForContext("ne-NP", "en", "namaste"))
        assertEquals("। ", voice.fullStopForContext("hi-IN", "en", ""))
        assertEquals("। ", voice.fullStopForContext("auto", "ne_dev", ""))
        assertEquals("। ", voice.fullStopForContext("auto", "en", "नमस्ते साथी"))

        // QuickMath always formats decimal with '.' regardless of device locale
        val prevLocale = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMAN)
            assertEquals("12.5", com.mindsparq.keyboard.ime.QuickMathEvaluator.tryEvaluate("25 / 2 ="))
        } finally {
            java.util.Locale.setDefault(prevLocale)
        }
    }

    @Test
    fun sentencePredictorAndWordRelationsWorkAcrossEnglishAndNepali() {
        val engine = com.mindsparq.keyboard.engine.nepali.SentencePredictionEngine
        val enMode = com.mindsparq.keyboard.core.data.InputLanguageMode.ENGLISH
        val neMode = com.mindsparq.keyboard.core.data.InputLanguageMode.DEVANAGARI_UNICODE
        val romanMode = com.mindsparq.keyboard.core.data.InputLanguageMode.ROMANIZED_NEPALI

        // Blank field produces zero clutter
        assertTrue(engine.predictSentenceContinuations("", enMode).isEmpty())
        assertTrue(engine.predictSentenceContinuations("   ", neMode).isEmpty())
        assertTrue(engine.predictSentenceContinuations("Done.", enMode).isEmpty())

        // Contextual full-sentence continuations
        val enThanks = engine.predictSentenceContinuations("Thank you", enMode)
        assertTrue("Expected English sentence continuation for 'Thank you', got $enThanks", enThanks.isNotEmpty())
        val enWill = engine.predictSentenceContinuations("I will", enMode)
        assertTrue(enWill.any { it.contains("shortly") || it.contains("soon") })

        val neNamaste = engine.predictSentenceContinuations("नमस्ते", neMode)
        assertTrue("Expected Nepali continuation for 'नमस्ते', got $neNamaste", neNamaste.isNotEmpty())
        val romanNamaste = engine.predictSentenceContinuations("namaste", romanMode)
        assertTrue("Expected Romanized Nepali continuation for 'namaste', got $romanNamaste", romanNamaste.isNotEmpty())

        // Bilingual Synonyms & Antonyms
        val happyRel = engine.lookupWordRelations("happy")
        assertNotNull(happyRel)
        assertTrue(happyRel!!.synonyms.contains("joyful"))
        assertTrue(happyRel.antonyms.contains("sad"))

        val neGoodRel = engine.lookupWordRelations("राम्रो")
        assertNotNull(neGoodRel)
        assertTrue(neGoodRel!!.synonyms.contains("उत्कृष्ट"))
        assertTrue(neGoodRel.antonyms.contains("नराम्रो"))

        // AI prediction output parser
        val parsed = engine.parseAiSentencePredictions("for your time today. | let me know if you need help.")
        assertEquals(2, parsed.size)
        assertEquals("for your time today.", parsed[0])
    }
}
