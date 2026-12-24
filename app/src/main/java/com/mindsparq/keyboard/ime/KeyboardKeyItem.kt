package com.mindsparq.keyboard.ime

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.mindsparq.keyboard.core.data.FancyFontStyle
import com.mindsparq.keyboard.core.data.InputLanguageMode
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.engine.nepali.FancyFontEngine
import com.mindsparq.keyboard.ui.theme.KeyboardPalette
import kotlinx.coroutines.withTimeoutOrNull

internal enum class ShiftState { OFF, ON, CAPS_LOCK }

@Composable
internal fun KeyboardKeyItem(
    spec: KeySpec,
    shiftState: ShiftState,
    palette: KeyboardPalette,
    keyFontFamily: FontFamily,
    config: KeyboardConfigState,
    geometry: ResolvedKeyboardGeometry,
    enterActionLabel: String? = null,
    isNumericKeypad: Boolean = false,
    modifier: Modifier = Modifier,
    onPressDown: () -> Unit,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onBackspaceSwipeWordDelete: () -> Unit = {},
    onSpaceDragDelta: (Int) -> Unit
) {
    val density = LocalDensity.current
    var isPressed by remember { mutableStateOf(false) }

    val isActionKey = spec.type != KeyType.CHAR && spec.type != KeyType.SPACE && spec.type != KeyType.COMMA && spec.type != KeyType.PERIOD
    val baseBgColor = when {
        spec.type == KeyType.ENTER -> palette.accent
        spec.type == KeyType.SHIFT && shiftState != ShiftState.OFF -> palette.accent.copy(alpha = 0.28f)
        isActionKey -> palette.specialKeyBackground
        else -> palette.keyBackground
    }
    val bgColor = if (isPressed) {
        if (spec.type == KeyType.ENTER) palette.accent.copy(alpha = 0.85f)
        else palette.accent.copy(alpha = 0.18f)
    } else {
        baseBgColor
    }
    val textColor = when {
        spec.type == KeyType.ENTER -> palette.onAccent
        spec.type == KeyType.SHIFT && shiftState != ShiftState.OFF -> palette.accent
        isPressed -> palette.accent
        else -> palette.keyText
    }
    val rawDisplay = if (shiftState != ShiftState.OFF) spec.shiftLabel else spec.label
    val displayText = if (spec.type == KeyType.CHAR &&
        config.activeLanguage == InputLanguageMode.ENGLISH &&
        config.fancyFontStyle != FancyFontStyle.NORMAL
    ) {
        FancyFontEngine.stylize(rawDisplay, config.fancyFontStyle)
    } else {
        rawDisplay
    }
    val activeSubLabel = when {
        spec.type != KeyType.CHAR -> spec.subLabel
        shiftState != ShiftState.OFF && spec.subLabel != null && spec.shiftLabel != spec.label -> spec.label
        else -> spec.subLabel
    }
    val shape = RoundedCornerShape(config.keyRadiusDp.dp)
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !config.reducedMotion) 0.94f else 1f,
        animationSpec = spring(stiffness = 750f),
        label = "key_press_scale"
    )

    BoxWithConstraints(
        modifier = modifier
            .height(geometry.keyRowHeightDp.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (config.keyShadowsEnabled && palette.keyShadow != Color.Transparent) {
                    Modifier.shadow(2.dp, shape, ambientColor = palette.keyShadow, spotColor = palette.keyShadow)
                } else Modifier
            )
            .clip(shape)
            .background(bgColor)
            .then(
                when {
                    config.highContrastKeys -> Modifier.border(1.dp, palette.keyText.copy(alpha = 0.55f), shape)
                    isPressed -> Modifier.border(1.dp, palette.accent.copy(alpha = 0.55f), shape)
                    palette.keyText.luminance() > 0.5f -> Modifier.border(0.75.dp, Color.White.copy(alpha = 0.08f), shape)
                    else -> Modifier.border(0.75.dp, palette.keyShadow.copy(alpha = 0.25f), shape)
                }
            )
            .pointerInput(
                spec,
                shiftState,
                config.spacebarCursorControl,
                config.backspaceSwipeWordDelete,
                config.backspaceRepeatIntervalMs
            ) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    onPressDown()

                    val longPressTimeoutMs = if (spec.type == KeyType.BACKSPACE) 320L else 420L
                    val startTime = System.currentTimeMillis()
                    var longPressFired = false
                    var cancelledByDrag = false
                    var spaceDragAccum = 0f
                    var lastX = down.position.x

                    while (true) {
                        val elapsed = System.currentTimeMillis() - startTime
                        val remaining = (longPressTimeoutMs - elapsed).coerceAtLeast(1L)
                        val event = withTimeoutOrNull(remaining) { awaitPointerEvent() }
                        if (event == null) {
                            longPressFired = true
                            isPressed = false
                            onLongPress()
                            if (spec.type == KeyType.BACKSPACE) {
                                var repeatCount = 0
                                while (true) {
                                    val delayMs = TextEditingEngine.repeatDelayMs(
                                        baseIntervalMs = config.backspaceRepeatIntervalMs,
                                        repeatCount = repeatCount
                                    )
                                    val rep = withTimeoutOrNull(delayMs) { awaitPointerEvent() }
                                    if (rep == null) {
                                        repeatCount++
                                        onPressDown()
                                        onLongPress()
                                    } else {
                                        val ch = rep.changes.firstOrNull { it.id == down.id } ?: rep.changes.firstOrNull()
                                        if (ch == null || !ch.pressed) break
                                    }
                                }
                            } else {
                                while (true) {
                                    val upEv = awaitPointerEvent()
                                    val ch = upEv.changes.firstOrNull { it.id == down.id } ?: upEv.changes.firstOrNull()
                                    if (ch == null || !ch.pressed) break
                                }
                            }
                            break
                        }

                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            isPressed = false
                            if (!longPressFired && !cancelledByDrag) {
                                onTap()
                            }
                            break
                        }

                        val totalDist = (change.position - down.position).getDistance()
                        if (spec.type == KeyType.SPACE && config.spacebarCursorControl) {
                            val dx = change.position.x - lastX
                            lastX = change.position.x
                            if (totalDist > viewConfiguration.touchSlop * 1.15f) {
                                cancelledByDrag = true
                                isPressed = false
                                change.consume()
                                val (steps, rem) = GestureRecognitionEngine.computeSpacebarCursorSteps(dx, spaceDragAccum)
                                spaceDragAccum = rem
                                if (steps != 0) {
                                    onSpaceDragDelta(steps)
                                }
                            }
                        } else if (spec.type == KeyType.BACKSPACE && config.backspaceSwipeWordDelete) {
                            val delta = change.position - down.position
                            val action = GestureRecognitionEngine.classifyBackspaceDrag(
                                dxPx = delta.x,
                                dyPx = delta.y,
                                touchSlopPx = viewConfiguration.touchSlop,
                                swipeWordDeleteEnabled = true
                            )
                            if (action == BackspaceGestureAction.SWIPE_WORD_DELETE) {
                                cancelledByDrag = true
                                isPressed = false
                                change.consume()
                                onBackspaceSwipeWordDelete()
                                while (true) {
                                    val upEv = awaitPointerEvent()
                                    val ch = upEv.changes.firstOrNull { it.id == down.id } ?: upEv.changes.firstOrNull()
                                    if (ch == null || !ch.pressed) break
                                }
                                break
                            }
                        } else if (totalDist > viewConfiguration.touchSlop * 1.4f) {
                            cancelledByDrag = true
                            isPressed = false
                            break
                        }
                    }
                }
            }
            .testTag("key_${spec.type.name}_${spec.label}"),
        contentAlignment = Alignment.Center
    ) {
        if (isPressed && config.keyPreviewPopupEnabled && (spec.type == KeyType.CHAR || spec.type == KeyType.COMMA || spec.type == KeyType.PERIOD)) {
            val popupOffsetY = -with(density) { 64.dp.roundToPx() }
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, popupOffsetY),
                properties = PopupProperties(focusable = false, clippingEnabled = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.keyBackground,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.2.dp, palette.accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .widthIn(min = 56.dp)
                        .height(66.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = displayText,
                            color = palette.accent,
                            fontFamily = keyFontFamily,
                            fontSize = (if (isNumericKeypad) (geometry.numericPadFontSizeSp + 8f).coerceIn(34f, 46f) else (geometry.alphabetFontSizeSp + 12f).coerceIn(26f, 42f)).sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (!activeSubLabel.isNullOrBlank()) {
                            Text(
                                text = activeSubLabel,
                                fontSize = (geometry.subLabelFontSizeSp + 1f).coerceIn(9f, 13f).sp,
                                color = palette.keySubText,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        val actionIconDp = if (isNumericKeypad) {
            (geometry.actionIconSizeDp * 1.22f).coerceIn(22f, 34f).dp
        } else {
            geometry.actionIconSizeDp.dp
        }
        when (spec.type) {
            KeyType.BACKSPACE -> Icon(
                Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Backspace",
                tint = textColor,
                modifier = Modifier.size(actionIconDp)
            )
            KeyType.ENTER -> {
                if (!enterActionLabel.isNullOrBlank()) {
                    Text(
                        text = enterActionLabel,
                        color = textColor,
                        fontFamily = keyFontFamily,
                        fontSize = (if (isNumericKeypad) (geometry.actionLabelFontSizeSp * 1.15f).coerceIn(13f, 18f) else (geometry.actionLabelFontSizeSp * 0.96f).coerceIn(10.5f, 15f)).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                } else {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardReturn,
                        contentDescription = "Enter",
                        tint = textColor,
                        modifier = Modifier.size(actionIconDp)
                    )
                }
            }
            KeyType.SHIFT -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.KeyboardCapslock,
                    contentDescription = if (shiftState == ShiftState.CAPS_LOCK) "Caps Lock On" else "Shift",
                    tint = textColor,
                    modifier = Modifier.size(actionIconDp)
                )
                if (shiftState == ShiftState.CAPS_LOCK) {
                    Box(
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(width = (actionIconDp * 0.65f), height = 2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.accent)
                    )
                }
            }
            KeyType.LANGUAGE_SWITCH -> Icon(
                Icons.Default.Language,
                contentDescription = "Switch Language",
                tint = textColor,
                modifier = Modifier.size((geometry.actionIconSizeDp * 0.92f).coerceIn(15f, 26f).dp)
            )
            else -> {
                if (isNumericKeypad && spec.type == KeyType.CHAR) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = displayText,
                            color = textColor,
                            fontFamily = keyFontFamily,
                            fontSize = geometry.numericPadFontSizeSp.sp,
                            lineHeight = (geometry.numericPadFontSizeSp * 1.05f).sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (!activeSubLabel.isNullOrBlank()) {
                            Text(
                                text = activeSubLabel,
                                fontSize = geometry.numericPadSubLabelFontSizeSp.sp,
                                lineHeight = (geometry.numericPadSubLabelFontSizeSp + 1f).sp,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.keySubText.copy(alpha = 0.85f),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else {
                    val isActionText = spec.type == KeyType.SPACE || spec.type == KeyType.MODE_SYMBOLS || spec.type == KeyType.MODE_ALPHA
                    val baseFontSp = if (isActionText) geometry.actionLabelFontSizeSp else geometry.alphabetFontSizeSp
                    val fittedFontSp = when {
                        !isActionText && displayText.length >= 2 -> (baseFontSp * 0.82f).coerceAtLeast(11.5f)
                        isActionText && displayText.length >= 4 && maxWidth < 46.dp -> baseFontSp.coerceAtMost(11.5f)
                        else -> baseFontSp
                    }

                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp)) {
                        if (!activeSubLabel.isNullOrBlank()) {
                            Text(
                                text = activeSubLabel,
                                fontSize = geometry.subLabelFontSizeSp.sp,
                                color = palette.keySubText.copy(alpha = 0.82f),
                                lineHeight = (geometry.subLabelFontSizeSp + 1f).sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 1.5.dp, end = 2.dp)
                            )
                        }
                        Text(
                            text = displayText,
                            color = textColor,
                            fontFamily = keyFontFamily,
                            fontSize = fittedFontSp.sp,
                            fontWeight = if (config.boldKeyLabels) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }
}
