package com.abdulrahman.lahjakey.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.abdulrahman.lahjakey.data.preferences.KeyboardThemeId

@Immutable
data class KeyboardPalette(
    val id: KeyboardThemeId,
    val isDark: Boolean,
    val background: Color,
    val toolbarBackground: Color,
    val keySurface: Color,
    val keyPressed: Color,
    val specialKeySurface: Color,
    val keyBorder: Color,
    val keyText: Color,
    val keyHintText: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val chipSurface: Color,
    val chipSelected: Color,
    val chipSelectedText: Color,
    val danger: Color,
    val dangerContainer: Color,
    val success: Color,
    val popupSurface: Color,
    val divider: Color
)

object KeyboardPalettes {

    val darkSlateGboard = KeyboardPalette(
        id = KeyboardThemeId.DARK_SLATE_GBOARD,
        isDark = true,
        background = Color(0xFF1A1B1E),
        toolbarBackground = Color(0xFF1A1B1E),
        keySurface = Color(0xFF323438),
        keyPressed = Color(0xFF45484E),
        specialKeySurface = Color(0xFF3A3C41),
        keyBorder = Color(0xFF2B2D31),
        keyText = Color(0xFFF2F3F5),
        keyHintText = Color(0xFFB4B8C0),
        accent = Color(0xFFAFC6FF),
        onAccent = Color(0xFF102448),
        accentSoft = Color(0xFF28324A),
        chipSurface = Color(0xFF282A2F),
        chipSelected = Color(0xFFAFC6FF),
        chipSelectedText = Color(0xFF102448),
        danger = Color(0xFFFB7185),
        dangerContainer = Color(0xFF3E1821),
        success = Color(0xFF34D399),
        popupSurface = Color(0xFF3A3C41),
        divider = Color(0xFF42454B)
    )

