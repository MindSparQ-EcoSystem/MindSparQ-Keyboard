package com.mindsparq.keyboard.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import java.util.Locale

enum class InputContextKind(val id: String, val label: String) {
    NORMAL("normal", "Text"),
    EMAIL("email", "Email"),
    PASSWORD("password", "Password"),
    PHONE("phone", "Phone"),
    DECIMAL("decimal", "Decimal"),
    SIGNED_NUMBER("signed", "Number"),
    NUMBER("number", "Number"),
    OTP("otp", "OTP"),
    URL("url", "URL"),
    SEARCH("search", "Search"),
    USERNAME("username", "Username"),
    DATE("date", "Date"),
    TIME("time", "Time")
}

enum class ImeEnterAction {
    ENTER,
    SEARCH,
    GO,
    SEND,
    NEXT,
    DONE
}

data class InputFieldContext(
    val kind: InputContextKind = InputContextKind.NORMAL,
    val enterAction: ImeEnterAction = ImeEnterAction.ENTER,
    val isPasswordField: Boolean = false,
    val isSecureField: Boolean = false,
    val disablePredictions: Boolean = false,
    val disableAutocorrect: Boolean = false,
    val disableLearning: Boolean = false,
    val quickContextChips: List<String> = emptyList()
) {
    val usesNumericKeypad: Boolean
        get() = kind in setOf(
            InputContextKind.PHONE,
            InputContextKind.DECIMAL,
            InputContextKind.SIGNED_NUMBER,
            InputContextKind.NUMBER,
            InputContextKind.OTP,
            InputContextKind.DATE,
            InputContextKind.TIME
        )

    companion object {
        val DEFAULT = InputFieldContext()
    }
}

/**
 * Analyzes Android EditorInfo metadata (inputType, imeOptions, hints, fieldName)
 * to automatically adapt keyboard layout, action button, and privacy protections.
 */
object InputContextEngine {

    private val EMAIL_CHIPS = listOf("@", ".com", ".np", ".org", "_", "-")
    private val URL_CHIPS = listOf("https://", ".com", "/", ":", ".np", "_")
    private val USERNAME_CHIPS = listOf("_", ".", "-", "@")

