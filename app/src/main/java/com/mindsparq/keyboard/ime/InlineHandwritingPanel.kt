package com.mindsparq.keyboard.ime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.di.AppContainer
import com.mindsparq.keyboard.engine.handwriting.HandwritingGuideMode
import com.mindsparq.keyboard.engine.handwriting.HandwritingPenStyle
import com.mindsparq.keyboard.engine.handwriting.HandwritingPoint
import com.mindsparq.keyboard.engine.handwriting.HandwritingRecognitionEngine
import com.mindsparq.keyboard.engine.handwriting.HandwritingScriptMode
import com.mindsparq.keyboard.engine.handwriting.HandwritingStroke
import com.mindsparq.keyboard.engine.handwriting.InkCandidate
import com.mindsparq.keyboard.engine.handwriting.InkGesture
import com.mindsparq.keyboard.ui.theme.KeyboardPalette
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
internal fun InlineHandwritingPanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    onSwitchToVoice: () -> Unit,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val strokes = remember { mutableStateListOf<HandwritingStroke>() }
    var currentPoints by remember { mutableStateOf<List<HandwritingPoint>>(emptyList()) }
    var hoverPosition by remember { mutableStateOf<Offset?>(null) }
    var candidates by remember { mutableStateOf<List<InkCandidate>>(emptyList()) }
    var eraserMode by remember { mutableStateOf(false) }
    var lastGestureBanner by remember { mutableStateOf<String?>(null) }

    val penColors = remember(palette.accent, palette.keyText) {
        listOf(
            palette.accent,
            palette.keyText,
            Color(0xFFE11D48),
            Color(0xFF2563EB),
            Color(0xFF059669),
            Color(0xFFD97706)
        )
    }
    var selectedColorIdx by remember { mutableIntStateOf(0) }
    val activeInkColor = penColors.getOrElse(selectedColorIdx) { palette.accent }
    var selectedColorArgb by remember { mutableLongStateOf(activeInkColor.toArgb().toLong()) }
    LaunchedEffect(activeInkColor) {
        selectedColorArgb = activeInkColor.toArgb().toLong()
    }

    val penStyle = remember(config.handwritingPenStyle) {
        HandwritingPenStyle.entries.find { it.name == config.handwritingPenStyle } ?: HandwritingPenStyle.FOUNTAIN
    }
    val guideMode = remember(config.handwritingGuideMode) {
        HandwritingGuideMode.entries.find { it.name == config.handwritingGuideMode } ?: HandwritingGuideMode.LINED
    }
    val scriptMode = remember(config.handwritingScriptMode) {
        HandwritingScriptMode.entries.find { it.name == config.handwritingScriptMode } ?: HandwritingScriptMode.AUTO_MIXED
    }

    fun refreshCandidates() {
        candidates = if (strokes.isEmpty()) {
            emptyList()
        } else {
            HandwritingRecognitionEngine.recognizeCandidates(strokes.toList(), scriptMode, limit = 6)
        }
    }

    fun commitTopCandidateAndClear(trailingSpace: Boolean = false) {
        val top = candidates.firstOrNull()?.text
        if (!top.isNullOrEmpty()) {
            bridge.commitText(if (trailingSpace) "$top " else top)
        } else if (trailingSpace) {
            bridge.commitText(" ")
        }
        strokes.clear()
        currentPoints = emptyList()
        candidates = emptyList()
    }

    fun eraseAt(position: Offset) {
        val threshold = (config.handwritingStrokeWidthDp * 4.5f).coerceAtLeast(22f)
        val removed = strokes.removeAll { stroke ->
            stroke.points.any { pt -> hypot(pt.x - position.x, pt.y - position.y) <= threshold }
        }
        if (removed) {
            refreshCandidates()
        }
    }

    LaunchedEffect(scriptMode) {
        refreshCandidates()
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        PanelBackHeader(
            title = if (config.handwritingPalmRejection) "S-Pen Pad (Palm Reject ON)" else "S-Pen & Handwrite",
            palette = palette,
            onBack = onClose,
            onResizePanel = onResizePanel
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = palette.keyBackground,
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable(onClick = onSwitchToVoice)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Switch to Voice", tint = palette.accent, modifier = Modifier.size(13.dp))
                        Text("Voice", fontSize = 10.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    color = palette.accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable {
                            val next = when (scriptMode) {
                                HandwritingScriptMode.AUTO_MIXED -> HandwritingScriptMode.NEPALI_DEVANAGARI
                                HandwritingScriptMode.NEPALI_DEVANAGARI -> HandwritingScriptMode.ENGLISH_NUMBERS
                                HandwritingScriptMode.ENGLISH_NUMBERS -> HandwritingScriptMode.AUTO_MIXED
                            }
                            scope.launch { container.preferences.update { it.copy(handwritingScriptMode = next.name) } }
                        }
                ) {
                    Text(
                        text = when (scriptMode) {
                            HandwritingScriptMode.AUTO_MIXED -> "EN+ने"
                            HandwritingScriptMode.NEPALI_DEVANAGARI -> "नेपाली"
                            HandwritingScriptMode.ENGLISH_NUMBERS -> "EN/123"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (candidates.isEmpty()) {
                    item {
                        Text(
                            text = lastGestureBanner ?: "Draw with S-Pen or finger • ← Backspace • → Space",
                            fontSize = 11.sp,
                            color = palette.keySubText,
                            maxLines = 1
                        )
                    }
                } else {
                    items(candidates.indices.toList()) { idx ->
                        val cand = candidates[idx]
                        Surface(
                            color = if (idx == 0) palette.accent else palette.keyBackground,
                            shape = RoundedCornerShape(8.dp),
                            border = if (idx == 0) null else BorderStroke(1.dp, palette.accent.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    lastGestureBanner = null
                                    bridge.commitText(cand.text)
                                    strokes.clear()
                                    candidates = emptyList()
                                }
                                .testTag("handwriting_candidate_$idx")
                        ) {
                            Text(
                                text = cand.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (idx == 0) palette.onAccent else palette.keyText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = {
                    if (strokes.isNotEmpty()) {
                        strokes.removeAt(strokes.lastIndex)
                        refreshCandidates()
                    }
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo stroke", tint = palette.keyText, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = {
                    strokes.clear()
                    currentPoints = emptyList()
                    candidates = emptyList()
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear ink", tint = palette.keyText, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = {
                    if (strokes.isNotEmpty()) commitTopCandidateAndClear(trailingSpace = true)
                    else bridge.commitText(" ")
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.Default.SpaceBar, contentDescription = "Space", tint = palette.accent, modifier = Modifier.size(17.dp))
            }
            IconButton(
                onClick = {
                    if (strokes.isNotEmpty()) {
                        strokes.clear()
                        candidates = emptyList()
                    } else {
                        bridge.deleteLastGrapheme()
                    }
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", tint = palette.keyText, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = {
                    commitTopCandidateAndClear(trailingSpace = false)
                    bridge.sendEnter()
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardReturn, contentDescription = "Enter", tint = palette.accent, modifier = Modifier.size(16.dp))
            }
        }

        Surface(
            color = palette.keyBackground.copy(alpha = 0.94f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                width = 1.2.dp,
                color = if (eraserMode) Color(0xFFDC2626).copy(alpha = 0.65f) else palette.accent.copy(alpha = 0.4f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("handwriting_canvas_pad")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(
                            config.handwritingPalmRejection,
                            eraserMode,
                            penStyle,
                            config.handwritingStrokeWidthDp,
                            activeInkColor,
                            scriptMode
                        ) {
                            awaitEachGesture {
                                var activeStrokePoints: MutableList<HandwritingPoint>? = null
                                var pointerId: PointerId? = null
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = if (pointerId != null) {
                                        event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
                                    } else {
                                        event.changes.firstOrNull()
                                    } ?: break

                                    if (config.handwritingPalmRejection && change.type == PointerType.Touch) {
                                        if (event.type == PointerEventType.Release || event.type == PointerEventType.Exit) break
                                        continue
                                    }

                                    val shouldErase = eraserMode ||
                                        change.type == PointerType.Eraser ||
                                        event.buttons.isSecondaryPressed

                                    when (event.type) {
                                        PointerEventType.Move -> {
                                            if (!change.pressed && change.type == PointerType.Stylus) {
                                                hoverPosition = change.position
                                            } else if (change.pressed) {
                                                hoverPosition = null
                                                change.consume()
                                                if (shouldErase) {
                                                    eraseAt(change.position)
                                                } else if (activeStrokePoints != null) {
                                                    activeStrokePoints.add(
                                                        HandwritingPoint(
                                                            x = change.position.x,
                                                            y = change.position.y,
                                                            t = change.uptimeMillis,
                                                            pressure = change.pressure.coerceIn(0.15f, 1.0f)
                                                        )
                                                    )
                                                    currentPoints = activeStrokePoints.toList()
                                                }
                                            }
                                        }
                                        PointerEventType.Press -> {
                                            pointerId = change.id
                                            hoverPosition = null
                                            change.consume()
                                            if (shouldErase) {
                                                eraseAt(change.position)
                                            } else {
                                                lastGestureBanner = null
                                                activeStrokePoints = mutableListOf(
                                                    HandwritingPoint(
                                                        x = change.position.x,
                                                        y = change.position.y,
                                                        t = change.uptimeMillis,
                                                        pressure = change.pressure.coerceIn(0.15f, 1.0f)
                                                    )
                                                )
                                                currentPoints = activeStrokePoints.toList()
                                            }
                                        }
                                        PointerEventType.Release -> {
                                            change.consume()
                                            val pts = activeStrokePoints
                                            if (pts != null && pts.isNotEmpty()) {
                                                val finished = HandwritingStroke(
                                                    points = pts.toList(),
                                                    colorArgb = selectedColorArgb,
                                                    baseWidthDp = config.handwritingStrokeWidthDp,
                                                    penStyle = penStyle
                                                )
                                                val gesture = if (strokes.isEmpty()) {
                                                    HandwritingRecognitionEngine.detectQuickGesture(listOf(finished))
                                                } else null
                                                when (gesture) {
                                                    InkGesture.Backspace -> {
                                                        bridge.deleteLastGrapheme()
                                                        lastGestureBanner = "Gesture: Backspace ⌫"
                                                    }
                                                    InkGesture.Space -> {
                                                        bridge.commitText(" ")
                                                        lastGestureBanner = "Gesture: Space ␣"
                                                    }
                                                    null -> {
                                                        strokes.add(finished)
                                                        refreshCandidates()
                                                    }
                                                }
                                            }
                                            currentPoints = emptyList()
                                            activeStrokePoints = null
                                            break
                                        }
                                        PointerEventType.Exit -> {
                                            hoverPosition = null
                                            if (activeStrokePoints == null) break
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    val guideColor = palette.keySubText.copy(alpha = 0.22f)
                    when (guideMode) {
                        HandwritingGuideMode.LINED -> {
                            val topY = size.height * 0.26f
                            val midY = size.height * 0.54f
                            val baseY = size.height * 0.78f
                            drawLine(guideColor, Offset(12f, topY), Offset(size.width - 12f, topY), strokeWidth = 1.2f)
                            drawLine(
                                palette.accent.copy(alpha = 0.28f),
                                Offset(12f, midY),
                                Offset(size.width - 12f, midY),
                                strokeWidth = 1.2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                            )
                            drawLine(palette.accent.copy(alpha = 0.36f), Offset(12f, baseY), Offset(size.width - 12f, baseY), strokeWidth = 1.8f)
                        }
                        HandwritingGuideMode.GRID -> {
                            val step = 36.dp.toPx()
                            var x = step
                            while (x < size.width) {
                                drawLine(guideColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                                x += step
                            }
                            var y = step
                            while (y < size.height) {
                                drawLine(guideColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                y += step
                            }
                        }
                        HandwritingGuideMode.BLANK -> Unit
                    }

                    fun drawStyledStroke(pts: List<HandwritingPoint>, color: Color, widthDp: Float, style: HandwritingPenStyle) {
                        if (pts.isEmpty()) return
                        val basePx = widthDp.dp.toPx()
                        if (pts.size == 1) {
                            drawCircle(color = color, radius = basePx * 0.58f, center = Offset(pts[0].x, pts[0].y))
                            return
                        }
                        val strokeColor = if (style == HandwritingPenStyle.BRUSH) color.copy(alpha = 0.85f) else color
                        val avgPressure = pts.map { it.pressure }.average().toFloat().coerceIn(0.2f, 1.0f)
                        val strokeWidth = when (style) {
                            HandwritingPenStyle.FOUNTAIN -> (basePx * (0.65f + avgPressure * 0.85f)).coerceIn(2f, 22f)
                            HandwritingPenStyle.BALLPOINT -> (basePx * 0.82f).coerceIn(1.8f, 14f)
                            HandwritingPenStyle.BRUSH -> (basePx * (1.0f + avgPressure * 1.1f)).coerceIn(3f, 28f)
                        }
                        // Smooth Quadratic Bézier spline rendering (zero jagged line segments)
                        val smoothPath = androidx.compose.ui.graphics.Path().apply {
                            moveTo(pts[0].x, pts[0].y)
                            for (i in 1 until pts.size - 1) {
                                val midX = (pts[i].x + pts[i + 1].x) * 0.5f
                                val midY = (pts[i].y + pts[i + 1].y) * 0.5f
                                quadraticTo(pts[i].x, pts[i].y, midX, midY)
                            }
                            lineTo(pts.last().x, pts.last().y)
                        }
                        drawPath(
                            path = smoothPath,
                            color = strokeColor,
                            style = Stroke(
                                width = strokeWidth,
                                cap = StrokeCap.Round,
                                join = androidx.compose.ui.graphics.StrokeJoin.Round
                            )
                        )
                    }

                    strokes.forEach { st ->
                        val stColor = Color(st.colorArgb.toInt())
                        drawStyledStroke(st.points, stColor, st.baseWidthDp, st.penStyle)
                    }
                    if (currentPoints.isNotEmpty()) {
                        drawStyledStroke(currentPoints, activeInkColor, config.handwritingStrokeWidthDp, penStyle)
                    }

                    hoverPosition?.let { hover ->
                        val nibColor = if (eraserMode) Color(0xFFDC2626) else palette.accent
                        drawCircle(
                            color = nibColor.copy(alpha = 0.20f),
                            radius = (config.handwritingStrokeWidthDp * 2.2f).dp.toPx(),
                            center = hover
                        )
                        drawCircle(
                            color = nibColor,
                            radius = (config.handwritingStrokeWidthDp * 2.2f).dp.toPx(),
                            center = hover,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        drawCircle(color = nibColor, radius = 2.5.dp.toPx(), center = hover)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = config.handwritingPalmRejection,
                onClick = {
                    scope.launch { container.preferences.update { it.copy(handwritingPalmRejection = !it.handwritingPalmRejection) } }
                },
                leadingIcon = { Icon(Icons.Default.PanTool, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("S-Pen Only", fontSize = 10.sp) },
                modifier = Modifier.testTag("handwriting_palm_rejection_chip")
            )
            FilterChip(
                selected = eraserMode,
                onClick = { eraserMode = !eraserMode },
                leadingIcon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("Eraser", fontSize = 10.sp) },
                modifier = Modifier.testTag("handwriting_eraser_chip")
            )
            FilterChip(
                selected = false,
                onClick = {
                    val entries = HandwritingPenStyle.entries
                    val next = entries[(entries.indexOf(penStyle) + 1) % entries.size]
                    scope.launch { container.preferences.update { it.copy(handwritingPenStyle = next.name) } }
                },
                leadingIcon = { Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text(penStyle.label.substringBefore(" "), fontSize = 10.sp) }
            )
            FilterChip(
                selected = false,
                onClick = {
                    val entries = HandwritingGuideMode.entries
                    val next = entries[(entries.indexOf(guideMode) + 1) % entries.size]
                    scope.launch { container.preferences.update { it.copy(handwritingGuideMode = next.name) } }
                },
                leadingIcon = { Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text(guideMode.label.substringBefore(" "), fontSize = 10.sp) }
            )
            FilterChip(
                selected = false,
                onClick = {
                    val nextWidth = when {
                        config.handwritingStrokeWidthDp < 3.5f -> 4.2f
                        config.handwritingStrokeWidthDp < 6.5f -> 7.5f
                        else -> 2.4f
                    }
                    scope.launch { container.preferences.update { it.copy(handwritingStrokeWidthDp = nextWidth) } }
                },
                label = { Text("${config.handwritingStrokeWidthDp.roundToInt()}px", fontSize = 10.sp) }
            )
            penColors.forEachIndexed { idx, color ->
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (idx == selectedColorIdx) 2.5.dp else 1.dp,
                            color = if (idx == selectedColorIdx) palette.accent else palette.keySubText.copy(alpha = 0.4f),
                            shape = CircleShape
                        )
                        .clickable {
                            eraserMode = false
                            selectedColorIdx = idx
                        }
                )
            }
        }
    }
}
