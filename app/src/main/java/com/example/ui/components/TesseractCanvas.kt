package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.codex.Vec4
import com.example.ui.theme.AbyssalCanvasBottom
import com.example.ui.theme.AbyssalCanvasTop
import com.example.ui.theme.AbyssalWell
import com.example.ui.theme.CodexDim
import com.example.ui.theme.CodexText
import com.example.ui.theme.CodexTextMuted
import com.example.ui.theme.CyanTint
import com.example.ui.theme.CyanTintStrong
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LineStrong
import com.example.ui.theme.LineSubtle
import com.example.ui.theme.PureAmber
import com.example.ui.theme.QuantumCyan
import com.example.ui.theme.QuantumCyanBright
import com.example.ui.theme.phaseColor
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private const val VIEWER_4D = 3.4
private const val VIEWER_3D = 4.2
private const val GOLDEN_ANGLE = 2.399963229728653

private val TESSERACT_VERTICES: List<Vec4> = List(16) { i ->
    Vec4(
        x = if ((i and 1) != 0) 1.0 else -1.0,
        y = if ((i and 2) != 0) 1.0 else -1.0,
        z = if ((i and 4) != 0) 1.0 else -1.0,
        w = if ((i and 8) != 0) 1.0 else -1.0,
    )
}

private val TESSERACT_EDGES: List<Pair<Int, Int>> = buildList {
    for (a in 0 until 16) {
        for (b in a + 1 until 16) {
            val diff = a xor b
            if (diff == 1 || diff == 2 || diff == 4 || diff == 8) add(a to b)
        }
    }
}

private data class Vec3(val x: Double, val y: Double, val z: Double)

private data class Projected2D(
    val x: Float,
    val y: Float,
    val depth: Double,
)

private data class PlottedNode(
    val x: Float,
    val y: Float,
    val depth: Double,
    val entry: PayloadEntry,
)

private fun rotate4(p: Vec4, xw: Double, yz: Double, xy: Double = 0.2, zw: Double = 0.1): Vec4 {
    var vx = p.x
    var vy = p.y
    var vz = p.z
    var vw = p.w

    if (xw != 0.0) {
        val c = cos(xw)
        val s = sin(xw)
        val nx = vx * c - vw * s
        val nw = vx * s + vw * c
        vx = nx
        vw = nw
    }
    if (yz != 0.0) {
        val c = cos(yz)
        val s = sin(yz)
        val ny = vy * c - vz * s
        val nz = vy * s + vz * c
        vy = ny
        vz = nz
    }
    if (xy != 0.0) {
        val c = cos(xy)
        val s = sin(xy)
        val nx = vx * c - vy * s
        val ny = vx * s + vy * c
        vx = nx
        vy = ny
    }
    if (zw != 0.0) {
        val c = cos(zw)
        val s = sin(zw)
        val nz = vz * c - vw * s
        val nw = vz * s + vw * c
        vz = nz
        vw = nw
    }
    return Vec4(vx, vy, vz, vw)
}

private fun project4(p: Vec4): Vec3 {
    val k = VIEWER_4D / (VIEWER_4D - p.w)
    return Vec3(p.x * k, p.y * k, p.z * k)
}

private fun project3(p: Vec3, width: Float, height: Float, scale: Float): Projected2D {
    val k = VIEWER_3D / (VIEWER_3D - p.z)
    return Projected2D(
        x = (width / 2f + p.x * k * scale).toFloat(),
        y = (height / 2f - p.y * k * scale).toFloat(),
        depth = p.z,
    )
}

