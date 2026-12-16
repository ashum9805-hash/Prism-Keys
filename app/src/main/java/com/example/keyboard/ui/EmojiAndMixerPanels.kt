package com.example.keyboard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.SavedEmojiMixEntity
import com.example.keyboard.emoji.EmojiCatalog
import com.example.keyboard.emoji.EmojiCategory
import com.example.keyboard.emoji.EmojiKitchenRepository
import com.example.keyboard.emoji.EmojiMixerEngine
import com.example.keyboard.model.KeyboardThemeSpec

@Composable
fun EmojiBoardPanel(
    theme: KeyboardThemeSpec,
    recentEmojis: List<String>,
    onEmojiTap: (String) -> Unit,
    onBackspace: () -> Unit,
    onOpenMixer: () -> Unit,
    onReturnToKeys: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<EmojiCategory?>(null) }

    val displayed = remember(searchQuery, selectedCategory) {
        val raw = if (searchQuery.isNotBlank()) {
            EmojiCatalog.search(searchQuery)
        } else if (selectedCategory != null) {
            EmojiCatalog.allEmojis.filter { it.category == selectedCategory }
        } else {
            EmojiCatalog.allEmojis
        }
        raw.distinctBy { it.emoji }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .background(theme.background)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Search + Open Emoji Mixer CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = theme.keyBackground,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, theme.keyBorder),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search emojis",
                        tint = theme.keySubText,
                        modifier = Modifier.size(16.dp)
                    )
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = theme.keyText, fontSize = 13.sp),
                        cursorBrush = SolidColor(theme.accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    "Search ${EmojiCatalog.allEmojis.size} emojis...",
                                    color = theme.keySubText,
                                    fontSize = 12.sp
                                )
                            }
                            inner()
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear search",
                            tint = theme.keySubText,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }

            Surface(
                color = theme.accent,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenMixer() }
                    .testTag("emoji_open_mixer_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Emoji Mixer",
                        tint = theme.onAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Mix",
                        color = theme.onAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Recents Strip
        if (searchQuery.isEmpty() && selectedCategory == null && recentEmojis.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(recentEmojis.take(16)) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.surfaceBar)
                            .clickable { onEmojiTap(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 20.sp)
                    }
                }
            }
        }

        // Emoji Grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 40.dp),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(displayed, key = { it.emoji }) { entry ->
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onEmojiTap(entry.emoji) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = entry.emoji, fontSize = 23.sp)
                }
            }
        }

        // Category Bar + Back to ABC + Backspace
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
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
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                EmojiCategory.entries.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) theme.accent.copy(alpha = 0.25f) else Color.Transparent)
                            .clickable {
                                selectedCategory = if (isSelected) null else cat
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = cat.iconEmoji, fontSize = 16.sp)
                    }
                }
            }

            IconButton(
                onClick = onBackspace,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    tint = theme.keyText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun EmojiMixerBoardPanel(
    theme: KeyboardThemeSpec,
    mixerState: EmojiMixerUiState,
    previewState: EmojiMixPreviewState,
    savedMixes: List<SavedEmojiMixEntity>,
    onUpdateMixer: ((EmojiMixerUiState) -> EmojiMixerUiState) -> Unit,
    onApplySavedMix: (SavedEmojiMixEntity) -> Unit,
    onRandomizeMix: () -> Unit,
    onGenerateAiFusion: () -> Unit,
    onRetryKitchenMix: () -> Unit,
    onSendAsSticker: () -> Unit,
    onSaveMix: () -> Unit,
    onReturnToKeys: () -> Unit
) {
    var mixerSearch by remember { mutableStateOf("") }
    var mixerCategory by remember { mutableStateOf<EmojiCategory?>(null) }

    val allMixEmojis = remember(mixerState.indexReady) {
        val base = EmojiCatalog.mixablePalette
        val extras = EmojiKitchenRepository.getExtraKitchenEmojis()
        if (extras.isEmpty()) base else (base + extras).distinctBy { EmojiMixerEngine.normalizeEmoji(it) }
    }

    val filteredMixEmojis = remember(
        allMixEmojis,
        mixerSearch,
        mixerCategory,
        mixerState.compatiblePartners,
        mixerState.indexReady
    ) {
        val baseList = when {
            mixerSearch.isNotBlank() -> EmojiCatalog.search(mixerSearch).map { it.emoji }
            mixerCategory != null -> EmojiCatalog.allEmojis
                .filter { it.category == mixerCategory }
                .map { it.emoji }
            else -> allMixEmojis
        }.distinct()
        val partners = mixerState.compatiblePartners
        if (mixerState.indexReady && partners.isNotEmpty() && mixerSearch.isBlank() && mixerCategory == null) {
            baseList.sortedByDescending { EmojiMixerEngine.normalizeEmoji(it) in partners }
        } else {
            baseList
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(294.dp)
            .background(theme.background)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Top Fusion Stage: Unique Mixed Emoji Preview + A/B Slots + Send / AI Fuse Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Unique Fused Emoji Preview (Tap directly to send just like Gboard Emoji Kitchen!)
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.surfaceBar)
                    .border(
                        width = if (previewState is EmojiMixPreviewState.Ready) 1.5.dp else 1.dp,
                        color = if (previewState is EmojiMixPreviewState.Ready) theme.accent.copy(alpha = 0.7f) else theme.keyBorder,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable(enabled = previewState is EmojiMixPreviewState.Ready || previewState is EmojiMixPreviewState.NotInKitchen) {
                        if (previewState is EmojiMixPreviewState.Ready) {
                            onSendAsSticker()
                        } else if (previewState is EmojiMixPreviewState.NotInKitchen) {
                            onGenerateAiFusion()
                        }
                    }
                    .testTag("mixer_preview_sticker"),
                contentAlignment = Alignment.Center
            ) {
                when (previewState) {
                    is EmojiMixPreviewState.Loading -> {
                        CircularProgressIndicator(
                            color = theme.accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    is EmojiMixPreviewState.Ready -> {
                        Image(
                            bitmap = previewState.bitmap.asImageBitmap(),
                            contentDescription = "Unique mixed emoji (${mixerState.emojiA} + ${mixerState.emojiB})",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(66.dp)
                                .padding(3.dp)
                        )
                    }

                    is EmojiMixPreviewState.NotInKitchen -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "AI Fuse available",
                                tint = theme.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "AI Fuse",
                                color = theme.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    is EmojiMixPreviewState.Error -> {
                        IconButton(
                            onClick = onRetryKitchenMix,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Retry emoji mix",
                                tint = theme.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Right Studio Controls: Slot Chips + Shuffle + Save + Send / AI Fuse buttons
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    SlotChip(
                        emoji = mixerState.emojiA,
                        label = "1st",
                        selected = mixerState.activeSlot == 0,
                        theme = theme,
                        onClick = { onUpdateMixer { it.copy(activeSlot = 0) } }
                    )
                    Text("+", color = theme.accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    SlotChip(
                        emoji = mixerState.emojiB,
                        label = "2nd",
                        selected = mixerState.activeSlot == 1,
                        theme = theme,
                        onClick = { onUpdateMixer { it.copy(activeSlot = 1) } }
                    )

                    Spacer(Modifier.weight(1f))

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.keyBackground)
                            .clickable { onRandomizeMix() }
                            .testTag("mixer_random_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = "Surprise Emoji Kitchen mix",
                            tint = theme.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.keyBackground)
                            .clickable { onSaveMix() }
                            .testTag("mixer_save_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = "Save mix",
                            tint = theme.keyText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Action Row: Send Unique Sticker + AI Fuse (Gemini Nano Banana)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val ready = previewState is EmojiMixPreviewState.Ready
                    Surface(
                        color = if (ready) theme.accent else theme.surfaceBar,
                        shape = RoundedCornerShape(9.dp),
                        border = if (ready) null else BorderStroke(1.dp, theme.keyBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(enabled = ready) { onSendAsSticker() }
                            .testTag("mixer_send_sticker_button")
                    ) {
                        Text(
                            text = if (ready) "Send Sticker" else "Pick Pair",
                            color = if (ready) theme.onAccent else theme.keySubText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                        )
                    }

                    Surface(
                        color = if (previewState is EmojiMixPreviewState.NotInKitchen) theme.accent else theme.keyBackground,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(
                            1.dp,
                            if (previewState is EmojiMixPreviewState.NotInKitchen) theme.accent else theme.keyBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(enabled = previewState !is EmojiMixPreviewState.Loading) {
                                onGenerateAiFusion()
                            }
                            .testTag("mixer_ai_fuse_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "AI Fuse unique emoji",
                                tint = if (previewState is EmojiMixPreviewState.NotInKitchen) theme.onAccent else theme.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "AI Fuse",
                                color = if (previewState is EmojiMixPreviewState.NotInKitchen) theme.onAccent else theme.keyText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Source / Status Line
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val statusText = when (previewState) {
                is EmojiMixPreviewState.Loading -> previewState.message
                is EmojiMixPreviewState.Ready -> "${previewState.label} • Tap sticker to send"
                is EmojiMixPreviewState.NotInKitchen -> "No Gboard mashup for this pair — tap AI Fuse"
                is EmojiMixPreviewState.Error -> previewState.message
            }
            Text(
                text = statusText,
                color = if (previewState is EmojiMixPreviewState.Error) Color(0xFFF87171) else theme.keySubText,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "ABC",
                color = theme.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onReturnToKeys() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        // Compact Search + Category Pills for browsing 500+ mixable emojis
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = theme.keyBackground,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.8.dp, theme.keyBorder),
                modifier = Modifier.width(125.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search mixable emojis",
                        tint = theme.keySubText,
                        modifier = Modifier.size(13.dp)
                    )
                    BasicTextField(
                        value = mixerSearch,
                        onValueChange = { mixerSearch = it },
                        singleLine = true,
                        textStyle = TextStyle(color = theme.keyText, fontSize = 11.sp),
                        cursorBrush = SolidColor(theme.accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (mixerSearch.isEmpty()) {
                                Text("Filter...", color = theme.keySubText, fontSize = 11.sp)
                            }
                            inner()
                        }
                    )
                    if (mixerSearch.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear filter",
                            tint = theme.keySubText,
                            modifier = Modifier
                                .size(13.dp)
                                .clickable { mixerSearch = "" }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val allSelected = mixerCategory == null
                Surface(
                    color = if (allSelected) theme.accent.copy(alpha = 0.24f) else theme.surfaceBar,
                    shape = RoundedCornerShape(7.dp),
                    border = if (allSelected) BorderStroke(1.dp, theme.accent) else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable { mixerCategory = null }
                ) {
                    Text(
                        text = if (mixerState.compatiblePartners.isNotEmpty()) "Matches" else "All",
                        color = theme.keyText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }

                EmojiCategory.entries.forEach { cat ->
                    val isSelected = mixerCategory == cat
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (isSelected) theme.accent.copy(alpha = 0.25f) else theme.surfaceBar)
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) theme.accent else Color.Transparent,
                                shape = RoundedCornerShape(7.dp)
                            )
                            .clickable {
                                mixerCategory = if (isSelected) null else cat
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = cat.iconEmoji, fontSize = 13.sp)
                    }
                }
            }
        }

        // Saved Favorites Strip
        if (savedMixes.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Text(
                        text = "Saved:",
                        color = theme.keySubText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(savedMixes.take(10)) { saved ->
                    Surface(
                        color = theme.surfaceBar,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.8.dp, theme.keyBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onApplySavedMix(saved) }
                    ) {
                        Text(
                            text = "${saved.emojiA}+${saved.emojiB}",
                            fontSize = 12.sp,
                            color = theme.keyText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Smart Partner Emoji Picker Grid (sorts and highlights valid Emoji Kitchen partners!)
        val partners = mixerState.compatiblePartners
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 38.dp),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(filteredMixEmojis, key = { it }) { emoji ->
                val norm = EmojiMixerEngine.normalizeEmoji(emoji)
                val isSelectedInActiveSlot = (mixerState.activeSlot == 0 && mixerState.emojiA == emoji) ||
                    (mixerState.activeSlot == 1 && mixerState.emojiB == emoji)
                val isKitchenMatch = !mixerState.indexReady || partners.isEmpty() || norm in partners

                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelectedInActiveSlot) theme.accent.copy(alpha = 0.28f) else theme.surfaceBar)
                        .border(
                            width = if (isSelectedInActiveSlot) 1.2.dp else 0.dp,
                            color = if (isSelectedInActiveSlot) theme.accent else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            onUpdateMixer { state ->
                                if (state.activeSlot == 0) state.copy(emojiA = emoji)
                                else state.copy(emojiB = emoji)
                            }
                        }
                        .alpha(if (isKitchenMatch) 1f else 0.42f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = emoji, fontSize = 20.sp)
                    if (mixerState.indexReady && partners.isNotEmpty() && norm in partners && !isSelectedInActiveSlot) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(theme.accent)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotChip(
    emoji: String,
    label: String,
    selected: Boolean,
    theme: KeyboardThemeSpec,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) theme.accent.copy(alpha = 0.22f) else theme.keyBackground,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(if (selected) 1.5.dp else 0.8.dp, if (selected) theme.accent else theme.keyBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = emoji, fontSize = 18.sp)
            Text(
                text = label,
                color = theme.keySubText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
