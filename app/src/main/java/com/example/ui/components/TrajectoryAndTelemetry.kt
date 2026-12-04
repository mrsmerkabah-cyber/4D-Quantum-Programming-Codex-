package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.codex.MetatronCodex
import com.example.codex.PayloadAnalysis
import com.example.codex.PayloadEntry
import com.example.ui.theme.AbyssalCanvasBottom
import com.example.ui.theme.AbyssalCanvasTop
import com.example.ui.theme.AbyssalWell
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberTint
import com.example.ui.theme.CodexDim
import com.example.ui.theme.CodexText
import com.example.ui.theme.CodexTextMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LineStrong
import com.example.ui.theme.LineSubtle
import com.example.ui.theme.PureAmber
import com.example.ui.theme.QuantumCyan
import com.example.ui.theme.QuantumCyanBright
import com.example.ui.theme.QuantumGreen
import com.example.ui.theme.phaseColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrajectorySection(
    analysis: PayloadAnalysis,
    selectedIndex: Int,
    onSelectNode: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    QuantumPanel(
        title = stringResource(R.string.section_trajectory),
        equation = "geometric path",
        modifier = modifier,
    ) {
        TrajectoryCanvas(
            payload = analysis.payload,
            selectedIndex = selectedIndex,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.15f),
        )

        Spacer(Modifier.height(10.dp))

        if (analysis.payload.isEmpty()) {
            Text(
                text = "no states",
                style = MaterialTheme.typography.bodySmall,
                color = CodexDim,
            )
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                analysis.payload.forEachIndexed { idx, entry ->
                    val s = entry.state
                    val isSelected = entry.index == selectedIndex
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = if (isSelected) AmberTint else AbyssalWell,
                        border = BorderStroke(1.dp, if (isSelected) PureAmber else LineSubtle),
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .clickable { onSelectNode(entry.index) }
                            .testTag("traj_node_${entry.index}"),
                    ) {
                        Text(
                            text = "${entry.index}:${s.char}(${s.x},${s.y})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) PureAmber else QuantumCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                    if (idx < analysis.payload.lastIndex) {
                        Text(
                            text = "→",
                            style = MaterialTheme.typography.labelSmall,
                            color = CodexDim,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${analysis.stats.states} states · ${MetatronCodex.formatDegrees(analysis.stats.phaseSpan)} phase span · max depth z = ${analysis.stats.maxDepth}",
                style = MaterialTheme.typography.labelSmall,
                color = CodexDim,
            )
        }
    }
}

@Composable
fun TrajectoryCanvas(
    payload: List<PayloadEntry>,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val cd = stringResource(R.string.cd_trajectory_canvas)

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .border(1.dp, LineSubtle, MaterialTheme.shapes.small)
            .background(Brush.radialGradient(listOf(AbyssalCanvasTop, AbyssalCanvasBottom)))
            .semantics { contentDescription = cd }
            .testTag("trajectory_canvas"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridSize = min(size.width, size.height) * 0.80f
            val cell = gridSize / 6f
            val ox = (size.width - gridSize) / 2f
            val oy = (size.height - gridSize) / 2f

            for (i in 0..6) {
                drawLine(
                    color = QuantumCyan.copy(alpha = 0.16f),
                    start = Offset(ox + i * cell, oy),
                    end = Offset(ox + i * cell, oy + gridSize),
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    color = QuantumCyan.copy(alpha = 0.16f),
                    start = Offset(ox, oy + i * cell),
                    end = Offset(ox + gridSize, oy + i * cell),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            fun pointOf(entry: PayloadEntry): Offset = Offset(
                x = ox + (entry.state.x - 0.5f) * cell,
                y = oy + (6 - entry.state.y + 0.5f) * cell,
            )

            for (i in 1 until payload.size) {
                val a = pointOf(payload[i - 1])
                val b = pointOf(payload[i])
                drawLine(
                    color = phaseColor(payload[i].state.phi, 0.55f),
                    start = a,
                    end = b,
                    strokeWidth = 2.dp.toPx(),
                )
            }

            for (entry in payload) {
                val p = pointOf(entry)
                val isSelected = entry.index == selectedIndex
                val radius = if (isSelected) 15.dp.toPx() else 12.dp.toPx()
                val col = phaseColor(entry.state.phi, 1f)

                if (isSelected) {
                    drawCircle(color = col.copy(alpha = 0.25f), radius = radius + 6.dp.toPx(), center = p)
                }
                drawCircle(color = AbyssalWell.copy(alpha = 0.92f), radius = radius, center = p)
                drawCircle(
                    color = col,
                    radius = radius,
                    center = p,
                    style = Stroke(width = (if (isSelected) 2.8f else 2.0f).dp.toPx()),
                )

                val layout = textMeasurer.measure(
                    text = entry.index.toString(),
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isSelected) 13.sp else 11.sp,
                        color = col,
                    ),
                )
                drawText(
                    layout,
                    topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f),
                )
            }
        }
    }
}

