package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.codex.DecodeResult
import com.example.codex.MetatronCodex
import com.example.codex.MetatronTranslate
import com.example.codex.PayloadAnalysis
import com.example.codex.REFERENCE_PAYLOAD
import com.example.codex.WireFormat
import com.example.codex.WireFormatVerification
import com.example.ui.theme.AbyssalWell
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberTint
import com.example.ui.theme.CodexDim
import com.example.ui.theme.CodexText
import com.example.ui.theme.CodexTextMuted
import com.example.ui.theme.CyanTint
import com.example.ui.theme.CyanTintStrong
import com.example.ui.theme.GreenBorder
import com.example.ui.theme.GreenTint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LineStrong
import com.example.ui.theme.LineSubtle
import com.example.ui.theme.PureAmber
import com.example.ui.theme.QuantumCyan
import com.example.ui.theme.QuantumCyanBright
import com.example.ui.theme.QuantumGreen
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranslatorPanel(
    translatorInput: String,
    selectedFormat: WireFormat?,
    decodeResult: DecodeResult?,
    analysis: PayloadAnalysis,
    wireVerification: WireFormatVerification,
    onInputChange: (String) -> Unit,
    onSelectFormat: (WireFormat?) -> Unit,
    onDecode: () -> Unit,
    onDecodeAndLoad: () -> Unit,
    onExample: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var copiedFormatId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedFormatId) {
        if (copiedFormatId != null) {
            delay(1300)
            copiedFormatId = null
        }
    }

    QuantumPanel(
        title = stringResource(R.string.section_translator),
        equation = "foreign vectors → payload → codex",
        modifier = modifier,
    ) {
        Text(
            text = "Paste a carrier from any system speaking the codex — Morse, pulse bits, 6-bit addresses, k indices, x,y pairs, x,y,z,w vectors, bitstreams, or JSON state objects.",
            style = MaterialTheme.typography.bodySmall,
            color = CodexDim,
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = translatorInput,
            onValueChange = onInputChange,
            minLines = 3,
            maxLines = 5,
            placeholder = {
                Text(
                    text = WireFormat.MORSE.example,
                    style = MaterialTheme.typography.bodySmall,
                    color = CodexDim,
                )
            },
            textStyle = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                color = CodexText,
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = QuantumCyan,
                unfocusedBorderColor = LineStrong,
                focusedContainerColor = AbyssalWell,
                unfocusedContainerColor = AbyssalWell,
                cursorColor = QuantumCyan,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("translator_input"),
        )

        Spacer(Modifier.height(8.dp))

        // Format selector row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FormatFilterChip(
                label = "auto-detect",
                selected = selectedFormat == null,
                onClick = { onSelectFormat(null) },
                tag = "format_chip_auto",
            )
            for (fmt in WireFormat.entries) {
                FormatFilterChip(
                    label = fmt.label,
                    selected = selectedFormat == fmt,
                    onClick = { onSelectFormat(fmt) },
                    tag = "format_chip_${fmt.id}",
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Button(
                onClick = onDecode,
                colors = ButtonDefaults.buttonColors(
                    containerColor = QuantumCyan,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("translator_decode_button"),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_decode), style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = onDecodeAndLoad,
                border = BorderStroke(1.dp, LineStrong),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CyanTint,
                    contentColor = CodexText,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("translator_decode_load_button"),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, tint = QuantumCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_decode_load), style = MaterialTheme.typography.labelMedium)
            }

            OutlinedButton(
                onClick = onExample,
                border = BorderStroke(1.dp, LineStrong),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CyanTint,
                    contentColor = CodexText,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("translator_example_button"),
            ) {
                Icon(Icons.Filled.Science, contentDescription = null, tint = QuantumCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_example), style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(Modifier.height(12.dp))

        DecodeDiagnosticsBlock(
            result = decodeResult,
            onSelectAlternative = { altFmt -> onSelectFormat(altFmt) },
        )

        Spacer(Modifier.height(14.dp))
        Text(
            text = "EMIT LOADED PAYLOAD AS…",
            style = MaterialTheme.typography.labelSmall,
            color = CodexDim,
        )
        Spacer(Modifier.height(8.dp))

        if (analysis.states.isEmpty()) {
            Text(
                text = "Nothing loaded — encode a payload above or decode one here.",
                style = MaterialTheme.typography.bodySmall,
                color = CodexDim,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (format in WireFormat.entries) {
                    val wire = MetatronTranslate.encodePayload(analysis.states, format)
                    val shown = if (wire.length > 220) "${wire.take(220)}…" else wire
                    val isCopied = copiedFormatId == format.id

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = AbyssalWell,
                        border = BorderStroke(1.dp, LineSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = format.label.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = QuantumCyanBright,
                                    )
                                    Text(
                                        text = format.blurb,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CodexDim,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(wire))
                                        copiedFormatId = format.id
                                    },
                                    border = BorderStroke(1.dp, if (isCopied) GreenBorder else LineStrong),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isCopied) GreenTint else CyanTint,
                                        contentColor = if (isCopied) QuantumGreen else CodexText,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("copy_wire_${format.id}"),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(if (isCopied) R.string.action_copied else R.string.action_copy),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = shown,
                                style = MaterialTheme.typography.bodySmall,
                                color = QuantumCyan,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "${WireFormat.entries.size} wire formats · round-trip self-test ${wireVerification.passed}/${wireVerification.total} passed · ambiguous pulse stream has %,d readings for “$REFERENCE_PAYLOAD” — redundancy, not a bug"
                .format(wireVerification.referenceParseCount),
            style = MaterialTheme.typography.labelSmall,
            color = CodexDim,
        )
    }
}