@Composable
fun TesseractSection(
    analysis: PayloadAnalysis,
    selectedIndex: Int,
    autoRotate: Boolean,
    resetViewNonce: Int,
    onPickNode: (Int) -> Unit,
    onToggleAutoRotate: () -> Unit,
    onResetView: () -> Unit,
    modifier: Modifier = Modifier,
) {
    QuantumPanel(
        title = stringResource(R.string.section_tesseract),
        equation = "ℝ⁴ = (x, y, z, w)",
        modifier = modifier,
    ) {
        TesseractCanvas(
            payload = analysis.payload,
            selectedIndex = selectedIndex,
            autoRotate = autoRotate,
            resetViewNonce = resetViewNonce,
            onPickNode = onPickNode,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .heightIn(min = 260.dp),
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onToggleAutoRotate,
                border = BorderStroke(1.dp, if (autoRotate) QuantumCyan else LineStrong),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (autoRotate) CyanTintStrong else CyanTint,
                    contentColor = if (autoRotate) QuantumCyan else CodexText,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("auto_rotate_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Autorenew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_auto_rotate),
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            OutlinedButton(
                onClick = onResetView,
                border = BorderStroke(1.dp, LineStrong),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CyanTint,
                    contentColor = CodexText,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reset_view_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_reset_view),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Drag the tesseract to rotate in 4D · Tap a node to collapse & inspect",
            style = MaterialTheme.typography.labelSmall,
            color = CodexDim,
        )

        Spacer(Modifier.height(12.dp))

        val selectedEntry = analysis.payload.firstOrNull { it.index == selectedIndex }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PhaseDialCanvas(
                phi = selectedEntry?.state?.phi ?: 0.0,
                wLabel = selectedEntry?.let { MetatronCodex.formatFixed(it.state.w) } ?: "—",
                modifier = Modifier.size(152.dp),
            )

            SelectedStateReadout(
                analysis = analysis,
                entry = selectedEntry,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun TesseractCanvas(
    payload: List<PayloadEntry>,
    selectedIndex: Int,
    autoRotate: Boolean,
    resetViewNonce: Int,
    onPickNode: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var angleXw by remember { mutableDoubleStateOf(-0.5) }
    var angleYz by remember { mutableDoubleStateOf(0.35) }
    var spinXw by remember { mutableDoubleStateOf(0.0) }
    var spinYz by remember { mutableDoubleStateOf(0.0) }
    var isDragging by remember { mutableStateOf(false) }
    var lastRenderedNodes by remember { mutableStateOf<List<PlottedNode>>(emptyList()) }

    LaunchedEffect(resetViewNonce) {
        if (resetViewNonce > 0) {
            angleXw = -0.5
            angleYz = 0.35
            spinXw = 0.0
            spinYz = 0.0
        }
    }

    LaunchedEffect(autoRotate, isDragging) {
        if (!autoRotate || isDragging) return@LaunchedEffect
        var prevNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (prevNanos != 0L) {
                    val dt = ((frameNanos - prevNanos) / 1_000_000_000.0).coerceAtMost(0.05)
                    angleXw += dt * 0.16
                    angleYz += dt * 0.11
                }
                prevNanos = frameNanos
            }
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val description = stringResource(R.string.cd_tesseract_canvas)

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .border(1.dp, LineSubtle, MaterialTheme.shapes.small)
            .background(Brush.verticalGradient(listOf(AbyssalCanvasTop, AbyssalCanvasBottom)))
            .semantics { contentDescription = description }
            .testTag("tesseract_canvas")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        spinXw += dragAmount.x * 0.008
                        spinYz += dragAmount.y * 0.008
                    },
                )
            }
            .pointerInput(payload) {
                detectTapGestures { offset ->
                    val hitRadiusPx = 28.dp.toPx()
                    val best = lastRenderedNodes.minByOrNull { hypot(it.x - offset.x, it.y - offset.y) }
                    if (best != null && hypot(best.x - offset.x, best.y - offset.y) <= hitRadiusPx) {
                        onPickNode(best.entry.index)
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val scale = min(width, height) * 0.26f
            val totalXw = angleXw + spinXw
            val totalYz = angleYz + spinYz

            val rotatedVertices = TESSERACT_VERTICES.map { v ->
                project3(project4(rotate4(v, totalXw, totalYz)), width, height, scale)
            }
            val minDepth = rotatedVertices.minOf { it.depth }
            val maxDepth = rotatedVertices.maxOf { it.depth }
            val depthSpan = (maxDepth - minDepth).takeIf { it > 1e-6 } ?: 1.0

            // 32 tesseract wireframe edges shaded by depth
            for ((aIdx, bIdx) in TESSERACT_EDGES) {
                val va = rotatedVertices[aIdx]
                val vb = rotatedVertices[bIdx]
                val t = (((va.depth + vb.depth) / 2.0 - minDepth) / depthSpan).toFloat().coerceIn(0f, 1f)
                drawLine(
                    color = QuantumCyan.copy(alpha = 0.08f + 0.28f * t),
                    start = Offset(va.x, va.y),
                    end = Offset(vb.x, vb.y),
                    strokeWidth = (0.7f + t * 0.9f).dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            for (v in rotatedVertices) {
                val t = ((v.depth - minDepth) / depthSpan).toFloat().coerceIn(0f, 1f)
                drawCircle(
                    color = QuantumCyan.copy(alpha = 0.16f + 0.36f * t),
                    radius = (1.3f + t * 1.3f).dp.toPx(),
                    center = Offset(v.x, v.y),
                )
            }

            // Map payload characters into 4D nodes with overlap spreading
            val rawNodes = payload.map { entry ->
                val p = project3(
                    project4(rotate4(MetatronCodex.stateToHypercube(entry.state), totalXw, totalYz)),
                    width,
                    height,
                    scale,
                )
                PlottedNode(p.x, p.y, p.depth, entry)
            }

            val baseRadius = (scale * 0.095f).coerceIn(11.dp.toPx(), 19.dp.toPx())
            val spreadNodes = if (rawNodes.size <= 60) {
                val placed = mutableListOf<PlottedNode>()
                val margin = baseRadius * 1.6f
                for (node in rawNodes) {
                    var nx = node.x
                    var ny = node.y
                    for (other in placed) {
                        if (hypot(other.x - nx, other.y - ny) < baseRadius * 1.5f) {
                            val angle = (node.entry.index * GOLDEN_ANGLE) % (2.0 * PI)
                            nx += (cos(angle) * baseRadius * 1.5f).toFloat()
                            ny += (sin(angle) * baseRadius * 1.5f).toFloat()
                            break
                        }
                    }
                    nx = nx.coerceIn(margin, (width - margin).coerceAtLeast(margin))
                    ny = ny.coerceIn(margin, (height - margin).coerceAtLeast(margin))
                    placed.add(node.copy(x = nx, y = ny))
                }
                placed
            } else {
                rawNodes
            }
            lastRenderedNodes = spreadNodes

            // Trajectory segments + directional arrowheads
            for (i in 1 until spreadNodes.size) {
                val a = spreadNodes[i - 1]
                val b = spreadNodes[i]
                val cStart = phaseColor(a.entry.state.phi, 0.55f)
                val cEnd = phaseColor(b.entry.state.phi, 0.95f)
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(cStart, cEnd),
                        start = Offset(a.x, a.y),
                        end = Offset(b.x, b.y),
                    ),
                    start = Offset(a.x, a.y),
                    end = Offset(b.x, b.y),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                )

                val angle = atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())
                val midX = (a.x + b.x) / 2f
                val midY = (a.y + b.y) / 2f
                val tip = 7.5.dp.toPx()
                val wing = 5.5.dp.toPx()
                val arrowPath = Path().apply {
                    moveTo(midX + (cos(angle) * tip).toFloat(), midY + (sin(angle) * tip).toFloat())
                    lineTo(midX + (cos(angle + 2.5) * wing).toFloat(), midY + (sin(angle + 2.5) * wing).toFloat())
                    lineTo(midX + (cos(angle - 2.5) * wing).toFloat(), midY + (sin(angle - 2.5) * wing).toFloat())
                    close()
                }
                drawPath(path = arrowPath, color = phaseColor(b.entry.state.phi, 1f))
            }

            // Depth-sorted nodes with order index labels
            val ordered = spreadNodes.sortedBy { it.depth }
            for (node in ordered) {
                val s = node.entry.state
                val isSelected = node.entry.index == selectedIndex
                val depthT = ((node.depth - minDepth) / depthSpan).toFloat().coerceIn(0f, 1f)
                val radiusNow = baseRadius * (0.82f + 0.28f * depthT) * (if (isSelected) 1.22f else 1f)
                val nodeColor = phaseColor(s.phi, 1f)
                val center = Offset(node.x, node.y)

                if (isSelected) {
                    drawCircle(
                        color = nodeColor.copy(alpha = 0.22f),
                        radius = radiusNow + 10.dp.toPx(),
                        center = center,
                    )
                    drawCircle(
                        color = nodeColor.copy(alpha = 0.55f),
                        radius = radiusNow + 7.dp.toPx(),
                        center = center,
                        style = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                        ),
                    )
                }

                drawCircle(
                    color = AbyssalWell.copy(alpha = 0.94f),
                    radius = radiusNow,
                    center = center,
                )
                drawCircle(
                    color = phaseColor(s.phi, (0.55f + 0.45f * depthT).coerceIn(0f, 1f)),
                    radius = radiusNow,
                    center = center,
                    style = Stroke(width = (if (isSelected) 2.8f else 2.0f).dp.toPx()),
                )

                val label = node.entry.index.toString()
                val textLayout = textMeasurer.measure(
                    text = label,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = nodeColor,
                    ),
                )
                drawText(
                    textLayoutResult = textLayout,
                    topLeft = Offset(
                        x = node.x - textLayout.size.width / 2f,
                        y = node.y - textLayout.size.height / 2f,
                    ),
                )
            }
        }
    }
}

