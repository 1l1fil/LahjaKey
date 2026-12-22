package com.abdulrahman.lahjakey.ime.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahman.lahjakey.data.local.ClipboardItemEntity
import com.abdulrahman.lahjakey.data.local.TextShortcutEntity
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.ToneModifier
import com.abdulrahman.lahjakey.ime.EmojiCatalog
import com.abdulrahman.lahjakey.ui.theme.IbmPlexSansArabic
import com.abdulrahman.lahjakey.ui.theme.KeyboardPalette

@Composable
fun EmojiPickerPanel(
    recentEmojis: List<String>,
    searchQuery: String,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    heightDp: Int,
    onSearchChange: (String) -> Unit,
    onSelectEmoji: (String) -> Unit,
    onClose: () -> Unit
) {
    var activeCategoryId by remember { mutableStateOf("recent") }

    val visibleEmojis = remember(activeCategoryId, searchQuery, recentEmojis) {
        if (searchQuery.isNotBlank()) {
            EmojiCatalog.search(searchQuery).map { it.emoji }
        } else if (activeCategoryId == "recent") {
            recentEmojis
        } else {
            EmojiCatalog.categories.firstOrNull { it.id == activeCategoryId }?.items?.map { it.emoji }
                ?: recentEmojis
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(palette.background)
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
                    .background(palette.chipSurface)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Search, null, tint = palette.keyHintText, modifier = Modifier.size(16.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.keyText,
                        fontSize = 13.sp,
                        fontFamily = IbmPlexSansArabic
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = if (isArabicUi) "بحث عن إيموجي..." else "Search emojis...",
                                color = palette.keyHintText,
                                fontSize = 12.sp,
                                fontFamily = IbmPlexSansArabic
                            )
                        }
                        inner()
                    }
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, "Close", tint = palette.keyHintText, modifier = Modifier.size(18.dp))
            }
        }

        if (searchQuery.isBlank()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                item(key = "cat_recent") {
                    PanelTabChip(
                        label = "🕒 ${if (isArabicUi) "الأخيرة" else "Recent"}",
                        selected = activeCategoryId == "recent",
                        palette = palette,
                        onClick = { activeCategoryId = "recent" }
                    )
                }
                items(EmojiCatalog.categories, key = { it.id }) { cat ->
                    PanelTabChip(
                        label = "${cat.icon} ${if (isArabicUi) cat.arabicLabel else cat.englishLabel}",
                        selected = activeCategoryId == cat.id,
                        palette = palette,
                        onClick = { activeCategoryId = cat.id }
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 40.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(2.dp)
        ) {
            items(items = visibleEmojis, key = { "${activeCategoryId}_$it" }) { emoji ->
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectEmoji(emoji) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 23.sp)
                }
            }
        }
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
                        Text(
                            text = clip.text,
                            color = palette.keyText,
                            fontSize = 13.sp,
                            fontFamily = IbmPlexSansArabic,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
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
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    heightDp: Int,
    onSelect: (ArabicDialect) -> Unit,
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
            title = if (isArabicUi) "اختر اللهجة (15 لهجة عربية)" else "Select Dialect (15 Arabic dialects)",
            palette = palette,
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
                        .border(
                            0.6.dp,
                            if (selected) palette.accent else palette.keyBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelect(dialect) }
                        .padding(horizontal = 8.dp, vertical = 9.dp),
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
                        .border(
                            0.6.dp,
                            if (selected) palette.accent else palette.keyBorder,
                            RoundedCornerShape(10.dp)
                        )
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

@Composable
private fun PanelTabChip(
    label: String,
    selected: Boolean,
    palette: KeyboardPalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.accent else palette.chipSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) palette.onAccent else palette.keyText,
            fontSize = 11.sp,
            fontFamily = IbmPlexSansArabic,
            maxLines = 1
        )
    }
}
