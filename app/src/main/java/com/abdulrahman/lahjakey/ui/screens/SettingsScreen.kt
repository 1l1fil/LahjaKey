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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.abdulrahman.lahjakey.AppContainer
import com.abdulrahman.lahjakey.BuildConfig
import com.abdulrahman.lahjakey.data.preferences.AppLanguage
import com.abdulrahman.lahjakey.data.preferences.ConversionMode
import com.abdulrahman.lahjakey.data.preferences.SpacebarSwipeMode
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.domain.model.ConnectionTestResult
import com.abdulrahman.lahjakey.domain.model.ModelPreset
import com.abdulrahman.lahjakey.domain.model.ThinkingLevel
import com.abdulrahman.lahjakey.ui.localization.LocalAppStrings
import com.abdulrahman.lahjakey.ui.theme.LocalKeyboardPalette
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    container: AppContainer,
    prefs: UserPreferences,
    onOpenOnboarding: () -> Unit,
    onOpenPersonalDictionary: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val palette = LocalKeyboardPalette.current
    val clipboard = LocalClipboard.current
    val ar = strings.isArabic

    val learnedWords by container.database.learnedWordDao().observeConfirmed()
        .collectAsState(initial = emptyList())
    val learnedCorrections by container.database.learnedCorrectionDao().observeAll()
        .collectAsState(initial = emptyList())

    var apiKeyInput by remember { mutableStateOf("") }
    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<ConnectionTestResult?>(null) }

    var customModelInput by remember(prefs.customModelId) { mutableStateOf(prefs.customModelId) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportedJson by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonInput by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (ar) "الإعدادات والخصوصية" else "Settings & Privacy",
            style = MaterialTheme.typography.headlineSmall
        )

        // Smart typing, Personal Dictionary & Spacebar Swipe (v2.1)
        SettingsSectionCard(
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            title = if (ar) "الكتابة الذكية والقاموس وسحب المسافة" else "Smart Typing, Dictionary & Spacebar"
        ) {
            Button(
                onClick = onOpenPersonalDictionary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (ar) "قاموسي الشخصي والتصحيحات (${learnedWords.size} كلمة • ${learnedCorrections.size} تصحيح)"
                    else "My Dictionary & Corrections (${learnedWords.size} words • ${learnedCorrections.size} fixes)"
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (ar) "التصحيح التلقائي عند المسافة" else "Auto-correct on Space",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (ar) "مطفأ افتراضياً (التصحيح بالضغط على الاقتراح فقط). عند التفعيل يمكنك التراجع بضغطة حذف واحدة."
                        else "OFF by default (tap-to-correct only). When ON, single Backspace reverts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = prefs.autoCorrectOnSpace,
                    onCheckedChange = { scope.launch { container.preferencesRepository.setAutoCorrectOnSpace(it) } }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (ar) "اقتراح الإيموجيات الذكية حسب السياق" else "Smart Contextual Emoji Suggestions",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (ar) "يقترح إيموجيات مطابقة لكلامك أو مشاعرك محلياً بدون إنترنت (بدون حذف النص)."
                        else "Suggests matching emojis offline across all 9 categories without erasing text.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = prefs.smartEmojiSuggestionsEnabled,
                    onCheckedChange = { scope.launch { container.preferencesRepository.setSmartEmojiSuggestionsEnabled(it) } }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (ar) "زر ✨ لإكمال الجملة بالذكاء الاصطناعي" else "✨ AI Sentence Complete Chip",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (ar) "يظهر فقط بعد 3 كلمات وعند وجود مفتاح Gemini API."
                        else "Shown only after 3+ words when a Gemini API key is saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = prefs.smartSentenceCompleteEnabled,
                    onCheckedChange = { scope.launch { container.preferencesRepository.setSmartSentenceCompleteEnabled(it) } }
                )
            }
            Text(
                text = if (ar) "سحب شريط المسافة:" else "Spacebar Swipe:",
                style = MaterialTheme.typography.labelMedium
            )
            SpacebarSwipeMode.entries.forEach { mode ->
                FilterChip(
                    selected = prefs.spacebarSwipeMode == mode,
                    onClick = { scope.launch { container.preferencesRepository.setSpacebarSwipeMode(mode) } },
                    label = { Text(if (ar) mode.arabicLabel else mode.englishLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Encrypted API key section
        SettingsSectionCard(
            icon = Icons.Rounded.Key,
            title = if (ar) "مفتاح Gemini API (تشفير Android Keystore)" else "Gemini API Key (Keystore Encrypted)"
        ) {
            Text(
                text = if (prefs.hasApiKey) {
                    if (ar) "✓ يوجد مفتاح محفوظ ومشفّر بتقنية AES-GCM." else "✓ An AES-GCM encrypted key is stored locally."
                } else {
                    if (ar) "لم يتم حفظ مفتاح بعد. يعمل القاموس المحلي فقط حالياً." else "No API key saved yet. Offline phrasebook only."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (prefs.hasApiKey) palette.success else MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text(if (ar) "إدخال أو تحديث المفتاح" else "Enter or Update API Key") },
                placeholder = { Text("AIza...") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        scope.launch {
                            isTesting = true
                            testResult = null
                            if (apiKeyInput.isNotBlank()) {
                                container.preferencesRepository.saveApiKey(apiKeyInput)
                                apiKeyInput = ""
                            }
                            testResult = container.conversionRepository.testConnection()
                            isTesting = false
                        }
                    },
                    enabled = !isTesting && (apiKeyInput.isNotBlank() || prefs.hasApiKey),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text(if (ar) "اختبار الاتصال" else "Test Connection")
                    }
                }
                if (prefs.hasApiKey) {
                    OutlinedButton(onClick = {
                        scope.launch {
                            container.preferencesRepository.clearApiKey()
                            testResult = null
                        }
                    }) {
                        Icon(Icons.Rounded.Delete, "Clear", modifier = Modifier.size(18.dp))
                    }
                }
            }
            testResult?.let { res ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (res.success) palette.success.copy(alpha = 0.14f) else palette.dangerContainer)
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (ar) res.arabicMessage else res.englishMessage,
                        color = if (res.success) palette.success else palette.danger,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Hybrid Engine, Unfiltered Mode & Clean Toolbar
        SettingsSectionCard(
            icon = Icons.Rounded.Security,
            title = if (ar) "وضع التحويل والوضع الحر وشريط الأدوات" else "Conversion Mode, Unfiltered Slang & Toolbar"
        ) {
            Text(
                text = if (ar) "وضع المحرك الهجين:" else "Hybrid Engine Mode:",
                style = MaterialTheme.typography.labelMedium
            )
            ConversionMode.entries.forEach { mode ->
                FilterChip(
                    selected = prefs.conversionMode == mode,
                    onClick = { scope.launch { container.preferencesRepository.setConversionMode(mode) } },
                    label = { Text(if (ar) mode.arabicLabel else mode.englishLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (ar) "الوضع الحر للعامية والألفاظ الحساسة (بدون فلترة)"
                        else "Unfiltered Colloquial & Adult Slang Mode",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (ar) "منفصل تماماً عن حماية كلمات المرور وPIN وOTP التي تبقى مفعلة دائماً."
                        else "Completely separate from password/PIN/OTP security protection (always ON).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = prefs.unfilteredSlangMode,
                    onCheckedChange = { scope.launch { container.preferencesRepository.setUnfilteredSlangMode(it) } }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (ar) "إظهار شريط اللهجات السريع فوق الشريط العلوي"
                        else "Show quick-convert dialect bar above toolbar",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (ar) "مطفأ افتراضياً لإبقاء الكيبورد نظيفاً (كل الميزات داخل زر ⊞)."
                        else "OFF by default for a clean toolbar (all tools inside ⊞ Hub).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = prefs.showQuickDialectBar,
                    onCheckedChange = { scope.launch { container.preferencesRepository.setShowQuickDialectBar(it) } }
                )
            }
        }

        // Model Selector
        SettingsSectionCard(
            icon = Icons.Rounded.Memory,
            title = if (ar) "اختيار نموذج Gemini" else "Gemini Model Selector"
        ) {
            ModelPreset.entries.forEach { preset ->
                FilterChip(
                    selected = prefs.modelPreset == preset,
                    onClick = {
                        scope.launch {
                            container.preferencesRepository.setModelConfig(preset, customModelInput, prefs.thinkingLevel)
                        }
                    },
                    label = { Text(if (ar) preset.arabicLabel else preset.englishLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (prefs.modelPreset == ModelPreset.GEMINI_HELIUM) {
                Text(
                    text = if (ar) "مستوى التفكير (Thinking Level):" else "Thinking Level:",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThinkingLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = prefs.thinkingLevel == lvl,
                            onClick = {
                                scope.launch {
                                    container.preferencesRepository.setModelConfig(prefs.modelPreset, customModelInput, lvl)
                                }
                            },
                            label = { Text(if (ar) lvl.arabicLabel else lvl.englishLabel) }
                        )
                    }
                }
            }

            if (prefs.modelPreset == ModelPreset.CUSTOM) {
                OutlinedTextField(
                    value = customModelInput,
                    onValueChange = { customModelInput = it },
                    label = { Text(if (ar) "معرّف النموذج المخصص" else "Custom Model ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = {
                    scope.launch {
                        container.preferencesRepository.setModelConfig(ModelPreset.CUSTOM, customModelInput, prefs.thinkingLevel)
                    }
                }) {
                    Text(if (ar) "اعتماد النموذج" else "Apply Model")
                }
            }
        }

        // App language
        SettingsSectionCard(
            icon = Icons.Rounded.Language,
            title = if (ar) "لغة واجهة التطبيق" else "App UI Language"
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = prefs.appLanguage == AppLanguage.ARABIC,
                    onClick = { scope.launch { container.preferencesRepository.setAppLanguage(AppLanguage.ARABIC) } },
                    label = { Text("العربية (RTL)") }
                )
                FilterChip(
                    selected = prefs.appLanguage == AppLanguage.ENGLISH,
                    onClick = { scope.launch { container.preferencesRepository.setAppLanguage(AppLanguage.ENGLISH) } },
                    label = { Text("English (LTR)") }
                )
            }
        }

        // Local Usage Stats
        SettingsSectionCard(
            icon = Icons.Rounded.Backup,
            title = if (ar) "إحصائيات الاستخدام المحلية والنسخ الاحتياطي" else "Local Usage Stats & Backup"
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatChip(if (ar) "طلبات اليوم" else "Today", prefs.requestsToday.toString())
                StatChip(if (ar) "إصابات الكاش" else "Cache Hits", prefs.cacheHitsTotal.toString())
                StatChip(if (ar) "توكنز تقريبي" else "Est. Tokens", prefs.approxTokensUsed.toString())
            }
            OutlinedButton(
                onClick = { scope.launch { container.preferencesRepository.resetUsageStats() } },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (ar) "تصفير الإحصائيات" else "Reset Usage Stats")
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        scope.launch {
                            exportedJson = container.backupManager.exportToJson()
                            showExportDialog = true
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (ar) "تصدير JSON" else "Export JSON")
                }
                OutlinedButton(
                    onClick = { showImportDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (ar) "استيراد JSON" else "Import JSON")
                }
            }
            backupStatus?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = palette.success)
            }
            OutlinedButton(onClick = onOpenOnboarding, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (ar) "إعادة تشغيل معالج الإعداد" else "Re-run Setup Wizard")
            }
        }

        // Privacy guarantee
        SettingsSectionCard(
            icon = Icons.Rounded.Security,
            title = if (ar) "ضمان الخصوصية" else "Privacy Guarantee"
        ) {
            Text(
                text = if (ar) {
                    "• لا توجد تحليلات مخفية ولا متتبعات طرف ثالث ولا تسجيل لضغطات المفاتيح.\n• تتوقف ميزات الذكاء والحافظة والكاش تلقائياً في حقول كلمات المرور ورموز التحقق OTP.\n• يُشفَّر مفتاح API محلياً عبر Android Keystore ولا يُضمَّن في النسخة الاحتياطية."
                } else {
                    "• Zero hidden analytics, zero third-party trackers, zero keystroke logging.\n• AI toolbar, clipboard capture, and caching automatically pause on password, PIN & OTP fields.\n• Your API key is encrypted with Android Keystore and excluded from JSON backups."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // About Developer Credit
        SettingsSectionCard(
            icon = Icons.Rounded.Info,
            title = if (ar) "حول التطبيق" else "About"
        ) {
            Text(
                text = "${strings.appDisplayName} v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.developerName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = palette.accent
            )
            Text(
                text = strings.developerRole,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = strings.developerEmail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text(if (ar) "نسخة احتياطية JSON (بدون مفتاح API)" else "JSON Backup (No API Key)") },
            text = {
                OutlinedTextField(
                    value = exportedJson,
                    onValueChange = {},
                    readOnly = true,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("LahjaKey Backup", exportedJson)))
                    }
                    backupStatus = if (ar) "تم نسخ النسخة الاحتياطية للحافظة" else "Backup JSON copied to clipboard"
                    showExportDialog = false
                }) {
                    Text(if (ar) "نسخ" else "Copy")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text(if (ar) "إغلاق" else "Close") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(if (ar) "استيراد إعدادات JSON" else "Import Settings JSON") },
            text = {
                OutlinedTextField(
                    value = importJsonInput,
                    onValueChange = { importJsonInput = it },
                    placeholder = { Text("{ \"schemaVersion\": 1, ... }") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val res = container.backupManager.importFromJson(importJsonInput)
                        backupStatus = res.fold(
                            onSuccess = { count ->
                                if (ar) "تم استيراد الإعدادات ($count عنصر)" else "Imported settings ($count items)"
                            },
                            onFailure = {
                                if (ar) "فشل قراءة ملف JSON" else "Invalid JSON backup format"
                            }
                        )
                        showImportDialog = false
                    }
                }) {
                    Text(if (ar) "استيراد" else "Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text(if (ar) "إلغاء" else "Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    val palette = LocalKeyboardPalette.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(0.7.dp, palette.keyBorder, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, null, tint = palette.accent, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    val palette = LocalKeyboardPalette.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.chipSurface)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
