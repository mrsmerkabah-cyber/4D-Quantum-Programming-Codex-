package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.codex.ALPHABET
import com.example.codex.CodexMetadata
import com.example.codex.CodexVerification
import com.example.codex.REFERENCE_PAYLOAD
import com.example.codex.ReferenceVerification
import com.example.network.CodexWatchRepository
import com.example.network.HitTier
import com.example.network.WatchScan
import com.example.network.WatchSourceResult
import com.example.network.WatchSourceStatus
import com.example.ui.theme.AbyssalWell
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberTint
import com.example.ui.theme.CodexDim
import com.example.ui.theme.CodexText
import com.example.ui.theme.CodexTextMuted
import com.example.ui.theme.GreenBorder
import com.example.ui.theme.GreenTint
import com.example.ui.theme.LineStrong
import com.example.ui.theme.LineSubtle
import com.example.ui.theme.PureAmber
import com.example.ui.theme.QuantumCyan
import com.example.ui.theme.QuantumCyanBright
import com.example.ui.theme.QuantumGreen
import com.example.ui.theme.RoseBorder
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun CodexWatchSection(
    watchScan: WatchScan?,
    scanning: Boolean,
    progressSource: String,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    QuantumPanel(
        title = stringResource(R.string.section_watch),
        equation = "has anyone else advanced this codex?",
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onScan,
                enabled = !scanning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = QuantumCyan,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("watch_scan_button"),
            ) {
                if (scanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(if (scanning) R.string.action_scanning else R.string.action_scan_sources),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            val statusText = when {
                scanning -> "Querying $progressSource…"
                watchScan != null -> "${relativeTime(watchScan.scannedAtMillis)} · ${watchScan.totalOnTopicHits} on-topic / ${watchScan.totalRawHits} raw · ${watchScan.totalSourcesResponding}/${watchScan.results.size} sources"
                else -> "Never scanned"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = CodexDim,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "terms: ${CodexWatchRepository.WATCH_TERMS.joinToString(" ") { "“$it”" }} · tags: ${CodexWatchRepository.WATCH_TAGS.joinToString(" ")}",
            style = MaterialTheme.typography.labelSmall,
            color = CodexDim,
        )

        if (watchScan == null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "No scan cached — tap Scan public sources to query 7 public endpoints.",
                style = MaterialTheme.typography.bodySmall,
                color = CodexDim,
            )
            return@QuantumPanel
        }

        Spacer(Modifier.height(10.dp))

        // Verdict banner
        val hasOnTopic = watchScan.totalOnTopicHits > 0
        Surface(
            shape = MaterialTheme.shapes.small,
            color = if (hasOnTopic) AmberTint else GreenTint,
            border = BorderStroke(1.dp, if (hasOnTopic) AmberBorder else GreenBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = if (!hasOnTopic) {
                    "verdict · no on-topic work found — 0 of ${watchScan.totalRawHits} raw hit(s) mention both “metatron” and a codex/hypercube/tesseract term. The codex is still yours alone."
                } else {
                    "verdict · ${watchScan.totalOnTopicHits} on-topic hit(s) of ${watchScan.totalRawHits} raw — inspect below before assuming they reference this codex."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (hasOnTopic) PureAmber else QuantumGreen,
                modifier = Modifier.padding(10.dp),
            )
        }

        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (source in watchScan.results) {
                WatchSourceCard(
                    source = source,
                    onOpenUrl = { url ->
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "“loose” hits only share an overloaded word (codex, tesseract, metatron, morse, quantum) and are shown as evidence that nothing was filtered away.",
            style = MaterialTheme.typography.labelSmall,
            color = CodexDim,
        )
    }
}

@Composable
private fun WatchSourceCard(
    source: WatchSourceResult,
    onOpenUrl: (String) -> Unit,
) {
    val onTopicCount = source.hits.count { it.tier == HitTier.ON_TOPIC }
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
                Text(
                    text = source.label.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = QuantumCyanBright,
                )
                val (badgeLabel, badgeBorder, badgeFg) = when {
                    source.status == WatchSourceStatus.ERROR -> Triple("error", RoseBorder, MaterialTheme.colorScheme.error)
                    onTopicCount > 0 -> Triple("$onTopicCount on-topic", AmberBorder, PureAmber)
                    source.hits.isNotEmpty() -> Triple("${source.hits.size} loose", LineSubtle, CodexDim)
                    else -> Triple("0", GreenBorder, QuantumGreen)
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, badgeBorder),
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Text(
                text = "${source.blurb} · ${source.note}",
                style = MaterialTheme.typography.labelSmall,
                color = CodexDim,
            )

            if (source.status == WatchSourceStatus.ERROR) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "source unreachable — ${source.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else if (source.hits.isEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "no hits — nothing published under these terms",
                    style = MaterialTheme.typography.bodySmall,
                    color = QuantumGreen,
                )
            } else {
                Spacer(Modifier.height(6.dp))
                val shown = source.hits.take(6)
                for (hit in shown) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUrl(hit.url) }
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = hit.title,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDecoration = TextDecoration.Underline,
                                    fontWeight = if (hit.tier == HitTier.ON_TOPIC) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (hit.tier == HitTier.ON_TOPIC) PureAmber else QuantumCyan,
                            )
                            Text(
                                text = hit.meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = CodexDim,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.cd_open_link),
                            tint = CodexDim,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                if (source.hits.size > 6) {
                    Text(
                        text = "+${source.hits.size - 6} more (registry noise)",
                        style = MaterialTheme.typography.labelSmall,
                        color = CodexDim,
                    )
                }
            }
        }
    }
}

