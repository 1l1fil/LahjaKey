package com.abdulrahman.lahjakey.ime.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Quickreply
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.domain.model.ArabicDialect
import com.abdulrahman.lahjakey.domain.model.ResultSource
import com.abdulrahman.lahjakey.domain.model.SmartActionType
import com.abdulrahman.lahjakey.ime.BeforeAfterPreview
import com.abdulrahman.lahjakey.ime.ImeStatusBanner
import com.abdulrahman.lahjakey.ime.ImeUiState
import com.abdulrahman.lahjakey.ime.KeyboardOverlayPanel
import com.abdulrahman.lahjakey.ui.theme.IbmPlexSansArabic
import com.abdulrahman.lahjakey.ui.theme.KeyboardPalette

@Composable
fun AiToolbarStrip(
    state: ImeUiState,
    prefs: UserPreferences,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    onToggleOverlay: (KeyboardOverlayPanel) -> Unit,
    onSelectDialect: (ArabicDialect) -> Unit,
    onTriggerAction: (SmartActionType) -> Unit,
    onTriggerQuickReplies: () -> Unit,
    onToggleDiacritics: () -> Unit,
    onUndoAi: () -> Unit,
    onCancelAi: () -> Unit,
    onAcceptPreview: () -> Unit,
    onRegeneratePreview: () -> Unit,
    onRevertPreview: () -> Unit,
    onInsertQuickReply: (String) -> Unit,
    onClearQuickReplies: () -> Unit,
    onApplyShortcutSuggestion: () -> Unit,
    onUndoWordDelete: () -> Unit,
    onDismissStatus: () -> Unit,
    onVoiceInput: () -> Unit,
    onCycleOneHanded: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.toolbarBackground)
            .padding(top = 4.dp, bottom = 3.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Row A: Everyday utility icons + AI smart actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ToolbarIconChip(
                icon = Icons.Rounded.EmojiEmotions,
                active = state.overlayPanel == KeyboardOverlayPanel.EMOJI,
                palette = palette,
                contentDesc = "Emoji",
                onClick = { onToggleOverlay(KeyboardOverlayPanel.EMOJI) }
            )
            if (!state.isSensitiveField) {
                ToolbarIconChip(
                    icon = Icons.Rounded.ContentPaste,
                    active = state.overlayPanel == KeyboardOverlayPanel.CLIPBOARD,
                    palette = palette,
                    contentDesc = "Clipboard",
                    onClick = { onToggleOverlay(KeyboardOverlayPanel.CLIPBOARD) }
                )
            }
            ToolbarIconChip(
                icon = Icons.Rounded.Bolt,
                active = state.overlayPanel == KeyboardOverlayPanel.SHORTCUTS,
                palette = palette,
                contentDesc = "Shortcuts",
                onClick = { onToggleOverlay(KeyboardOverlayPanel.SHORTCUTS) }
            )
            ToolbarIconChip(
                icon = Icons.Rounded.Mic,
                active = state.isVoiceListening,
                palette = palette,
                contentDesc = "Voice",
                onClick = onVoiceInput
            )
            ToolbarIconChip(
                icon = Icons.Rounded.PanTool,
                active = false,
                palette = palette,
                contentDesc = "One-Handed",
                onClick = onCycleOneHanded
            )
            ToolbarIconChip(
                icon = Icons.Rounded.Settings,
                active = false,
                palette = palette,
                contentDesc = "Settings",
                onClick = onOpenSettings
            )

            if (!state.isSensitiveField) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(18.dp)
                        .background(palette.divider)
                )

                ToolbarTextAction(
                    icon = Icons.Rounded.AutoAwesome,
                    label = if (isArabicUi) "حوّل" else "Convert",
                    highlighted = true,
                    palette = palette,
                    onClick = { onTriggerAction(SmartActionType.CONVERT_DIALECT) }
                )
                if (state.canUndoAi) {
                    ToolbarTextAction(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        label = if (isArabicUi) "رجوع للأصلي" else "Original",
                        highlighted = false,
                        palette = palette,
                        onClick = onUndoAi
                    )
                }
                ToolbarTextAction(
                    icon = Icons.Rounded.Spellcheck,
                    label = if (isArabicUi) "تدقيق" else "Fix",
                    highlighted = false,
                    palette = palette,
                    onClick = { onTriggerAction(SmartActionType.FIX_SPELLING_GRAMMAR) }
                )
                ToolbarTextAction(
                    icon = Icons.Rounded.Translate,
                    label = if (isArabicUi) "عربيزي" else "Arabizi",
                    highlighted = false,
                    palette = palette,
                    onClick = { onTriggerAction(SmartActionType.ARABIZI_TO_ARABIC) }
                )
                ToolbarTextAction(
                    icon = Icons.Rounded.Translate,
                    label = if (isArabicUi) "AR↔EN" else "AR↔EN",
                    highlighted = false,
                    palette = palette,
                    onClick = { onTriggerAction(SmartActionType.TRANSLATE_AR_EN) }
                )
                ToolbarTogglePill(
                    label = if (isArabicUi) "تشكيل" else "Tashkeel",
                    active = prefs.autoDiacritics,
                    palette = palette,
                    onClick = onToggleDiacritics
                )
                ToolbarTextAction(
                    icon = Icons.Rounded.Quickreply,
                    label = if (isArabicUi) "رد ذكي" else "Reply",
                    highlighted = false,
                    palette = palette,
                    onClick = onTriggerQuickReplies
                )
            }
        }

        // Sensitive field privacy shield OR Row B (Pinned dialects + Tone chip)
        if (state.isSensitiveField) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .background(palette.accentSoft.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isArabicUi) {
                        "حقل حساس — تم إيقاف الذكاء والحافظة والحفظ مؤقتاً لحماية خصوصيتك"
                    } else {
                        "Sensitive field — AI, clipboard capture & caching paused"
                    },
                    color = palette.keyText,
                    fontSize = 11.sp,
                    fontFamily = IbmPlexSansArabic,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            val pinnedDialects = remember(prefs.pinnedDialectIds) {
                prefs.pinnedDialectIds.map { ArabicDialect.fromId(it) }
            }
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp),
                contentPadding = PaddingValues(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "tone_chip") {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.accentSoft)
                            .border(0.6.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .clickable { onToggleOverlay(KeyboardOverlayPanel.TONE_PICKER) }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isArabicUi) prefs.selectedTone.arabicName else prefs.selectedTone.englishName,
                            color = palette.keyText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = IbmPlexSansArabic
                        )
                    }
                }

                items(items = pinnedDialects, key = { it.id }) { dialect ->
                    val selected = dialect.id == prefs.selectedDialectId
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) palette.chipSelected else palette.chipSurface)
                            .border(
                                0.6.dp,
                                if (selected) palette.chipSelected else palette.keyBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectDialect(dialect) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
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

                item(key = "all_dialects") {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.chipSurface)
                            .border(0.6.dp, palette.keyBorder, RoundedCornerShape(14.dp))
                            .clickable { onToggleOverlay(KeyboardOverlayPanel.DIALECT_PICKER) }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabicUi) "كل اللهجات (15) ▾" else "All 15 ▾",
                            color = palette.keyHintText,
                            fontSize = 11.sp,
                            fontFamily = IbmPlexSansArabic
                        )
                    }
                }
            }
        }

        // Shortcut expansion suggestion chip
        AnimatedVisibility(visible = state.shortcutSuggestion != null && !state.isAiLoading) {
            state.shortcutSuggestion?.let { match ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 1.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accentSoft)
                        .clickable { onApplyShortcutSuggestion() }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Bolt, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${match.trigger} → ${match.expansion}",
                        color = palette.keyText,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontFamily = IbmPlexSansArabic
                    )
                }
            }
        }

        // Shimmer loading indicator with instant cancel
        AnimatedVisibility(visible = state.isAiLoading) {
            ShimmerLoadingBar(
                isArabicUi = isArabicUi,
                palette = palette,
                onCancel = onCancelAi
            )
        }

        // Before/After preview strip
        AnimatedVisibility(visible = state.preview != null) {
            state.preview?.let { preview ->
                PreviewStrip(
                    preview = preview,
                    isArabicUi = isArabicUi,
                    palette = palette,
                    onAccept = onAcceptPreview,
                    onRegenerate = onRegeneratePreview,
                    onRevert = onRevertPreview
                )
            }
        }

        // Quick Replies 3-chip bar
        AnimatedVisibility(visible = state.quickReplies.isNotEmpty()) {
            QuickRepliesBar(
                replies = state.quickReplies,
                palette = palette,
                onPick = onInsertQuickReply,
                onClose = onClearQuickReplies
            )
        }

        // Inline status / error / word-delete undo chip
        AnimatedVisibility(visible = state.statusBanner != null) {
            state.statusBanner?.let { banner ->
                StatusBannerStrip(
                    banner = banner,
                    isArabicUi = isArabicUi,
                    palette = palette,
                    onUndoWordDelete = onUndoWordDelete,
                    onDismiss = onDismissStatus
                )
            }
        }
    }
}

