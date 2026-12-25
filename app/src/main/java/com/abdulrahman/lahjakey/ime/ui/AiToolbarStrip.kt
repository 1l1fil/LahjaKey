package com.abdulrahman.lahjakey.ime.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.ResultSource
import com.abdulrahman.lahjakey.ime.ImeUiState
import com.abdulrahman.lahjakey.ime.KeyboardOverlayPanel
import com.abdulrahman.lahjakey.ime.suggestion.SuggestionItem
import com.abdulrahman.lahjakey.ui.theme.IbmPlexSansArabic
import com.abdulrahman.lahjakey.ui.theme.KeyboardPalette

/**
 * Clean Gboard-style 46dp top toolbar with fixed height so key row coordinates NEVER shift:
 *   LEFT   -> Microphone (Voice Input)
 *   CENTER -> 3-slot suggestions separated by vertical dividers (or clipboard pill / inline AI status)
 *   RIGHT  -> 4-squares Features Hub icon (⊞)
 */
@Composable
fun AiToolbarStrip(
    state: ImeUiState,
    prefs: UserPreferences,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    onToggleFeaturesHub: () -> Unit,
    onSelectDialect: (ArabicDialect) -> Unit,
    onApplyTypingSuggestion: (SuggestionItem) -> Unit,
    onApplyShortcutSuggestion: () -> Unit,
    onPasteQuickClipboard: () -> Unit = {},
    onDismissQuickClipboard: () -> Unit = {},
    onApplySmartEmoji: (String) -> Unit = {},
    onCompleteSentence: () -> Unit = {},
    onUndoAi: () -> Unit,
    onCancelAi: () -> Unit,
    onAcceptPreview: () -> Unit,
    onRegeneratePreview: () -> Unit,
    onRevertPreview: () -> Unit,
    onRetryApi: () -> Unit,
    onInsertQuickReply: (String) -> Unit,
    onClearQuickReplies: () -> Unit,
    onUndoWordDelete: () -> Unit,
    onDismissStatus: () -> Unit,
    onVoiceInput: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.toolbarBackground)
    ) {
        // Optional quick-convert dialect bar ABOVE toolbar (OFF by default to stay clean)
        if (prefs.showQuickDialectBar && !state.isSensitiveField) {
            val pinnedDialects = remember(prefs.pinnedDialectIds) {
                prefs.pinnedDialectIds.map { ArabicDialect.fromId(it) }
            }
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(items = pinnedDialects, key = { it.id }) { dialect ->
                    val selected = dialect.id == prefs.selectedDialectId
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) palette.chipSelected else palette.chipSurface)
                            .clickable { onSelectDialect(dialect) }
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabicUi) dialect.shortBadge else dialect.englishName,
                            color = if (selected) palette.chipSelectedText else palette.keyText,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = IbmPlexSansArabic,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Fixed 46dp Gboard-style top bar — physical LEFT: Mic | CENTER: 3-slot bar | RIGHT: ⊞ Hub
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Physical LEFT: Microphone icon
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (state.isVoiceListening) palette.accentSoft else Color.Transparent)
                        .clickable(onClick = onVoiceInput),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Voice Input",
                        tint = if (state.isVoiceListening) palette.accent else palette.keyText,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // CENTER (flex width): strictly 46dp-tall slot so keys NEVER jump!
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        state.isSensitiveField -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                                Text(
                                    text = if (isArabicUi) "حقل حساس — محمي" else "Sensitive field — protected",
                                    color = palette.keyHintText,
                                    fontSize = 12.sp,
                                    fontFamily = IbmPlexSansArabic,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        state.isAiLoading -> {
                            InlineShimmerSlot(
                                isArabicUi = isArabicUi,
                                palette = palette,
                                onCancel = onCancelAi
                            )
                        }

                        state.preview != null -> {
                            val preview = state.preview
                            val badge = when (preview.source) {
                                ResultSource.API -> "AI"
                                ResultSource.CACHE -> if (isArabicUi) "كاش" else "Cache"
                                ResultSource.LOCAL_ENGINE, ResultSource.OFFLINE_PHRASEBOOK -> if (isArabicUi) "محلي" else "Local"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.accentSoft)
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(palette.accent, RoundedCornerShape(5.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = badge,
                                        color = palette.onAccent,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = IbmPlexSansArabic
                                    )
                                }
                                Text(
                                    text = preview.transformedText,
                                    color = palette.keyText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = IbmPlexSansArabic,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(onClick = onAcceptPreview)
                                )
                                IconButton(onClick = onRevertPreview, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Close, "Revert", tint = palette.keyHintText, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = onRegeneratePreview, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Refresh, "Regenerate", tint = palette.accent, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = onAcceptPreview, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Check, "Accept", tint = palette.success, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        state.quickReplies.isNotEmpty() -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LazyRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(state.quickReplies, key = { it }) { reply ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.accentSoft)
                                                .clickable { onInsertQuickReply(reply) }
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = reply,
                                                color = palette.keyText,
                                                fontSize = 12.sp,
                                                fontFamily = IbmPlexSansArabic,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = onClearQuickReplies, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Rounded.Close, "Close", tint = palette.keyHintText, modifier = Modifier.size(15.dp))
                                }
                            }
                        }

                        state.statusBanner != null -> {
                            val banner = state.statusBanner
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (banner.isError) palette.dangerContainer else palette.chipSurface)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (banner.badgeLabel != null) {
                                    Box(
                                        modifier = Modifier
                                            .background(palette.accentSoft, RoundedCornerShape(5.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = banner.badgeLabel,
                                            color = palette.accent,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = IbmPlexSansArabic
                                        )
                                    }
                                }
                                Text(
                                    text = banner.message,
                                    color = if (banner.isError) palette.danger else palette.keyText,
                                    fontSize = 11.5.sp,
                                    fontFamily = IbmPlexSansArabic,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (banner.showRetryApi) {
                                    Text(
                                        text = if (isArabicUi) "API" else "Retry",
                                        color = palette.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = IbmPlexSansArabic,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .clickable(onClick = onRetryApi)
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                                if (banner.showUndoWordDelete) {
                                    Text(
                                        text = if (isArabicUi) "تراجع" else "Undo",
                                        color = palette.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = IbmPlexSansArabic,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .clickable(onClick = onUndoWordDelete)
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                } else if (state.canUndoAi && !banner.isError) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                                        contentDescription = "Undo AI",
                                        tint = palette.accent,
                                        modifier = Modifier
                                            .size(17.dp)
                                            .clickable(onClick = onUndoAi)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss",
                                    tint = palette.keyHintText,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable(onClick = onDismissStatus)
                                )
                            }
                        }

                        state.shortcutSuggestion != null -> {
                            val match = state.shortcutSuggestion
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.accentSoft)
                                    .clickable(onClick = onApplyShortcutSuggestion)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "${match.trigger} → ${match.expansion}",
                                    color = palette.keyText,
                                    fontSize = 12.sp,
                                    fontFamily = IbmPlexSansArabic,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        state.isAtWordBoundary && state.clipboardQuickPaste != null -> {
                            val clip = state.clipboardQuickPaste
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.accentSoft.copy(alpha = 0.72f))
                                    .border(0.6.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .clickable(onClick = onPasteQuickClipboard)
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = "Quick Paste",
                                    tint = palette.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = clip.preview,
                                    color = palette.keyText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = IbmPlexSansArabic,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss clip",
                                    tint = palette.keyHintText,
                                    modifier = Modifier
                                        .size(17.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onDismissQuickClipboard)
                                )
                            }
                        }

                        else -> {
                            // Default clean 3-slot suggestion bar + optional smart emoji & ✨ sentence-complete chips
                            val slots = state.typingSuggestions.take(3)
                            val showSmartEmoji = prefs.smartEmojiSuggestionsEnabled && state.smartEmojiSuggestion != null
                            val showSentenceComplete = prefs.smartSentenceCompleteEnabled &&
                                prefs.hasApiKey &&
                                state.wordCountInSentence >= 3
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    slots.forEachIndexed { idx, suggestion ->
                                        if (idx > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .height(18.dp)
                                                    .background(palette.divider)
                                            )
                                        }
                                        val isPrimary = suggestion.isPrimaryHighlight
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .padding(horizontal = 2.dp, vertical = 5.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isPrimary) palette.accentSoft.copy(alpha = 0.55f)
                                                    else Color.Transparent
                                                )
                                                .clickable { onApplyTypingSuggestion(suggestion) }
                                                .padding(horizontal = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = suggestion.word,
                                                color = if (isPrimary) palette.keyText else palette.keyHintText,
                                                fontSize = if (isPrimary) 13.5.sp else 12.5.sp,
                                                fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Normal,
                                                fontFamily = IbmPlexSansArabic,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                                if (showSmartEmoji) {
                                    val emoji = state.smartEmojiSuggestion ?: ""
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.chipSurface)
                                            .clickable { onApplySmartEmoji(emoji) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = emoji,
                                            fontSize = 19.sp,
                                            fontFamily = FontFamily.Default
                                        )
                                    }
                                }
                                if (showSentenceComplete) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(palette.accentSoft)
                                            .clickable(onClick = onCompleteSentence),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Complete sentence",
                                            tint = palette.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Physical RIGHT: Prominent 4-squares Features Hub icon (⊞)
                val hubActive = state.overlayPanel == KeyboardOverlayPanel.FEATURES_HUB
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (hubActive) palette.accentSoft else Color.Transparent)
                        .clickable(onClick = onToggleFeaturesHub),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = "Features Hub",
                        tint = if (hubActive) palette.accent else palette.keyText,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineShimmerSlot(
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    onCancel: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "toolbar_shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val brush = Brush.linearGradient(
        colors = listOf(palette.chipSurface, palette.accent.copy(alpha = 0.35f), palette.chipSurface),
        start = Offset(-150f + progress * 700f, 0f),
        end = Offset(progress * 700f, 0f)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(brush)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (isArabicUi) "جاري التحويل..." else "Converting...",
            color = palette.keyText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = IbmPlexSansArabic
        )
        Text(
            text = if (isArabicUi) "إلغاء" else "Cancel",
            color = palette.danger,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = IbmPlexSansArabic,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onCancel)
                .padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}
