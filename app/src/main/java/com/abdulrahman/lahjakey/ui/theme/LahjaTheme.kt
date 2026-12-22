package com.abdulrahman.lahjakey.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.abdulrahman.lahjakey.data.preferences.KeyboardThemeId

val LocalKeyboardPalette = staticCompositionLocalOf<KeyboardPalette> {
    KeyboardPalettes.obsidianAmoled
}

@Composable
fun rememberKeyboardPalette(
    themeId: KeyboardThemeId,
    useDynamicColor: Boolean
): KeyboardPalette {
    val context = LocalContext.current
    return remember(themeId, useDynamicColor, context) {
        val base = KeyboardPalettes.forId(themeId)
        if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val dynamicScheme = if (base.isDark) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            KeyboardPalettes.fromColorScheme(dynamicScheme, themeId, base.isDark)
        } else {
            base
        }
    }
}

@Composable
fun LahjaTheme(
    themeId: KeyboardThemeId,
    useDynamicColor: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val base = remember(themeId) { KeyboardPalettes.forId(themeId) }
    val colorScheme = remember(themeId, useDynamicColor, context) {
        if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (base.isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            KeyboardPalettes.toColorScheme(base)
        }
    }
    val palette = remember(colorScheme, themeId, useDynamicColor) {
        if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            KeyboardPalettes.fromColorScheme(colorScheme, themeId, base.isDark)
        } else {
            base
        }
    }

    CompositionLocalProvider(LocalKeyboardPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LahjaTypography,
            content = content
        )
    }
}
