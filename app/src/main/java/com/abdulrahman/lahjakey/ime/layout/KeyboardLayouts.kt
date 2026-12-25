package com.abdulrahman.lahjakey.ime.layout

/**
 * Exact Gboard-style Material You Arabic layout (11 aligned columns, physical LEFT -> RIGHT)
 * plus English QWERTY, Symbols Page 1 & 2 (with Tashkeel & regional letters).
 *
 * CRITICAL: Always render rows inside LayoutDirection.Ltr so physical column order never mirrors.
 */
object KeyboardLayouts {

    val numbersRowArabic: List<KeySpec> = listOf(
        KeySpec("num_1", "1", "1", longPressOptions = listOf("١", "¹")),
        KeySpec("num_2", "2", "2", longPressOptions = listOf("٢", "²")),
        KeySpec("num_3", "3", "3", longPressOptions = listOf("٣", "³")),
        KeySpec("num_4", "4", "4", longPressOptions = listOf("٤")),
        KeySpec("num_5", "5", "5", longPressOptions = listOf("٥")),
        KeySpec("num_6", "6", "6", longPressOptions = listOf("٦")),
        KeySpec("num_7", "7", "7", longPressOptions = listOf("٧")),
        KeySpec("num_8", "8", "8", longPressOptions = listOf("٨")),
        KeySpec("num_9", "9", "9", longPressOptions = listOf("٩")),
        KeySpec("num_0", "0", "0", longPressOptions = listOf("٠", "°"))
    )

    val numbersRowEnglish: List<KeySpec> = listOf(
        KeySpec("enum_1", "1", "1", longPressOptions = listOf("¹", "½")),
        KeySpec("enum_2", "2", "2", longPressOptions = listOf("²", "⅔")),
        KeySpec("enum_3", "3", "3", longPressOptions = listOf("³", "¾")),
        KeySpec("enum_4", "4", "4", longPressOptions = listOf("¼")),
        KeySpec("enum_5", "5", "5"),
        KeySpec("enum_6", "6", "6"),
        KeySpec("enum_7", "7", "7"),
        KeySpec("enum_8", "8", "8"),
        KeySpec("enum_9", "9", "9"),
        KeySpec("enum_0", "0", "0", longPressOptions = listOf("°"))
    )

