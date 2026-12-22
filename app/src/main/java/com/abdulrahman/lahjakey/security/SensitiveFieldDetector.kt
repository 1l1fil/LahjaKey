package com.abdulrahman.lahjakey.security

import android.text.InputType
import android.view.inputmethod.EditorInfo
import java.util.Locale

object SensitiveFieldDetector {

    private val sensitiveHintKeywords = listOf(
        "password",
        "passcode",
        "passwd",
        "pin",
        "otp",
        "cvv",
        "cvc",
        "verification code",
        "one-time code",
        "one time code",
        "security code",
        "كلمة المرور",
        "كلمة السر",
        "الرمز السري",
        "رمز التحقق",
        "رمز الأمان",
        "رقم سري"
    )

    fun isSensitive(editorInfo: EditorInfo?): Boolean {
        if (editorInfo == null) return false
        return isSensitiveInputType(
            inputType = editorInfo.inputType,
            imeOptions = editorInfo.imeOptions,
            hintText = editorInfo.hintText
        )
    }

    fun isSensitiveInputType(
        inputType: Int,
        imeOptions: Int = 0,
        hintText: CharSequence? = null
    ): Boolean {
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        if (inputClass == InputType.TYPE_CLASS_TEXT) {
            if (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            ) {
                return true
            }
        }

        if (inputClass == InputType.TYPE_CLASS_NUMBER) {
            if (variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD) {
                return true
            }
        }

        if ((imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0) {
            return true
        }

        if (!hintText.isNullOrBlank()) {
            val normalizedHint = hintText.toString().lowercase(Locale.ROOT)
            if (sensitiveHintKeywords.any { normalizedHint.contains(it) }) {
                return true
            }
        }

        return false
    }
}
