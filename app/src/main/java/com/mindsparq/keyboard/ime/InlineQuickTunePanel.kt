package com.mindsparq.keyboard.ime

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindsparq.keyboard.core.data.KeySoundProfile
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.di.AppContainer
import com.mindsparq.keyboard.ui.theme.KeyboardPalette
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
internal fun InlineQuickTunePanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    onOpenSettingsApp: (String) -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PanelBackHeader(
            title = "Size, Sound, Icons & Flexibility",
            palette = palette,
            onBack = onClose,
            onResizePanel = {
                scope.launch {
                    container.preferences.update { cur ->
                        val nextExtra = if (cur.panelExtraHeightDp < 40f) 85f else -35f
                        cur.copy(panelExtraHeightDp = nextExtra)
                    }
                }
            }
        ) {
            OutlinedButton(
                onClick = { onOpenSettingsApp("theme_manager") },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(26.dp)
            ) {
                Icon(Icons.Default.Palette, contentDescription = null, tint = palette.accent, modifier = Modifier.size(13.dp))
                Text(" Wallpapers", fontSize = 10.sp, color = palette.accent)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = config.keyPreviewPopupEnabled,
                        onClick = { scope.launch { container.preferences.update { it.copy(keyPreviewPopupEnabled = !it.keyPreviewPopupEnabled) } } },
                        label = { Text("iOS Popup", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = config.keySoundEnabled,
                        onClick = { scope.launch { container.preferences.update { it.copy(keySoundEnabled = !it.keySoundEnabled) } } },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(if (config.keySoundEnabled) "Sound ON" else "Sound OFF", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = config.vibrationEnabled,
                        onClick = { scope.launch { container.preferences.update { it.copy(vibrationEnabled = !it.vibrationEnabled) } } },
                        leadingIcon = { Icon(Icons.Default.Vibration, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(if (config.vibrationEnabled) "Vibrate ON" else "Vibrate OFF", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = config.boldKeyLabels,
                        onClick = { scope.launch { container.preferences.update { it.copy(boldKeyLabels = !it.boldKeyLabels) } } },
                        label = { Text("Bold Keys", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = config.showNumberRow,
                        onClick = { scope.launch { container.preferences.update { it.copy(showNumberRow = !it.showNumberRow) } } },
                        label = { Text("1-9 Row", fontSize = 11.sp) }
                    )
                }
            }
            if (config.keySoundEnabled) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sound:", fontSize = 11.sp, color = palette.keySubText, fontWeight = FontWeight.SemiBold)
                        KeySoundProfile.entries.forEach { profile ->
                            FilterChip(
                                selected = config.keySoundProfile == profile,
                                onClick = {
                                    container.soundEngine.playKey(profile, config.soundVolume, isSpecialKey = false)
                                    scope.launch { container.preferences.update { it.copy(keySoundProfile = profile) } }
                                },
                                label = { Text(profile.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
            item {
                StepperRow(
                    label = "Letter Font Size",
                    valueText = "${config.keyFontSizeSp.roundToInt()} sp",
                    palette = palette,
                    onMinus = { scope.launch { container.preferences.update { it.copy(keyFontSizeSp = (it.keyFontSizeSp - 1.5f).coerceAtLeast(13f)) } } },
                    onPlus = { scope.launch { container.preferences.update { it.copy(keyFontSizeSp = (it.keyFontSizeSp + 1.5f).coerceAtMost(34f)) } } }
                )
            }
            item {
                StepperRow(
                    label = "Key Button Height",
                    valueText = "${config.keyHeightDp.roundToInt()} dp",
                    palette = palette,
                    onMinus = {
                        scope.launch {
                            container.preferences.update { cur ->
                                cur.copy(
                                    keyHeightDp = (cur.keyHeightDp - 3f).coerceIn(
                                        KeyboardGeometryEngine.MIN_ROW_HEIGHT_DP,
                                        KeyboardGeometryEngine.MAX_ROW_HEIGHT_DP
                                    )
                                )
                            }
                        }
                    },
                    onPlus = {
                        scope.launch {
                            container.preferences.update { cur ->
                                cur.copy(
                                    keyHeightDp = (cur.keyHeightDp + 3f).coerceIn(
                                        KeyboardGeometryEngine.MIN_ROW_HEIGHT_DP,
                                        KeyboardGeometryEngine.MAX_ROW_HEIGHT_DP
                                    )
                                )
                            }
                        }
                    }
                )
            }
            item {
                StepperRow(
                    label = "Keyboard Height",
                    valueText = "${config.keyboardHeightDp.roundToInt()} dp",
                    palette = palette,
                    onMinus = {
                        scope.launch {
                            container.preferences.update { cur ->
                                cur.copy(keyboardHeightDp = (cur.keyboardHeightDp - 18f).coerceIn(KeyboardGeometryEngine.MIN_BOARD_HEIGHT_DP, 460f))
                            }
                        }
                    },
                    onPlus = {
                        scope.launch {
                            container.preferences.update { cur ->
                                cur.copy(keyboardHeightDp = (cur.keyboardHeightDp + 18f).coerceIn(KeyboardGeometryEngine.MIN_BOARD_HEIGHT_DP, 460f))
                            }
                        }
                    }
                )
            }
            item {
                StepperRow(
                    label = "Key Width Scale",
                    valueText = "${(config.keyWidthScale * 100).roundToInt()}%",
                    palette = palette,
                    onMinus = { scope.launch { container.preferences.update { it.copy(keyWidthScale = (it.keyWidthScale - 0.04f).coerceAtLeast(0.78f)) } } },
                    onPlus = { scope.launch { container.preferences.update { it.copy(keyWidthScale = (it.keyWidthScale + 0.04f).coerceAtMost(1.18f)) } } }
                )
            }
            item {
                StepperRow(
                    label = "Sub-Label Size",
                    valueText = "${config.subLabelFontSizeSp.roundToInt()} sp",
                    palette = palette,
                    onMinus = { scope.launch { container.preferences.update { it.copy(subLabelFontSizeSp = (it.subLabelFontSizeSp - 1f).coerceAtLeast(7f)) } } },
                    onPlus = { scope.launch { container.preferences.update { it.copy(subLabelFontSizeSp = (it.subLabelFontSizeSp + 1f).coerceAtMost(14f)) } } }
                )
            }
            item {
                StepperRow(
                    label = "Button Gap",
                    valueText = "${config.keySpacingDp} dp",
                    palette = palette,
                    onMinus = { scope.launch { container.preferences.update { it.copy(keySpacingDp = (it.keySpacingDp - 1f).coerceAtLeast(1f)) } } },
                    onPlus = { scope.launch { container.preferences.update { it.copy(keySpacingDp = (it.keySpacingDp + 1f).coerceAtMost(10f)) } } }
                )
            }
            item {
                StepperRow(
                    label = "Toolbar Container Height",
                    valueText = "${config.toolbarHeightDp.roundToInt()} dp",
                    palette = palette,
                    onMinus = { scope.launch { container.preferences.update { it.copy(toolbarHeightDp = (it.toolbarHeightDp - 3f).coerceAtLeast(36f)) } } },
                    onPlus = { scope.launch { container.preferences.update { it.copy(toolbarHeightDp = (it.toolbarHeightDp + 3f).coerceAtMost(68f)) } } }
                )
            }
            item {
                StepperRow(
                    label = "Toolbar Icon Size",
                    valueText = "${config.toolbarIconSizeDp.roundToInt()} dp",
                    palette = palette,
                    onMinus = { scope.launch { container.preferences.update { it.copy(toolbarIconSizeDp = (it.toolbarIconSizeDp - 2f).coerceAtLeast(16f)) } } },
                    onPlus = { scope.launch { container.preferences.update { it.copy(toolbarIconSizeDp = (it.toolbarIconSizeDp + 2f).coerceAtMost(28f)) } } }
                )
            }
            item {
                StepperRow(
                    label = "Panel Container Extra Height",
                    valueText = "${config.panelExtraHeightDp.roundToInt()} dp",
                    palette = palette,
                    onMinus = { scope.launch { container.preferences.update { it.copy(panelExtraHeightDp = (it.panelExtraHeightDp - 20f).coerceAtLeast(-40f)) } } },
                    onPlus = { scope.launch { container.preferences.update { it.copy(panelExtraHeightDp = (it.panelExtraHeightDp + 20f).coerceAtMost(120f)) } } }
                )
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    palette: KeyboardPalette,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Surface(
        color = palette.keyBackground,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.keyText)
                Text(valueText, fontSize = 11.sp, color = palette.accent, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = palette.specialKeyBackground,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onMinus)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease $label", tint = palette.keyText, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    color = palette.accent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onPlus)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, contentDescription = "Increase $label", tint = palette.onAccent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