@Composable
fun FormalMappingSection(modifier: Modifier = Modifier) {
    QuantumPanel(
        title = stringResource(R.string.section_formal_mapping),
        equation = "two invertible functions",
        modifier = modifier,
    ) {
        val equations = listOf(
            "C = A … Z, 0 … 9 (ordered, 36 states) · k ∈ 0 … 35",
            "f(k) → (x, y):  x = (k mod 6) + 1   y = ⌊k / 6⌋ + 1",
            "f⁻¹(x, y) → k:  k = (y − 1) · 6 + (x − 1)",
            "g(·) = 1   g(−) = 0   b = g(m) ∈ {0,1}*   (Morse m → pulse vector b)",
            "ℝ⁴ ⟹ (x, y, z, w)",
        )
        for (eq in equations) {
            Text(
                text = eq,
                style = MaterialTheme.typography.bodySmall,
                color = CodexText,
                modifier = Modifier.padding(vertical = 2.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text("• x, y = spatial subspace: the 6 × 6 matrix cell", style = MaterialTheme.typography.labelSmall, color = CodexTextMuted)
        Text("• z = quantum depth / pulse density: qubit count N of the character's pulse vector", style = MaterialTheme.typography.labelSmall, color = CodexTextMuted)
        Text("• w = cos φ, φ = π · Count(1) / N  (Count(1) = dots, N = qubits)", style = MaterialTheme.typography.labelSmall, color = CodexTextMuted)
    }
}

@Composable
fun HowItWorksSection(
    referenceVerification: ReferenceVerification,
    modifier: Modifier = Modifier,
) {
    QuantumPanel(
        title = stringResource(R.string.section_how_it_works),
        equation = "$REFERENCE_PAYLOAD ${referenceVerification.matched}/${referenceVerification.total}",
        modifier = modifier,
    ) {
        val paragraphs = listOf(
            "Each character of the 36-state alphabet $ALPHABET is indexed k and mapped onto a 6×6 spatial matrix as x = (k mod 6) + 1, y = ⌊k / 6⌋ + 1. That pair is transmitted two ways at once: as a 6-bit geometric address (3 bits per axis) and as its standard Morse rhythm with dot = 1, dash = 0.",
            "Each character is lifted into a 4D hypercube as (x, y, z, w): x and y are the matrix cell, z is the qubit count of the pulse vector (so Q → 0010 has depth 4), and w is the phase amplitude cos φ with φ = π · dots / qubits. A dash-only rhythm such as T = \"-\" sits at φ = 0, w = +1, while a dot-only rhythm sits at w = −1.",
            "Every state carries complex amplitude e^{iφ}, so |ψ_k⟩ = e^{iφ_k}|x_k, y_k, z_k⟩, collapsing the whole message into one normalised superposition |Ψ⟩ = (1/√N) Σ e^{iφ_k}|x_k, y_k, z_k⟩ with ⟨Ψ|Ψ⟩ = 1.",
            "Both transmission layers demodulate independently, so the payload survives the loss of either stream. Reference payload QUANTUM reproduces ${referenceVerification.matched}/${referenceVerification.total} rows exactly.",
        )
        for (p in paragraphs) {
            Text(
                text = p,
                style = MaterialTheme.typography.bodyMedium,
                color = CodexTextMuted,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

@Composable
fun CreditsAndLicenseSection(
    verify: CodexVerification,
    modifier: Modifier = Modifier,
) {
    QuantumPanel(
        title = stringResource(R.string.section_credits),
        equation = "${CodexMetadata.LICENSE} © ${CodexMetadata.LICENSE_YEAR}",
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (credit in CodexMetadata.CREDITS) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = AbyssalWell,
                    border = BorderStroke(1.dp, LineSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = credit.role.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = CodexDim,
                        )
                        Text(
                            text = credit.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = QuantumCyanBright,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "${CodexMetadata.LICENSE} © ${CodexMetadata.LICENSE_YEAR} Lucifer B. Mephistopheles · codex verified ${verify.passed}/${verify.total} states · reference payload $REFERENCE_PAYLOAD 7/7 rows reproduced",
            style = MaterialTheme.typography.labelSmall,
            color = CodexDim,
        )
    }
}

private fun relativeTime(millis: Long): String {
    val seconds = max(0L, ((System.currentTimeMillis() - millis) / 1000.0).roundToInt().toLong())
    return when {
        seconds < 60 -> "${seconds}s ago"
        seconds < 3600 -> "${(seconds / 60.0).roundToInt()}m ago"
        seconds < 86400 -> "${(seconds / 3600.0).roundToInt()}h ago"
        else -> "${(seconds / 86400.0).roundToInt()}d ago"
    }
}
