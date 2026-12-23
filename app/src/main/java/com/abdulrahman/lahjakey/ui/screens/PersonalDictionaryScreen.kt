package com.abdulrahman.lahjakey.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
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
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.ui.localization.LocalAppStrings
import com.abdulrahman.lahjakey.ui.theme.LocalKeyboardPalette
import kotlinx.coroutines.launch

@Composable
fun PersonalDictionaryScreen(
    container: AppContainer,
    prefs: UserPreferences,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val ar = LocalAppStrings.current.isArabic
    val palette = LocalKeyboardPalette.current

    val confirmedWords by container.database.learnedWordDao().observeConfirmed()
        .collectAsState(initial = emptyList())
    val corrections by container.database.learnedCorrectionDao().observeAll()
        .collectAsState(initial = emptyList())

    var activeTab by remember { mutableIntStateOf(0) }
    var showAddWordDialog by remember { mutableStateOf(false) }
    var showAddCorrectionDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    var newWordInput by remember { mutableStateOf("") }
    var newWordIsArabic by remember { mutableStateOf(true) }
    var typoInput by remember { mutableStateOf("") }
    var correctedInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header with back button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Text(
                text = if (ar) "قاموسي الشخصي والتصحيحات" else "My Dictionary & Corrections",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        // Personal learning toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(0.7.dp, palette.keyBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (ar) "التعلم الشخصي وحفظ كلماتي وتصحيحاتي" else "Personal Learning & Auto-Corrections",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (ar) "يتعلم محلياً فقط بدون رفع بيانات. يتوقف تلقائياً في حقول كلمات المرور وOTP."
                    else "Stored locally on device only. Always paused on password & OTP fields.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.personalLearningEnabled,
                onCheckedChange = { scope.launch { container.preferencesRepository.setPersonalLearningEnabled(it) } }
            )
        }

        // Two clean tabs using PrimaryTabRow (zero deprecation warnings)
        PrimaryTabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = {
                    Text(
                        if (ar) "كلماتي (${confirmedWords.size})" else "My Words (${confirmedWords.size})",
                        fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Normal
                    )
                }
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = {
                    Text(
                        if (ar) "تصحيحاتي (${corrections.size})" else "Corrections (${corrections.size})",
                        fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Normal
                    )
                }
            )
        }

        // Add button row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (activeTab == 0) {
                        newWordInput = ""
                        showAddWordDialog = true
                    } else {
                        typoInput = ""
                        correctedInput = ""
                        showAddCorrectionDialog = true
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (activeTab == 0) {
                        if (ar) "إضافة كلمة" else "Add Word"
                    } else {
                        if (ar) "إضافة تصحيح يدوي" else "Add Correction"
                    }
                )
            }
            OutlinedButton(
                onClick = { showClearConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger)
            ) {
                Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (ar) "مسح القاموس" else "Clear")
            }
        }

        if (activeTab == 0) {
            if (confirmedWords.isEmpty()) {
                EmptyDictPlaceholder(
                    if (ar) "لم تُحفظ كلمات شخصية مؤكدة بعد. اكتب بشكل طبيعي أو اضغط \"إضافة كلمة\"."
                    else "No confirmed personal words yet. Type normally or tap Add Word."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(items = confirmedWords, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(0.6.dp, palette.keyBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.word,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (item.language == "en") "English" else if (ar) "عربي" else "Arabic",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${item.useCount}×",
                                    color = palette.accent,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        container.database.learnedWordDao().deleteById(item.id)
                                        container.personalLearningManager.refreshEngineCache()
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Delete, "Delete", tint = palette.danger.copy(alpha = 0.85f))
                            }
                        }
                    }
                }
            }
        } else {
            if (corrections.isEmpty()) {
                EmptyDictPlaceholder(
                    if (ar) "لا توجد تصحيحات تلقائية محفوظة بعد. اضغط على اقتراح التصحيح أو عدّل الكلمة بعد المسافة ليتعلم الكيبورد تلقائياً."
                    else "No learned corrections yet. Tap a fuzzy suggestion or edit a word after Space so LahjaKey learns automatically."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(items = corrections, key = { it.id }) { corr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(0.6.dp, palette.keyBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = corr.typoNormalized,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.danger
                                )
                                Text(
                                    text = "←",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = corr.correctedWord,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.success
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${corr.useCount}×",
                                    color = palette.accent,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        container.database.learnedCorrectionDao().deleteById(corr.id)
                                        container.personalLearningManager.refreshEngineCache()
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Delete, "Delete", tint = palette.danger.copy(alpha = 0.85f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddWordDialog) {
        AlertDialog(
            onDismissRequest = { showAddWordDialog = false },
            title = { Text(if (ar) "إضافة كلمة شخصية" else "Add Personal Word") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newWordInput,
                        onValueChange = { newWordInput = it },
                        label = { Text(if (ar) "الكلمة" else "Word") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = newWordIsArabic,
                            onClick = { newWordIsArabic = true },
                            label = { Text(if (ar) "عربي" else "Arabic") }
                        )
                        FilterChip(
                            selected = !newWordIsArabic,
                            onClick = { newWordIsArabic = false },
                            label = { Text("English") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val word = newWordInput.trim()
                        if (word.isNotEmpty()) {
                            scope.launch {
                                container.personalLearningManager.addManualWord(word, isArabic = newWordIsArabic)
                            }
                        }
                        showAddWordDialog = false
                    }
                ) {
                    Text(if (ar) "حفظ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddWordDialog = false }) { Text(if (ar) "إلغاء" else "Cancel") }
            }
        )
    }

    if (showAddCorrectionDialog) {
        AlertDialog(
            onDismissRequest = { showAddCorrectionDialog = false },
            title = { Text(if (ar) "إضافة تصحيح يدوي" else "Add Manual Correction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = typoInput,
                        onValueChange = { typoInput = it },
                        label = { Text(if (ar) "الكلمة الخاطئة (مثال: اويد)" else "Typo (e.g. teh)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = correctedInput,
                        onValueChange = { correctedInput = it },
                        label = { Text(if (ar) "التصحيح الصحيح (مثال: اريد)" else "Correction (e.g. the)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val t = typoInput.trim()
                        val c = correctedInput.trim()
                        if (t.isNotEmpty() && c.isNotEmpty()) {
                            val isArabicWord = c.any { it in '\u0600'..'\u06FF' }
                            scope.launch {
                                container.personalLearningManager.addManualCorrection(t, c, isArabic = isArabicWord)
                            }
                        }
                        showAddCorrectionDialog = false
                    }
                ) {
                    Text(if (ar) "حفظ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCorrectionDialog = false }) { Text(if (ar) "إلغاء" else "Cancel") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(if (ar) "مسح القاموس الشخصي" else "Clear Personal Dictionary") },
            text = {
                Text(
                    if (ar) "سيتم حذف جميع الكلمات المتعلمة والتصحيحات التلقائية والتوقعات (bigrams) بشكل نهائي. هل أنت متأكد؟"
                    else "This permanently deletes all learned words, auto-corrections, and next-word predictions. Continue?"
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger),
                    onClick = {
                        scope.launch {
                            container.personalLearningManager.clearAllPersonalData()
                        }
                        showClearConfirm = false
                    }
                ) {
                    Text(if (ar) "مسح نهائي" else "Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(if (ar) "إلغاء" else "Cancel") }
            }
        )
    }
}

@Composable
private fun EmptyDictPlaceholder(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
