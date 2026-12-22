package com.abdulrahman.lahjakey.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahman.lahjakey.AppContainer
import com.abdulrahman.lahjakey.data.preferences.HeightPreset
import com.abdulrahman.lahjakey.data.preferences.KeyboardThemeId
import com.abdulrahman.lahjakey.data.preferences.OneHandedMode
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.ui.localization.LocalAppStrings
import com.abdulrahman.lahjakey.ui.theme.IbmPlexSansArabic
import com.abdulrahman.lahjakey.ui.theme.KeyboardPalettes
import com.abdulrahman.lahjakey.ui.theme.LocalKeyboardPalette
import kotlinx.coroutines.launch

@Composable
fun AppearanceScreen(
    container: AppContainer,
    prefs: UserPreferences
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val palette = LocalKeyboardPalette.current
    val ar = strings.isArabic

    fun previewHaptic(ms: Int) {
        if (ms <= 0) return
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        runCatching {
            val amp = ((ms / 50f) * 200f).toInt().coerceIn(30, 255)
            vibrator?.vibrate(VibrationEffect.createOneShot(ms.toLong().coerceIn(5L, 50L), amp))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (ar) "المظهر والإحساس" else "Appearance & Feel",
            style = MaterialTheme.typography.headlineSmall
        )

        // Live mini-keyboard theme preview
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = palette.background),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.8.dp, palette.keyBorder, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("عراقي", "فصحى", "مصري").forEachIndexed { idx, chip ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (idx == 0) palette.accent else palette.chipSurface)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = chip,
                                color = if (idx == 0) palette.onAccent else palette.keyText,
                                fontSize = 11.sp,
                                fontFamily = IbmPlexSansArabic
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه").forEach { key ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((36 * prefs.keyboardHeightScale).dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(palette.keySurface)
                                .then(
                                    if (prefs.showKeyBorders) Modifier.border(0.6.dp, palette.keyBorder, RoundedCornerShape(7.dp))
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(key, color = palette.keyText, fontSize = 15.sp, fontFamily = IbmPlexSansArabic)
                        }
                    }
                }
            }
        }

        // 6 Curated Themes
        Text(
            text = if (ar) "السمات المصممة (6 سمات)" else "Curated Themes (6)",
            style = MaterialTheme.typography.titleSmall
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyboardThemeId.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { themeId ->
                        val p = KeyboardPalettes.forId(themeId)
                        val selected = prefs.themeId == themeId && !prefs.useDynamicColor
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.toolbarBackground)
                                .border(
                                    if (selected) 2.dp else 0.8.dp,
                                    if (selected) p.accent else p.keyBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    scope.launch {
                                        container.preferencesRepository.setDynamicColor(false)
                                        container.preferencesRepository.setThemeId(themeId)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(p.accent)
                            )
                            Text(
                                text = if (ar) themeId.arabicName else themeId.englishName,
                                color = p.keyText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        SettingToggleRow(
            title = if (ar) "ألوان Material You الديناميكية" else "Material You Dynamic Color",
            subtitle = if (ar) "متوافق مع أندرويد 12+ وأحدث" else "Android 12+ wallpaper-based palette",
            checked = prefs.useDynamicColor,
            onCheckedChange = { scope.launch { container.preferencesRepository.setDynamicColor(it) } }
        )
        SettingToggleRow(
            title = if (ar) "حدود المفاتيح" else "Key Borders",
            checked = prefs.showKeyBorders,
            onCheckedChange = { scope.launch { container.preferencesRepository.setShowKeyBorders(it) } }
        )
        SettingToggleRow(
            title = if (ar) "صف الأرقام الدائم" else "Dedicated Numbers Row",
            checked = prefs.showNumbersRow,
            onCheckedChange = { scope.launch { container.preferencesRepository.setShowNumbersRow(it) } }
        )
        SettingToggleRow(
            title = if (ar) "شريط معاينة قبل/بعد التحويل" else "Before/After Preview Strip",
            subtitle = if (ar) "اعتماد / بديل / تراجع قبل استبدال النص" else "Accept / Regenerate / Revert before commit",
            checked = prefs.showBeforeAfterPreview,
            onCheckedChange = { scope.launch { container.preferencesRepository.setShowBeforeAfterPreview(it) } }
        )
        SettingToggleRow(
            title = if (ar) "صوت نقر خفيف للمفاتيح" else "Subtle Key Click Sound",
            checked = prefs.keyClickSound,
            onCheckedChange = { scope.launch { container.preferencesRepository.setKeyClickSound(it) } }
        )
        SettingToggleRow(
            title = if (ar) "تقسيم الكيبورد للأجهزة اللوحية" else "Tablet Split Keyboard (≥ 600dp)",
            checked = prefs.tabletSplitKeyboard,
            onCheckedChange = { scope.launch { container.preferencesRepository.setTabletSplitKeyboard(it) } }
        )

        // Height preset + slider
        Text(
            text = if (ar) "ارتفاع لوحة المفاتيح: ${(prefs.keyboardHeightScale * 100).toInt()}%" else "Keyboard Height: ${(prefs.keyboardHeightScale * 100).toInt()}%",
            style = MaterialTheme.typography.titleSmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeightPreset.entries.forEach { preset ->
                FilterChip(
                    selected = kotlin.math.abs(prefs.keyboardHeightScale - preset.scale) < 0.03f,
                    onClick = { scope.launch { container.preferencesRepository.setKeyboardHeightScale(preset.scale) } },
                    label = { Text(if (ar) preset.arabicName else preset.englishName) }
                )
            }
        }
        Slider(
            value = prefs.keyboardHeightScale,
            onValueChange = { scope.launch { container.preferencesRepository.setKeyboardHeightScale(it) } },
            valueRange = 0.85f..1.25f
        )

        // Bottom gesture safe spacing
        Text(
            text = if (ar) "المسافة السفلية لشريط إيماءات أندرويد 16: ${prefs.bottomSafeSpacingDp}dp"
            else "Bottom Gesture-Bar Safe Spacing: ${prefs.bottomSafeSpacingDp}dp",
            style = MaterialTheme.typography.titleSmall
        )
        Slider(
            value = prefs.bottomSafeSpacingDp.toFloat(),
            onValueChange = { scope.launch { container.preferencesRepository.setBottomSafeSpacingDp(it.toInt()) } },
            valueRange = 0f..32f
        )

        // Haptics
        Text(
            text = if (ar) "قوة الاهتزاز (Haptics): ${prefs.hapticStrengthMs}ms"
            else "Haptic Intensity: ${prefs.hapticStrengthMs}ms",
            style = MaterialTheme.typography.titleSmall
        )
        Slider(
            value = prefs.hapticStrengthMs.toFloat(),
            onValueChange = { v ->
                val ms = v.toInt()
                scope.launch { container.preferencesRepository.setHapticStrengthMs(ms) }
            },
            onValueChangeFinished = { previewHaptic(prefs.hapticStrengthMs) },
            valueRange = 0f..50f
        )

        // One-handed default
        Text(if (ar) "وضع اليد الواحدة" else "One-Handed Mode", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OneHandedMode.entries.forEach { mode ->
                val label = when (mode) {
                    OneHandedMode.OFF -> if (ar) "إيقاف" else "Off"
                    OneHandedMode.LEFT -> if (ar) "يسار" else "Left"
                    OneHandedMode.RIGHT -> if (ar) "يمين" else "Right"
                }
                FilterChip(
                    selected = prefs.oneHandedMode == mode,
                    onClick = { scope.launch { container.preferencesRepository.setOneHandedMode(mode) } },
                    label = { Text(label) }
                )
            }
        }

        // Arabic font preview
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.6.dp, palette.keyBorder, RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (ar) "معاينة خط IBM Plex Sans Arabic" else "IBM Plex Sans Arabic Font Preview",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.accent
                )
                Text(
                    text = "شلونك؟ شكو ماكو اليوم — أَبْجَدْ هَوَّزْ حُطِّي كَلَمُنْ • 1234567890 • پ چ گ ڤ",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