@Composable
fun DualLayerPayloadTable(
    analysis: PayloadAnalysis,
    selectedIndex: Int,
    onSelectNode: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val countLabel = buildString {
        append("${analysis.payload.size} ${if (analysis.payload.size == 1) "state" else "states"}")
        if (analysis.dropped > 0) append(" · ${analysis.dropped} dropped")
    }

    QuantumPanel(
        title = stringResource(R.string.section_payload_table),
        equation = countLabel,
        modifier = modifier,
    ) {
        if (analysis.payload.isEmpty()) {
            Text(
                text = "Nothing encoded — the codex has no states to show.",
                style = MaterialTheme.typography.bodySmall,
                color = CodexDim,
            )
            return@QuantumPanel
        }

        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier
                    .background(AbyssalWell)
                    .padding(vertical = 8.dp, horizontal = 8.dp),
            ) {
                TableHead("#", 34.dp)
                TableHead("char", 46.dp)
                TableHead("(x, y)", 64.dp)
                TableHead("z", 30.dp)
                TableHead("φ", 68.dp)
                TableHead("w", 72.dp)
                TableHead("pulse", 78.dp)
                TableHead("morse", 72.dp)
            }
            HorizontalDivider(color = LineStrong)

            for (entry in analysis.payload) {
                val s = entry.state
                val isSelected = entry.index == selectedIndex
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(if (isSelected) AmberTint else MaterialTheme.colorScheme.surfaceContainerLowest)
                        .clickable { onSelectNode(entry.index) }
                        .padding(vertical = 10.dp, horizontal = 8.dp)
                        .testTag("payload_row_${entry.index}"),
                ) {
                    TableCell(entry.index.toString(), 34.dp, CodexDim)
                    TableCell(
                        s.char.toString(),
                        46.dp,
                        if (isSelected) PureAmber else QuantumCyanBright,
                        bold = true,
                    )
                    TableCell("(${s.x}, ${s.y})", 64.dp, CodexText)
                    TableCell(s.z.toString(), 30.dp, CodexText)
                    TableCell(MetatronCodex.formatPhase(s.phi), 68.dp, CodexText)
                    Row(
                        modifier = Modifier.width(72.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (s.pure) PureAmber else QuantumGreen),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = MetatronCodex.formatFixed(s.w),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (s.pure) PureAmber else QuantumGreen,
                        )
                    }
                    TableCell(s.pulse, 78.dp, QuantumCyan)
                    TableCell(s.morse, 72.dp, CodexDim)
                }
                HorizontalDivider(color = LineSubtle)
            }
        }
    }
}

@Composable
private fun TableHead(label: String, width: androidx.compose.ui.unit.Dp) {
    Text(
        text = label.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = CodexDim,
        modifier = Modifier.width(width),
    )
}

@Composable
private fun TableCell(
    value: String,
    width: androidx.compose.ui.unit.Dp,
    color: androidx.compose.ui.graphics.Color,
    bold: Boolean = false,
) {
    Text(
        text = value,
        style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        ),
        color = color,
        modifier = Modifier.width(width),
        maxLines = 1,
    )
}

@Composable
fun LayersAndStreamsSection(
    analysis: PayloadAnalysis,
    modifier: Modifier = Modifier,
) {
    val empty = analysis.payload.isEmpty()
    val addresses = if (empty) "—" else analysis.payload.joinToString(" ") { it.state.address }
    val pulses = if (empty) "—" else analysis.payload.joinToString("|") { it.state.pulse }
    val gapless = if (empty) "—" else analysis.payload.joinToString("") { it.state.pulse }
    val morses = if (empty) "—" else analysis.payload.joinToString(" | ") { it.state.morse }

    QuantumPanel(
        title = stringResource(R.string.section_streams),
        equation = "one message · two independent carriers",
        modifier = modifier,
    ) {
        StreamBox("spatial address stream", "6 bits per character", addresses, warn = false)
        StreamBox("pulse executable stream", "dot = 1 · dash = 0", pulses, warn = false)
        StreamBox("gapless concatenation", "ambiguous without separators", gapless, warn = true)
        StreamBox("morse rhythm", "temporal basis", morses, warn = false)

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LayerCheckCard(
                label = "spatial layer",
                decoded = analysis.spatialDecoded.ifEmpty { "—" },
                ok = analysis.spatialOk,
                modifier = Modifier.weight(1f),
            )
            LayerCheckCard(
                label = "pulse layer",
                decoded = analysis.pulseDecoded.ifEmpty { "—" },
                ok = analysis.pulseOk,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StreamBox(
    label: String,
    note: String,
    value: String,
    warn: Boolean,
) {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = CodexDim,
            )
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = CodexDim.copy(alpha = 0.7f),
            )
        }
        Spacer(Modifier.height(4.dp))
        Surface(
            shape = MaterialTheme.shapes.small,
            color = AbyssalWell,
            border = BorderStroke(1.dp, if (warn) AmberBorder else LineSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = if (warn) PureAmber else CodexText,
                modifier = Modifier.padding(10.dp),
            )
        }
    }
}

