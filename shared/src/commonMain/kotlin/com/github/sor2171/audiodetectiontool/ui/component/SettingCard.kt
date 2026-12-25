package com.github.sor2171.audiodetectiontool.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.audio_quality
import audiodetectiontool.shared.generated.resources.buffer_size
import audiodetectiontool.shared.generated.resources.done
import audiodetectiontool.shared.generated.resources.invalid_frequency
import audiodetectiontool.shared.generated.resources.note_style
import audiodetectiontool.shared.generated.resources.reference_pitch
import audiodetectiontool.shared.generated.resources.settings
import com.github.sor2171.audiodetectiontool.core.entity.NoteNameStyle
import com.github.sor2171.audiodetectiontool.core.utils.Const
import org.jetbrains.compose.resources.stringResource
import space.kodio.core.AudioQuality
import kotlin.math.abs

private val referencePitchPresets = listOf(432f, 440f, 442f)

private fun formatFrequencyText(frequency: Float): String {
    return if (frequency % 1f == 0f) {
        frequency.toInt().toString()
    } else {
        frequency.toString()
    }
}

@Composable
fun SettingCard(
    selectedBufferSize: Int,
    selectedQuality: AudioQuality,
    selectedStyle: NoteNameStyle,
    a4Frequency: Float,
    onStyleChange: (NoteNameStyle) -> Unit,
    onQualityChange: (AudioQuality) -> Unit,
    onBufferSizeChange: (Int) -> Unit,
    onFrequencyChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    onDismiss: (() -> Unit)? = null
) {
    var bufferSizeExpanded by remember { mutableStateOf(false) }
    var qualityExpanded by remember { mutableStateOf(false) }
    var frequencyText by remember { mutableStateOf(formatFrequencyText(a4Frequency)) }
    var isFrequencyError by remember { mutableStateOf(false) }

    LaunchedEffect(a4Frequency) {
        val parsed = frequencyText.toFloatOrNull()
        if (parsed == null || abs(parsed - a4Frequency) > 0.001f) {
            frequencyText = formatFrequencyText(a4Frequency)
            isFrequencyError = false
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (showHeader) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(Res.string.settings),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (onDismiss != null) {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(Res.string.done))
                        }
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.buffer_size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ButtonAndDropDownMenu(
                    onClick = { bufferSizeExpanded = true },
                    displayText = "$selectedBufferSize",
                    menuText = { Text("$it") },
                    expanded = bufferSizeExpanded,
                    onDismissRequest = { bufferSizeExpanded = false },
                    onClickMenu = onBufferSizeChange,
                    entries = Const.bufferSizes.toList()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.audio_quality),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ButtonAndDropDownMenu(
                    onClick = { qualityExpanded = true },
                    displayText = "${selectedQuality.format.sampleRate} Hz",
                    menuText = { Text("${it.format.sampleRate} Hz") },
                    expanded = qualityExpanded,
                    onDismissRequest = { qualityExpanded = false },
                    onClickMenu = onQualityChange,
                    entries = AudioQuality.entries
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.note_style),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoteNameStyle.entries.forEach { style ->
                        val symbol = Const.symbolOfNoteStyle[style].orEmpty()
                        FilterChip(
                            selected = selectedStyle == style,
                            onClick = { onStyleChange(style) },
                            label = {
                                Text(
                                    text = symbol,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            },
                            elevation = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val styleSymbol = Const.symbolOfNoteStyle[selectedStyle] ?: "A4"
                Text(
                    text = "${stringResource(Res.string.reference_pitch)} ($styleSymbol)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = frequencyText,
                    onValueChange = { input ->
                        frequencyText = input
                        val parsed = input.toFloatOrNull()
                        if (parsed != null && parsed in 200f..1000f) {
                            isFrequencyError = false
                            onFrequencyChange(parsed)
                        } else {
                            isFrequencyError = true
                        }
                    },
                    singleLine = true,
                    isError = isFrequencyError,
                    suffix = { Text("Hz") },
                    supportingText = if (isFrequencyError) {
                        { Text(stringResource(Res.string.invalid_frequency)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    referencePitchPresets.forEach { preset ->
                        FilterChip(
                            selected = abs(a4Frequency - preset) < 0.01f,
                            onClick = {
                                frequencyText = formatFrequencyText(preset)
                                isFrequencyError = false
                                onFrequencyChange(preset)
                            },
                            label = {
                                Text(
                                    text = "${preset.toInt()} Hz",
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            },
                            elevation = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    selectedBufferSize: Int,
    selectedQuality: AudioQuality,
    selectedStyle: NoteNameStyle,
    a4Frequency: Float,
    onStyleChange: (NoteNameStyle) -> Unit,
    onQualityChange: (AudioQuality) -> Unit,
    onBufferSizeChange: (Int) -> Unit,
    onFrequencyChange: (Float) -> Unit,
    onDismissRequest: () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        SettingCard(
            selectedBufferSize = selectedBufferSize,
            selectedQuality = selectedQuality,
            selectedStyle = selectedStyle,
            a4Frequency = a4Frequency,
            onStyleChange = onStyleChange,
            onQualityChange = onQualityChange,
            onBufferSizeChange = onBufferSizeChange,
            onFrequencyChange = onFrequencyChange,
            onDismiss = onDismissRequest,
            modifier = Modifier.widthIn(max = 420.dp)
        )
    }
}

@Preview
@Composable
private fun SettingCardPreview() {
    MaterialTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            SettingCard(
                selectedBufferSize = 4096,
                selectedStyle = NoteNameStyle.Scientific,
                selectedQuality = AudioQuality.Standard,
                a4Frequency = 440f,
                onBufferSizeChange = {},
                onQualityChange = {},
                onStyleChange = {},
                onFrequencyChange = {}
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}