@Composable
private fun ToolbarIconChip(
    icon: ImageVector,
    active: Boolean,
    palette: KeyboardPalette,
    contentDesc: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) palette.accentSoft else palette.chipSurface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (active) palette.accent else palette.keyHintText,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ToolbarTextAction(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    palette: KeyboardPalette,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlighted) palette.accent else palette.chipSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) palette.onAccent else palette.accent,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = if (highlighted) palette.onAccent else palette.keyText,
            fontSize = 11.5.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            fontFamily = IbmPlexSansArabic,
            maxLines = 1
        )
    }
}

@Composable
private fun ToolbarTogglePill(
    label: String,
    active: Boolean,
    palette: KeyboardPalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) palette.accentSoft else palette.chipSurface)
            .border(
                0.7.dp,
                if (active) palette.accent else palette.keyBorder,
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) palette.accent else palette.keyHintText,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            fontFamily = IbmPlexSansArabic
        )
    }
}

@Composable
private fun ShimmerLoadingBar(
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    onCancel: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "ai_shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            palette.chipSurface,
            palette.accent.copy(alpha = 0.35f),
            palette.chipSurface
        ),
        start = Offset(x = -200f + progress * 900f, y = 0f),
        end = Offset(x = progress * 900f, y = 0f)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(shimmerBrush)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (isArabicUi) "جارٍ الصياغة بالذكاء الاصطناعي..." else "Rewriting with AI...",
            color = palette.keyText,
            fontSize = 11.5.sp,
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
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun PreviewStrip(
    preview: BeforeAfterPreview,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    onAccept: () -> Unit,
    onRegenerate: () -> Unit,
    onRevert: () -> Unit
) {
    val badge = when (preview.source) {
        ResultSource.CACHE -> if (isArabicUi) "محلي • 0ms" else "Cache • 0ms"
        ResultSource.OFFLINE_PHRASEBOOK -> if (isArabicUi) "قاموس محلي" else "Offline"
        ResultSource.API -> "${preview.latencyMs}ms"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.keySurface)
            .border(0.8.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = preview.transformedText,
            color = palette.keyText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = IbmPlexSansArabic,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${if (isArabicUi) preview.dialect.arabicName else preview.dialect.englishName} • $badge",
                color = palette.keyHintText,
                fontSize = 10.sp,
                fontFamily = IbmPlexSansArabic
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PreviewButton(
                    icon = Icons.Rounded.Close,
                    label = if (isArabicUi) "تراجع" else "Revert",
                    bg = palette.chipSurface,
                    fg = palette.keyText,
                    onClick = onRevert
                )
                PreviewButton(
                    icon = Icons.Rounded.Refresh,
                    label = if (isArabicUi) "بديل" else "Retry",
                    bg = palette.accentSoft,
                    fg = palette.accent,
                    onClick = onRegenerate
                )
                PreviewButton(
                    icon = Icons.Rounded.Check,
                    label = if (isArabicUi) "اعتماد" else "Accept",
                    bg = palette.accent,
                    fg = palette.onAccent,
                    onClick = onAccept
                )
            }
        }
    }
}

