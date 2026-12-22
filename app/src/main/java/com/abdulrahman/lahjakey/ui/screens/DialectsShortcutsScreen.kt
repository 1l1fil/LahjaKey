package com.abdulrahman.lahjakey.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abdulrahman.lahjakey.AppContainer
import com.abdulrahman.lahjakey.data.local.TextShortcutEntity
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.offline.OfflinePhrasebook
import com.abdulrahman.lahjakey.ui.localization.LocalAppStrings
import com.abdulrahman.lahjakey.ui.theme.LocalKeyboardPalette
import kotlinx.coroutines.launch

@Composable
fun DialectsShortcutsScreen(
    container: AppContainer,
    prefs: UserPreferences
) {
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val palette = LocalKeyboardPalette.current
    val ar = strings.isArabic

    var selectedTab by remember { mutableIntStateOf(0) }
    val shortcuts by container.database.textShortcutDao().observeAll().collectAsState(initial = emptyList())
    val favorites by container.database.conversionCacheDao().observeFavorites().collectAsState(initial = emptyList())
    val cacheCount by container.database.conversionCacheDao().observeCount().collectAsState(initial = 0)

    var showShortcutDialog by remember { mutableStateOf(false) }
    var editingTrigger by remember { mutableStateOf("") }
    var editingExpansion by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<Long?>(null) }

    val tabs = if (ar) {
        listOf("اللهجات (15)", "الاختصارات", "المفضلة", "الأوفلاين")
    } else {
        listOf("Dialects (15)", "Shortcuts", "Favorites", "Offline")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = if (ar) "اللهجات والاختصارات والمحفوظات" else "Dialects, Shortcuts & Cache",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                val pinned = prefs.pinnedDialectIds
                val orderedDialects = remember(pinned) {
                    val pinnedList = pinned.map { ArabicDialect.fromId(it) }
                    val rest = ArabicDialect.entries.filter { it.id !in pinned }
                    pinnedList + rest
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(orderedDialects, key = { it.id }) { dialect ->
                        val isPinned = dialect.id in pinned
                        val pinnedIndex = pinned.indexOf(dialect.id)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    0.7.dp,
                                    if (isPinned) palette.accent.copy(alpha = 0.55f) else palette.keyBorder,
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${dialect.arabicName} — ${dialect.englishName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = dialect.sampleGreeting,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isPinned && pinnedIndex > 0) {
                                    IconButton(onClick = {
                                        val mutable = pinned.toMutableList()
                                        mutable.removeAt(pinnedIndex)
                                        mutable.add(pinnedIndex - 1, dialect.id)
                                        scope.launch { container.preferencesRepository.setPinnedDialects(mutable) }
                                    }) {
                                        Icon(Icons.Rounded.ArrowUpward, "Move up", modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (isPinned && pinnedIndex < pinned.lastIndex) {
                                    IconButton(onClick = {
                                        val mutable = pinned.toMutableList()
                                        mutable.removeAt(pinnedIndex)
                                        mutable.add(pinnedIndex + 1, dialect.id)
                                        scope.launch { container.preferencesRepository.setPinnedDialects(mutable) }
                                    }) {
                                        Icon(Icons.Rounded.ArrowDownward, "Move down", modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = {
                                    val updated = if (isPinned) {
                                        if (pinned.size > 1) pinned - dialect.id else pinned
                                    } else {
                                        pinned + dialect.id
                                    }
                                    scope.launch { container.preferencesRepository.setPinnedDialects(updated) }
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Pin",
                                        tint = if (isPinned) palette.accent else palette.keyHintText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "add_btn") {
                        Button(
                            onClick = {
                                editingId = null
                                editingTrigger = "/"
                                editingExpansion = ""
                                showShortcutDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, null)
                            Text(if (ar) "إضافة اختصار جديد" else "Add New Shortcut")
                        }
                    }
                    items(shortcuts, key = { it.id }) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.6.dp, palette.keyBorder, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.accentSoft)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = item.trigger,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 10.dp)
                                ) {
                                    Text(text = item.expansion, style = MaterialTheme.typography.bodyMedium)
                                }
                                TextButton(onClick = {
                                    editingId = item.id
                                    editingTrigger = item.trigger
                                    editingExpansion = item.expansion
                                    showShortcutDialog = true
                                }) {
                                    Text(if (ar) "تعديل" else "Edit")
                                }
                                IconButton(onClick = {
                                    scope.launch { container.database.textShortcutDao().deleteById(item.id) }
                                }) {
                                    Icon(Icons.Rounded.Delete, "Delete", tint = palette.danger)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (favorites.isEmpty()) {
                        item(key = "empty_fav") {
                            Text(
                                text = if (ar) "لا توجد عبارات مفضلة بعد. احفظ أي نتيجة من شاشة التجربة!"
                                else "No favorite phrases yet. Save any result from the Playground!",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    items(favorites, key = { it.cacheKey }) { fav ->
                        val dialect = ArabicDialect.fromId(fav.dialectId)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.6.dp, palette.keyBorder, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Favorite, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = fav.convertedText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${if (ar) dialect.arabicName else dialect.englishName} • ${fav.sourceText}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        container.database.conversionCacheDao()
                                            .setFavorite(fav.cacheKey, false, System.currentTimeMillis())
                                    }
                                }) {
                                    Icon(Icons.Rounded.Delete, "Remove", tint = palette.danger)
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "cache_info") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.6.dp, palette.keyBorder, RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (ar) "العناصر المحفوظة محلياً: $cacheCount" else "Cached entries: $cacheCount",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (ar) "تعمل التحويلات المكررة بسرعة 0ms بدون استهلاك حصة API."
                                    else "Repeat conversions resolve locally in 0ms with zero API quota usage.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        scope.launch { container.database.conversionCacheDao().clearNonFavorites() }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
                                    Text(if (ar) " مسح الكاش (مع إبقاء المفضلة)" else " Clear Cache (Keep Favorites)")
                                }
                            }
                        }
                    }
                    item(key = "phrasebook_header") {
                        Text(
                            text = if (ar) "القاموس المحلي بدون إنترنت (${OfflinePhrasebook.entries.size} عبارة)"
                            else "Offline Phrasebook (${OfflinePhrasebook.entries.size} phrases)",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    items(OfflinePhrasebook.entries, key = { it.id }) { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(entry.msaSource, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            HorizontalDivider(color = palette.divider)
                            Text(
                                text = "🇮🇶 ${entry.translations[ArabicDialect.IRAQI]}  |  🇪🇬 ${entry.translations[ArabicDialect.EGYPTIAN]}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "🇸🇦 ${entry.translations[ArabicDialect.SAUDI]}  |  🇲🇦 ${entry.translations[ArabicDialect.MOROCCAN_DARIJA]}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showShortcutDialog) {
        AlertDialog(
            onDismissRequest = { showShortcutDialog = false },
            title = { Text(if (ar) "اختصار نصي" else "Text Shortcut") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editingTrigger,
                        onValueChange = { editingTrigger = it },
                        label = { Text(if (ar) "الرمز (مثال: /email)" else "Trigger (e.g. /email)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editingExpansion,
                        onValueChange = { editingExpansion = it },
                        label = { Text(if (ar) "النص الكامل" else "Expansion Text") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editingTrigger.isNotBlank() && editingExpansion.isNotBlank()) {
                            scope.launch {
                                container.database.textShortcutDao().upsert(
                                    TextShortcutEntity(
                                        id = editingId ?: 0L,
                                        trigger = editingTrigger.trim(),
                                        expansion = editingExpansion.trim()
                                    )
                                )
                            }
                            showShortcutDialog = false
                        }
                    }
                ) {
                    Text(if (ar) "حفظ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showShortcutDialog = false }) {
                    Text(if (ar) "إلغاء" else "Cancel")
                }
            }
        )
    }
}
