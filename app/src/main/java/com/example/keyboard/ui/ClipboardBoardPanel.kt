package com.example.keyboard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.ClipboardClipEntity
import com.example.keyboard.model.KeyboardThemeSpec

private enum class ClipboardFilter {
    ALL,
    PINNED,
    RECENT
}

@Composable
fun ClipboardBoardPanel(
    theme: KeyboardThemeSpec,
    clips: List<ClipboardClipEntity>,
    onPasteClip: (ClipboardClipEntity) -> Unit,
    onCopyField: () -> Unit,
    onTogglePin: (ClipboardClipEntity) -> Unit,
    onDeleteClip: (ClipboardClipEntity) -> Unit,
    onClearUnpinned: () -> Unit,
    onReturnToKeys: () -> Unit
) {
    var filter by remember { mutableStateOf(ClipboardFilter.ALL) }

    val pinnedCount = remember(clips) { clips.count { it.isPinned } }
    val recentCount = clips.size - pinnedCount

    val displayedClips = remember(clips, filter) {
        when (filter) {
            ClipboardFilter.ALL -> clips
            ClipboardFilter.PINNED -> clips.filter { it.isPinned }
            ClipboardFilter.RECENT -> clips.filter { !it.isPinned }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(256.dp)
            .background(theme.background)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header: Title + Copy Field + Clear History + ABC
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Clipboard",
                    color = theme.keyText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                if (pinnedCount > 0) {
                    Surface(
                        color = theme.accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "$pinnedCount pinned",
                            color = theme.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = theme.accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, theme.accent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onCopyField() }
                        .testTag("clipboard_copy_field")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy text from box",
                            tint = theme.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Copy",
                            color = theme.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (recentCount > 0) {
                    Surface(
                        color = theme.keySpecialBackground,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onClearUnpinned() }
                            .testTag("clipboard_clear_recent")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = "Clear unpinned history",
                                tint = theme.keySubText,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Clear",
                                color = theme.keySubText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Surface(
                    color = theme.keySpecialBackground,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onReturnToKeys() }
                ) {
                    Text(
                        text = "ABC",
                        color = theme.keyText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Filter Pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClipboardFilterChip(
                label = "All (${clips.size})",
                selected = filter == ClipboardFilter.ALL,
                theme = theme,
                tag = "clipboard_filter_all",
                onClick = { filter = ClipboardFilter.ALL }
            )
            ClipboardFilterChip(
                label = "Pinned ($pinnedCount)",
                selected = filter == ClipboardFilter.PINNED,
                theme = theme,
                tag = "clipboard_filter_pinned",
                onClick = { filter = ClipboardFilter.PINNED }
            )
            ClipboardFilterChip(
                label = "Recent ($recentCount)",
                selected = filter == ClipboardFilter.RECENT,
                theme = theme,
                tag = "clipboard_filter_recent",
                onClick = { filter = ClipboardFilter.RECENT }
            )
        }

        if (displayedClips.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentPaste,
                        contentDescription = null,
                        tint = theme.keySubText,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = when (filter) {
                            ClipboardFilter.PINNED -> "No pinned clips yet — tap the pin icon on any clip to keep it long-term."
                            ClipboardFilter.RECENT -> "No unpinned recent clips."
                            ClipboardFilter.ALL -> "Clipboard is empty — copy text or tap Copy above."
                        },
                        color = theme.keySubText,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 2.dp)
            ) {
                items(displayedClips, key = { it.id }) { clip ->
                    Surface(
                        color = if (clip.isPinned) theme.accent.copy(alpha = 0.12f) else theme.keyBackground,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (clip.isPinned) 1.2.dp else 0.8.dp,
                            color = if (clip.isPinned) theme.accent.copy(alpha = 0.65f) else theme.keyBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPasteClip(clip) }
                            .testTag("clipboard_item_${clip.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = clip.text,
                                    color = theme.keyText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (clip.isPinned) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Pinned · Tap to paste",
                                        color = theme.accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(Modifier.width(6.dp))

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (clip.isPinned) theme.accent.copy(alpha = 0.2f)
                                        else theme.keySpecialBackground
                                    )
                                    .clickable { onTogglePin(clip) }
                                    .testTag("clipboard_pin_${clip.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (clip.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (clip.isPinned) "Unpin clip" else "Pin clip",
                                    tint = if (clip.isPinned) theme.accent else theme.keySubText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Spacer(Modifier.width(4.dp))

                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(theme.keySpecialBackground)
                                    .clickable { onDeleteClip(clip) }
                                    .testTag("clipboard_delete_${clip.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete clip",
                                    tint = theme.keySubText,
                                    modifier = Modifier.size(16.dp)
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
private fun ClipboardFilterChip(
    label: String,
    selected: Boolean,
    theme: KeyboardThemeSpec,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) theme.accent else theme.keySpecialBackground,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .testTag(tag)
    ) {
        Text(
            text = label,
            color = if (selected) theme.onAccent else theme.keySubText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
