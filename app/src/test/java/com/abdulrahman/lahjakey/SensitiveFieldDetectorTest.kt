package com.abdulrahman.lahjakey

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.abdulrahman.lahjakey.security.SensitiveFieldDetector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveFieldDetectorTest {

    @Test
    fun detectsAllPasswordVariations() {
        assertTrue(
            SensitiveFieldDetector.isSensitiveInputType(
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            )
        )
        assertTrue(
            SensitiveFieldDetector.isSensitiveInputType(
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            )
        )
        assertTrue(
            SensitiveFieldDetector.isSensitiveInputType(
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            )
        )
        assertTrue(
            SensitiveFieldDetector.isSensitiveInputType(
                InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            )
        )
    }

    @Test
    fun detectsIncognitoAndSensitiveHints() {
        assertTrue(
            SensitiveFieldDetector.isSensitiveInputType(
                inputType = InputType.TYPE_CLASS_TEXT,
                imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
            )
        )
        assertTrue(
            SensitiveFieldDetector.isSensitiveInputType(
                inputType = InputType.TYPE_CLASS_NUMBER,
                hintText = "Enter OTP code"
            )
        )
        assertTrue(
            SensitiveFieldDetector.isSensitiveInputType(
                inputType = InputType.TYPE_CLASS_TEXT,
                hintText = "أدخل رمز التحقق"
            )
        )
        assertTrue(
            SensitiveFieldDetector.isSensitiveInputType(
                inputType = InputType.TYPE_CLASS_TEXT,
                hintText = "كلمة المرور"
            )
        )
    }

    @Test
    fun allowsNormalTextFields() {
        assertFalse(
            SensitiveFieldDetector.isSensitiveInputType(
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                imeOptions = EditorInfo.IME_ACTION_SEND,
                hintText = "اكتب رسالتك هنا"
            )
        )
        assertFalse(
            SensitiveFieldDetector.isSensitiveInputType(
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                hintText = "Email address"
            )
        )
    }
}
