package com.abdulrahman.lahjakey.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Quickreply
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.emoji2.text.EmojiCompat
import com.abdulrahman.lahjakey.data.local.ClipboardItemEntity
import com.abdulrahman.lahjakey.data.local.TextShortcutEntity
import com.abdulrahman.lahjakey.data.preferences.ConversionMode
import com.abdulrahman.lahjakey.data.preferences.KeyboardSoundProfile
import com.abdulrahman.lahjakey.data.preferences.KeyboardThemeId
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.domain.model.ToneModifier
import com.abdulrahman.lahjakey.domain.model.TranslationDirection
import com.abdulrahman.lahjakey.ime.KeyboardOverlayPanel
import com.abdulrahman.lahjakey.ime.SmartReplyEditField
import com.abdulrahman.lahjakey.ime.SmartReplyStudioState
import com.abdulrahman.lahjakey.ime.TranslatorPanelState
import com.abdulrahman.lahjakey.ime.emoji.EmojiDataset
import com.abdulrahman.lahjakey.ime.emoji.EmojiItem
import com.abdulrahman.lahjakey.ime.emoji.EmojiRepository
import com.abdulrahman.lahjakey.ime.layout.KeySpec
import com.abdulrahman.lahjakey.ime.layout.KeyType
import com.abdulrahman.lahjakey.ime.layout.KeyboardLayouts
import com.abdulrahman.lahjakey.ime.layout.KeyboardMode
import com.abdulrahman.lahjakey.ui.theme.IbmPlexSansArabic
import com.abdulrahman.lahjakey.ui.theme.KeyboardPalette
import com.abdulrahman.lahjakey.ui.theme.KeyboardPalettes

private data class HubTile(
    val id: String,
    val icon: ImageVector,
    val label: String,
    val active: Boolean = false,
    val onClick: () -> Unit
)