    fun analyze(editorInfo: EditorInfo?, smartContextEnabled: Boolean = true): InputFieldContext {
        if (editorInfo == null) return InputFieldContext.DEFAULT

        val inputType = editorInfo.inputType
        val klass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val flags = inputType and InputType.TYPE_MASK_FLAGS

        val isPassword = when (klass) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
        val noLearningFlag = (editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        val noSuggestionsFlag = (flags and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
        val isSecure = isPassword || noLearningFlag

        val actionBits = editorInfo.imeOptions and EditorInfo.IME_MASK_ACTION
        val enterAction = when (actionBits) {
            EditorInfo.IME_ACTION_SEARCH -> ImeEnterAction.SEARCH
            EditorInfo.IME_ACTION_SEND -> ImeEnterAction.SEND
            EditorInfo.IME_ACTION_GO -> ImeEnterAction.GO
            EditorInfo.IME_ACTION_NEXT -> ImeEnterAction.NEXT
            EditorInfo.IME_ACTION_DONE -> ImeEnterAction.DONE
            else -> ImeEnterAction.ENTER
        }

        if (!smartContextEnabled) {
            return InputFieldContext(
                kind = if (isPassword) InputContextKind.PASSWORD else InputContextKind.NORMAL,
                enterAction = enterAction,
                isPasswordField = isPassword,
                isSecureField = isSecure,
                disablePredictions = isSecure || noSuggestionsFlag,
                disableAutocorrect = isSecure || noSuggestionsFlag,
                disableLearning = isSecure
            )
        }

        val hintLower = buildString {
            editorInfo.hintText?.let { append(it).append(' ') }
            editorInfo.fieldName?.let { append(it).append(' ') }
            editorInfo.privateImeOptions?.let { append(it) }
        }.lowercase(Locale.US)

        val looksLikeOtp = hintLower.contains("otp") ||
            hintLower.contains("verification") ||
            hintLower.contains("passcode") ||
            hintLower.contains("2fa")

        val looksLikeUsername = hintLower.contains("username") ||
            hintLower.contains("user_name") ||
            hintLower.contains("handle")

        val kind = when {
            isPassword -> InputContextKind.PASSWORD
            klass == InputType.TYPE_CLASS_PHONE -> InputContextKind.PHONE
            klass == InputType.TYPE_CLASS_DATETIME -> {
                if (variation == InputType.TYPE_DATETIME_VARIATION_TIME) InputContextKind.TIME
                else InputContextKind.DATE
            }
            klass == InputType.TYPE_CLASS_NUMBER -> when {
                looksLikeOtp -> InputContextKind.OTP
                (flags and InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0 -> InputContextKind.DECIMAL
                (flags and InputType.TYPE_NUMBER_FLAG_SIGNED) != 0 -> InputContextKind.SIGNED_NUMBER
                else -> InputContextKind.NUMBER
            }
            klass == InputType.TYPE_CLASS_TEXT -> when {
                variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> InputContextKind.EMAIL
                variation == InputType.TYPE_TEXT_VARIATION_URI -> InputContextKind.URL
                looksLikeOtp -> InputContextKind.OTP
                looksLikeUsername -> InputContextKind.USERNAME
                enterAction == ImeEnterAction.SEARCH ||
                    variation == InputType.TYPE_TEXT_VARIATION_FILTER -> InputContextKind.SEARCH
                else -> InputContextKind.NORMAL
            }
            looksLikeOtp -> InputContextKind.OTP
            else -> InputContextKind.NORMAL
        }

        val chips = when (kind) {
            InputContextKind.EMAIL -> EMAIL_CHIPS
            InputContextKind.URL -> URL_CHIPS
            InputContextKind.USERNAME -> USERNAME_CHIPS
            else -> emptyList()
        }

        val suppressAutocomplete = isSecure ||
            noSuggestionsFlag ||
            kind == InputContextKind.EMAIL ||
            kind == InputContextKind.URL ||
            kind == InputContextKind.USERNAME ||
            kind == InputContextKind.OTP

        return InputFieldContext(
            kind = kind,
            enterAction = enterAction,
            isPasswordField = isPassword,
            isSecureField = isSecure,
            disablePredictions = suppressAutocomplete,
            disableAutocorrect = suppressAutocomplete || kind == InputContextKind.SEARCH,
            disableLearning = isSecure || kind == InputContextKind.OTP,
            quickContextChips = chips
        )
    }

    fun forPlaygroundPreview(kind: InputContextKind): InputFieldContext {
        return when (kind) {
            InputContextKind.NORMAL -> InputFieldContext.DEFAULT
            InputContextKind.EMAIL -> InputFieldContext(
                kind = InputContextKind.EMAIL,
                enterAction = ImeEnterAction.NEXT,
                disablePredictions = true,
                disableAutocorrect = true,
                quickContextChips = EMAIL_CHIPS
            )
            InputContextKind.PASSWORD -> InputFieldContext(
                kind = InputContextKind.PASSWORD,
                enterAction = ImeEnterAction.DONE,
                isPasswordField = true,
                isSecureField = true,
                disablePredictions = true,
                disableAutocorrect = true,
                disableLearning = true
            )
            InputContextKind.PHONE -> InputFieldContext(
                kind = InputContextKind.PHONE,
                enterAction = ImeEnterAction.DONE,
                disablePredictions = true,
                disableAutocorrect = true
            )
            InputContextKind.DECIMAL -> InputFieldContext(
                kind = InputContextKind.DECIMAL,
                enterAction = ImeEnterAction.DONE,
                disablePredictions = true,
                disableAutocorrect = true
            )
            InputContextKind.URL -> InputFieldContext(
                kind = InputContextKind.URL,
                enterAction = ImeEnterAction.GO,
                disablePredictions = true,
                disableAutocorrect = true,
                quickContextChips = URL_CHIPS
            )
            InputContextKind.OTP -> InputFieldContext(
                kind = InputContextKind.OTP,
                enterAction = ImeEnterAction.DONE,
                disablePredictions = true,
                disableAutocorrect = true,
                disableLearning = true
            )
            else -> InputFieldContext(kind = kind)
        }
    }
}