    val obsidianAmoled = KeyboardPalette(
        id = KeyboardThemeId.OBSIDIAN_AMOLED,
        isDark = true,
        background = Color(0xFF000000),
        toolbarBackground = Color(0xFF0B0E17),
        keySurface = Color(0xFF1A1F2E),
        keyPressed = Color(0xFF2B3450),
        specialKeySurface = Color(0xFF111520),
        keyBorder = Color(0xFF262D40),
        keyText = Color(0xFFF8FAFC),
        keyHintText = Color(0xFF8B98B5),
        accent = Color(0xFF6366F1),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFF1E224A),
        chipSurface = Color(0xFF161B29),
        chipSelected = Color(0xFF6366F1),
        chipSelectedText = Color(0xFFFFFFFF),
        danger = Color(0xFFFB7185),
        dangerContainer = Color(0xFF3A1420),
        success = Color(0xFF34D399),
        popupSurface = Color(0xFF252D44),
        divider = Color(0xFF1F2636)
    )

    val royalBlueStudio = KeyboardPalette(
        id = KeyboardThemeId.ROYAL_BLUE_STUDIO,
        isDark = true,
        background = Color(0xFF091326),
        toolbarBackground = Color(0xFF0E1D3A),
        keySurface = Color(0xFF162A52),
        keyPressed = Color(0xFF254480),
        specialKeySurface = Color(0xFF10203F),
        keyBorder = Color(0xFF27457E),
        keyText = Color(0xFFF1F5FF),
        keyHintText = Color(0xFF93B4E8),
        accent = Color(0xFF38BDF8),
        onAccent = Color(0xFF062033),
        accentSoft = Color(0xFF15385A),
        chipSurface = Color(0xFF132548),
        chipSelected = Color(0xFF38BDF8),
        chipSelectedText = Color(0xFF041C2C),
        danger = Color(0xFFFCA5A5),
        dangerContainer = Color(0xFF421A22),
        success = Color(0xFF4ADE80),
        popupSurface = Color(0xFF1E396D),
        divider = Color(0xFF1F3868)
    )

    val cleanMistLight = KeyboardPalette(
        id = KeyboardThemeId.CLEAN_MIST_LIGHT,
        isDark = false,
        background = Color(0xFFEDF1F7),
        toolbarBackground = Color(0xFFE4EAF3),
        keySurface = Color(0xFFFFFFFF),
        keyPressed = Color(0xFFDCE4F2),
        specialKeySurface = Color(0xFFD7DFEC),
        keyBorder = Color(0xFFCFD8E6),
        keyText = Color(0xFF0F172A),
        keyHintText = Color(0xFF5B6B82),
        accent = Color(0xFF2563EB),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFDBEAFE),
        chipSurface = Color(0xFFF8FAFC),
        chipSelected = Color(0xFF2563EB),
        chipSelectedText = Color(0xFFFFFFFF),
        danger = Color(0xFFDC2626),
        dangerContainer = Color(0xFFFEE2E2),
        success = Color(0xFF059669),
        popupSurface = Color(0xFFFFFFFF),
        divider = Color(0xFFD4DCE8)
    )

    val emeraldCalm = KeyboardPalette(
        id = KeyboardThemeId.EMERALD_CALM,
        isDark = true,
        background = Color(0xFF071713),
        toolbarBackground = Color(0xFF0B221C),
        keySurface = Color(0xFF123229),
        keyPressed = Color(0xFF1E4D40),
        specialKeySurface = Color(0xFF0D261F),
        keyBorder = Color(0xFF1E4B3E),
        keyText = Color(0xFFECFDF5),
        keyHintText = Color(0xFF86C5B2),
        accent = Color(0xFF10B981),
        onAccent = Color(0xFF032319),
        accentSoft = Color(0xFF123D31),
        chipSurface = Color(0xFF102B23),
        chipSelected = Color(0xFF10B981),
        chipSelectedText = Color(0xFF032319),
        danger = Color(0xFFFB7185),
        dangerContainer = Color(0xFF3E1821),
        success = Color(0xFF6EE7B7),
        popupSurface = Color(0xFF194437),
        divider = Color(0xFF173D32)
    )

    val warmSand = KeyboardPalette(
        id = KeyboardThemeId.WARM_SAND,
        isDark = false,
        background = Color(0xFFF3ECE1),
        toolbarBackground = Color(0xFFEBE1D2),
        keySurface = Color(0xFFFFFBF5),
        keyPressed = Color(0xFFE8DAC6),
        specialKeySurface = Color(0xFFE2D4BF),
        keyBorder = Color(0xFFD9C7AE),
        keyText = Color(0xFF2B2118),
        keyHintText = Color(0xFF7B6551),
        accent = Color(0xFFB45309),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFFDEBD0),
        chipSurface = Color(0xFFFAF3E9),
        chipSelected = Color(0xFFB45309),
        chipSelectedText = Color(0xFFFFFFFF),
        danger = Color(0xFFB91C1C),
        dangerContainer = Color(0xFFFEE2E2),
        success = Color(0xFF15803D),
        popupSurface = Color(0xFFFFFBF5),
        divider = Color(0xFFDCCBB4)
    )

    val honorMagicSlate = KeyboardPalette(
        id = KeyboardThemeId.HONOR_MAGIC_SLATE,
        isDark = true,
        background = Color(0xFF12141A),
        toolbarBackground = Color(0xFF191C24),
        keySurface = Color(0xFF262A36),
        keyPressed = Color(0xFF383E4F),
        specialKeySurface = Color(0xFF1D202A),
        keyBorder = Color(0xFF353A4A),
        keyText = Color(0xFFF3F4F6),
        keyHintText = Color(0xFF9CA3AF),
        accent = Color(0xFF60A5FA),
        onAccent = Color(0xFF0A1D36),
        accentSoft = Color(0xFF1F2F47),
        chipSurface = Color(0xFF222530),
        chipSelected = Color(0xFF60A5FA),
        chipSelectedText = Color(0xFF0A1D36),
        danger = Color(0xFFF87171),
        dangerContainer = Color(0xFF3B1D20),
        success = Color(0xFF34D399),
        popupSurface = Color(0xFF303545),
        divider = Color(0xFF2B2F3C)
    )

    val all: List<KeyboardPalette> = listOf(
        darkSlateGboard,
        obsidianAmoled,
        royalBlueStudio,
        cleanMistLight,
        emeraldCalm,
        warmSand,
        honorMagicSlate
    )

    fun forId(id: KeyboardThemeId): KeyboardPalette = when (id) {
        KeyboardThemeId.DARK_SLATE_GBOARD -> darkSlateGboard
        KeyboardThemeId.OBSIDIAN_AMOLED -> obsidianAmoled
        KeyboardThemeId.ROYAL_BLUE_STUDIO -> royalBlueStudio
        KeyboardThemeId.CLEAN_MIST_LIGHT -> cleanMistLight
        KeyboardThemeId.EMERALD_CALM -> emeraldCalm
        KeyboardThemeId.WARM_SAND -> warmSand
        KeyboardThemeId.HONOR_MAGIC_SLATE -> honorMagicSlate
    }

    fun toColorScheme(palette: KeyboardPalette): ColorScheme {
        return if (palette.isDark) {
            darkColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                primaryContainer = palette.accentSoft,
                onPrimaryContainer = palette.keyText,
                secondary = palette.accent.copy(alpha = 0.85f),
                onSecondary = palette.onAccent,
                background = palette.background,
                onBackground = palette.keyText,
                surface = palette.toolbarBackground,
                onSurface = palette.keyText,
                surfaceVariant = palette.keySurface,
                onSurfaceVariant = palette.keyHintText,
                outline = palette.keyBorder,
                outlineVariant = palette.divider,
                error = palette.danger,
                errorContainer = palette.dangerContainer
            )
        } else {
            lightColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                primaryContainer = palette.accentSoft,
                onPrimaryContainer = palette.keyText,
                secondary = palette.accent.copy(alpha = 0.85f),
                onSecondary = palette.onAccent,
                background = palette.background,
                onBackground = palette.keyText,
                surface = palette.chipSurface,
                onSurface = palette.keyText,
                surfaceVariant = palette.toolbarBackground,
                onSurfaceVariant = palette.keyHintText,
                outline = palette.keyBorder,
                outlineVariant = palette.divider,
                error = palette.danger,
                errorContainer = palette.dangerContainer
            )
        }
    }

    fun fromColorScheme(colorScheme: ColorScheme, baseId: KeyboardThemeId, isDark: Boolean): KeyboardPalette {
        return KeyboardPalette(
            id = baseId,
            isDark = isDark,
            background = if (isDark) colorScheme.surfaceContainerLowest else colorScheme.surfaceContainerLow,
            toolbarBackground = colorScheme.surfaceContainer,
            keySurface = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest,
            keyPressed = colorScheme.surfaceContainerHighest,
            specialKeySurface = colorScheme.secondaryContainer.copy(alpha = 0.65f),
            keyBorder = colorScheme.outlineVariant,
            keyText = colorScheme.onSurface,
            keyHintText = colorScheme.onSurfaceVariant,
            accent = colorScheme.primary,
            onAccent = colorScheme.onPrimary,
            accentSoft = colorScheme.primaryContainer,
            chipSurface = colorScheme.surfaceContainerHigh,
            chipSelected = colorScheme.primary,
            chipSelectedText = colorScheme.onPrimary,
            danger = colorScheme.error,
            dangerContainer = colorScheme.errorContainer,
            success = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
            popupSurface = colorScheme.surfaceContainerHighest,
            divider = colorScheme.outlineVariant
        )
    }
}