    // EXACT 11-column Gboard Arabic layout (physical LEFT -> RIGHT)
    val arabicRows: List<List<KeySpec>> = listOf(
        // Row 1 (11 keys, digit hints 1..0 on cols 0..9, col 10 'ج' has no digit hint)
        listOf(
            KeySpec("ar_dad", "ض", longPressOptions = listOf("1", "١", "ضَ", "ضِ", "ضُ", "ضْ"), secondaryHint = "1"),
            KeySpec("ar_sad", "ص", longPressOptions = listOf("2", "٢", "صَ", "صِ", "صُ", "صْ"), secondaryHint = "2"),
            KeySpec("ar_tha", "ث", longPressOptions = listOf("3", "٣", "ثَ", "ثِ", "ثُ", "ثْ"), secondaryHint = "3"),
            KeySpec("ar_qaf", "ق", longPressOptions = listOf("4", "٤", "گ", "قَ", "قِ", "قُ"), secondaryHint = "4"),
            KeySpec("ar_fa", "ف", longPressOptions = listOf("5", "٥", "ڤ", "فَ", "فِ", "فُ"), secondaryHint = "5"),
            KeySpec("ar_ghain", "غ", longPressOptions = listOf("6", "٦", "غَ", "غِ", "غُ", "غْ"), secondaryHint = "6"),
            KeySpec("ar_ain", "ع", longPressOptions = listOf("7", "٧", "عَ", "عِ", "عُ", "عْ"), secondaryHint = "7"),
            KeySpec("ar_ha", "ه", longPressOptions = listOf("8", "٨", "ة", "ھ", "هَ", "هِ"), secondaryHint = "8"),
            KeySpec("ar_kha", "خ", longPressOptions = listOf("9", "٩", "خَ", "خِ", "خُ", "خْ"), secondaryHint = "9"),
            KeySpec("ar_haa", "ح", longPressOptions = listOf("0", "٠", "حَ", "حِ", "حُ", "حْ"), secondaryHint = "0"),
            KeySpec("ar_jim", "ج", longPressOptions = listOf("چ", "جَ", "جِ", "جُ", "جْ"))
        ),
        // Row 2 (11 keys)
        listOf(
            KeySpec("ar_shin", "ش", longPressOptions = listOf("شَ", "شِ", "شُ", "شْ")),
            KeySpec("ar_sin", "س", longPressOptions = listOf("سَ", "سِ", "سُ", "سْ")),
            KeySpec("ar_ya", "ي", longPressOptions = listOf("ئ", "ى", "يَ", "يِ", "يُ")),
            KeySpec("ar_ba", "ب", longPressOptions = listOf("پ", "بَ", "بِ", "بُ", "بْ")),
            KeySpec("ar_lam", "ل", longPressOptions = listOf("لا", "لأ", "لإ", "لآ", "لَ")),
            KeySpec("ar_alif", "ا", longPressOptions = listOf("أ", "إ", "آ", "ٱ", "ء")),
            KeySpec("ar_ta", "ت", longPressOptions = listOf("ة", "تَ", "تِ", "تُ", "تْ")),
            KeySpec("ar_nun", "ن", longPressOptions = listOf("نَ", "نِ", "نُ", "نْ")),
            KeySpec("ar_mim", "م", longPressOptions = listOf("مَ", "مِ", "مُ", "مْ")),
            KeySpec("ar_kaf", "ك", longPressOptions = listOf("گ", "ک", "كَ", "كِ", "كُ")),
            KeySpec("ar_ta_emph", "ط", longPressOptions = listOf("ظ", "ـ", "طَ", "طِ", "طُ"))
        ),
        // Row 3 (10 letter keys + Backspace aligned in column 11)
        listOf(
            KeySpec("ar_dhal", "ذ", longPressOptions = listOf("د", "ظ")),
            KeySpec("ar_hamza", "ء", longPressOptions = listOf("أ", "إ", "آ", "ؤ", "ئ")),
            KeySpec("ar_waw_hamza", "ؤ", longPressOptions = listOf("و", "ء", "ئ")),
            KeySpec("ar_ra", "ر", longPressOptions = listOf("ز", "رَ", "رِ", "رُ")),
            KeySpec("ar_alif_maq", "ى", longPressOptions = listOf("ئ", "ي", "ٱ"), secondaryHint = "ئ"),
            KeySpec("ar_ta_marb", "ة", longPressOptions = listOf("ه", "ت")),
            KeySpec("ar_waw", "و", longPressOptions = listOf("ؤ", "وَ", "وِ", "وُ")),
            KeySpec("ar_zay", "ز", longPressOptions = listOf("ر", "ژ")),
            KeySpec("ar_za_emph", "ظ", longPressOptions = listOf("ط", "ض")),
            KeySpec("ar_dal", "د", longPressOptions = listOf("ذ", "دَ", "دِ", "دُ")),
            KeySpec("ar_bs", "⌫", "", type = KeyType.BACKSPACE, weight = 1f, isBorderlessIcon = true)
        ),
        // Row 4 (6 bottom action controls, physical LEFT -> RIGHT)
        listOf(
            KeySpec("ar_sym", "؟123", "", type = KeyType.SWITCH_SYMBOLS, weight = 1.55f, isCapsule = true),
            KeySpec("ar_comma", "،", "،", weight = 1.0f, longPressOptions = listOf("؛", "؟", "!", ":", "ـ", "«", "»")),
            KeySpec("ar_emoji", "☺", "", type = KeyType.EMOJI_TOGGLE, weight = 1.0f),
            KeySpec("ar_space", "العربية", " ", type = KeyType.SPACE, weight = 4.55f),
            KeySpec(
                id = "ar_dot",
                label = ".",
                output = ".",
                weight = 1.0f,
                secondaryHint = "·",
                longPressOptions = listOf(".", "،", "؟", "!", ":", "؛", "…", "\"", "'", "-", "(", ")")
            ),
            KeySpec("ar_enter", "↵", "\n", type = KeyType.ENTER, weight = 1.9f, isCapsule = true)
        )
    )

