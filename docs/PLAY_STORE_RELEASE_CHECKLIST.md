# Google Play Store Release Checklist — MindSparQ Keyboard

- **Application ID**: `com.mindsparq.keyboard`
- **Target / Compile SDK**: 36 (Android 16)
- **Min SDK**: 24 (Android 7.0)
- **Version**: `1.0.0` (`versionCode = 1`)

## 1. Upload Keystore Setup (One-time)
Generate a private Play App Signing upload key (never commit it to Git):
```bash
keytool -genkeypair -v -keystore mindsparq-upload-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```
Configure `keystore.properties` (gitignored) or CI secrets: `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

## 2. Google Play Payments Policy Note (`ENABLE_EXTERNAL_DONATIONS`)
In `app/build.gradle.kts`, `BuildConfig.ENABLE_EXTERNAL_DONATIONS` is set to `true` for direct/GitHub builds with **eSewa (`+977 9857058666`)**.
- Before submitting to Google Play Store, review Google Play's Payments Policy regarding external donation/payment links for non-profit vs commercial apps.
- If Play Console requests removal of external eSewa buttons for the Play Store track, set `ENABLE_EXTERNAL_DONATIONS` to `false` (or add a dedicated `play` product flavor) — the contact/inquiry hub stays intact automatically.

## 3. Required Play Console Declarations
- **Privacy Policy URL**: Host the policy at `https://mindsparqeducation.com.np/privacy-policy` matching the in-app Privacy Policy dialog.
- **Data Safety Form**:
  - Keystrokes / typed text: **Not collected** (processed locally; optional BYOK AI sends user-selected text directly to user's chosen API provider).
  - Audio (`RECORD_AUDIO`): **Not collected by MindSparQ** (passed to Android system `SpeechRecognizer` only when user taps the mic).
  - Financial / OTP / Password fields: Automatically shielded and never stored.
  - Encryption in transit: **Yes** (HTTPS enforced via `network_security_config.xml`).
  - Ads / Third-party trackers: **No**.
- **App Access / IME Instructions**: Explain to reviewers how to enable **MindSparQ AI Keyboard** in Android Settings → System → Keyboard.
- **Permissions Justifications**:
  - `INTERNET` / `ACCESS_NETWORK_STATE`: Optional BYOK AI requests, update checks (Play In-App Updates / GitHub Releases), online speech recognition.
  - `RECORD_AUDIO`: User-initiated voice dictation.
  - `VIBRATE`: Keypress haptic feedback.

## 4. Pre-Upload Verification
1. `./gradlew testDebugUnitTest` — All tests green.
2. `./gradlew lintDebug` — Zero security/correctness errors.
3. `./gradlew bundleRelease` — Signed `.aab` generated at `app/build/outputs/bundle/release/app-release.aab`.
4. Test the signed APK on a real Android device (IME enable, Nepali/English typing, clipboard shield on password field, auto-update prompt dialog, About/eSewa/WhatsApp links).