@Composable
private fun LayerCheckCard(
    label: String,
    decoded: String,
    ok: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = AbyssalWell,
        border = BorderStroke(1.dp, LineSubtle),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = CodexDim,
                )
                Text(
                    text = decoded,
                    style = MaterialTheme.typography.labelLarge,
                    color = QuantumCyanBright,
                )
            }
            Icon(
                imageVector = if (ok) Icons.Filled.Check else Icons.Filled.Close,
                contentDescription = if (ok) "Layer verified" else "Layer mismatch",
                tint = if (ok) QuantumGreen else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelemetryStatsSection(
    analysis: PayloadAnalysis,
    modifier: Modifier = Modifier,
) {
    val stats = analysis.stats
    QuantumPanel(
        title = stringResource(R.string.section_stats),
        equation = "derived from the payload",
        modifier = modifier,
    ) {
        if (stats.states == 0) {
            Text("No states encoded.", style = MaterialTheme.typography.bodySmall, color = CodexDim)
            return@QuantumPanel
        }
        val tiles = listOf(
            Triple("states", stats.states.toString(), false),
            Triple("classical 8-bit", "${stats.classicalBits} bit", false),
            Triple("codex address", "${stats.codexBits} bit", false),
            Triple("density gain", String.format(Locale.US, "%.1f%%", stats.densityGain * 100.0), true),
            Triple("qubits", "${stats.qubitBits} bit", false),
            Triple("max depth z", stats.maxDepth.toString(), false),
            Triple("distinct 4D points", "${stats.distinctPoints}/${stats.states}", false),
            Triple("phase span φ", MetatronCodex.formatDegrees(stats.phaseSpan), false),
            Triple("hypercube vertices", "${stats.distinctDepths}/${stats.vertices}", false),
            Triple("dropped glyphs", analysis.dropped.toString(), false),
            Triple("codex verified", "${analysis.verify.passed}/${analysis.verify.total}", true),
            Triple("pure / superposed", "${stats.pure} / ${stats.superposed}", false),
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = 3,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for ((label, value, accent) in tiles) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = AbyssalWell,
                    border = BorderStroke(1.dp, LineSubtle),
                    modifier = Modifier.weight(1f, fill = true),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = CodexDim,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = value,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (accent) QuantumGreen else QuantumCyanBright,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SuperpositionVectorSection(
    analysis: PayloadAnalysis,
    modifier: Modifier = Modifier,
) {
    val sup = analysis.sup
    QuantumPanel(
        title = stringResource(R.string.section_state_vector),
        equation = "⟨Ψ|Ψ⟩ = 1",
        modifier = modifier,
    ) {
        if (sup.count == 0) {
            Text("No states encoded.", style = MaterialTheme.typography.bodySmall, color = CodexDim)
            return@QuantumPanel
        }
        val termsText = sup.terms.joinToString(" + ") { term ->
            "${MetatronCodex.formatTermCoefficient(term.state.phi)}${term.state.ket}"
        }
        Surface(
            shape = MaterialTheme.shapes.small,
            color = AbyssalWell,
            border = BorderStroke(1.dp, LineSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "|Ψ_K⟩ = e^{iφ_K}|x_K, y_K, z_K⟩",
                style = MaterialTheme.typography.bodySmall,
                color = CodexTextMuted,
                modifier = Modifier.padding(10.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Surface(
            shape = MaterialTheme.shapes.small,
            color = AbyssalWell,
            border = BorderStroke(1.dp, LineStrong),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "|Ψ_tesseract⟩ = (1/√${sup.count})[ $termsText ]",
                style = MaterialTheme.typography.bodySmall,
                color = QuantumCyanBright,
                modifier = Modifier.padding(10.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        val unitNorm = abs(sup.normSquared - 1.0) < 1e-9
        Text(
            text = "normalisation 1/√${sup.count} = ${MetatronCodex.formatFixed(sup.norm, 6)} · ⟨Ψ|Ψ⟩ ${MetatronCodex.formatFixed(sup.normSquared, 9)} · terms ${sup.count} · ${if (unitNorm) "✓ unit norm" else "✕ non-unit norm"}",
            style = MaterialTheme.typography.labelSmall,
            color = if (unitNorm) QuantumGreen else MaterialTheme.colorScheme.error,
        )
    }
}