@Composable
private fun FormatFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CyanTintStrong,
            selectedLabelColor = QuantumCyan,
            containerColor = AbyssalWell,
            labelColor = CodexTextMuted,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = LineSubtle,
            selectedBorderColor = QuantumCyan,
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DecodeDiagnosticsBlock(
    result: DecodeResult?,
    onSelectAlternative: (WireFormat) -> Unit,
) {
    if (result == null) {
        Text("Paste a carrier and press Decode.", style = MaterialTheme.typography.bodySmall, color = CodexDim)
        return
    }
    if (result.text.isEmpty() && result.cells.isEmpty()) {
        Text(
            text = result.error ?: "nothing decoded",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
        return
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DiagChip(result.formatLabel, borderColor = LineStrong, textColor = QuantumCyan)
        when {
            result.layerChecks == 0 -> DiagChip("single carrier — no 2nd layer", LineSubtle, CodexDim)
            result.layerDisagreements == 0 -> DiagChip("${result.layerChecks} layer check(s) agree", GreenBorder, QuantumGreen)
            else -> DiagChip("${result.layerDisagreements}/${result.layerChecks} layer disagree", AmberBorder, PureAmber)
        }
        result.ambiguity?.let { amb ->
            if (amb > 1L) DiagChip("ambiguous ($amb readings)", AmberBorder, PureAmber)
        }
        DiagChip("${result.text.length} char(s)", LineSubtle, CodexDim)
    }

    if (result.reason.isNotBlank()) {
        Spacer(Modifier.height(4.dp))
        Text(
            text = result.reason,
            style = MaterialTheme.typography.labelSmall,
            color = CodexDim,
        )
    }

    Spacer(Modifier.height(8.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CyanTint, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = result.text.ifEmpty { "—" },
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = QuantumCyanBright,
            modifier = Modifier.testTag("translator_decoded_output"),
        )
    }

    for (err in result.errors) {
        Spacer(Modifier.height(4.dp))
        Text(text = "• $err", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
    }
    for (warn in result.warnings) {
        Spacer(Modifier.height(4.dp))
        Text(text = "• $warn", style = MaterialTheme.typography.labelSmall, color = PureAmber)
    }

    if (result.cells.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AbyssalWell, MaterialTheme.shapes.small)
                .horizontalScroll(rememberScrollState())
                .padding(8.dp),
        ) {
            Row(modifier = Modifier.padding(bottom = 4.dp)) {
                Text("#", style = MaterialTheme.typography.labelSmall, color = CodexDim, modifier = Modifier.width(26.dp))
                Text("CARRIER", style = MaterialTheme.typography.labelSmall, color = CodexDim, modifier = Modifier.width(78.dp))
                Text("CH", style = MaterialTheme.typography.labelSmall, color = CodexDim, modifier = Modifier.width(30.dp))
                Text("X,Y,Z", style = MaterialTheme.typography.labelSmall, color = CodexDim, modifier = Modifier.width(56.dp))
                Text("MORSE", style = MaterialTheme.typography.labelSmall, color = CodexDim, modifier = Modifier.width(64.dp))
                Text("CHECK", style = MaterialTheme.typography.labelSmall, color = CodexDim, modifier = Modifier.width(180.dp))
            }
            HorizontalDivider(color = LineSubtle)
            result.cells.forEachIndexed { idx, cell ->
                val state = cell.state
                Row(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, color = CodexDim, modifier = Modifier.width(26.dp))
                    Text(cell.token, style = MaterialTheme.typography.labelSmall, color = CodexText, modifier = Modifier.width(78.dp), maxLines = 1)
                    if (cell.error != null || state == null) {
                        Text(
                            text = cell.error ?: "error",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        Text(cell.char.toString(), style = MaterialTheme.typography.labelSmall, color = QuantumCyan, modifier = Modifier.width(30.dp))
                        Text("${state.x},${state.y},${state.z}", style = MaterialTheme.typography.labelSmall, color = CodexText, modifier = Modifier.width(56.dp))
                        Text(state.morse, style = MaterialTheme.typography.labelSmall, color = CodexDim, modifier = Modifier.width(64.dp))
                        Text(cell.note.ifEmpty { "k=${state.k} · w=${MetatronCodex.formatFixed(state.w)}" }, style = MaterialTheme.typography.labelSmall, color = CodexDim)
                    }
                }
            }
        }
    }

    if (result.alternatives.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Other readings:",
                style = MaterialTheme.typography.labelSmall,
                color = CodexDim,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            for (alt in result.alternatives) {
                OutlinedButton(
                    onClick = { onSelectAlternative(alt.format) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, LineSubtle),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("as ${alt.format.id}", style = MaterialTheme.typography.labelSmall, color = QuantumCyan)
                }
            }
        }
    }
}

@Composable
private fun DiagChip(
    text: String,
    borderColor: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
) {
    Surface(
        shape = CircleShape,
        color = AbyssalWell,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
