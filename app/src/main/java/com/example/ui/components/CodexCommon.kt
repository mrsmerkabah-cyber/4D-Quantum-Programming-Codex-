package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.codex.CodexVerification
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberTint
import com.example.ui.theme.CodexDim
import com.example.ui.theme.CodexText
import com.example.ui.theme.CodexTextMuted
import com.example.ui.theme.CyanTint
import com.example.ui.theme.GreenBorder
import com.example.ui.theme.GreenTint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LineStrong
import com.example.ui.theme.LineSubtle
import com.example.ui.theme.PureAmber
import com.example.ui.theme.QuantumCyan
import com.example.ui.theme.QuantumGreen
import com.example.ui.theme.RoseBorder
import com.example.ui.theme.RoseTint

@Composable
fun QuantumPanel(
    title: String,
    modifier: Modifier = Modifier,
    equation: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, LineSubtle),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainer,
                            MaterialTheme.colorScheme.surfaceContainerLow,
                        )
                    )
                )
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = QuantumCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!equation.isNullOrBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = equation,
                        style = MaterialTheme.typography.labelSmall,
                        color = CodexDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                thickness = 1.dp,
                color = LineSubtle,
            )
            content()
        }
    }
}

@Composable
fun HeroBanner(
    verify: CodexVerification,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, LineSubtle),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.radialGradient(
                        colors = listOf(CyanTint, MaterialTheme.colorScheme.surfaceContainerLow),
                        radius = 650f,
                    )
                )
                .padding(16.dp),
        ) {
            Text(
                text = stringResource(R.string.codex_eyebrow),
                style = MaterialTheme.typography.labelSmall,
                color = CodexDim,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.codex_title),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.codex_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = CodexTextMuted,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VerificationPill(verify = verify)
            }
        }
    }
}

@Composable
fun VerificationPill(verify: CodexVerification) {
    val bg = if (verify.ok) GreenTint else RoseTint
    val border = if (verify.ok) GreenBorder else RoseBorder
    val fg = if (verify.ok) QuantumGreen else MaterialTheme.colorScheme.error
    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (verify.ok) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "codex verified ${verify.passed}/${verify.total} states",
                style = MaterialTheme.typography.labelMedium,
                color = fg,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EncoderBar(
    payloadInput: String,
    statusMessage: String,
    statusIsPositive: Boolean,
    onInputChange: (String) -> Unit,
    onEncode: () -> Unit,
    onMeasure: () -> Unit,
    onRandom: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, LineSubtle),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = payloadInput,
                    onValueChange = { onInputChange(it.uppercase()) },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.payload_placeholder),
                            style = MaterialTheme.typography.bodySmall,
                            color = CodexDim,
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = CodexText,
                    ),
                    trailingIcon = {
                        if (payloadInput.isNotEmpty()) {
                            IconButton(
                                onClick = { onInputChange("") },
                                modifier = Modifier.testTag("clear_payload_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_clear_input),
                                    tint = CodexDim,
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onEncode() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = QuantumCyan,
                        unfocusedBorderColor = LineStrong,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        cursorColor = QuantumCyan,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("payload_input"),
                )

                Button(
                    onClick = onEncode,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QuantumCyan,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("encode_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_encode),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ActionChipButton(
                    text = stringResource(R.string.action_measure),
                    icon = Icons.Filled.FlashOn,
                    onClick = onMeasure,
                    tag = "measure_button",
                )
                ActionChipButton(
                    text = stringResource(R.string.action_random),
                    icon = Icons.Filled.Casino,
                    onClick = onRandom,
                    tag = "random_button",
                )
                ActionChipButton(
                    text = stringResource(R.string.action_share),
                    icon = Icons.Filled.Share,
                    onClick = onShare,
                    tag = "share_button",
                )
            }

            Spacer(Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (statusIsPositive) LineSubtle else AmberBorder,
                        MaterialTheme.shapes.extraSmall,
                    )
                    .background(
                        if (statusIsPositive) MaterialTheme.colorScheme.surfaceContainerLowest else AmberTint,
                        MaterialTheme.shapes.extraSmall,
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (statusIsPositive) QuantumGreen else PureAmber,
                )
            }
        }
    }
}

@Composable
private fun ActionChipButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tag: String,
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, LineStrong),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CyanTint,
            contentColor = CodexText,
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = QuantumCyan,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
