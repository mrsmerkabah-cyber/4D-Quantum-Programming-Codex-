package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.codex.ALPHABET
import com.example.codex.MORSE
import com.example.codex.PayloadEntry
import com.example.codex.SPATIAL_SIZE
import com.example.ui.theme.AbyssalWell
import com.example.ui.theme.AmberTint
import com.example.ui.theme.CodexDim
import com.example.ui.theme.CodexTextMuted
import com.example.ui.theme.CyanTint
import com.example.ui.theme.LineStrong
import com.example.ui.theme.LineSubtle
import com.example.ui.theme.PureAmber
import com.example.ui.theme.QuantumCyan
import com.example.ui.theme.QuantumCyanBright

@Composable
fun SpatialMatrixPanel(
    payload: List<PayloadEntry>,
    selectedIndex: Int,
    onSelectK: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val usedByK = payload.groupBy { it.state.k }

    QuantumPanel(
        title = stringResource(R.string.section_matrix),
        equation = "x = k mod 6 + 1 · y = ⌊k / 6⌋ + 1",
        modifier = modifier,
    ) {
        Text(
            text = "y ↑",
            style = MaterialTheme.typography.labelSmall,
            color = CodexDim,
        )
        Spacer(Modifier.height(4.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            for (y in SPATIAL_SIZE downTo 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    for (x in 1..SPATIAL_SIZE) {
                        val k = (y - 1) * SPATIAL_SIZE + (x - 1)
                        val ch = ALPHABET[k]
                        val entries = usedByK[k].orEmpty()
                        val isUsed = entries.isNotEmpty()
                        val isSelected = entries.any { it.index == selectedIndex }
                        val count = entries.size

                        val containerColor = when {
                            isSelected -> AmberTint
                            isUsed -> CyanTint
                            else -> AbyssalWell
                        }
                        val borderColor = when {
                            isSelected -> PureAmber
                            isUsed -> LineStrong
                            else -> LineSubtle
                        }
                        val charColor = when {
                            isSelected -> PureAmber
                            isUsed -> QuantumCyanBright
                            else -> CodexTextMuted
                        }
                        val morseColor = if (isUsed) QuantumCyan else CodexDim

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = containerColor,
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (isUsed) {
                                        Modifier.clickable { onSelectK(k) }
                                    } else {
                                        Modifier
                                    }
                                )
                                .semantics {
                                    contentDescription = "Matrix cell $ch at x=$x y=$y k=$k morse ${MORSE[ch]}"
                                }
                                .testTag("matrix_cell_$ch"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp),
                            ) {
                                if (count > 1) {
                                    Text(
                                        text = "×$count",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        color = PureAmber,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(end = 2.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = ch.toString(),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = charColor,
                                    )
                                    Text(
                                        text = MORSE[ch].orEmpty(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        color = morseColor,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = "k=$k",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                        color = CodexDim.copy(alpha = 0.7f),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "x →",
                style = MaterialTheme.typography.labelSmall,
                color = CodexDim,
            )
            Text(
                text = "Amber = selected · Cyan = active in payload",
                style = MaterialTheme.typography.labelSmall,
                color = CodexDim,
            )
        }
    }
}
