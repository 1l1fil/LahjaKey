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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahman.lahjakey.AppContainer
import com.abdulrahman.lahjakey.data.preferences.HeightPreset
import com.abdulrahman.lahjakey.data.preferences.KeyboardSoundProfile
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

        // PROMINENT TOP TOGGLE: Key-Press Character Popup Bubble (OFF by default!)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = palette.accentSoft),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.2.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (ar) "إظهار الحرف المنبثق عند الضغط" else "Key-Press Character Popup",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.keyText
                    )
                    Text(
                        text = if (ar) {
                            "متوقف افتراضياً لكتابة هادئة وسلسة. تبقى نوافذ الضغط المطوّل (ى ← ئ، ا ← أ إ آ، 1..0، چ پ گ ڤ) تعمل دائماً."
                        } else {
                            "OFF by default for distraction-free typing. Long-press variants (ى→ئ, ا→أإآ, 1..0) always stay active."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.keyHintText
                    )
                }
                Switch(
                    checked = prefs.showKeyPressPopup,
                    onCheckedChange = { scope.launch { container.preferencesRepository.setShowKeyPressPopup(it) } }
                )
            }
        }

        // Live mini-keyboard theme preview (physical LTR matching actual keyboard)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = palette.background),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.8.dp, palette.keyBorder, RoundedCornerShape(16.dp))
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val previewKeys = listOf("ض" to "1", "ص" to "2", "ث" to "3", "ق" to "4", "ف" to "5", "غ" to "6", "ع" to "7", "ه" to "8", "خ" to "9", "ح" to "0", "ج" to null)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        previewKeys.forEach { (ch, hint) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((prefs.keyRowHeightDp * 0.72f).dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(palette.keySurface)
                                    .then(
                                        if (prefs.showKeyBorders) Modifier.border(0.6.dp, palette.keyBorder, RoundedCornerShape(7.dp))
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (hint != null) {
                                    Text(
                                        text = hint,
                                        color = palette.keyHintText,
                                        fontSize = 8.sp,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 1.dp, end = 2.dp)
                                    )
                                }
                                Text(ch, color = palette.keyText, fontSize = 15.sp, fontFamily = IbmPlexSansArabic)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.4f)
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(palette.specialKeySurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("؟123", color = palette.keyText, fontSize = 11.sp, fontFamily = IbmPlexSansArabic)
                        }
                        Box(
                            modifier = Modifier
                                .weight(4.6f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.keySurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("العربية", color = palette.keyText, fontSize = 12.sp, fontFamily = IbmPlexSansArabic)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.8f)
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("↵", color = palette.onAccent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 7 Curated Themes (Dark Slate / Gboard Charcoal default first)
        Text(
            text = if (ar) "السمات المصممة (7 سمات)" else "Curated Themes (7)",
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
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Multi-Profile Studio Keyboard Sound Engine (7 profiles with live preview click)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.6.dp, palette.keyBorder, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (ar) "أصوات المفاتيح (اضغط للمعاينة الفورية)" else "Keyboard Sound Profiles (Tap to Preview)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                KeyboardSoundProfile.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { profile ->
                            val selected = prefs.soundProfile == profile
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    scope.launch { container.preferencesRepository.setSoundProfile(profile) }
                                    if (profile != KeyboardSoundProfile.SILENT) {
                                        container.keyboardSoundEngine.playPreview(profile, prefs.soundVolume)
                                    }
                                },
                                label = {
                                    Text(
                                        text = if (ar) profile.arabicLabel else profile.englishLabel,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
                Text(
                    text = if (ar) "مستوى صوت النقرات: ${(prefs.soundVolume * 100).toInt()}%"
                    else "Key Sound Volume: ${(prefs.soundVolume * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = prefs.soundVolume,
                    onValueChange = { vol ->
                        scope.launch { container.preferencesRepository.setSoundVolume(vol) }
                    },
                    onValueChangeFinished = {
                        if (prefs.soundProfile != KeyboardSoundProfile.SILENT) {
                            container.keyboardSoundEngine.playPreview(prefs.soundProfile, prefs.soundVolume)
                        }
                    },
                    valueRange = 0.1f..1.0f
                )
                SettingToggleRow(
                    title = if (ar) "احترام الوضع الصامت للجهاز" else "Respect Device Silent / Vibrate Mode",
                    checked = prefs.respectSilentRinger,
                    onCheckedChange = { scope.launch { container.preferencesRepository.setRespectSilentRinger(it) } }
                )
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
            title = if (ar) "صف الأرقام الدائم فوق الحروف" else "Dedicated Numbers Row",
            subtitle = if (ar) "الأرقام 1..0 متوفرة دائماً كتلميحات على الصف الأول" else "Digits 1..0 are always on Row 1 hints",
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
            title = if (ar) "إظهار شريط إغلاق وتبديل الكيبورد السفلي" else "Show Bottom Dismiss / Globe Strip",
            subtitle = if (ar) "اختياري لتجنب تكرار أزرار شريط التنقل في أندرويد 16" else "Optional to avoid duplicating Android 16 nav bar icons",
            checked = prefs.showBottomSystemStrip,
            onCheckedChange = { scope.launch { container.preferencesRepository.setShowBottomSystemStrip(it) } }
        )
        SettingToggleRow(
            title = if (ar) "تقسيم الكيبورد للأجهزة اللوحية" else "Tablet Split Keyboard (≥ 600dp)",
            checked = prefs.tabletSplitKeyboard,
            onCheckedChange = { scope.launch { container.preferencesRepository.setTabletSplitKeyboard(it) } }
        )

        // Height presets + fine row height slider (48dp-76dp)
        Text(
            text = if (ar) "ارتفاع صف المفاتيح: ${prefs.keyRowHeightDp}dp" else "Key Row Height: ${prefs.keyRowHeightDp}dp",
            style = MaterialTheme.typography.titleSmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeightPreset.entries.forEach { preset ->
                FilterChip(
                    selected = prefs.keyRowHeightDp == preset.rowHeightDp,
                    onClick = { scope.launch { container.preferencesRepository.setKeyRowHeightDp(preset.rowHeightDp) } },
                    label = { Text(if (ar) preset.arabicName else preset.englishName, maxLines = 1) }
                )
            }
        }
        Slider(
            value = prefs.keyRowHeightDp.toFloat(),
            onValueChange = { scope.launch { container.preferencesRepository.setKeyRowHeightDp(it.toInt()) } },
            valueRange = UserPreferences.MIN_ROW_HEIGHT_DP.toFloat()..UserPreferences.MAX_ROW_HEIGHT_DP.toFloat()
        )

        // Fast long-press delay slider (150ms–400ms, default 200ms)
        Text(
            text = if (ar) "سرعة فتح بدائل الضغط المطوّل (ى ← ئ): ${prefs.longPressDelayMs}ms"
            else "Long-Press Delay (ى→ئ): ${prefs.longPressDelayMs}ms",
            style = MaterialTheme.typography.titleSmall
        )
        Slider(
            value = prefs.longPressDelayMs.toFloat(),
            onValueChange = { scope.launch { container.preferencesRepository.setLongPressDelayMs(it.toInt()) } },
            valueRange = UserPreferences.MIN_LONG_PRESS_DELAY_MS.toFloat()..UserPreferences.MAX_LONG_PRESS_DELAY_MS.toFloat()
        )

        // Bottom gesture safe spacing (0dp-36dp)
        Text(
            text = if (ar) "رفع الكيبورد عن الحافة السفلية: ${prefs.bottomSafeSpacingDp}dp"
            else "Bottom Lift Offset (Gesture Bar Safe Padding): ${prefs.bottomSafeSpacingDp}dp",
            style = MaterialTheme.typography.titleSmall
        )
        Slider(
            value = prefs.bottomSafeSpacingDp.toFloat(),
            onValueChange = { scope.launch { container.preferencesRepository.setBottomSafeSpacingDp(it.toInt()) } },
            valueRange = 0f..36f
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
                    text = "شلونك؟ شكو ماكو اليوم — ض ص ث ق ف غ ع ه خ ح ج • پ چ گ ڤ",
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