@Composable
fun PhaseDialCanvas(
    phi: Double,
    wLabel: String,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val cd = stringResource(R.string.cd_phase_dial)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .border(1.dp, LineSubtle, androidx.compose.foundation.shape.CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(AbyssalCanvasTop, AbyssalWell),
                )
            )
            .semantics { contentDescription = cd }
            .testTag("phase_dial_canvas"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = min(size.width, size.height) * 0.34f
            val color = phaseColor(phi, 1f)

            // Outer unit circle + crosshair
            drawCircle(
                color = QuantumCyan.copy(alpha = 0.24f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx()),
            )
            drawLine(
                color = QuantumCyan.copy(alpha = 0.14f),
                start = Offset(cx - r - 6.dp.toPx(), cy),
                end = Offset(cx + r + 6.dp.toPx(), cy),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = QuantumCyan.copy(alpha = 0.14f),
                start = Offset(cx, cy - r - 6.dp.toPx()),
                end = Offset(cx, cy + r + 6.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )

            // Phase arc
            val sweepDeg = -(phi * 180.0 / PI).toFloat()
            if (sweepDeg != 0f) {
                drawArc(
                    color = color.copy(alpha = 0.85f),
                    startAngle = 0f,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Amplitude cos(phi) horizontal projection
            val px = cx + (cos(phi) * r).toFloat()
            val py = cy - (sin(phi) * r).toFloat()

            drawLine(
                color = PureAmber.copy(alpha = 0.85f),
                start = Offset(px, cy),
                end = Offset(px, py),
                strokeWidth = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
            drawLine(
                color = PureAmber.copy(alpha = 0.9f),
                start = Offset(cx, cy),
                end = Offset(px, cy),
                strokeWidth = 2.dp.toPx(),
            )
            drawLine(
                color = color,
                start = Offset(cx, cy),
                end = Offset(px, py),
                strokeWidth = 2.dp.toPx(),
            )
            drawCircle(
                color = color.copy(alpha = 0.35f),
                radius = 9.dp.toPx(),
                center = Offset(px, py),
            )
            drawCircle(
                color = color,
                radius = 4.5.dp.toPx(),
                center = Offset(px, py),
            )

            val axisStyle = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 9.sp,
                color = QuantumCyan.copy(alpha = 0.75f),
            )
            val l0 = textMeasurer.measure("e^i0", axisStyle)
            drawText(l0, topLeft = Offset(cx + r + 3.dp.toPx(), cy - l0.size.height / 2f))

            val lPi = textMeasurer.measure("π", axisStyle)
            drawText(lPi, topLeft = Offset(cx - r - lPi.size.width - 4.dp.toPx(), cy - lPi.size.height / 2f))

            val lHalf = textMeasurer.measure("e^iπ/2", axisStyle)
            drawText(lHalf, topLeft = Offset(cx - lHalf.size.width / 2f, cy - r - lHalf.size.height - 2.dp.toPx()))

            val wMeasure = textMeasurer.measure(
                "w=$wLabel",
                TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = color,
                ),
            )
            drawText(wMeasure, topLeft = Offset(cx - wMeasure.size.width / 2f, cy + r + 4.dp.toPx()))
        }
    }
}

