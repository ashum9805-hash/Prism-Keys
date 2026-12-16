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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.zIndex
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
import kotlin.math.roundToInt

private data class PressedKeyPreview(
    val keyId: String,
    val label: String,
    val centerX: Float,
    val topY: Float
)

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
        mutableMapOf<String, LayoutCoordinates>()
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
    var rootBoxCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var gridBoxCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var shiftCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var backspaceCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var shiftBoundsInGrid by remember { mutableStateOf<Rect?>(null) }
    var backspaceBoundsInGrid by remember { mutableStateOf<Rect?>(null) }
    val glidePoints = remember { mutableStateListOf<Pair<Float, Float>>() }
    var isGliding by remember { mutableStateOf(false) }

    // In-layout Keypress Magnifier & Quick-Symbol/Accent bar state (safe without WindowManager Popups)
    var pressedPreview by remember { mutableStateOf<PressedKeyPreview?>(null) }
    var accentTargetKey by remember { mutableStateOf<String?>(null) }
    var accentOptions by remember { mutableStateOf<List<String>>(emptyList()) }

    val currentOnUpdateKeyCenters by rememberUpdatedState(onUpdateKeyCenters)
    val currentOnGestureComplete by rememberUpdatedState(onGestureComplete)
    val currentOnBackspacePress by rememberUpdatedState(onBackspacePress)
    val currentOnBackspaceWordDelete by rememberUpdatedState(onBackspaceWordDelete)
    val currentOnBackspaceRangeStart by rememberUpdatedState(onBackspaceRangeStart)
    val currentOnBackspaceRangeTarget by rememberUpdatedState(onBackspaceRangeTarget)
    val currentOnBackspaceRangeFinish by rememberUpdatedState(onBackspaceRangeFinish)
    val currentBackspaceSwipeEnabled by rememberUpdatedState(settings.backspaceSwipeDeleteEnabled)
    val currentOnCursorSwipe by rememberUpdatedState(onCursorSwipe)

    LaunchedEffect(keyPage, layout.id) {
        pressedPreview = null
        accentTargetKey = null
        accentOptions = emptyList()
        isGliding = false
        glidePoints.clear()
        if (keyPage != KeyPage.ALPHA) {
            shiftCoords = null
            shiftBoundsInGrid = null
        }
    }

    fun recomputeGridMetrics(boxCoords: LayoutCoordinates?) {
        if (boxCoords == null || !boxCoords.isAttached) return
        val updated = HashMap<String, KeyCenter>(keyCoordsMap.size)
        keyCoordsMap.forEach { (ch, kCoords) ->
            if (kCoords.isAttached) {
                try {
                    val center = boxCoords.localPositionOf(
                        kCoords,
                        Offset(kCoords.size.width / 2f, kCoords.size.height / 2f)
                    )
                    updated[ch] = KeyCenter(ch, center.x, center.y)
                } catch (_: IllegalStateException) {
                }
            }
        }
        if (updated.isNotEmpty() && updated != lastSentCenters) {
            lastSentCenters.clear()
            lastSentCenters.putAll(updated)
            currentOnUpdateKeyCenters(updated)
        }
        shiftCoords?.takeIf { it.isAttached }?.let { coords ->
            try {
                shiftBoundsInGrid = boxCoords.localBoundingBoxOf(coords, clipBounds = false)
            } catch (_: IllegalStateException) {
            }
        }
        backspaceCoords?.takeIf { it.isAttached }?.let { coords ->
            try {
                backspaceBoundsInGrid = boxCoords.localBoundingBoxOf(coords, clipBounds = false)
            } catch (_: IllegalStateException) {
            }
        }
    }

    fun showKeyPreview(keyId: String, label: String, keyCoords: LayoutCoordinates?) {
        if (!settings.popupOnKeypress) return
        val root = rootBoxCoords
        if (root != null && root.isAttached && keyCoords != null && keyCoords.isAttached) {
            try {
                val topCenter = root.localPositionOf(
                    keyCoords,
                    Offset(keyCoords.size.width / 2f, 0f)
                )
                pressedPreview = PressedKeyPreview(
                    keyId = keyId,
                    label = label,
                    centerX = topCenter.x,
                    topY = topCenter.y
                )
            } catch (_: IllegalStateException) {
            }
        }
    }

    fun feedbackTick(soundEffect: Int = AudioManager.FX_KEYPRESS_STANDARD) {
        if (settings.hapticFeedback) {
            try {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            } catch (_: Throwable) {
            }
        }
        if (settings.soundOnKeypress) {
            try {
                audioManager?.playSoundEffect(soundEffect, -1f)
            } catch (_: Throwable) {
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
        Box(
            modifier = containerMod.onGloballyPositioned { coords ->
                rootBoxCoords = coords
            }
        ) {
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
                                modifier = Modifier
                                    .weight(1f)
                                    .height(numRowHeight),
                                fontSize = (settings.keyFontSizeSp * 0.8f).coerceIn(12f, 19f).sp,
                                onPressChanged = { pressed, kCoords ->
                                    if (pressed) showKeyPreview(digit, digit, kCoords)
                                    else if (pressedPreview?.keyId == digit) pressedPreview = null
                                },
                                onTap = {
                                    accentTargetKey = null
                                    accentOptions = emptyList()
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
                        recomputeGridMetrics(coords)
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
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            if (glidingStarted) {
                                                change.consume()
                                                if (glidePoints.size >= 3) {
                                                    hapticTick()
                                                    currentOnGestureComplete(glidePoints.toList())
                                                }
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
                                            pressedPreview = null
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
                                } finally {
                                    isGliding = false
                                    glidePoints.clear()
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
                                            shiftCoords = coords
                                            recomputeGridMetrics(gridBoxCoords)
                                        },
                                    onTap = {
                                        accentTargetKey = null
                                        accentOptions = emptyList()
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
                                    fontSize = keyFontSize,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(rowHeight)
                                        .onGloballyPositioned { coords ->
                                            keyCoordsMap[keyChar.lowercase()] = coords
                                            recomputeGridMetrics(gridBoxCoords)
                                        },
                                    onPressChanged = { pressed, kCoords ->
                                        if (pressed) showKeyPreview(keyChar, displayChar, kCoords)
                                        else if (pressedPreview?.keyId == keyChar) pressedPreview = null
                                    },
                                    onTap = {
                                        accentTargetKey = null
                                        accentOptions = emptyList()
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
                                            currentOnBackspaceWordDelete()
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
                                            backspaceCoords = coords
                                            recomputeGridMetrics(gridBoxCoords)
                                        }
                                        .pointerInput(Unit) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val startX = down.position.x
                                                var isSwipingRange = false
                                                var finishedSwipe = false
                                                var lastTargetCount = 0
                                                val wordStepPx = with(density) { 26.dp.toPx() }
                                                val dragThresholdPx = with(density) { 14.dp.toPx() }
                                                holdRepeatFired = false
                                                holdActive = true
                                                try {
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                        if (!change.pressed) {
                                                            holdActive = false
                                                            if (isSwipingRange) {
                                                                finishedSwipe = true
                                                                currentOnBackspaceRangeFinish()
                                                            } else if (!holdRepeatFired) {
                                                                accentTargetKey = null
                                                                accentOptions = emptyList()
                                                                feedbackTick(AudioManager.FX_KEYPRESS_DELETE)
                                                                currentOnBackspacePress()
                                                            }
                                                            break
                                                        }
                                                        val dx = change.position.x - startX
                                                        if (currentBackspaceSwipeEnabled && (isSwipingRange || dx < -dragThresholdPx)) {
                                                            if (!isSwipingRange) {
                                                                accentTargetKey = null
                                                                accentOptions = emptyList()
                                                                holdActive = false
                                                                isSwipingRange = true
                                                                currentOnBackspaceRangeStart()
                                                            }
                                                            change.consume()
                                                            val desiredWords = if (dx >= -dragThresholdPx * 0.5f) {
                                                                0
                                                            } else {
                                                                (((-dx - dragThresholdPx) / wordStepPx).toInt() + 1).coerceAtLeast(1)
                                                            }
                                                            if (desiredWords != lastTargetCount) {
                                                                lastTargetCount = desiredWords
                                                                currentOnBackspaceRangeTarget(desiredWords)
                                                                if (desiredWords > 0) {
                                                                    feedbackTick(AudioManager.FX_KEYPRESS_DELETE)
                                                                }
                                                            }
                                                        }
                                                    }
                                                } finally {
                                                    holdActive = false
                                                    if (isSwipingRange && !finishedSwipe) {
                                                        currentOnBackspaceRangeFinish()
                                                    }
                                                }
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
                        accentTargetKey = null
                        accentOptions = emptyList()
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
                        accentTargetKey = null
                        accentOptions = emptyList()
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
                        accentTargetKey = null
                        accentOptions = emptyList()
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
                                accentTargetKey = null
                                accentOptions = emptyList()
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
                                accentTargetKey = null
                                accentOptions = emptyList()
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
                            fontSize = keyFontSize,
                            modifier = mod,
                            onPressChanged = { pressed, kCoords ->
                                if (pressed) showKeyPreview(slotId, slotId, kCoords)
                                else if (pressedPreview?.keyId == slotId) pressedPreview = null
                            },
                            onTap = {
                                accentTargetKey = null
                                accentOptions = emptyList()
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
                                        currentOnCursorSwipe(1)
                                        dragAccum = 0f
                                    } else if (dragAccum < -24f) {
                                        currentOnCursorSwipe(-1)
                                        dragAccum = 0f
                                    }
                                }
                            )
                        }
                        .clickable {
                            accentTargetKey = null
                            accentOptions = emptyList()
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

        // In-layout Keypress Magnifier Overlay (no Popup WindowManager tokens)
        if (settings.popupOnKeypress) {
            pressedPreview?.let { preview ->
                val bubbleWidthPx = with(density) { 44.dp.toPx() }
                val bubbleHeightPx = with(density) { 46.dp.toPx() }
                val maxWidthPx = (rootBoxCoords?.size?.width ?: 1080).toFloat()
                val targetX = (preview.centerX - bubbleWidthPx / 2f)
                    .coerceIn(4f, (maxWidthPx - bubbleWidthPx - 4f).coerceAtLeast(4f))
                val targetY = (preview.topY - bubbleHeightPx - 4f).coerceAtLeast(2f)
                Surface(
                    color = theme.surfaceBar,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, theme.accent),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .offset { IntOffset(targetX.roundToInt(), targetY.roundToInt()) }
                        .zIndex(30f)
                ) {
                    Box(
                        modifier = Modifier.size(width = 44.dp, height = 46.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preview.label,
                            color = theme.accent,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // In-layout Backspace Swipe Word-Delete Overlay
        AnimatedVisibility(
            visible = backspaceSwipeCount > 0,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp, end = 8.dp)
                .zIndex(25f)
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

        // In-layout Quick Symbols & Accents Long-Press Bar
        AnimatedVisibility(
            visible = accentTargetKey != null && accentOptions.isNotEmpty(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp, start = 8.dp, end = 8.dp)
                .zIndex(35f)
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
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
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.keySpecialBackground)
                            .clickable {
                                accentTargetKey = null
                                accentOptions = emptyList()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close symbols",
                            tint = theme.keySubText,
                            modifier = Modifier.size(16.dp)
                        )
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
    subHint: String? = null,
    fontSize: androidx.compose.ui.unit.TextUnit = 19.sp,
    onPressChanged: (Boolean, LayoutCoordinates?) -> Unit = { _, _ -> },
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null
) {
    var pressed by remember { mutableStateOf(false) }
    var keyCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentOnPressChanged by rememberUpdatedState(onPressChanged)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)

    DisposableEffect(Unit) {
        onDispose {
            pressed = false
            currentOnPressChanged(false, keyCoords)
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { keyCoords = it }
            .shadow(elevation = if (pressed) 0.dp else 1.dp, shape = RoundedCornerShape(cornerRadius))
            .clip(RoundedCornerShape(cornerRadius))
            .background(if (pressed) theme.keyPressed else theme.keyBackground)
            .then(
                if (showBorder) Modifier.border(0.8.dp, theme.keyBorder, RoundedCornerShape(cornerRadius))
                else Modifier
            )
            .pointerInput(Unit) {
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.isConsumed) return@awaitEachGesture
                        pressed = true
                        currentOnPressChanged(true, keyCoords)
                        var longPressFired = false
                        val lpAction = currentOnLongPress
                        val lpJob = if (lpAction != null) {
                            launch {
                                delay(330L)
                                longPressFired = true
                                pressed = false
                                currentOnPressChanged(false, keyCoords)
                                lpAction()
                            }
                        } else null

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || change.isConsumed) {
                                    break
                                }
                                if (!change.pressed) {
                                    lpJob?.cancel()
                                    pressed = false
                                    currentOnPressChanged(false, keyCoords)
                                    if (!longPressFired) {
                                        currentOnTap()
                                    }
                                    break
                                }
                            }
                        } finally {
                            lpJob?.cancel()
                            pressed = false
                            currentOnPressChanged(false, keyCoords)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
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
