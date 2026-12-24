package com.mindsparq.keyboard.ime

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.di.AppContainer
import com.mindsparq.keyboard.engine.voice.VoiceCommand
import com.mindsparq.keyboard.engine.voice.VoiceInputController
import com.mindsparq.keyboard.engine.voice.VoiceUiState
import com.mindsparq.keyboard.ui.theme.KeyboardPalette
import kotlinx.coroutines.launch

@Composable
internal fun InlineVoicePanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    voiceController: VoiceInputController?,
    voiceState: VoiceUiState,
    onOpenSettingsApp: (String) -> Unit,
    onSwitchToAi: () -> Unit,
    onSwitchToHandwriting: () -> Unit,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val voiceLangs = listOf(
        VoiceUiState.AUTO_LANGUAGE_TAG to "Auto",
        "ne-NP" to "नेपाली",
        "hi-IN" to "हिन्दी",
        "en-US" to "EN"
    )
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PanelBackHeader(
            title = if (config.voiceLanguageTag == VoiceUiState.AUTO_LANGUAGE_TAG) "Auto Voice" else "Voice",
            palette = palette,
            onBack = { voiceController?.stopListening(); onClose() },
            onResizePanel = onResizePanel
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                voiceLangs.forEach { (tag, label) ->
                    val sel = config.voiceLanguageTag == tag
                    Surface(
                        color = if (sel) palette.accent else palette.keyBackground,
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .clickable {
                                scope.launch { container.preferences.update { it.copy(voiceLanguageTag = tag) } }
                                voiceController?.refreshCapabilities(tag)
                            }
                            .testTag("voice_lang_chip_$tag")
                    ) {
                        Text(
                            label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sel) palette.onAccent else palette.keyText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                color = palette.accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = voiceState.detectedLocaleLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
            val activeScale = if (voiceState.isListening) (62 + (voiceState.rmsDb * 2.5f)).dp else 62.dp
            Box(
                modifier = Modifier
                    .size(activeScale)
                    .clip(CircleShape)
                    .background(if (voiceState.isListening) Color(0xFFDC2626) else palette.accent)
                    .clickable {
                        if (voiceController == null) return@clickable
                        if (!voiceState.hasMicPermission) {
                            onOpenSettingsApp("voice_settings")
                            return@clickable
                        }
                        if (voiceState.isListening) {
                            voiceController.stopListening()
                        } else {
                            voiceController.startListening(
                                languageTag = config.voiceLanguageTag,
                                preferOffline = config.preferOfflineVoice,
                                keyboardLanguageHint = config.activeLanguage.code,
                                onTranscriptReady = { text -> bridge.commitText("$text ") },
                                onVoiceCommand = { cmd ->
                                    when (cmd) {
                                        VoiceCommand.DeleteLastWord -> bridge.deleteLastWord()
                                        VoiceCommand.DeleteLastSentence -> bridge.deleteLastSentence()
                                        VoiceCommand.NewParagraph -> bridge.commitText("\n\n")
                                        VoiceCommand.AddComma -> bridge.commitText(", ")
                                        VoiceCommand.AddFullStop -> bridge.commitText(
                                            VoiceInputController.fullStopForContext(
                                                voiceLanguageTag = config.voiceLanguageTag,
                                                activeLanguageCode = config.activeLanguage.code,
                                                lastTranscript = voiceState.finalText
                                            )
                                        )
                                        VoiceCommand.MakeProfessional, VoiceCommand.TranslateToEnglish -> onSwitchToAi()
                                    }
                                }
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (voiceState.isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Voice Mic",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }

            Text(
                text = when {
                    voiceController == null -> "Tap Voice Settings to grant mic & test dictation."
                    !voiceState.hasMicPermission -> "Tap Mic button to grant Microphone permission in Voice Settings."
                    voiceState.isListening -> voiceState.partialText.ifBlank { "Speak Nepali, Hindi, or English..." }
                    voiceState.errorMessage != null -> voiceState.errorMessage
                    voiceState.finalText.isNotBlank() -> "Heard: \"${voiceState.finalText}\""
                    else -> "Speak naturally in नेपाली, हिन्दी, or English — auto-detected!"
                },
                fontSize = 12.sp,
                color = palette.keyText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!voiceState.hasMicPermission) {
                Button(
                    onClick = { onOpenSettingsApp("voice_settings") },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text("Grant Mic Permission", fontSize = 11.sp, color = palette.onAccent)
                }
            } else {
                OutlinedButton(
                    onClick = onSwitchToHandwriting,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.Draw, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Text(" S-Pen Pad", fontSize = 11.sp, color = palette.accent)
                }
                OutlinedButton(
                    onClick = onSwitchToAi,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text("Polish w/ AI", fontSize = 11.sp, color = palette.accent)
                }
            }
        }
    }
}
