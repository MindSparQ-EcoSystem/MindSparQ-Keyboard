package com.mindsparq.keyboard.ime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindsparq.keyboard.core.data.InputLanguageMode
import com.mindsparq.keyboard.engine.nepali.NepaliUnicodeUtils

val TraditionalQuickMatraItems: List<String> = listOf(
    "्", "ा", "ि", "ी", "ु", "ू", "े", "ै", "ो", "ौ", "ं", "ँ", "ः", "क्ष", "त्र", "ज्ञ", "श्र", "।"
)

/**
 * Compact Remington quick-matra & conjunct bar displayed above the Traditional Nepali
 * key grid in the active keyboard surface and interactive settings preview.
 */
@Composable
fun TraditionalNepaliQuickBar(
    isShifted: Boolean,
    accentColor: Color,
    keyBgColor: Color,
    keyTextColor: Color,
    subTextColor: Color,
    onToggleShift: () -> Unit,
    onInsertGlyph: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isShifted) accentColor else keyBgColor,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .clickable(onClick = onToggleShift)
                .testTag("traditional_nepali_shift_badge")
        ) {
            Text(
                text = if (isShifted) "SHIFT · परम्परागत" else "परम्परागत",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isShifted) Color.White else accentColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                maxLines = 1
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TraditionalQuickMatraItems.forEach { glyph ->
                val isConjunct = glyph.length > 1
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = if (isConjunct) accentColor.copy(alpha = 0.14f) else keyBgColor,
                    border = BorderStroke(
                        width = 0.6.dp,
                        color = if (isConjunct) accentColor.copy(alpha = 0.4f) else subTextColor.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .clickable { onInsertGlyph(glyph) }
                        .testTag("traditional_matra_$glyph")
                ) {
                    Text(
                        text = glyph,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = keyTextColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Interactive Traditional Nepali (Remington Unicode) keyboard layout view in Compose.
 * Displays authentic dual Base/Shift Devanagari keycaps, quick matra & conjunct chips,
 * and a live scratchpad so users can test traditional typing directly inside settings.
 */
@Composable
fun TraditionalNepaliLayoutPreviewCard(
    useNepaliDigits: Boolean,
    showNumberRow: Boolean,
    isActiveMode: Boolean,
    onActivateLayout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var shiftPreview by remember { mutableStateOf(false) }
    var sampleBuffer by remember { mutableStateOf("") }

    val rows = remember(useNepaliDigits, showNumberRow) {
        buildList {
            if (showNumberRow) {
                add(KeyboardLayouts.numberRow(useNepaliDigits))
            }
            addAll(
                KeyboardLayouts.getRows(
                    language = InputLanguageMode.TRADITIONAL_NEPALI,
                    layer = KeyboardLayer.ALPHA,
                    useNepaliDigits = useNepaliDigits,
                    splitTablet = false
                )
            )
        }
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp)
            .testTag("traditional_nepali_layout_card"),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Traditional Nepali (Remington Unicode)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Base + Shift dual keycaps with quick matras and conjuncts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilterChip(
                    selected = isActiveMode,
                    onClick = onActivateLayout,
                    label = { Text(if (isActiveMode) "Active" else "Use Layout") },
                    modifier = Modifier.testTag("activate_traditional_nepali_chip")
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sampleBuffer.ifEmpty { "यहाँ परम्परागत कि थिचेर परीक्षण गर्नुहोस्…" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (sampleBuffer.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (sampleBuffer.isNotEmpty()) {
                        TextButton(onClick = { sampleBuffer = "" }) {
                            Text("Clear")
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                TraditionalNepaliQuickBar(
                    isShifted = shiftPreview,
                    accentColor = MaterialTheme.colorScheme.primary,
                    keyBgColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    keyTextColor = MaterialTheme.colorScheme.onSurface,
                    subTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    onToggleShift = { shiftPreview = !shiftPreview },
                    onInsertGlyph = { glyph -> sampleBuffer += glyph }
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val gapDp = 4f
                    val unitWidth = ((maxWidth.value - (gapDp * 9f)) / 10f).coerceAtLeast(16f)
                    val nineKeyInset = ((unitWidth + gapDp) / 2f).dp
                    val sideActionWidth = ((unitWidth * 1.5f) + (gapDp * 0.5f)).dp

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        rows.forEach { row ->
                            val isNineCharRow = row.size == 9 && row.all { it.type == KeyType.CHAR }
                            val isSevenCharActionRow = row.size == 9 &&
                                (row.first().type == KeyType.SHIFT || row.first().type == KeyType.MODE_SYMBOLS) &&
                                row.last().type == KeyType.BACKSPACE

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .then(if (isNineCharRow) Modifier.padding(horizontal = nineKeyInset) else Modifier),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                row.forEachIndexed { index, key ->
                                    val mainGlyph = if (shiftPreview) key.shiftLabel else key.label
                                    val secondaryGlyph = when {
                                        key.type != KeyType.CHAR -> null
                                        shiftPreview -> key.label.takeIf { it != key.shiftLabel }
                                        else -> key.subLabel ?: key.shiftLabel.takeIf { it != key.label }
                                    }
                                    val isAction = key.type != KeyType.CHAR && key.type != KeyType.SPACE
                                    val bg = when {
                                        key.type == KeyType.SHIFT && shiftPreview -> MaterialTheme.colorScheme.primary
                                        key.type == KeyType.ENTER -> MaterialTheme.colorScheme.primaryContainer
                                        isAction -> MaterialTheme.colorScheme.surfaceContainerHighest
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                    val fg = when {
                                        key.type == KeyType.SHIFT && shiftPreview -> MaterialTheme.colorScheme.onPrimary
                                        key.type == KeyType.ENTER -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    val cellModifier = if (isSevenCharActionRow && (index == 0 || index == row.lastIndex)) {
                                        Modifier.width(sideActionWidth)
                                    } else if (isNineCharRow || isSevenCharActionRow) {
                                        Modifier.weight(1f)
                                    } else {
                                        Modifier.weight(key.weight)
                                    }

                                    Surface(
                                        modifier = cellModifier
                                            .fillMaxSize()
                                            .clickable {
                                        when (key.type) {
                                            KeyType.SHIFT -> shiftPreview = !shiftPreview
                                            KeyType.BACKSPACE -> {
                                                if (sampleBuffer.isNotEmpty()) {
                                                    sampleBuffer = sampleBuffer.dropLast(1)
                                                }
                                            }
                                            KeyType.SPACE -> sampleBuffer += " "
                                            KeyType.ENTER -> sampleBuffer += "\n"
                                            KeyType.CHAR, KeyType.COMMA, KeyType.PERIOD -> {
                                                val out = if (shiftPreview) key.shiftOutput else key.output
                                                sampleBuffer += out
                                            }
                                            else -> Unit
                                        }
                                    },
                                shape = RoundedCornerShape(9.dp),
                                color = bg,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            ) {
                                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp)) {
                                    if (!secondaryGlyph.isNullOrBlank()) {
                                        Text(
                                            text = secondaryGlyph,
                                            fontSize = 8.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 2.dp, end = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = when {
                                            key.type == KeyType.SPACE && useNepaliDigits -> "स्पेस (${NepaliUnicodeUtils.toNepaliDigits("1")})"
                                            key.type == KeyType.SPACE -> "स्पेस"
                                            else -> mainGlyph
                                        },
                                        fontSize = if (isAction || mainGlyph.length > 2) 11.sp else 16.sp,
                                        fontWeight = if (key.type == KeyType.CHAR) FontWeight.SemiBold else FontWeight.Medium,
                                        color = fg,
                                        maxLines = 1,
                                        modifier = Modifier.align(Alignment.Center)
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
    }
}
