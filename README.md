# MindSparQ AI Keyboard

Enterprise-grade, privacy-first multilingual Android Input Method (`com.mindsparq.keyboard`) built with Kotlin, Jetpack Compose, and Material 3 by **MindSparQ Education and Technology** (Butwal-11, Kalikanagar, Nepal).

## Key Features
- **Multilingual Engine**: English (US), Romanized Nepali, Nepali Unicode (Devanagari), Traditional Nepali (Remington), Hindi, Spanish, French, German, and Arabic.
- **Smart Input**: Glide typing, spacebar cursor control, backspace word-swipe delete, contextual layouts (Email, Phone, URL, Decimal, Password, OTP), and S-Pen/Handwriting pad.
- **Auto Voice Typing**: Multilingual speech dictation with automatic language detection and voice editing commands.
- **Encrypted Clipboard & Snippets**: Hardware-backed Android Keystore **AES-256-GCM** encryption, OTP/password/card filtering, auto-expiry, pinning, and dynamic variables (`{{date}}`, `{{time}}`, `{{bs_date}}`).
- **BYOK Cloud AI (Optional)**: Bring your own Gemini, OpenRouter, or custom OpenAI-compatible HTTPS API key. Core typing works 100% offline.
- **Reactive Online Auto-Update**: Monitors connectivity and checks **Google Play In-App Updates API** + official **GitHub Releases** automatically (plus 24-hour background WorkManager checks), prompting users immediately when a new version is available.
- **About, Contact & Easy Support**: Quick inquiry hub (Call, WhatsApp, Email, Website, GitHub), easy **eSewa** support/donation flow, and built-in Privacy Policy.

## Security & Privacy Architecture
- **Zero Ads / Zero Trackers / Zero Foreign Telemetry SDKs**
- **Strict HTTPS Only**: `cleartextTrafficPermitted="false"` in `network_security_config.xml`
- **SSRF & Secret Redaction**: `PrivacyGuard` blocks private/loopback/metadata URLs and redacts API keys/JWTs from error logs
- **Cloud Backup Exclusions**: `mindsparq_secure_creds.xml` and `mindsparq_keyboard.db` are excluded from cloud backup & device transfer
- **Scoped FileProvider**: Restricted to `kb_media/` and `cache/gifs/`
- **R8 Hardening**: Release builds enable `isMinifyEnabled = true`, `isShrinkResources = true`, and strip verbose/debug/info logs

## Building & Signing
```bash
# Run unit & Robolectric tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Build R8-hardened Release APK & Play Store AAB
./gradlew assembleRelease bundleRelease
```

To sign release builds locally, create a gitignored `keystore.properties` file in the repository root:
```properties
storeFile=/absolute/path/to/mindsparq-upload-key.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=upload
keyPassword=YOUR_KEY_PASSWORD
```
Or provide `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` as CI environment variables.

## Developed & Supported By
- **Organization**: MindSparQ Education and Technology (*Empowering Minds, Creating Innovators.*)
- **Founder**: Samay Budhathoki Chhetri
- **Location**: Butwal-11, Kalikanagar, Nepal
- **Call / WhatsApp / eSewa**: `+977 9857058666`
- **Email**: merokhoj@gmail.com
- **Website**: https://mindsparqeducation.com.np
- **Motto**: *Let's Learn. Innovate. Create.*
