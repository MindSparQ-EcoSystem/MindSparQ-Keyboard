package com.mindsparq.keyboard.core.security

import android.text.InputType
import android.view.inputmethod.EditorInfo
import java.net.URI
import java.util.Locale

/**
 * Enforces privacy-first and security-first guards across IME input fields,
 * clipboard capture, error log redaction, and custom AI endpoint validation.
 */
object PrivacyGuard {

    private val OTP_REGEX = Regex("\\b(?:otp|verification|code|pin)\\b.{0,16}\\b\\d{4,8}\\b", RegexOption.IGNORE_CASE)
    private val CARD_REGEX = Regex("\\b(?:\\d[ -]*?){13,19}\\b")
    private val API_KEY_PREFIX_REGEX = Regex(
        "\\b(?:sk-or-v1-[A-Za-z0-9_-]{12,}|sk-[A-Za-z0-9_-]{20,}|AIza[0-9A-Za-z_-]{20,}|gh[pousr]_[0-9A-Za-z]{20,}|AKIA[0-9A-Z]{16,20})\\b"
    )
    private val BEARER_TOKEN_REGEX = Regex("\\bBearer\\s+[A-Za-z0-9._~+/-]{16,}=*", RegexOption.IGNORE_CASE)
    private val JWT_REGEX = Regex("\\beyJ[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\b")
    private val QUERY_KEY_REGEX = Regex("([?&](?:key|api_key|token|access_token)=)[^&\\s]+", RegexOption.IGNORE_CASE)
    private val IPV4_REGEX = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")

    fun isSensitiveInputField(editorInfo: EditorInfo?): Boolean {
        if (editorInfo == null) return false
        val inputType = editorInfo.inputType
        val klass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        val isPasswordVariation = when (klass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }

        val noPersonalizedLearning =
            (editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0

        return isPasswordVariation || noPersonalizedLearning
    }

    fun isPasswordField(editorInfo: EditorInfo?): Boolean {
        if (editorInfo == null) return false
        val inputType = editorInfo.inputType
        val klass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (klass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    fun isSensitiveClipboardText(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return true
        if (OTP_REGEX.containsMatchIn(trimmed)) return true
        if (API_KEY_PREFIX_REGEX.containsMatchIn(trimmed)) return true
        if (BEARER_TOKEN_REGEX.containsMatchIn(trimmed)) return true
        if (JWT_REGEX.containsMatchIn(trimmed)) return true
        // Simple length guard for raw payment card sequences
        if (trimmed.length in 13..25 && CARD_REGEX.matches(trimmed)) return true
        return false
    }

    fun redactSecrets(text: String): String {
        if (text.isEmpty()) return text
        return text
            .replace(QUERY_KEY_REGEX, "$1[REDACTED]")
            .replace(BEARER_TOKEN_REGEX, "Bearer [REDACTED]")
            .replace(API_KEY_PREFIX_REGEX, "[REDACTED_KEY]")
            .replace(JWT_REGEX, "[REDACTED_JWT]")
    }

    /**
     * Validates custom AI provider base URLs against SSRF and cleartext downgrade risks:
     * - Enforces HTTPS scheme only
     * - Rejects embedded userinfo, query strings, or fragments
     * - Rejects localhost, internal domain suffixes, and loopback/private/link-local IPs
     */
    fun validatePublicHttpsUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        require(trimmed.isNotEmpty()) { "Provider URL cannot be empty." }

        val uri = runCatching { URI(trimmed) }.getOrElse {
            throw IllegalArgumentException("Invalid provider URL format.")
        }
        require(uri.scheme.equals("https", ignoreCase = true)) {
            "Only secure HTTPS endpoints are permitted."
        }
        require(uri.rawUserInfo.isNullOrEmpty()) {
            "Credentials inside URLs are not allowed."
        }
        require(uri.rawQuery.isNullOrEmpty() && uri.rawFragment.isNullOrEmpty()) {
            "Provider base URL must not include query parameters or fragments."
        }

        val host = uri.host?.trim('[', ']')?.lowercase(Locale.US)
            ?: throw IllegalArgumentException("Provider URL must include a valid hostname.")

        require(
            host != "localhost" &&
                !host.endsWith(".localhost") &&
                !host.endsWith(".local") &&
                !host.endsWith(".internal") &&
                !host.endsWith(".arpa")
        ) {
            "Local or internal network hostnames are blocked for security."
        }

        // Block IPv6 loopback, link-local, unique-local, and mapped addresses
        if (host.contains(':')) {
            val cleanV6 = host.substringBefore('%')
            require(
                cleanV6 != "::" &&
                    cleanV6 != "::1" &&
                    !cleanV6.startsWith("0:0:0:0:0:0:0:") &&
                    !cleanV6.startsWith("fe80:") &&
                    !cleanV6.startsWith("fc") &&
                    !cleanV6.startsWith("fd") &&
                    !cleanV6.startsWith("::ffff:")
            ) {
                "Private or loopback IPv6 endpoints are blocked."
            }
        }

        // Block IPv4 loopback, RFC1918, CGNAT, and cloud metadata ranges (169.254.0.0/16)
        val ipv4Match = IPV4_REGEX.matchEntire(host)
        if (ipv4Match != null) {
            val octets = ipv4Match.groupValues.drop(1).map { it.toIntOrNull() ?: -1 }
            require(octets.all { it in 0..255 }) { "Invalid IPv4 host." }
            val (a, b, _, _) = octets
            val blocked = a == 0 ||
                a == 10 ||
                a == 127 ||
                (a == 169 && b == 254) ||
                (a == 172 && b in 16..31) ||
                (a == 192 && b == 168) ||
                (a == 100 && b in 64..127)
            require(!blocked) { "Private, loopback, or metadata IP endpoints are blocked." }
        }

        return trimmed
    }

    fun isOfficialOpenRouterHost(url: String): Boolean {
        val host = runCatching { URI(url).host?.lowercase(Locale.US) }.getOrNull() ?: return false
        return host == "openrouter.ai" || host.endsWith(".openrouter.ai")
    }
}