/** Features Hub opened from the 4-squares icon (⊞) at exact keyboard height. */
@Composable
fun FeaturesHubPanel(
    prefs: UserPreferences,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    heightDp: Int,
    onOpenPanel: (KeyboardOverlayPanel) -> Unit,
    onTriggerAction: (SmartActionType) -> Unit,
    onOpenSmartReplyStudio: () -> Unit,
    onOpenTranslator: () -> Unit,
    onToggleDiacritics: () -> Unit,
    onCycleConversionMode: () -> Unit,
    onCycleOneHanded: () -> Unit,
    onToggleKeyPressPopup: () -> Unit,
    onCycleSoundProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit
) {
    val modeLabel = when (prefs.conversionMode) {
        ConversionMode.AUTO -> if (isArabicUi) "تلقائي" else "Auto"
        ConversionMode.LOCAL_ONLY -> if (isArabicUi) "محلي فقط" else "Local"
        ConversionMode.API_ONLY -> if (isArabicUi) "API فقط" else "API"
    }
    val soundLabel = if (prefs.soundProfile == KeyboardSoundProfile.SILENT) {
        if (isArabicUi) "صوت: صامت" else "Sound: Off"
    } else {
        if (isArabicUi) prefs.soundProfile.arabicLabel else prefs.soundProfile.englishLabel
    }

    val tiles = listOf(
        HubTile("dialects", Icons.Rounded.AutoAwesome, if (isArabicUi) "تحويل اللهجات" else "Dialects", active = true) {
            onOpenPanel(KeyboardOverlayPanel.DIALECT_PICKER)
        },
        HubTile("smart_reply", Icons.Rounded.Quickreply, if (isArabicUi) "الرد الذكي" else "Smart Reply") {
            onOpenSmartReplyStudio()
        },
        HubTile("spell_fix", Icons.Rounded.Spellcheck, if (isArabicUi) "تصحيح إملائي" else "Spell Fix") {
            onTriggerAction(SmartActionType.FIX_SPELLING_GRAMMAR)
        },
        HubTile("translator", Icons.Rounded.SyncAlt, if (isArabicUi) "ترجمة فورية" else "Translator") {
            onOpenTranslator()
        },
        HubTile("tashkeel", Icons.Rounded.TextFields, if (isArabicUi) "تشكيل تلقائي" else "Tashkeel", active = prefs.autoDiacritics) {
            onToggleDiacritics()
        },
        HubTile("clipboard", Icons.Rounded.ContentPaste, if (isArabicUi) "الحافظة" else "Clipboard") {
            onOpenPanel(KeyboardOverlayPanel.CLIPBOARD)
        },
        HubTile("shortcuts", Icons.Rounded.Bolt, if (isArabicUi) "الاختصارات" else "Shortcuts") {
            onOpenPanel(KeyboardOverlayPanel.SHORTCUTS)
        },
        HubTile("conv_mode", Icons.Rounded.Tune, modeLabel, active = prefs.conversionMode != ConversionMode.AUTO) {
            onCycleConversionMode()
        },
        HubTile("one_hand", Icons.Rounded.PanTool, if (isArabicUi) "يد واحدة" else "One-Handed") {
            onCycleOneHanded()
        },
        HubTile("key_popup", Icons.Rounded.ChatBubbleOutline, if (isArabicUi) "الحرف المنبثق" else "Key Popup", active = prefs.showKeyPressPopup) {
            onToggleKeyPressPopup()
        },
        HubTile("sound_profile", Icons.Rounded.GraphicEq, soundLabel, active = prefs.soundProfile != KeyboardSoundProfile.SILENT) {
            onCycleSoundProfile()
        },
        HubTile("theme_height", Icons.Rounded.Palette, if (isArabicUi) "المظهر والارتفاع" else "Theme/Height") {
            onOpenPanel(KeyboardOverlayPanel.QUICK_THEME_HEIGHT)
        },
        HubTile("settings", Icons.Rounded.Settings, if (isArabicUi) "الإعدادات" else "Settings") {
            onOpenSettings()
        }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(palette.background)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        PanelHeader(
            title = if (isArabicUi) "مركز الميزات — لهجة كي" else "LahjaKey Features Hub",
            palette = palette,
            onClose = onClose
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(items = tiles, key = { it.id }) { tile ->
                Column(
                    modifier = Modifier
                        .height(66.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (tile.active) palette.accentSoft else palette.keySurface)
                        .border(
                            0.7.dp,
                            if (tile.active) palette.accent.copy(alpha = 0.7f) else Color.Transparent,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(onClick = tile.onClick)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.label,
                        tint = if (tile.active) palette.accent else palette.keyText,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tile.label,
                        color = palette.keyText,
                        fontSize = 10.sp,
                        fontFamily = IbmPlexSansArabic,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun QuickThemeHeightPanel(
    prefs: UserPreferences,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    heightDp: Int,
    onSelectTheme: (KeyboardThemeId) -> Unit,
    onAdjustHeight: (Int) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(palette.background)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PanelHeader(
            title = if (isArabicUi) "المظهر والارتفاع السريع" else "Quick Theme & Height",
            palette = palette,
            onClose = onClose
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isArabicUi) "ارتفاع الصف: ${prefs.keyRowHeightDp}dp" else "Row height: ${prefs.keyRowHeightDp}dp",
                color = palette.keyText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = IbmPlexSansArabic
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.keySurface)
                        .clickable { onAdjustHeight(-3) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Remove, "Shorter", tint = palette.keyText)
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable { onAdjustHeight(3) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, "Taller", tint = palette.onAccent)
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(KeyboardThemeId.entries, key = { it.id }) { themeId ->
                val p = KeyboardPalettes.forId(themeId)
                val selected = prefs.themeId == themeId
                Column(
                    modifier = Modifier
                        .width(92.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.background)
                        .border(if (selected) 2.dp else 1.dp, if (selected) p.accent else p.divider, RoundedCornerShape(12.dp))
                        .clickable { onSelectTheme(themeId) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(p.accent)
                    )
                    Text(
                        text = if (isArabicUi) themeId.arabicName.substringBefore(" ") else themeId.englishName.substringBefore(" "),
                        color = p.keyText,
                        fontSize = 10.sp,
                        fontFamily = IbmPlexSansArabic,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Full Unicode 16.0 Emoji Picker (1,906+ base emojis across all 9 official categories + Most Used).
 * Always opens directly to the "الأكثر استخداماً" (Most Used) frecency tab first.
 * Tapping the search bar launches EmojiSearchPanel so search stays inside the IME without opening a 2nd keyboard.
 */
@Composable
fun EmojiPickerPanel(
    dataset: EmojiDataset,
    mostUsedEmojis: List<String>,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    heightDp: Int,
    onOpenEmojiSearch: () -> Unit,
    onSelectEmoji: (String) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit
) {
    var activeCategoryId by remember { mutableStateOf(EmojiRepository.MOST_USED_CATEGORY_ID) }
    var skinToneItem by remember { mutableStateOf<EmojiItem?>(null) }

    val emojiCompat = remember {
        runCatching {
            val ec = EmojiCompat.get()
            if (ec.loadState == EmojiCompat.LOAD_STATE_SUCCEEDED) ec else null
        }.getOrNull()
    }

    val emojiLookup = remember(dataset) {
        dataset.categories.flatMap { it.items }.associateBy { it.emoji }
    }

    val visibleItems: List<EmojiItem> = remember(activeCategoryId, dataset, mostUsedEmojis, emojiLookup) {
        if (activeCategoryId == EmojiRepository.MOST_USED_CATEGORY_ID) {
            mostUsedEmojis.map { emoji ->
                emojiLookup[emoji] ?: EmojiItem(emoji = emoji, name = emoji)
            }
        } else {
            dataset.categories.firstOrNull { it.id == activeCategoryId }?.items ?: emptyList()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(palette.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.keySurface)
                        .clickable(onClick = onOpenEmojiSearch)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Search, null, tint = palette.keyHintText, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (isArabicUi) "بحث في الإيموجي (حضن، قلب، ضحك...)" else "Search emojis (hug, heart, laugh...)",
                        color = palette.keyHintText,
                        fontSize = 12.sp,
                        fontFamily = IbmPlexSansArabic,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, "Close", tint = palette.keyHintText, modifier = Modifier.size(18.dp))
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "cat_most_used") {
                    EmojiTabIcon(
                        icon = "🕒",
                        selected = activeCategoryId == EmojiRepository.MOST_USED_CATEGORY_ID,
                        palette = palette,
                        onClick = { activeCategoryId = EmojiRepository.MOST_USED_CATEGORY_ID }
                    )
                }
                items(dataset.categories, key = { it.id }) { cat ->
                    EmojiTabIcon(
                        icon = cat.icon,
                        selected = activeCategoryId == cat.id,
                        palette = palette,
                        onClick = { activeCategoryId = cat.id }
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 44.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 48.dp)
            ) {
                items(
                    items = visibleItems,
                    key = { "${activeCategoryId}_${it.emoji}" }
                ) { item ->
                    val displayGlyph = remember(item.emoji, emojiCompat) {
                        runCatching { emojiCompat?.process(item.emoji)?.toString() }.getOrNull() ?: item.emoji
                    }
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .pointerInput(item.emoji, item.skinTones) {
                                detectTapGestures(
                                    onTap = { onSelectEmoji(item.emoji) },
                                    onLongPress = {
                                        if (item.skinTones.isNotEmpty()) {
                                            skinToneItem = item
                                        } else {
                                            onSelectEmoji(item.emoji)
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayGlyph,
                            fontSize = 27.sp,
                            fontFamily = FontFamily.Default
                        )
                    }
                }
            }
        }

        // Docked bottom-right Backspace button (uses atomic GraphemeClusterDeleter)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 8.dp)
                .size(44.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(palette.specialKeySurface)
                .clickable(onClick = onBackspace),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = "Backspace",
                tint = palette.keyText,
                modifier = Modifier.size(22.dp)
            )
        }

        // Long-press 5-skin-tone picker popup
        skinToneItem?.let { item ->
            val popupOffsetY = with(LocalDensity.current) { (-48).dp.roundToPx() }
            Popup(
                alignment = Alignment.Center,
                offset = IntOffset(0, popupOffsetY),
                onDismissRequest = { skinToneItem = null },
                properties = PopupProperties(focusable = false)
            ) {
                Row(
                    modifier = Modifier
                        .shadow(10.dp, RoundedCornerShape(14.dp))
                        .background(palette.popupSurface, RoundedCornerShape(14.dp))
                        .border(1.dp, palette.keyBorder, RoundedCornerShape(14.dp))
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (listOf(item.emoji) + item.skinTones).forEach { variant ->
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    skinToneItem = null
                                    onSelectEmoji(variant)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = variant, fontSize = 26.sp, fontFamily = FontFamily.Default)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Gboard-style inline Emoji Search panel rendered at the exact keyboard height.
 * Captures keystrokes internally into emojiSearchQuery (never sends search text to the host app).
 */
@Composable
fun EmojiSearchPanel(
    searchQuery: String,
    searchResults: List<EmojiItem>,
    mostUsedEmojis: List<String>,
    searchLanguage: KeyboardMode,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    heightDp: Int,
    onBack: () -> Unit,
    onClear: () -> Unit,
    onSelectEmoji: (String) -> Unit,
    onSearchKey: (KeySpec) -> Unit
) {
    val emojiCompat = remember {
        runCatching {
            val ec = EmojiCompat.get()
            if (ec.loadState == EmojiCompat.LOAD_STATE_SUCCEEDED) ec else null
        }.getOrNull()
    }
    val matches: List<String> = remember(searchQuery, searchResults, mostUsedEmojis) {
        if (searchQuery.isBlank()) mostUsedEmojis
        else searchResults.map { it.emoji }
    }

    val topBarHeight = 38
    val stripHeight = 46
    val miniKeyHeightDp = ((heightDp - topBarHeight - stripHeight - 10) / 4f).coerceIn(32f, 46f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(palette.background)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Top inline search bar: [← Back] [Live query display] [× Clear]
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topBarHeight.dp)
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.keySurface)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Emoji Panel",
                        tint = palette.keyText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.keySurface)
                        .border(0.8.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Search, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                    Text(
                        text = if (searchQuery.isEmpty()) {
                            if (isArabicUi) "اكتب للبحث (حضن، قلب، نار...)" else "Type to search (hug, heart...)"
                        } else {
                            "$searchQuery|"
                        },
                        color = if (searchQuery.isEmpty()) palette.keyHintText else palette.keyText,
                        fontSize = 13.sp,
                        fontWeight = if (searchQuery.isEmpty()) FontWeight.Normal else FontWeight.Medium,
                        fontFamily = IbmPlexSansArabic,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = palette.keyHintText,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(onClick = onClear)
                        )
                    }
                }
            }
        }

        // Middle live horizontal emoji strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stripHeight.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (matches.isEmpty()) {
                Text(
                    text = if (isArabicUi) "لا توجد نتائج مطابقة" else "No matching emojis",
                    color = palette.keyHintText,
                    fontSize = 12.sp,
                    fontFamily = IbmPlexSansArabic,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(items = matches, key = { "es_$it" }) { emoji ->
                        val glyph = remember(emoji, emojiCompat) {
                            runCatching { emojiCompat?.process(emoji)?.toString() }.getOrNull() ?: emoji
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.keySurface.copy(alpha = 0.65f))
                                .clickable { onSelectEmoji(emoji) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = glyph, fontSize = 25.sp, fontFamily = FontFamily.Default)
                        }
                    }
                }
            }
        }

        // Bottom compact inline Arabic/English QWERTY wired strictly to emojiSearchQuery
        CompactInlineKeyboard(
            language = searchLanguage,
            isArabicUi = isArabicUi,
            doneLabel = if (isArabicUi) "تم" else "Done",
            palette = palette,
            miniKeyHeightDp = miniKeyHeightDp,
            onKey = onSearchKey,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }
}

@Composable
internal fun CompactInlineKeyboard(
    language: KeyboardMode,
    isArabicUi: Boolean,
    doneLabel: String,
    palette: KeyboardPalette,
    miniKeyHeightDp: Float,
    onKey: (KeySpec) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = language != KeyboardMode.ENGLISH
    val compactRows = remember(language) {
        val base = if (isArabic) KeyboardLayouts.arabicRows else KeyboardLayouts.englishRowsLower
        listOf(
            base[0],
            base[1],
            base[2],
            listOf(
                KeySpec("ci_lang", if (isArabic) "EN" else "ع", "", type = KeyType.LANGUAGE_SWITCH, weight = 1.6f, isCapsule = true),
                KeySpec("ci_space", if (isArabic) "مسافة" else "Space", " ", type = KeyType.SPACE, weight = 5.2f),
                KeySpec("ci_done", "↵", "\n", type = KeyType.ENTER, weight = 1.8f, isCapsule = true)
            )
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            compactRows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    row.forEach { spec ->
                        val isEnter = spec.type == KeyType.ENTER
                        val isSpecial = spec.type != KeyType.CHAR && spec.type != KeyType.SPACE
                        val bg = when {
                            spec.isBorderlessIcon -> Color.Transparent
                            isEnter -> palette.accent
                            isSpecial -> palette.specialKeySurface
                            else -> palette.keySurface
                        }
                        val fg = if (isEnter) palette.onAccent else palette.keyText
                        Box(
                            modifier = Modifier
                                .weight(spec.weight)
                                .height(miniKeyHeightDp.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(bg)
                                .clickable { onKey(spec) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (spec.type == KeyType.BACKSPACE) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                    contentDescription = if (isArabicUi) "حذف" else "Backspace",
                                    tint = fg,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = if (isEnter) doneLabel else spec.label,
                                    color = fg,
                                    fontSize = if (spec.type == KeyType.SPACE || isEnter || isSpecial) 12.sp else 16.sp,
                                    fontWeight = if (isEnter) FontWeight.Bold else FontWeight.Normal,
                                    fontFamily = IbmPlexSansArabic,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmojiTabIcon(
    icon: String,
    selected: Boolean,
    palette: KeyboardPalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) palette.accentSoft else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = icon, fontSize = 18.sp, fontFamily = FontFamily.Default)
    }
}

@Composable
fun ClipboardPanel(
    items: List<ClipboardItemEntity>,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    heightDp: Int,
    onPaste: (String) -> Unit,
    onTogglePin: (ClipboardItemEntity) -> Unit,
    onDelete: (ClipboardItemEntity) -> Unit,
    onClearUnpinned: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(palette.background)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        PanelHeader(
            title = if (isArabicUi) "الحافظة (آخر 20 غير حساسة)" else "Clipboard (Last 20 safe clips)",
            palette = palette,
            trailingAction = {
                IconButton(onClick = onClearUnpinned, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.DeleteSweep, "Clear", tint = palette.keyHintText, modifier = Modifier.size(18.dp))
                }
            },
            onClose = onClose
        )
        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (isArabicUi) "الحافظة فارغة حالياً" else "Clipboard is empty",
                    color = palette.keyHintText,
                    fontSize = 13.sp,
                    fontFamily = IbmPlexSansArabic
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(items = items, key = { it.id }) { clip ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.keySurface)
                            .border(
                                0.6.dp,
                                if (clip.isPinned) palette.accent.copy(alpha = 0.6f) else palette.keyBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onPaste(clip.text) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = clip.text,
                                color = palette.keyText,
                                fontSize = 12.5.sp,
                                fontFamily = IbmPlexSansArabic,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (clip.text.length > 120) {
                                Text(
                                    text = if (isArabicUi) "${clip.text.length} حرف" else "${clip.text.length} chars",
                                    color = palette.accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = IbmPlexSansArabic
                                )
                            }
                        }
                        IconButton(onClick = { onTogglePin(clip) }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pin",
                                tint = if (clip.isPinned) palette.accent else palette.keyHintText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = { onDelete(clip) }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete",
                                tint = palette.danger.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShortcutsPanel(
    shortcuts: List<TextShortcutEntity>,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    heightDp: Int,
    onInsert: (TextShortcutEntity) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(palette.background)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        PanelHeader(
            title = if (isArabicUi) "الاختصارات السريعة" else "Text Shortcuts",
            palette = palette,
            onClose = onClose
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(items = shortcuts, key = { it.id }) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.keySurface)
                        .border(0.6.dp, palette.keyBorder, RoundedCornerShape(10.dp))
                        .clickable { onInsert(item) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(palette.accentSoft, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = item.trigger,
                            color = palette.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = IbmPlexSansArabic
                        )
                    }
                    Text(
                        text = item.expansion,
                        color = palette.keyText,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontFamily = IbmPlexSansArabic,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun DialectPickerPanel(
    selectedDialectId: String,
    selectedToneId: String,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    heightDp: Int,
    onSelect: (ArabicDialect) -> Unit,
    onSelectTone: () -> Unit,
    onClose: () -> Unit
) {
    val activeTone = ToneModifier.fromId(selectedToneId)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(palette.background)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        PanelHeader(
            title = if (isArabicUi) "اختر اللهجة (15 لهجة)" else "Select Dialect (15)",
            palette = palette,
            trailingAction = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accentSoft)
                        .clickable(onClick = onSelectTone)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isArabicUi) "نبرة: ${activeTone.arabicName}" else activeTone.englishName,
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = IbmPlexSansArabic
                    )
                }
            },
            onClose = onClose
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(items = ArabicDialect.entries, key = { it.id }) { dialect ->
                val selected = dialect.id == selectedDialectId
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) palette.accent else palette.keySurface)
                        .clickable { onSelect(dialect) }
                        .padding(horizontal = 8.dp, vertical = 11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isArabicUi) dialect.arabicName else dialect.englishName,
                        color = if (selected) palette.onAccent else palette.keyText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = IbmPlexSansArabic,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun TonePickerPanel(
    selectedToneId: String,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    heightDp: Int,
    onSelect: (ToneModifier) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(palette.background)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        PanelHeader(
            title = if (isArabicUi) "اختر نبرة الأسلوب" else "Select Tone / Register",
            palette = palette,
            onClose = onClose
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(items = ToneModifier.entries, key = { it.id }) { tone ->
                val selected = tone.id == selectedToneId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) palette.accent else palette.keySurface)
                        .clickable { onSelect(tone) }
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isArabicUi) tone.arabicName else tone.englishName,
                        color = if (selected) palette.onAccent else palette.keyText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = IbmPlexSansArabic
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelHeader(
    title: String,
    palette: KeyboardPalette,
    trailingAction: @Composable (() -> Unit)? = null,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = palette.keyText,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = IbmPlexSansArabic
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            trailingAction?.invoke()
            Spacer(modifier = Modifier.width(2.dp))
            IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Close, "Close", tint = palette.keyHintText, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private val SMART_REPLY_CHIPS_AR = listOf(
    "رد لطيف",
    "اعتذار بأدب",
    "رفض بذوق",
    "مزح وعفوية",
    "موافقة سريعة",
    "رومانسي"
)

private val SMART_REPLY_CHIPS_EN = listOf(
    "Friendly",
    "Polite apology",
    "Gentle decline",
    "Playful joke",
    "Quick yes",
    "Romantic"
)

/** Revamped Smart Custom Reply Studio inside exact keyboard height with inline mini-keyboard. */
@Composable
fun SmartReplyStudioPanel(
    studio: SmartReplyStudioState,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    heightDp: Int,
    onPasteIncoming: () -> Unit,
    onEditField: (SmartReplyEditField?) -> Unit,
    onInlineKey: (KeySpec) -> Unit,
    onSelectDialect: (ArabicDialect) -> Unit,
    onApplyQuickChip: (String) -> Unit,
    onGenerate: () -> Unit,
    onInsertReply: (String) -> Unit,
    onClose: () -> Unit
) {
    var showDialectRow by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(palette.background)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (studio.activeField != null) {
            val isIncoming = studio.activeField == SmartReplyEditField.INCOMING
            val value = if (isIncoming) studio.incomingMessage else studio.instruction
            val placeholder = if (isIncoming) {
                if (isArabicUi) "الرسالة الواردة..." else "Incoming message..."
            } else {
                if (isArabicUi) "كيف أرد عليه؟" else "How should I reply?"
            }
            val topBarH = 40
            val miniKeyH = ((heightDp - topBarH - 14) / 4f).coerceIn(32f, 46f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topBarH.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.keySurface)
                    .border(0.8.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (value.isEmpty()) placeholder else "$value|",
                    color = if (value.isEmpty()) palette.keyHintText else palette.keyText,
                    fontSize = 12.5.sp,
                    fontFamily = IbmPlexSansArabic,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accent)
                        .clickable { onEditField(null) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Rounded.Check, null, tint = palette.onAccent, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (isArabicUi) "تم" else "Done",
                        color = palette.onAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = IbmPlexSansArabic
                    )
                }
            }
            CompactInlineKeyboard(
                language = studio.inlineLanguage,
                isArabicUi = isArabicUi,
                doneLabel = if (isArabicUi) "تم" else "Done",
                palette = palette,
                miniKeyHeightDp = miniKeyH,
                onKey = onInlineKey,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            return@Column
        }

        PanelHeader(
            title = if (isArabicUi) "الرد الذكي الموجّه" else "Smart Reply Studio",
            palette = palette,
            trailingAction = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accentSoft)
                        .clickable { showDialectRow = !showDialectRow }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isArabicUi) studio.dialect.shortBadge else studio.dialect.englishName,
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = IbmPlexSansArabic,
                        maxLines = 1
                    )
                }
            },
            onClose = onClose
        )

        if (showDialectRow) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(items = ArabicDialect.entries, key = { it.id }) { dialect ->
                    val selected = dialect == studio.dialect
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) palette.accent else palette.keySurface)
                            .clickable {
                                onSelectDialect(dialect)
                                showDialectRow = false
                            }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isArabicUi) dialect.arabicName else dialect.englishName,
                            color = if (selected) palette.onAccent else palette.keyText,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = IbmPlexSansArabic
                        )
                    }
                }
            }
        }

        // Incoming message box + 1-tap paste button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.keySurface)
                    .border(0.6.dp, palette.keyBorder, RoundedCornerShape(10.dp))
                    .clickable { onEditField(SmartReplyEditField.INCOMING) }
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Text(
                    text = studio.incomingMessage.ifBlank {
                        if (isArabicUi) "اضغط للصق أو كتابة الرسالة الواردة..." else "Tap to type or paste message..."
                    },
                    color = if (studio.incomingMessage.isBlank()) palette.keyHintText else palette.keyText,
                    fontSize = 11.5.sp,
                    fontFamily = IbmPlexSansArabic,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.chipSurface)
                    .clickable(onClick = onPasteIncoming)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.ContentPaste, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                Text(
                    text = if (isArabicUi) "لصق" else "Paste",
                    color = palette.keyText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = IbmPlexSansArabic
                )
            }
        }

        // Instruction input + quick chips
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.keySurface)
                .border(0.6.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .clickable { onEditField(SmartReplyEditField.INSTRUCTION) }
                .padding(horizontal = 9.dp, vertical = 6.dp)
        ) {
            Text(
                text = studio.instruction.ifBlank {
                    if (isArabicUi) "كيف أرد عليه؟ (مثلاً: اعتذر بأدب أو امزح وياه...)" else "How should I reply?"
                },
                color = if (studio.instruction.isBlank()) palette.keyHintText else palette.keyText,
                fontSize = 11.5.sp,
                fontFamily = IbmPlexSansArabic,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val chips = if (isArabicUi) SMART_REPLY_CHIPS_AR else SMART_REPLY_CHIPS_EN
        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            items(items = chips, key = { it }) { chip ->
                val selected = studio.instruction == chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) palette.accentSoft else palette.chipSurface)
                        .border(0.6.dp, if (selected) palette.accent else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable { onApplyQuickChip(chip) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = chip,
                        color = if (selected) palette.accent else palette.keyText,
                        fontSize = 11.sp,
                        fontFamily = IbmPlexSansArabic
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.accent)
                    .clickable(enabled = !studio.isLoading, onClick = onGenerate)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                if (studio.isLoading) {
                    CircularProgressIndicator(
                        color = palette.onAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = if (isArabicUi) "توليد الرد" else "Generate Replies",
                        color = palette.onAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = IbmPlexSansArabic
                    )
                }
            }
            if (!studio.error.isNullOrBlank()) {
                Text(
                    text = studio.error,
                    color = palette.danger,
                    fontSize = 11.sp,
                    fontFamily = IbmPlexSansArabic,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (studio.results.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(items = studio.results, key = { it }) { reply ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accentSoft.copy(alpha = 0.6f))
                            .border(0.6.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable { onInsertReply(reply) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = reply,
                            color = palette.keyText,
                            fontSize = 12.sp,
                            fontFamily = IbmPlexSansArabic,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/** True bidirectional Translator Panel (AUTO default / AR->EN / EN->AR + Paste & Read long paragraphs). */
@Composable
fun TranslatorPanel(
    translator: TranslatorPanelState,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    heightDp: Int,
    onSelectDirection: (TranslationDirection) -> Unit,
    onTranslateHost: () -> Unit,
    onPasteAndTranslate: () -> Unit,
    onSetEditing: (Boolean) -> Unit,
    onInlineKey: (KeySpec) -> Unit,
    onCopyResult: () -> Unit,
    onInsertResult: () -> Unit,
    onReplaceHost: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(palette.background)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (translator.isEditingInput) {
            val topBarH = 40
            val miniKeyH = ((heightDp - topBarH - 14) / 4f).coerceIn(32f, 46f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topBarH.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.keySurface)
                    .border(0.8.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = translator.inputText.ifBlank {
                        if (isArabicUi) "اكتب النص للترجمة..." else "Type text to translate..."
                    }.let { if (translator.inputText.isNotEmpty()) "$it|" else it },
                    color = if (translator.inputText.isEmpty()) palette.keyHintText else palette.keyText,
                    fontSize = 12.5.sp,
                    fontFamily = IbmPlexSansArabic,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accent)
                        .clickable { onSetEditing(false) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Rounded.Check, null, tint = palette.onAccent, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (isArabicUi) "ترجمة" else "Go",
                        color = palette.onAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = IbmPlexSansArabic
                    )
                }
            }
            CompactInlineKeyboard(
                language = translator.inlineLanguage,
                isArabicUi = isArabicUi,
                doneLabel = if (isArabicUi) "ترجمة" else "Go",
                palette = palette,
                miniKeyHeightDp = miniKeyH,
                onKey = onInlineKey,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            return@Column
        }

        PanelHeader(
            title = if (isArabicUi) "ترجمة فورية (عربي ↔ إنجليزي)" else "Instant Translator (AR ↔ EN)",
            palette = palette,
            onClose = onClose
        )

        // Direction mode chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TranslationDirection.entries.forEach { dir ->
                val selected = dir == translator.direction
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) palette.accent else palette.chipSurface)
                        .clickable { onSelectDirection(dir) }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isArabicUi) dir.arabicLabel else dir.englishLabel,
                        color = if (selected) palette.onAccent else palette.keyText,
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = IbmPlexSansArabic,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Action row: Translate host / Paste & Read / Edit inline
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(palette.keySurface)
                    .clickable(onClick = onTranslateHost)
                    .padding(vertical = 6.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isArabicUi) "ترجمة ما كتبته" else "Host Text",
                    color = palette.keyText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = IbmPlexSansArabic,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier
                    .weight(1.3f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(palette.accentSoft)
                    .clickable(onClick = onPasteAndTranslate)
                    .padding(vertical = 6.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.ContentPaste, null, tint = palette.accent, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = if (isArabicUi) "لصق وترجمة واردة" else "Paste & Read",
                    color = palette.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = IbmPlexSansArabic,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(palette.chipSurface)
                    .clickable { onSetEditing(true) }
                    .padding(vertical = 6.dp, horizontal = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isArabicUi) "تعديل" else "Edit",
                    color = palette.keyText,
                    fontSize = 11.sp,
                    fontFamily = IbmPlexSansArabic
                )
            }
        }

        // Scrollable result / input card for long paragraphs
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.keySurface)
                .border(0.6.dp, palette.keyBorder, RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            when {
                translator.isLoading -> {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = palette.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isArabicUi) "جاري الترجمة..." else "Translating...",
                            color = palette.keyHintText,
                            fontSize = 12.sp,
                            fontFamily = IbmPlexSansArabic
                        )
                    }
                }
                !translator.error.isNullOrBlank() -> {
                    Text(
                        text = translator.error,
                        color = palette.danger,
                        fontSize = 12.sp,
                        fontFamily = IbmPlexSansArabic,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                translator.resultText.isNotBlank() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = translator.resultText,
                            color = palette.keyText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = IbmPlexSansArabic
                        )
                    }
                }
                else -> {
                    Text(
                        text = translator.inputText.ifBlank {
                            if (isArabicUi) "اضغط «لصق وترجمة واردة» لفهم أي رسالة إنجليزية فوراً، أو «ترجمة ما كتبته» لترجمة رسالتك."
                            else "Tap 'Paste & Read' to translate an incoming message, or 'Host Text' for your draft."
                        },
                        color = palette.keyHintText,
                        fontSize = 12.sp,
                        fontFamily = IbmPlexSansArabic,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }

        if (translator.resultText.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.chipSurface)
                        .clickable(onClick = onCopyResult)
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, tint = palette.keyText, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isArabicUi) "نسخ" else "Copy",
                        color = palette.keyText,
                        fontSize = 11.5.sp,
                        fontFamily = IbmPlexSansArabic
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.accentSoft)
                        .clickable(onClick = onInsertResult)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isArabicUi) "إدراج في المحادثة" else "Insert",
                        color = palette.accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = IbmPlexSansArabic
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.accent)
                        .clickable(onClick = onReplaceHost)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isArabicUi) "استبدال" else "Replace",
                        color = palette.onAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = IbmPlexSansArabic
                    )
                }
            }
        }
    }
}
