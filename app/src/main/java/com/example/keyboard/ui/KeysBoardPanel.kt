package com.example.keyboard.ui

import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.example.R
import com.example.data.prefs.KeyboardSettings
import com.example.data.prefs.OneHandedMode
import com.example.keyboard.model.KeyCenter
import com.example.keyboard.model.KeyboardLayoutSpec
import com.example.keyboard.model.KeyboardLayouts
import com.example.keyboard.model.KeyboardThemeSpec
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot

@Composable
fun KeysBoardPanel(
    layout: KeyboardLayoutSpec,
    theme: KeyboardThemeSpec,
    settings: KeyboardSettings,
    shiftMode: ShiftMode,
    keyPage: KeyPage,
    onUpdateKeyCenters: (Map<String, KeyCenter>) -> Unit,
    onKeyPress: (String) -> Unit,
    onShiftPress: () -> Unit,
    onBackspacePress: () -> Unit,
    onBackspaceWordDelete: () -> Unit,
    backspaceSwipeCount: Int = 0,
    onBackspaceRangeStart: () -> Unit = {},
    onBackspaceRangeTarget: (Int) -> Unit = {},
    onBackspaceRangeFinish: () -> Unit = {},
    onSymbolToggle: () -> Unit,
    onExtendedSymbolToggle: () -> Unit,
    onSpacePress: () -> Unit,
    onEnterPress: () -> Unit,
    onCursorSwipe: (Int) -> Unit,
    onEmojiQuickOpen: () -> Unit,
    onVoiceQuickOpen: () -> Unit = {},
    onExitOneHanded: () -> Unit = {},
    onFlipOneHanded: () -> Unit = {},
    onOpenQuickResize: () -> Unit = {},
    onGestureComplete: (List<Pair<Float, Float>>) -> Unit,
    onSwitchIme: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val cornerRadius = settings.keyCornerRadiusDp.dp
    val hGap = settings.horizontalKeyGapDp.coerceIn(1.5f, 10f).dp
    val vGap = settings.verticalKeyGapDp.coerceIn(2f, 14f).dp
    val rowHeight = (44f * settings.keyboardHeightScale.coerceIn(0.75f, 1.35f)).dp
    val numRowHeight = (35f * settings.keyboardHeightScale.coerceIn(0.75f, 1.35f)).dp
    val keyFontSize = settings.keyFontSizeSp.coerceIn(13f, 24f).sp

    // Track pixel-exact letter key centers relative to the letter-grid Box
    val keyCoordsMap = remember(
        layout.id,
        keyPage,
        settings.showNumberRow,
        settings.verticalKeyGapDp,
        settings.horizontalKeyGapDp,
        settings.oneHandedMode
    ) {
        mutableStateMapOf<String, LayoutCoordinates>()
    }
    val lastSentCenters = remember(
        layout.id,
        keyPage,
        settings.showNumberRow,
        settings.verticalKeyGapDp,
        settings.horizontalKeyGapDp,
        settings.oneHandedMode
    ) {
        mutableMapOf<String, KeyCenter>()
    }
    var gridBoxCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var shiftBoundsInGrid by remember { mutableStateOf<Rect?>(null) }
    var backspaceBoundsInGrid by remember { mutableStateOf<Rect?>(null) }
    val glidePoints = remember { mutableStateListOf<Pair<Float, Float>>() }
    var isGliding by remember { mutableStateOf(false) }

    // Accent / Quick-Symbol long-press popup state
    var accentTargetKey by remember { mutableStateOf<String?>(null) }
    var accentOptions by remember { mutableStateOf<List<String>>(emptyList()) }

    fun recomputeKeyCenters(boxCoords: LayoutCoordinates?) {
        if (boxCoords == null || !boxCoords.isAttached) return
        val updated = HashMap<String, KeyCenter>(keyCoordsMap.size)
        keyCoordsMap.forEach { (ch, kCoords) ->
            if (kCoords.isAttached) {
                val center = boxCoords.localPositionOf(
                    kCoords,
                    Offset(kCoords.size.width / 2f, kCoords.size.height / 2f)
                )
                updated[ch] = KeyCenter(ch, center.x, center.y)
            }
        }
        if (updated.isNotEmpty() && updated != lastSentCenters) {
            lastSentCenters.clear()
            lastSentCenters.putAll(updated)
            onUpdateKeyCenters(updated)
        }
    }

    fun feedbackTick(soundEffect: Int = AudioManager.FX_KEYPRESS_STANDARD) {
        if (settings.hapticFeedback) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (settings.soundOnKeypress) {
            try {
                audioManager?.playSoundEffect(soundEffect, -1f)
            } catch (_: Exception) {
            }
        }
    }

    fun hapticTick() = feedbackTick(AudioManager.FX_KEYPRESS_STANDARD)

    val rows: List<List<String>> = when (keyPage) {
        KeyPage.ALPHA -> layout.rows
        KeyPage.SYMBOLS_1 -> KeyboardLayouts.symbolsPage1
        KeyPage.SYMBOLS_2 -> KeyboardLayouts.symbolsPage2
    }

    val keysContent: @Composable (Modifier) -> Unit = { containerMod ->
        Box(modifier = containerMod) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hGap, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(vGap)
            ) {
                // Optional Number Row
                if (settings.showNumberRow && keyPage == KeyPage.ALPHA) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(hGap)
                    ) {
                        KeyboardLayouts.numberRow.forEach { digit ->
                            KeyCapButton(
                                label = digit,
                                theme = theme,
                                cornerRadius = cornerRadius,
                                showBorder = settings.showKeyBorders,
                                popupOnKeypress = settings.popupOnKeypress,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(numRowHeight),
                                fontSize = (settings.keyFontSizeSp * 0.8f).coerceIn(12f, 19f).sp,
                                onTap = {
                                    hapticTick()
                                    onKeyPress(digit)
                                },
                                onLongPress = {
                                    val accents = KeyboardLayouts.accentsMap[digit].orEmpty()
                                    if (accents.isNotEmpty()) {
                                        accentTargetKey = digit
                                        accentOptions = accents
                                    }
                                }
                            )
                        }
                    }
                }

            // Letter / Symbol Rows with Unified Initial-Pass Gesture Typing Detector
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        gridBoxCoords = coords
                        recomputeKeyCenters(coords)
                    }
                    .pointerInput(keyPage, settings.gestureTypingEnabled, layout.id) {
                        if (keyPage == KeyPage.ALPHA && settings.gestureTypingEnabled) {
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                val startPos = down.position
                                if (backspaceBoundsInGrid?.contains(startPos) == true ||
                                    shiftBoundsInGrid?.contains(startPos) == true
                                ) {
                                    return@awaitEachGesture
                                }
                                val touchSlop = viewConfig.touchSlop.coerceAtLeast(10f)
                                var glidingStarted = false
                                var lastAdded = startPos
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        if (glidingStarted) {
                                            change.consume()
                                            if (glidePoints.size >= 3) {
                                                hapticTick()
                                                onGestureComplete(glidePoints.toList())
                                            }
                                            isGliding = false
                                            glidePoints.clear()
                                        }
                                        break
                                    }
                                    if (accentTargetKey != null) {
                                        if (glidingStarted) {
                                            isGliding = false
                                            glidePoints.clear()
                                            glidingStarted = false
                                        }
                                        continue
                                    }
                                    val dist = hypot(
                                        change.position.x - startPos.x,
                                        change.position.y - startPos.y
                                    )
                                    if (!glidingStarted && dist > touchSlop * 1.15f) {
                                        glidingStarted = true
                                        isGliding = true
                                        glidePoints.clear()
                                        glidePoints.add(startPos.x to startPos.y)
                                        glidePoints.add(change.position.x to change.position.y)
                                        lastAdded = change.position
                                        change.consume()
                                    } else if (glidingStarted) {
                                        val step = hypot(
                                            change.position.x - lastAdded.x,
                                            change.position.y - lastAdded.y
                                        )
                                        if (step >= 4f) {
                                            glidePoints.add(change.position.x to change.position.y)
                                            lastAdded = change.position
                                        }
                                        change.consume()
                                    }
                                }
                            }
                        }
                    }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(vGap)
                ) {
                    rows.forEachIndexed { rowIdx, rowKeys ->
                        val isMiddleShort = rowIdx == 1 && rowKeys.size == 9
                        val isBottomAlphaRow = rowIdx == rows.lastIndex

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (isMiddleShort) 14.dp else 0.dp),
                            horizontalArrangement = Arrangement.spacedBy(hGap),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isBottomAlphaRow) {
                                // Shift or =\< key
                                SpecialKeyButton(
                                    theme = theme,
                                    cornerRadius = cornerRadius,
                                    showBorder = settings.showKeyBorders,
                                    isHighlighted = keyPage == KeyPage.ALPHA && shiftMode != ShiftMode.OFF,
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .height(rowHeight)
                                        .onGloballyPositioned { coords ->
                                            val box = gridBoxCoords
                                            if (box != null && box.isAttached && coords.isAttached) {
                                                shiftBoundsInGrid = box.localBoundingBoxOf(coords, clipBounds = false)
                                            }
                                        },
                                    onTap = {
                                        hapticTick()
                                        if (keyPage == KeyPage.ALPHA) onShiftPress() else onExtendedSymbolToggle()
                                    }
                                ) {
                                    if (keyPage == KeyPage.ALPHA) {
                                        Icon(
                                            imageVector = if (shiftMode == ShiftMode.CAPS_LOCK) {
                                                Icons.Filled.KeyboardCapslock
                                            } else {
                                                Icons.Filled.ArrowUpward
                                            },
                                            contentDescription = stringResource(R.string.cd_shift),
                                            tint = if (shiftMode != ShiftMode.OFF) theme.onAccent else theme.keyText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Text(
                                            text = if (keyPage == KeyPage.SYMBOLS_1) "=\\<" else "123",
                                            color = theme.keyText,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            rowKeys.forEach { keyChar ->
                                val displayChar = if (keyPage == KeyPage.ALPHA && shiftMode != ShiftMode.OFF) {
                                    keyChar.uppercase()
                                } else {
                                    keyChar
                                }
                                val subHint = if (keyPage == KeyPage.ALPHA) {
                                    KeyboardLayouts.getSecondarySymbolHint(
                                        key = keyChar,
                                        includeQuickSymbols = settings.holdForSymbolsEnabled
                                    )
                                } else {
                                    if (KeyboardLayouts.accentsMap.containsKey(keyChar.lowercase())) "•" else null
                                }

                                KeyCapButton(
                                    label = displayChar,
                                    subHint = subHint,
                                    theme = theme,
                                    cornerRadius = cornerRadius,
                                    showBorder = settings.showKeyBorders,
                                    popupOnKeypress = settings.popupOnKeypress,
                                    fontSize = keyFontSize,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(rowHeight)
                                        .onGloballyPositioned { coords ->
                                            keyCoordsMap[keyChar.lowercase()] = coords
                                            recomputeKeyCenters(gridBoxCoords)
                                        },
                                    onTap = {
                                        hapticTick()
                                        onKeyPress(keyChar)
                                    },
                                    onLongPress = {
                                        val options = KeyboardLayouts.getLongPressOptions(
                                            key = keyChar,
                                            includeQuickSymbols = settings.holdForSymbolsEnabled && keyPage == KeyPage.ALPHA,
                                            uppercaseAccents = shiftMode != ShiftMode.OFF
                                        )
                                        if (options.isNotEmpty()) {
                                            hapticTick()
                                            accentTargetKey = keyChar
                                            accentOptions = options
                                        }
                                    }
                                )
                            }

                            if (isBottomAlphaRow) {
                                // Backspace key: tap = 1 char, hold = repeat word delete, slide left = continuous word range delete (slide right to restore)
                                var holdActive by remember { mutableStateOf(false) }
                                var holdRepeatFired by remember { mutableStateOf(false) }
                                LaunchedEffect(holdActive) {
                                    if (holdActive) {
                                        delay(400L)
                                        while (holdActive) {
                                            holdRepeatFired = true
                                            feedbackTick(AudioManager.FX_KEYPRESS_DELETE)
                                            onBackspaceWordDelete()
                                            delay(140L)
                                        }
                                    }
                                }
                                SpecialKeyButton(
                                    theme = theme,
                                    cornerRadius = cornerRadius,
                                    showBorder = settings.showKeyBorders,
                                    isHighlighted = backspaceSwipeCount > 0,
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .height(rowHeight)
                                        .onGloballyPositioned { coords ->
                                            val box = gridBoxCoords
                                            if (box != null && box.isAttached && coords.isAttached) {
                                                backspaceBoundsInGrid = box.localBoundingBoxOf(coords, clipBounds = false)
                                            }
                                        }
                                        .pointerInput(settings.backspaceSwipeDeleteEnabled) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val startX = down.position.x
                                                var isSwipingRange = false
                                                var lastTargetCount = 0
                                                val wordStepPx = with(density) { 26.dp.toPx() }
                                                val dragThresholdPx = with(density) { 14.dp.toPx() }
                                                holdRepeatFired = false
                                                holdActive = true
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!change.pressed) {
                                                        holdActive = false
                                                        if (isSwipingRange) {
                                                            onBackspaceRangeFinish()
                                                        } else if (!holdRepeatFired) {
                                                            feedbackTick(AudioManager.FX_KEYPRESS_DELETE)
                                                            onBackspacePress()
                                                        }
                                                        break
                                                    }
                                                    val dx = change.position.x - startX
                                                    if (settings.backspaceSwipeDeleteEnabled && (isSwipingRange || dx < -dragThresholdPx)) {
                                                        if (!isSwipingRange) {
                                                            holdActive = false
                                                            isSwipingRange = true
                                                            onBackspaceRangeStart()
                                                        }
                                                        change.consume()
                                                        val desiredWords = if (dx >= -dragThresholdPx * 0.5f) {
                                                            0
                                                        } else {
                                                            (((-dx - dragThresholdPx) / wordStepPx).toInt() + 1).coerceAtLeast(1)
                                                        }
                                                        if (desiredWords != lastTargetCount) {
                                                            lastTargetCount = desiredWords
                                                            onBackspaceRangeTarget(desiredWords)
                                                            if (desiredWords > 0) {
                                                                feedbackTick(AudioManager.FX_KEYPRESS_DELETE)
                                                            }
                                                        }
                                                    }
                                                }
                                                holdActive = false
                                            }
                                        },
                                    onTap = null
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = stringResource(R.string.cd_backspace),
                                            tint = if (backspaceSwipeCount > 0) theme.onAccent else theme.keyText,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        if (backspaceSwipeCount > 0) {
                                            Popup(
                                                alignment = Alignment.TopEnd,
                                                offset = IntOffset(-10, -110)
                                            ) {
                                                Surface(
                                                    color = theme.surfaceBar,
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, theme.accent),
                                                    shadowElevation = 6.dp
                                                ) {
                                                    Text(
                                                        text = "◀ Delete $backspaceSwipeCount word${if (backspaceSwipeCount == 1) "" else "s"} · slide ▶ undo",
                                                        color = theme.accent,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Gesture Glide Trail Canvas
                if (isGliding && glidePoints.size >= 2) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val path = Path().apply {
                            moveTo(glidePoints.first().first, glidePoints.first().second)
                            for (i in 1 until glidePoints.size) {
                                lineTo(glidePoints[i].first, glidePoints[i].second)
                            }
                        }
                        drawPath(
                            path = path,
                            color = theme.glideTrail.copy(alpha = 0.35f),
                            style = Stroke(width = 22f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = path,
                            color = theme.glideTrail,
                            style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }

            // Bottom Action Row (supports custom left/right keys, optional Emoji key, spacebar weight, and left-handed mirror)
            val renderSymbolKey: @Composable (Modifier) -> Unit = { mod ->
                SpecialKeyButton(
                    theme = theme,
                    cornerRadius = cornerRadius,
                    showBorder = settings.showKeyBorders,
                    isHighlighted = keyPage != KeyPage.ALPHA,
                    modifier = mod,
                    onTap = {
                        hapticTick()
                        onSymbolToggle()
                    }
                ) {
                    Text(
                        text = if (keyPage == KeyPage.ALPHA) "?123" else "ABC",
                        color = if (keyPage != KeyPage.ALPHA) theme.onAccent else theme.keyText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            val renderEmojiOrImeKey: @Composable (Modifier) -> Unit = { mod ->
                SpecialKeyButton(
                    theme = theme,
                    cornerRadius = cornerRadius,
                    showBorder = settings.showKeyBorders,
                    isHighlighted = false,
                    modifier = mod,
                    onTap = {
                        hapticTick()
                        if (onSwitchIme != null) onSwitchIme() else onEmojiQuickOpen()
                    }
                ) {
                    Icon(
                        imageVector = if (onSwitchIme != null) Icons.Filled.Language else Icons.Filled.EmojiEmotions,
                        contentDescription = stringResource(R.string.cd_emoji_tab),
                        tint = theme.keyText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            val renderEnterKey: @Composable (Modifier) -> Unit = { mod ->
                SpecialKeyButton(
                    theme = theme,
                    cornerRadius = cornerRadius,
                    showBorder = settings.showKeyBorders,
                    isHighlighted = true,
                    modifier = mod,
                    onTap = {
                        feedbackTick(AudioManager.FX_KEYPRESS_RETURN)
                        onEnterPress()
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                        contentDescription = stringResource(R.string.cd_enter),
                        tint = theme.onAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            val renderSlotKey: @Composable (String, Modifier) -> Unit = { slotId, mod ->
                when (slotId) {
                    "emoji" -> {
                        SpecialKeyButton(
                            theme = theme,
                            cornerRadius = cornerRadius,
                            showBorder = settings.showKeyBorders,
                            isHighlighted = false,
                            modifier = mod,
                            onTap = {
                                hapticTick()
                                onEmojiQuickOpen()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEmotions,
                                contentDescription = stringResource(R.string.cd_emoji_tab),
                                tint = theme.keyText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    "voice" -> {
                        SpecialKeyButton(
                            theme = theme,
                            cornerRadius = cornerRadius,
                            showBorder = settings.showKeyBorders,
                            isHighlighted = false,
                            modifier = mod,
                            onTap = {
                                hapticTick()
                                onVoiceQuickOpen()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = stringResource(R.string.cd_voice_input),
                                tint = theme.accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    else -> {
                        val slotOptions = KeyboardLayouts.getLongPressOptions(
                            key = slotId,
                            includeQuickSymbols = true,
                            uppercaseAccents = false
                        )
                        KeyCapButton(
                            label = slotId,
                            subHint = if (slotOptions.isNotEmpty()) slotOptions.first() else null,
                            theme = theme,
                            cornerRadius = cornerRadius,
                            showBorder = settings.showKeyBorders,
                            popupOnKeypress = settings.popupOnKeypress,
                            fontSize = keyFontSize,
                            modifier = mod,
                            onTap = {
                                hapticTick()
                                onKeyPress(slotId)
                            },
                            onLongPress = if (slotOptions.isNotEmpty()) {
                                {
                                    hapticTick()
                                    accentTargetKey = slotId
                                    accentOptions = slotOptions
                                }
                            } else null
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(hGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (settings.leftHandedBottomRow) {
                    renderEnterKey(Modifier.weight(1.35f).height(rowHeight))
                    if (settings.bottomLeftKey != "none") {
                        renderSlotKey(settings.bottomLeftKey, Modifier.weight(0.85f).height(rowHeight))
                    }
                } else {
                    renderSymbolKey(Modifier.weight(1.25f).height(rowHeight))
                    if (settings.showEmojiKeyOnBottomRow) {
                        renderEmojiOrImeKey(Modifier.weight(0.95f).height(rowHeight))
                    }
                    if (settings.bottomLeftKey != "none") {
                        renderSlotKey(settings.bottomLeftKey, Modifier.weight(0.85f).height(rowHeight))
                    }
                }

                // Spacebar with horizontal cursor swipe
                var dragAccum by remember { mutableFloatStateOf(0f) }
                Surface(
                    color = theme.keyBackground,
                    shape = RoundedCornerShape(cornerRadius),
                    border = if (settings.showKeyBorders) BorderStroke(1.dp, theme.keyBorder) else null,
                    modifier = Modifier
                        .weight(settings.spacebarWidthWeight.coerceIn(2.5f, 5.5f))
                        .height(rowHeight)
                        .clip(RoundedCornerShape(cornerRadius))
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragAccum = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragAccum += dragAmount
                                    if (dragAccum > 24f) {
                                        onCursorSwipe(1)
                                        dragAccum = 0f
                                    } else if (dragAccum < -24f) {
                                        onCursorSwipe(-1)
                                        dragAccum = 0f
                                    }
                                }
                            )
                        }
                        .clickable {
                            feedbackTick(AudioManager.FX_KEYPRESS_SPACEBAR)
                            onSpacePress()
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = layout.badge,
                            color = theme.keySubText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (settings.leftHandedBottomRow) {
                    if (settings.bottomRightKey != "none") {
                        renderSlotKey(settings.bottomRightKey, Modifier.weight(0.85f).height(rowHeight))
                    }
                    if (settings.showEmojiKeyOnBottomRow) {
                        renderEmojiOrImeKey(Modifier.weight(0.95f).height(rowHeight))
                    }
                    renderSymbolKey(Modifier.weight(1.25f).height(rowHeight))
                } else {
                    if (settings.bottomRightKey != "none") {
                        renderSlotKey(settings.bottomRightKey, Modifier.weight(0.85f).height(rowHeight))
                    }
                    renderEnterKey(Modifier.weight(1.35f).height(rowHeight))
                }
            }
        }

        // Quick Symbols & Accents Long-Press Popup Bar
        AnimatedVisibility(
            visible = accentTargetKey != null && accentOptions.isNotEmpty(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, -14),
                onDismissRequest = {
                    accentTargetKey = null
                    accentOptions = emptyList()
                }
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = theme.surfaceBar,
                    border = BorderStroke(1.dp, theme.accent),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accentOptions.forEachIndexed { idx, acc ->
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (idx == 0) theme.accent.copy(alpha = 0.22f) else theme.keyBackground)
                                    .border(
                                        width = if (idx == 0) 1.dp else 0.dp,
                                        color = if (idx == 0) theme.accent else Color.Transparent,
                                        shape = RoundedCornerShape(9.dp)
                                    )
                                    .clickable {
                                        hapticTick()
                                        onKeyPress(acc)
                                        accentTargetKey = null
                                        accentOptions = emptyList()
                                    }
                                    .testTag("long_press_option_$acc"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = acc,
                                    color = if (idx == 0) theme.accent else theme.keyText,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    when (settings.oneHandedMode) {
        OneHandedMode.OFF -> {
            keysContent(Modifier.fillMaxWidth())
        }
        OneHandedMode.LEFT -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                keysContent(Modifier.weight(0.83f))
                OneHandedGutterControls(
                    theme = theme,
                    modifier = Modifier.weight(0.17f),
                    onExitOneHanded = onExitOneHanded,
                    onFlipOneHanded = onFlipOneHanded,
                    onOpenQuickResize = onOpenQuickResize
                )
            }
        }
        OneHandedMode.RIGHT -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OneHandedGutterControls(
                    theme = theme,
                    modifier = Modifier.weight(0.17f),
                    onExitOneHanded = onExitOneHanded,
                    onFlipOneHanded = onFlipOneHanded,
                    onOpenQuickResize = onOpenQuickResize
                )
                keysContent(Modifier.weight(0.83f))
            }
        }
    }
}

@Composable
private fun OneHandedGutterControls(
    theme: KeyboardThemeSpec,
    modifier: Modifier = Modifier,
    onExitOneHanded: () -> Unit,
    onFlipOneHanded: () -> Unit,
    onOpenQuickResize: () -> Unit
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = theme.keySpecialBackground,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.8.dp, theme.keyBorder),
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onExitOneHanded() }
                .testTag("one_handed_expand")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.OpenInFull,
                    contentDescription = "Expand full keyboard",
                    tint = theme.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Surface(
            color = theme.keySpecialBackground,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.8.dp, theme.keyBorder),
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onFlipOneHanded() }
                .testTag("one_handed_flip")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = "Switch one-handed side",
                    tint = theme.keyText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Surface(
            color = theme.keySpecialBackground,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.8.dp, theme.keyBorder),
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onOpenQuickResize() }
                .testTag("one_handed_tools")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Resize and spacing",
                    tint = theme.keySubText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun KeyCapButton(
    label: String,
    theme: KeyboardThemeSpec,
    cornerRadius: Dp,
    showBorder: Boolean,
    modifier: Modifier = Modifier,
    popupOnKeypress: Boolean = true,
    subHint: String? = null,
    fontSize: androidx.compose.ui.unit.TextUnit = 19.sp,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .shadow(elevation = if (pressed) 0.dp else 1.dp, shape = RoundedCornerShape(cornerRadius))
            .clip(RoundedCornerShape(cornerRadius))
            .background(if (pressed) theme.keyPressed else theme.keyBackground)
            .then(
                if (showBorder) Modifier.border(0.8.dp, theme.keyBorder, RoundedCornerShape(cornerRadius))
                else Modifier
            )
            .pointerInput(label, onLongPress) {
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.isConsumed) return@awaitEachGesture
                        pressed = true
                        var longPressFired = false
                        val lpJob = if (onLongPress != null) {
                            launch {
                                delay(330L)
                                longPressFired = true
                                pressed = false
                                onLongPress()
                            }
                        } else null

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || change.isConsumed) {
                                lpJob?.cancel()
                                pressed = false
                                break
                            }
                            if (!change.pressed) {
                                lpJob?.cancel()
                                pressed = false
                                if (!longPressFired) {
                                    onTap()
                                }
                                break
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (pressed && popupOnKeypress) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, -135)
            ) {
                Surface(
                    color = theme.surfaceBar,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, theme.accent),
                    shadowElevation = 6.dp
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = theme.accent,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        if (subHint != null) {
            Text(
                text = subHint,
                color = theme.keySubText,
                fontSize = 8.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
            )
        }
        Text(
            text = label,
            color = theme.keyText,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun SpecialKeyButton(
    theme: KeyboardThemeSpec,
    cornerRadius: Dp,
    showBorder: Boolean,
    isHighlighted: Boolean,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)?,
    content: @Composable () -> Unit
) {
    val bg = if (isHighlighted) theme.accent else theme.keySpecialBackground
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(bg)
            .then(
                if (showBorder && !isHighlighted) {
                    Modifier.border(0.8.dp, theme.keyBorder, RoundedCornerShape(cornerRadius))
                } else Modifier
            )
            .then(if (onTap != null) Modifier.clickable { onTap() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