@Composable
fun SelectedStateReadout(
    analysis: PayloadAnalysis,
    entry: PayloadEntry?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = AbyssalWell,
        border = BorderStroke(1.dp, LineSubtle),
    ) {
        if (entry == null) {
            Text(
                text = "Encode a payload to inspect its 4D states.",
                style = MaterialTheme.typography.bodySmall,
                color = CodexDim,
                modifier = Modifier.padding(10.dp),
            )
        } else {
            val s = entry.state
            val phaseText = MetatronCodex.formatPhase(s.phi)
            val degText = MetatronCodex.formatDegrees(s.phi)
            val wStr = MetatronCodex.formatFixed(s.w)
            val complexStr = "(${MetatronCodex.formatFixed(s.w)}, ${MetatronCodex.formatFixed(sin(s.phi))}i)"
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = "${s.char} (${s.x}, ${s.y}, ${s.z}, $wStr)",
                    style = MaterialTheme.typography.labelLarge,
                    color = QuantumCyanBright,
                )
                Text(
                    text = "φ = $phaseText ($degText)",
                    style = MaterialTheme.typography.labelMedium,
                    color = PureAmber,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "|ψ${entry.index}⟩ = ${MetatronCodex.formatTermCoefficient(s.phi)}${s.ket}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CodexTextMuted,
                )
                Text(
                    text = "e^{iφ} = $complexStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = CodexDim,
                )
                Text(
                    text = "${s.dots}d / ${s.dashes}s · z=${s.z} · N=${analysis.sup.count}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CodexDim,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 6.dp),
                    color = LineSubtle,
                )
                ParamRow("x", "${s.x}", "1..6", "col")
                ParamRow("y", "${s.y}", "1..6", "row")
                ParamRow("z", "${s.z}", "1..5", "qubits")
                ParamRow("w", wStr, "−1..+1", "cos φ")
            }
        }
    }
}

@Composable
private fun ParamRow(symbol: String, value: String, range: String, note: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "$symbol=$value",
            style = MaterialTheme.typography.labelSmall,
            color = QuantumCyan,
        )
        Text(
            text = "$range · $note",
            style = MaterialTheme.typography.labelSmall,
            color = CodexDim,
        )
    }
}
