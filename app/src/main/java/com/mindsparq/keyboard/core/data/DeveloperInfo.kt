package com.mindsparq.keyboard.core.data

import java.net.URLEncoder

object DeveloperInfo {
    const val ORGANIZATION = "MindSparQ Education and Technology"
    const val TAGLINE = "Empowering Minds, Creating Innovators."
    const val FOUNDER = "Samay Budhathoki Chhetri"
    const val LOCATION = "Butwal-11, Kalikanagar, Nepal"
    const val BIO =
        "Founded by Samay Budhathoki Chhetri, MindSparQ is an education and technology company based in Butwal, Nepal, focused on digital innovation, software development, and practical technology education."
    val SERVICES = listOf(
        "Mobile App & Web Development",
        "Custom Software & AI Solutions",
        "AI, Coding & Robotics Training",
        "Technology Workshops & Professional Training",
        "Educational Technology (EdTech) Solutions"
    )
    const val ESEWA_RAW_ID = "9857058666"
    const val ESEWA_NUMBER = "+977 9857058666"
    const val ESEWA_PACKAGE = "com.f1soft.esewa"
    const val ESEWA_PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.f1soft.esewa"
    val DONATION_PRESET_AMOUNTS_NPR = listOf(100, 250, 500, 1000)

    const val PHONE_DISPLAY = "+977 9857058666"
    const val PHONE_DIAL_URI = "tel:+9779857058666"
    const val WHATSAPP_NUMBER_DIGITS = "9779857058666"
    const val WHATSAPP_URL = "https://wa.me/9779857058666"
    const val EMAIL = "merokhoj@gmail.com"
    const val WEBSITE_URL = "https://mindsparqeducation.com.np"
    const val PRIVACY_POLICY_URL = "https://mindsparqeducation.com.np/privacy-policy"
    const val GITHUB_REPO_URL = "https://github.com/MindSparQ-EcoSystem/MindSparQ-Keyboard"
    const val GITHUB_RELEASES_URL = "https://github.com/MindSparQ-EcoSystem/MindSparQ-Keyboard/releases"

    val INQUIRY_TOPICS = listOf(
        "Keyboard Support / Bug",
        "App & Web Development",
        "AI & Robotics Training",
        "Partnership / Custom Software"
    )

    const val CONTACT_NOTE =
        "For app development, software solutions, technology training, collaboration, or technical support, feel free to contact us."
    const val MOTTO = "Let's Learn. Innovate. Create."

    fun buildWhatsAppInquiryUrl(topic: String, customMessage: String = ""): String {
        val text = buildString {
            append("Namaste MindSparQ Education and Technology!")
            if (topic.isNotBlank()) {
                append(" Inquiry: $topic.")
            }
            if (customMessage.isNotBlank()) {
                append(" $customMessage")
            }
        }
        val encoded = URLEncoder.encode(text, Charsets.UTF_8.name()).replace("+", "%20")
        return "https://wa.me/$WHATSAPP_NUMBER_DIGITS?text=$encoded"
    }

    fun buildDonationWhatsAppUrl(amountNpr: Int?): String {
        val amountClause = if (amountNpr != null && amountNpr > 0) {
            "NPR $amountNpr"
        } else {
            "a voluntary donation"
        }
        val msg = "Namaste Samay Budhathoki Chhetri / MindSparQ! I would like to support MindSparQ AI Keyboard with $amountClause via eSewa ($ESEWA_NUMBER)."
        val encoded = URLEncoder.encode(msg, Charsets.UTF_8.name()).replace("+", "%20")
        return "https://wa.me/$WHATSAPP_NUMBER_DIGITS?text=$encoded"
    }

    fun buildDonationShareText(amountNpr: Int?): String = buildString {
        appendLine("Support MindSparQ AI Keyboard ($ORGANIZATION)")
        appendLine("Account Holder: $FOUNDER")
        appendLine("eSewa ID: $ESEWA_RAW_ID ($ESEWA_NUMBER)")
        if (amountNpr != null && amountNpr > 0) {
            appendLine("Suggested Support: NPR $amountNpr")
        }
        appendLine("Call / WhatsApp: $PHONE_DISPLAY")
        appendLine("Website: $WEBSITE_URL")
        append("Thank you for keeping MindSparQ Keyboard free and ad-free!")
    }
}
