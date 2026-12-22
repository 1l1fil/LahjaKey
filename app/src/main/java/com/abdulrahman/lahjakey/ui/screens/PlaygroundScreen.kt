package com.abdulrahman.lahjakey.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import android.content.ClipData
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abdulrahman.lahjakey.AppContainer
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.ConversionResult
import com.abdulrahman.lahjakey.domain.model.ResultSource
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.domain.model.ToneModifier
import com.abdulrahman.lahjakey.ui.localization.LocalAppStrings
import com.abdulrahman.lahjakey.ui.theme.LocalKeyboardPalette
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

private data class ChatBubbleResult(
    val sourceText: String,
    val outputText: String,
    val dialect: ArabicDialect,
    val tone: ToneModifier,
    val source: ResultSource,
    val latencyMs: Long
)

@Composable
fun PlaygroundScreen(
    container: AppContainer,
    prefs: UserPreferences
) {
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val palette = LocalKeyboardPalette.current
    val clipboard = LocalClipboard.current
    val ar = strings.isArabic

    var inputText by remember { mutableStateOf("كيف حالك؟ أنا مشغول الآن، سأتصل بك لاحقاً") }
    var primaryDialect by remember(prefs.selectedDialectId) { mutableStateOf(prefs.selectedDialect) }
    var compareMode by remember { mutableStateOf(false) }
    var secondaryDialect by remember { mutableStateOf(ArabicDialect.EGYPTIAN) }
    var selectedTone by remember(prefs.selectedToneId) { mutableStateOf(prefs.selectedTone) }
    var autoDiacritics by remember(prefs.autoDiacritics) { mutableStateOf(prefs.autoDiacritics) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var primaryResult by remember { mutableStateOf<ChatBubbleResult?>(null) }
    var secondaryResult by remember { mutableStateOf<ChatBubbleResult?>(null) }
    var savedNotice by remember { mutableStateOf(false) }

    fun runAction(action: SmartActionType) {
        if (inputText.isBlank()) return
        scope.launch {
            isLoading = true
            errorMsg = null
            savedNotice = false

            if (compareMode && action == SmartActionType.CONVERT_DIALECT) {
                val firstDeferred = async {
                    container.conversionRepository.transform(inputText, action, primaryDialect, selectedTone, autoDiacritics)
                }
                val secondDeferred = async {
                    container.conversionRepository.transform(inputText, action, secondaryDialect, selectedTone, autoDiacritics)
                }
                val r1 = firstDeferred.await()
                val r2 = secondDeferred.await()

                when (r1) {
                    is ConversionResult.Success -> primaryResult = ChatBubbleResult(
                        inputText, r1.text, primaryDialect, selectedTone, r1.source, r1.latencyMs
                    )
                    is ConversionResult.Error -> errorMsg = if (ar) r1.arabicMessage else r1.englishMessage
                    else -> {}
                }
                when (r2) {
                    is ConversionResult.Success -> secondaryResult = ChatBubbleResult(
                        inputText, r2.text, secondaryDialect, selectedTone, r2.source, r2.latencyMs
                    )
                    is ConversionResult.Error -> if (errorMsg == null) {
                        errorMsg = if (ar) r2.arabicMessage else r2.englishMessage
                    }
                    else -> {}
                }
            } else {
                secondaryResult = null
                when (val res = container.conversionRepository.transform(inputText, action, primaryDialect, selectedTone, autoDiacritics)) {
                    is ConversionResult.Success -> {
                        primaryResult = ChatBubbleResult(
                            inputText, res.text, primaryDialect, selectedTone, res.source, res.latencyMs
                        )
                    }
                    is ConversionResult.Error -> {
                        errorMsg = if (ar) res.arabicMessage else res.englishMessage
                    }
                    else -> {}
                }
            }
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (ar) "مختبر اللهجات المباشر" else "Live Dialect Playground",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = if (ar) "جرّب جميع اللهجات العربية الـ 15 ونبرات الأسلوب أو قارن بين لهجتين جنباً إلى جنب."
            else "Test all 15 Arabic dialects, 7 tone modifiers, or compare two dialects side-by-side.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = it },
            label = { Text(if (ar) "النص الأصلي" else "Original Text") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = if (ar) "اللهجة المستهدفة" else "Target Dialect",
            style = MaterialTheme.typography.titleSmall
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(ArabicDialect.entries, key = { it.id }) { dialect ->
                FilterChip(
                    selected = primaryDialect == dialect,
                    onClick = { primaryDialect = dialect },
                    label = { Text(if (ar) dialect.arabicName else dialect.englishName) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Rounded.CompareArrows, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Text(
                    text = if (ar) "مقارنة لهجتين معاً" else "Side-by-side compare",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Switch(checked = compareMode, onCheckedChange = { compareMode = it })
        }

        if (compareMode) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ArabicDialect.entries, key = { "cmp_${it.id}" }) { dialect ->
                    FilterChip(
                        selected = secondaryDialect == dialect,
                        onClick = { secondaryDialect = dialect },
                        label = { Text(if (ar) dialect.arabicName else dialect.englishName) }
                    )
                }
            }
        }

        Text(
            text = if (ar) "نبرة الأسلوب" else "Tone / Register",
            style = MaterialTheme.typography.titleSmall
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ToneModifier.entries, key = { it.id }) { tone ->
                FilterChip(
                    selected = selectedTone == tone,
                    onClick = { selectedTone = tone },
                    label = { Text(if (ar) tone.arabicName else tone.englishName) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(if (ar) "تشكيل تلقائي" else "Auto Diacritics", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = autoDiacritics, onCheckedChange = { autoDiacritics = it })
        }

        Button(
            onClick = { runAction(SmartActionType.CONVERT_DIALECT) },
            enabled = !isLoading && inputText.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (ar) "جارٍ التحويل..." else "Converting...")
            } else {
                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (ar) "تحويل الآن" else "Convert Now")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { runAction(SmartActionType.FIX_SPELLING_GRAMMAR) },
                enabled = !isLoading,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Spellcheck, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (ar) "تدقيق" else "Fix", maxLines = 1)
            }
            OutlinedButton(
                onClick = { runAction(SmartActionType.ARABIZI_TO_ARABIC) },
                enabled = !isLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (ar) "عربيزي" else "Arabizi", maxLines = 1)
            }
            OutlinedButton(
                onClick = { runAction(SmartActionType.TRANSLATE_AR_EN) },
                enabled = !isLoading,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("AR↔EN", maxLines = 1)
            }
        }

        errorMsg?.let { err ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.dangerContainer)
                    .padding(12.dp)
            ) {
                Text(text = err, color = palette.danger, style = MaterialTheme.typography.bodySmall)
            }
        }

        primaryResult?.let { res ->
            ResultBubbleCard(
                result = res,
                isArabicUi = ar,
                onCopy = {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("LahjaKey", res.outputText)))
                    }
                },
                onSaveFavorite = {
                    scope.launch {
                        container.conversionRepository.saveFavorite(
                            sourceText = res.sourceText,
                            convertedText = res.outputText,
                            dialect = res.dialect,
                            tone = res.tone,
                            autoDiacritics = autoDiacritics
                        )
                        savedNotice = true
                    }
                }
            )
        }

        secondaryResult?.let { res ->
            ResultBubbleCard(
                result = res,
                isArabicUi = ar,
                onCopy = {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("LahjaKey", res.outputText)))
                    }
                },
                onSaveFavorite = {
                    scope.launch {
                        container.conversionRepository.saveFavorite(
                            sourceText = res.sourceText,
                            convertedText = res.outputText,
                            dialect = res.dialect,
                            tone = res.tone,
                            autoDiacritics = autoDiacritics
                        )
                        savedNotice = true
                    }
                }
            )
        }

        if (savedNotice) {
            Text(
                text = if (ar) "✓ تم الحفظ في العبارات المفضلة" else "✓ Saved to Favorites",
                color = palette.success,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ResultBubbleCard(
    result: ChatBubbleResult,
    isArabicUi: Boolean,
    onCopy: () -> Unit,
    onSaveFavorite: () -> Unit
) {
    val palette = LocalKeyboardPalette.current
    val sourceLabel = when (result.source) {
        ResultSource.API -> "${result.latencyMs}ms • AI"
        ResultSource.CACHE -> if (isArabicUi) "كاش محلي 0ms" else "Cache 0ms"
        ResultSource.LOCAL_ENGINE -> if (isArabicUi) "محلي 0ms" else "Local 0ms"
        ResultSource.OFFLINE_PHRASEBOOK -> if (isArabicUi) "قاموس أوفلاين" else "Offline Phrasebook"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = palette.accentSoft),
        modifier = Modifier
            .fillMaxWidth()
            .border(0.8.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${if (isArabicUi) result.dialect.arabicName else result.dialect.englishName} • ${if (isArabicUi) result.tone.arabicName else result.tone.englishName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
                Text(
                    text = sourceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = result.outputText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onSaveFavorite) {
                    Icon(Icons.Rounded.Favorite, contentDescription = "Save", tint = palette.accent)
                }
                IconButton(onClick = onCopy) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