@Composable
private fun PreviewButton(
    icon: ImageVector,
    label: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(13.dp))
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = IbmPlexSansArabic
        )
    }
}

@Composable
private fun QuickRepliesBar(
    replies: List<String>,
    palette: KeyboardPalette,
    onPick: (String) -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(items = replies, key = { it }) { reply ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accentSoft)
                        .border(0.6.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .clickable { onPick(reply) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = reply,
                        color = palette.keyText,
                        fontSize = 12.sp,
                        fontFamily = IbmPlexSansArabic,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        IconButton(onClick = onClose, modifier = Modifier.size(26.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.keyHintText, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun StatusBannerStrip(
    banner: ImeStatusBanner,
    isArabicUi: Boolean,
    palette: KeyboardPalette,
    onUndoWordDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (banner.isError) palette.dangerContainer else palette.chipSurface)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = banner.message,
            color = if (banner.isError) palette.danger else palette.keyText,
            fontSize = 11.sp,
            fontFamily = IbmPlexSansArabic,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (banner.showUndoWordDelete) {
                Text(
                    text = if (isArabicUi) "تراجع" else "Undo",
                    color = palette.accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = IbmPlexSansArabic,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onUndoWordDelete)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss",
                tint = palette.keyHintText,
                modifier = Modifier
                    .size(16.dp)
                    .clickable(onClick = onDismiss)
            )
        }
    }
}