    // Tashkeel & regional extended letters page (accessible via Symbols page 2 or alt toggle)
    val arabicAltRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("alt_alif_h", "أ"),
            KeySpec("alt_alif_b", "إ"),
            KeySpec("alt_alif_m", "آ"),
            KeySpec("alt_alif_w", "ٱ"),
            KeySpec("alt_hamza", "ء"),
            KeySpec("alt_waw_h", "ؤ"),
            KeySpec("alt_ya_h", "ئ"),
            KeySpec("alt_ta_m", "ة"),
            KeySpec("alt_alif_maq", "ى"),
            KeySpec("alt_tatweel", "ـ"),
            KeySpec("alt_pe", "پ")
        ),
        listOf(
            KeySpec("alt_che", "چ"),
            KeySpec("alt_gaf", "گ"),
            KeySpec("alt_ve", "ڤ"),
            KeySpec("alt_zhe", "ژ"),
            KeySpec("alt_la", "لا"),
            KeySpec("alt_lah", "لأ"),
            KeySpec("alt_lab", "لإ"),
            KeySpec("alt_lam", "لآ"),
            KeySpec("alt_fatha", "\u064E", "\u064E"),
            KeySpec("alt_fathatan", "\u064B", "\u064B"),
            KeySpec("alt_damma", "\u064F", "\u064F")
        ),
        listOf(
            KeySpec("alt_dammatan", "\u064C", "\u064C"),
            KeySpec("alt_kasra", "\u0650", "\u0650"),
            KeySpec("alt_kasratan", "\u064D", "\u064D"),
            KeySpec("alt_sukun", "\u0652", "\u0652"),
            KeySpec("alt_shadda", "\u0651", "\u0651"),
            KeySpec("alt_dagger", "\u0670", "\u0670"),
            KeySpec("alt_qmark", "؟"),
            KeySpec("alt_semi", "؛"),
            KeySpec("alt_open_q", "«"),
            KeySpec("alt_close_q", "»"),
            KeySpec("alt_bs", "⌫", "", type = KeyType.BACKSPACE, weight = 1f, isBorderlessIcon = true)
        ),
        listOf(
            KeySpec("alt_back", "أبج", "", type = KeyType.SWITCH_LETTERS, weight = 1.55f, isCapsule = true),
            KeySpec("alt_sym", "؟123", "", type = KeyType.SWITCH_SYMBOLS, weight = 1.2f),
            KeySpec("alt_emoji", "☺", "", type = KeyType.EMOJI_TOGGLE, weight = 1.0f),
            KeySpec("alt_space", "العربية", " ", type = KeyType.SPACE, weight = 4.35f),
            KeySpec("alt_dot", ".", ".", weight = 1.0f),
            KeySpec("alt_enter", "↵", "\n", type = KeyType.ENTER, weight = 1.9f, isCapsule = true)
        )
    )

    val englishRowsLower: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("en_q", "q", longPressOptions = listOf("1"), secondaryHint = "1"),
            KeySpec("en_w", "w", longPressOptions = listOf("2"), secondaryHint = "2"),
            KeySpec("en_e", "e", longPressOptions = listOf("3", "é", "è", "ê", "ë"), secondaryHint = "3"),
            KeySpec("en_r", "r", longPressOptions = listOf("4"), secondaryHint = "4"),
            KeySpec("en_t", "t", longPressOptions = listOf("5"), secondaryHint = "5"),
            KeySpec("en_y", "y", longPressOptions = listOf("6"), secondaryHint = "6"),
            KeySpec("en_u", "u", longPressOptions = listOf("7", "ú", "ù", "û", "ü"), secondaryHint = "7"),
            KeySpec("en_i", "i", longPressOptions = listOf("8", "í", "ì", "î", "ï"), secondaryHint = "8"),
            KeySpec("en_o", "o", longPressOptions = listOf("9", "ó", "ò", "ô", "ö"), secondaryHint = "9"),
            KeySpec("en_p", "p", longPressOptions = listOf("0"), secondaryHint = "0")
        ),
        listOf(
            KeySpec("en_a", "a", longPressOptions = listOf("@", "á", "à", "â", "ä")),
            KeySpec("en_s", "s", longPressOptions = listOf("#", "ß")),
            KeySpec("en_d", "d", longPressOptions = listOf("$")),
            KeySpec("en_f", "f", longPressOptions = listOf("_")),
            KeySpec("en_g", "g", longPressOptions = listOf("&")),
            KeySpec("en_h", "h", longPressOptions = listOf("-")),
            KeySpec("en_j", "j", longPressOptions = listOf("+")),
            KeySpec("en_k", "k", longPressOptions = listOf("(")),
            KeySpec("en_l", "l", longPressOptions = listOf(")"))
        ),
        listOf(
            KeySpec("en_shift", "⇧", "", type = KeyType.SHIFT, weight = 1.45f),
            KeySpec("en_z", "z", longPressOptions = listOf("*")),
            KeySpec("en_x", "x", longPressOptions = listOf("\"")),
            KeySpec("en_c", "c", longPressOptions = listOf("'")),
            KeySpec("en_v", "v", longPressOptions = listOf(":")),
            KeySpec("en_b", "b", longPressOptions = listOf(";")),
            KeySpec("en_n", "n", longPressOptions = listOf("!")),
            KeySpec("en_m", "m", longPressOptions = listOf("?")),
            KeySpec("en_bs", "⌫", "", type = KeyType.BACKSPACE, weight = 1.45f, isBorderlessIcon = true)
        ),
        listOf(
            KeySpec("en_sym", "?123", "", type = KeyType.SWITCH_SYMBOLS, weight = 1.55f, isCapsule = true),
            KeySpec("en_comma", ",", ",", weight = 1.0f, longPressOptions = listOf(";", ":", "!", "?")),
            KeySpec("en_emoji", "☺", "", type = KeyType.EMOJI_TOGGLE, weight = 1.0f),
            KeySpec("en_space", "English", " ", type = KeyType.SPACE, weight = 4.55f),
            KeySpec(
                id = "en_dot",
                label = ".",
                output = ".",
                weight = 1.0f,
                secondaryHint = "·",
                longPressOptions = listOf(".", ",", "?", "!", ":", ";", "…", "\"", "'", "-", "(", ")")
            ),
            KeySpec("en_enter", "↵", "\n", type = KeyType.ENTER, weight = 1.9f, isCapsule = true)
        )
    )

    val englishRowsUpper: List<List<KeySpec>> = listOf(
        englishRowsLower[0].map { it.copy(label = it.label.uppercase(), output = it.output.uppercase()) },
        englishRowsLower[1].map { it.copy(label = it.label.uppercase(), output = it.output.uppercase()) },
        englishRowsLower[2].map {
            if (it.type == KeyType.CHAR) it.copy(label = it.label.uppercase(), output = it.output.uppercase())
            else it
        },
        englishRowsLower[3]
    )

    val symbolsPage1: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("s1_1", "1", longPressOptions = listOf("١")),
            KeySpec("s1_2", "2", longPressOptions = listOf("٢")),
            KeySpec("s1_3", "3", longPressOptions = listOf("٣")),
            KeySpec("s1_4", "4", longPressOptions = listOf("٤")),
            KeySpec("s1_5", "5", longPressOptions = listOf("٥")),
            KeySpec("s1_6", "6", longPressOptions = listOf("٦")),
            KeySpec("s1_7", "7", longPressOptions = listOf("٧")),
            KeySpec("s1_8", "8", longPressOptions = listOf("٨")),
            KeySpec("s1_9", "9", longPressOptions = listOf("٩")),
            KeySpec("s1_0", "0", longPressOptions = listOf("٠"))
        ),
        listOf(
            KeySpec("s1_at", "@"),
            KeySpec("s1_hash", "#"),
            KeySpec("s1_dollar", "$", longPressOptions = listOf("€", "£", "¥", "د.ع", "ر.س")),
            KeySpec("s1_under", "_"),
            KeySpec("s1_amp", "&"),
            KeySpec("s1_minus", "-"),
            KeySpec("s1_plus", "+"),
            KeySpec("s1_lparen", "("),
            KeySpec("s1_rparen", ")"),
            KeySpec("s1_slash", "/")
        ),
        listOf(
            KeySpec("s1_more", "=\\<", "", type = KeyType.SWITCH_SYMBOLS_PAGE_2, weight = 1.45f),
            KeySpec("s1_star", "*"),
            KeySpec("s1_dquote", "\""),
            KeySpec("s1_squote", "'"),
            KeySpec("s1_colon", ":"),
            KeySpec("s1_semi", ";", longPressOptions = listOf("؛")),
            KeySpec("s1_excl", "!"),
            KeySpec("s1_qmark", "?", longPressOptions = listOf("؟")),
            KeySpec("s1_bs", "⌫", "", type = KeyType.BACKSPACE, weight = 1.45f, isBorderlessIcon = true)
        ),
        listOf(
            KeySpec("s1_abc", "أبج/ABC", "", type = KeyType.SWITCH_LETTERS, weight = 1.55f, isCapsule = true),
            KeySpec("s1_tashkeel", "تشكيل", "", type = KeyType.ARABIC_ALT_TOGGLE, weight = 1.15f),
            KeySpec("s1_lang", "AR/EN", "", type = KeyType.LANGUAGE_SWITCH, weight = 1.15f),
            KeySpec("s1_space", " ", " ", type = KeyType.SPACE, weight = 3.25f),
            KeySpec("s1_arcomma", "،", "،", weight = 0.95f),
            KeySpec("s1_dot", ".", ".", weight = 0.95f),
            KeySpec("s1_enter", "↵", "\n", type = KeyType.ENTER, weight = 1.9f, isCapsule = true)
        )
    )

    val symbolsPage2: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("s2_tilde", "~"),
            KeySpec("s2_grave", "`"),
            KeySpec("s2_pipe", "|"),
            KeySpec("s2_bullet", "•"),
            KeySpec("s2_sqrt", "√"),
            KeySpec("s2_pi", "π"),
            KeySpec("s2_div", "÷"),
            KeySpec("s2_mul", "×"),
            KeySpec("s2_pm", "±"),
            KeySpec("s2_deg", "°")
        ),
        listOf(
            KeySpec("s2_euro", "€"),
            KeySpec("s2_pound", "£"),
            KeySpec("s2_yen", "¥"),
            KeySpec("s2_percent", "%", longPressOptions = listOf("٪")),
            KeySpec("s2_caret", "^"),
            KeySpec("s2_eq", "=", longPressOptions = listOf("≠", "≈", "≤", "≥")),
            KeySpec("s2_lbrace", "{"),
            KeySpec("s2_rbrace", "}"),
            KeySpec("s2_bslash", "\\"),
            KeySpec("s2_sec", "§")
        ),
        listOf(
            KeySpec("s2_back", "؟123", "", type = KeyType.SWITCH_SYMBOLS, weight = 1.45f),
            KeySpec("s2_fatha", "\u064E", "\u064E"),
            KeySpec("s2_damma", "\u064F", "\u064F"),
            KeySpec("s2_kasra", "\u0650", "\u0650"),
            KeySpec("s2_sukun", "\u0652", "\u0652"),
            KeySpec("s2_shadda", "\u0651", "\u0651"),
            KeySpec("s2_tatweel", "ـ", "ـ"),
            KeySpec("s2_ar_q", "؟"),
            KeySpec("s2_bs", "⌫", "", type = KeyType.BACKSPACE, weight = 1.45f, isBorderlessIcon = true)
        ),
        symbolsPage1[3]
    )

    fun rowsFor(
        mode: KeyboardMode,
        shiftState: ShiftState,
        showNumbersRow: Boolean
    ): List<List<KeySpec>> {
        return when (mode) {
            KeyboardMode.ARABIC -> if (showNumbersRow) {
                listOf(numbersRowArabic) + arabicRows
            } else {
                arabicRows
            }
            KeyboardMode.ARABIC_ALT -> arabicAltRows
            KeyboardMode.ENGLISH -> {
                val base = if (shiftState == ShiftState.OFF) englishRowsLower else englishRowsUpper
                if (showNumbersRow) listOf(numbersRowEnglish) + base else base
            }
            KeyboardMode.SYMBOLS_1 -> symbolsPage1
            KeyboardMode.SYMBOLS_2 -> symbolsPage2
        }
    }

    /** Splits a keyboard row into balanced left/right halves for tablet split mode (>= 600dp). */
    fun splitRow(row: List<KeySpec>): Pair<List<KeySpec>, List<KeySpec>> {
        if (row.size <= 2) return row to emptyList()
        val mid = (row.size + 1) / 2
        return row.subList(0, mid) to row.subList(mid, row.size)
    }
}
