package com.abdulrahman.lahjakey.ime.layout

/**
 * Pre-computed immutable keyboard layout grids to avoid per-recomposition allocations
 * and maintain 120Hz typing responsiveness.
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

    // Includes full hamza/ta-marbuta/alif-maqsura AND Iraqi/regional extended letters (پ چ گ ڤ ـ)
    val arabicRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("ar_dad", "ض", longPressOptions = listOf("ظ", "ضَ", "ضِ", "ضُ", "ضْ")),
            KeySpec("ar_sad", "ص", longPressOptions = listOf("صَ", "صِ", "صُ", "صْ")),
            KeySpec("ar_tha", "ث", longPressOptions = listOf("ثَ", "ثِ", "ثُ", "ثْ")),
            KeySpec("ar_qaf", "ق", longPressOptions = listOf("ڤ", "گ", "قَ", "قِ", "قُ"), secondaryHint = "گ"),
            KeySpec("ar_fa", "ف", longPressOptions = listOf("ڤ", "فَ", "فِ", "فُ", "فْ"), secondaryHint = "ڤ"),
            KeySpec("ar_ghain", "غ", longPressOptions = listOf("غَ", "غِ", "غُ", "غْ")),
            KeySpec("ar_ain", "ع", longPressOptions = listOf("عَ", "عِ", "عُ", "عْ")),
            KeySpec("ar_ha", "ه", longPressOptions = listOf("ة", "ھ", "هَ", "هِ", "هُ"), secondaryHint = "ة"),
            KeySpec("ar_kha", "خ", longPressOptions = listOf("خَ", "خِ", "خُ", "خْ")),
            KeySpec("ar_haa", "ح", longPressOptions = listOf("حَ", "حِ", "حُ", "حْ")),
            KeySpec("ar_jim", "ج", longPressOptions = listOf("چ", "جَ", "جِ", "جُ", "جْ"), secondaryHint = "چ"),
            KeySpec("ar_dal", "د", longPressOptions = listOf("ذ", "دَ", "دِ", "دُ", "دْ"), secondaryHint = "ذ")
        ),
        listOf(
            KeySpec("ar_shin", "ش", longPressOptions = listOf("شَ", "شِ", "شُ", "شْ")),
            KeySpec("ar_sin", "س", longPressOptions = listOf("سَ", "سِ", "سُ", "سْ")),
            KeySpec("ar_ya", "ي", longPressOptions = listOf("ى", "ئ", "يَ", "يِ", "يُ"), secondaryHint = "ى"),
            KeySpec("ar_ba", "ب", longPressOptions = listOf("پ", "بَ", "بِ", "بُ", "بْ"), secondaryHint = "پ"),
            KeySpec("ar_lam", "ل", longPressOptions = listOf("لا", "لأ", "لإ", "لآ", "لَ"), secondaryHint = "لا"),
            KeySpec("ar_alif", "ا", longPressOptions = listOf("أ", "إ", "آ", "ء", "ؤ", "ئ", "ى"), secondaryHint = "أ"),
            KeySpec("ar_ta", "ت", longPressOptions = listOf("ة", "تَ", "تِ", "تُ", "تْ"), secondaryHint = "ة"),
            KeySpec("ar_nun", "ن", longPressOptions = listOf("نَ", "نِ", "نُ", "نْ")),
            KeySpec("ar_mim", "م", longPressOptions = listOf("مَ", "مِ", "مُ", "مْ")),
            KeySpec("ar_kaf", "ك", longPressOptions = listOf("گ", "چ", "ک", "كَ", "كِ", "كُ"), secondaryHint = "گ"),
            KeySpec("ar_ta_emph", "ط", longPressOptions = listOf("ظ", "ـ", "طَ", "طِ", "طُ"), secondaryHint = "ـ")
        ),
        listOf(
            KeySpec("ar_alt", "أ/ً", "", type = KeyType.ARABIC_ALT_TOGGLE, weight = 1.35f),
            KeySpec("ar_dhal", "ذ", longPressOptions = listOf("د", "ظ")),
            KeySpec("ar_za_emph", "ظ", longPressOptions = listOf("ط", "ض")),
            KeySpec("ar_zay", "ز", longPressOptions = listOf("ر", "ژ")),
            KeySpec("ar_waw", "و", longPressOptions = listOf("ؤ", "وَ", "وِ", "وُ"), secondaryHint = "ؤ"),
            KeySpec("ar_ta_marb", "ة", longPressOptions = listOf("ه", "ت")),
            KeySpec("ar_alif_maq", "ى", longPressOptions = listOf("ي", "ئ", "أ", "إ", "آ")),
            KeySpec("ar_ra", "ر", longPressOptions = listOf("ز", "رَ", "رِ", "رُ")),
            KeySpec("ar_ya_hamza", "ئ", longPressOptions = listOf("ء", "ؤ", "أ", "إ", "آ")),
            KeySpec("ar_waw_hamza", "ؤ", longPressOptions = listOf("ء", "ئ", "و")),
            KeySpec("ar_bs", "⌫", "", type = KeyType.BACKSPACE, weight = 1.45f)
        ),
        listOf(
            KeySpec("ar_sym", "?123", "", type = KeyType.SWITCH_SYMBOLS, weight = 1.35f),
            KeySpec("ar_lang", "EN", "", type = KeyType.LANGUAGE_SWITCH, weight = 1.05f),
            KeySpec("ar_globe", "🌐", "", type = KeyType.GLOBE_IME_SWITCH, weight = 0.95f),
            KeySpec("ar_space", "العربية", " ", type = KeyType.SPACE, weight = 4.1f),
            KeySpec("ar_comma", "،", "،", weight = 0.95f, longPressOptions = listOf("؛", "؟", "!", ":", "«", "»", "ـ")),
            KeySpec("ar_dot", ".", ".", weight = 0.95f, longPressOptions = listOf("؟", "!", "،", "؛", ":", "…", "/")),
            KeySpec("ar_enter", "↵", "\n", type = KeyType.ENTER, weight = 1.45f)
        )
    )

    val arabicAltRows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("alt_alif_h", "أ"),
            KeySpec("alt_alif_b", "إ"),
            KeySpec("alt_alif_m", "آ"),
            KeySpec("alt_hamza", "ء"),
            KeySpec("alt_waw_h", "ؤ"),
            KeySpec("alt_ya_h", "ئ"),
            KeySpec("alt_ta_m", "ة"),
            KeySpec("alt_alif_maq", "ى"),
            KeySpec("alt_tatweel", "ـ"),
            KeySpec("alt_pe", "پ"),
            KeySpec("alt_che", "چ"),
            KeySpec("alt_gaf", "گ")
        ),
        listOf(
            KeySpec("alt_ve", "ڤ"),
            KeySpec("alt_zhe", "ژ"),
            KeySpec("alt_la", "لا"),
            KeySpec("alt_lah", "لأ"),
            KeySpec("alt_lab", "لإ"),
            KeySpec("alt_lam", "لآ"),
            KeySpec("alt_fatha", "\u064E", "\u064E"),
            KeySpec("alt_fathatan", "\u064B", "\u064B"),
            KeySpec("alt_damma", "\u064F", "\u064F"),
            KeySpec("alt_dammatan", "\u064C", "\u064C"),
            KeySpec("alt_kasra", "\u0650", "\u0650")
        ),
        listOf(
            KeySpec("alt_back", "أبج", "", type = KeyType.ARABIC_ALT_TOGGLE, weight = 1.45f),
            KeySpec("alt_kasratan", "\u064D", "\u064D"),
            KeySpec("alt_sukun", "\u0652", "\u0652"),
            KeySpec("alt_shadda", "\u0651", "\u0651"),
            KeySpec("alt_dagger", "\u0670", "\u0670"),
            KeySpec("alt_qmark", "؟"),
            KeySpec("alt_semi", "؛"),
            KeySpec("alt_open_q", "«"),
            KeySpec("alt_close_q", "»"),
            KeySpec("alt_excl", "!"),
            KeySpec("alt_bs", "⌫", "", type = KeyType.BACKSPACE, weight = 1.45f)
        ),
        arabicRows[3]
    )

    val englishRowsLower: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("en_q", "q", longPressOptions = listOf("1")),
            KeySpec("en_w", "w", longPressOptions = listOf("2")),
            KeySpec("en_e", "e", longPressOptions = listOf("3", "é", "è", "ê", "ë")),
            KeySpec("en_r", "r", longPressOptions = listOf("4")),
            KeySpec("en_t", "t", longPressOptions = listOf("5")),
            KeySpec("en_y", "y", longPressOptions = listOf("6")),
            KeySpec("en_u", "u", longPressOptions = listOf("7", "ú", "ù", "û", "ü")),
            KeySpec("en_i", "i", longPressOptions = listOf("8", "í", "ì", "î", "ï")),
            KeySpec("en_o", "o", longPressOptions = listOf("9", "ó", "ò", "ô", "ö")),
            KeySpec("en_p", "p", longPressOptions = listOf("0"))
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
            KeySpec("en_bs", "⌫", "", type = KeyType.BACKSPACE, weight = 1.45f)
        ),
        listOf(
            KeySpec("en_sym", "?123", "", type = KeyType.SWITCH_SYMBOLS, weight = 1.35f),
            KeySpec("en_lang", "عربي", "", type = KeyType.LANGUAGE_SWITCH, weight = 1.05f),
            KeySpec("en_globe", "🌐", "", type = KeyType.GLOBE_IME_SWITCH, weight = 0.95f),
            KeySpec("en_space", "English", " ", type = KeyType.SPACE, weight = 4.1f),
            KeySpec("en_comma", ",", ",", weight = 0.95f, longPressOptions = listOf(";", ":", "!", "?")),
            KeySpec("en_dot", ".", ".", weight = 0.95f, longPressOptions = listOf("?", "!", ",", ":", "…", "/", "@")),
            KeySpec("en_enter", "↵", "\n", type = KeyType.ENTER, weight = 1.45f)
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
            KeySpec("s1_bs", "⌫", "", type = KeyType.BACKSPACE, weight = 1.45f)
        ),
        listOf(
            KeySpec("s1_abc", "أبج/ABC", "", type = KeyType.SWITCH_LETTERS, weight = 1.65f),
            KeySpec("s1_globe", "🌐", "", type = KeyType.GLOBE_IME_SWITCH, weight = 0.95f),
            KeySpec("s1_space", " ", " ", type = KeyType.SPACE, weight = 4.3f),
            KeySpec("s1_arcomma", "،", "،", weight = 0.95f),
            KeySpec("s1_dot", ".", ".", weight = 0.95f),
            KeySpec("s1_enter", "↵", "\n", type = KeyType.ENTER, weight = 1.45f)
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
            KeySpec("s2_back", "?123", "", type = KeyType.SWITCH_SYMBOLS, weight = 1.45f),
            KeySpec("s2_lbrack", "["),
            KeySpec("s2_rbrack", "]"),
            KeySpec("s2_lt", "<", longPressOptions = listOf("≤", "«")),
            KeySpec("s2_gt", ">", longPressOptions = listOf("≥", "»")),
            KeySpec("s2_ar_q", "؟"),
            KeySpec("s2_ar_semi", "؛"),
            KeySpec("s2_copy", "©"),
            KeySpec("s2_bs", "⌫", "", type = KeyType.BACKSPACE, weight = 1.45f)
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
