package com.abdulrahman.lahjakey.ime.layout

import androidx.compose.runtime.Immutable

enum class KeyType {
    CHAR,
    SHIFT,
    BACKSPACE,
    ENTER,
    SPACE,
    EMOJI_TOGGLE,
    SWITCH_SYMBOLS,
    SWITCH_SYMBOLS_PAGE_2,
    SWITCH_LETTERS,
    LANGUAGE_SWITCH,
    GLOBE_IME_SWITCH,
    ARABIC_ALT_TOGGLE
}

enum class KeyboardMode {
    ARABIC,
    ARABIC_ALT,
    ENGLISH,
    SYMBOLS_1,
    SYMBOLS_2
}

enum class ShiftState {
    OFF,
    SHIFTED,
    CAPS_LOCK
}

enum class SmartEnterAction(val labelAr: String, val labelEn: String) {
    NEWLINE("سطر", "↵"),
    SEND("إرسال", "Send"),
    SEARCH("بحث", "Search"),
    DONE("تم", "Done"),
    NEXT("التالي", "Next"),
    GO("انتقال", "Go")
}

@Immutable
data class KeySpec(
    val id: String,
    val label: String,
    val output: String = label,
    val type: KeyType = KeyType.CHAR,
    val weight: Float = 1f,
    val longPressOptions: List<String> = emptyList(),
    val secondaryHint: String? = null,
    val isCapsule: Boolean = false,
    val isBorderlessIcon: Boolean = false
)
