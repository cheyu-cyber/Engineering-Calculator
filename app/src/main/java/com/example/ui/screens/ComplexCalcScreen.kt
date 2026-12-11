package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.CalcHistoryEntry
import com.example.viewmodel.CalcUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComplexCalcScreen(
    state: CalcUiState,
    onAppendToken: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEvaluate: () -> Unit,
    onToggleAngleMode: () -> Unit,
    onTogglePolarPrimary: () -> Unit,
    onToggleSecond: () -> Unit,
    onShowHistory: (Boolean) -> Unit,
    onRecallHistory: (CalcHistoryEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // --- Oscilloscope Display Panel ---
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                cs.primary.copy(alpha = 0.06f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                // Status pills + actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusTogglePill(
                            text = if (state.useDegrees) "DEG" else "RAD",
                            active = true,
                            onClick = onToggleAngleMode,
                            testTag = "calc_angle_toggle"
                        )
                        StatusTogglePill(
                            text = if (state.showPolarPrimary) "POLAR" else "a+bi",
                            active = state.showPolarPrimary,
                            onClick = onTogglePolarPrimary,
                            testTag = "calc_format_toggle"
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val textToCopy = if (state.showPolarPrimary) state.livePolar else state.liveRect
                                if (textToCopy.isNotEmpty()) {
                                    clipboard.setText(AnnotatedString(textToCopy))
                                }
                            },
                            modifier = Modifier.testTag("calc_copy_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy result",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { onShowHistory(true) },
                            modifier = Modifier.testTag("calc_history_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Calculation history",
                                tint = if (state.history.isNotEmpty()) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Expression line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState(), reverseScrolling = true),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = state.expression.ifEmpty { "0" },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 21.sp,
                            color = cs.onSurface
                        ),
                        maxLines = 1,
                        modifier = Modifier.testTag("calc_expression_text")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Live dual-format result (Rectangular + Polar)
                if (state.error != null) {
                    Text(
                        text = state.error,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            color = cs.error
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                } else {
                    val primaryRes = if (state.showPolarPrimary) state.livePolar else state.liveRect
                    val secondaryRes = if (state.showPolarPrimary) state.liveRect else state.livePolar
                    val secondaryTag = if (state.showPolarPrimary) "RECT" else "POLAR"

                    Text(
                        text = if (primaryRes.isNotEmpty()) "= $primaryRes" else " ",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 24.sp,
                            color = cs.primary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_result_text")
                    )
                    if (secondaryRes.isNotEmpty()) {
                        Text(
                            text = "$secondaryTag  $secondaryRes",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                color = cs.onSurfaceVariant
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // --- Quick Complex & Engineering Functions Ribbon ---
        val quickFuncs = listOf(
            "i" to "i",
            "∠" to "∠",
            "π" to "π",
            "e" to "e",
            "exp(" to "exp(",
            "conj(" to "conj(",
            "abs(" to "abs(",
            "arg(" to "arg(",
            "re(" to "re(",
            "im(" to "im(",
            "Ans" to "ans"
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(quickFuncs) { (label, token) ->
                val isComplexAccent = label == "i" || label == "∠"
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isComplexAccent) cs.primaryContainer else cs.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        if (isComplexAccent) cs.primary.copy(alpha = 0.5f) else cs.outlineVariant
                    ),
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onAppendToken(token) }
                        .testTag("calc_chip_$label")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isComplexAccent) cs.onPrimaryContainer else cs.onSurface
                            )
                        )
                    }
                }
            }
        }

        // --- Scientific + Numeric Keypad ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Row 1: Scientific functions (with 2nd shift)
            val s = state.showSecondFunctions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.85f),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                CalcKey(
                    label = "2nd",
                    modifier = Modifier.weight(1f).testTag("calc_key_2nd"),
                    containerColor = if (s) cs.secondaryContainer else cs.surfaceContainerHigh,
                    contentColor = if (s) cs.onSecondaryContainer else cs.secondary,
                    onClick = onToggleSecond
                )
                CalcKey(
                    label = if (s) "asin" else "sin",
                    modifier = Modifier.weight(1f),
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.onSurface,
                    onClick = { onAppendToken(if (s) "asin(" else "sin(") }
                )
                CalcKey(
                    label = if (s) "acos" else "cos",
                    modifier = Modifier.weight(1f),
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.onSurface,
                    onClick = { onAppendToken(if (s) "acos(" else "cos(") }
                )
                CalcKey(
                    label = if (s) "atan" else "tan",
                    modifier = Modifier.weight(1f),
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.onSurface,
                    onClick = { onAppendToken(if (s) "atan(" else "tan(") }
                )
                CalcKey(
                    label = if (s) "sinh" else "ln",
                    modifier = Modifier.weight(1f),
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.onSurface,
                    onClick = { onAppendToken(if (s) "sinh(" else "ln(") }
                )
            }

            // Row 2: Powers, roots, parentheses, clear
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.9f),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                CalcKey(
                    label = if (s) "cosh" else "log",
                    modifier = Modifier.weight(1f),
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.onSurface,
                    onClick = { onAppendToken(if (s) "cosh(" else "log(") }
                )
                CalcKey(
                    label = if (s) "x!" else "√",
                    modifier = Modifier.weight(1f),
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.onSurface,
                    onClick = { onAppendToken(if (s) "!" else "sqrt(") }
                )
                CalcKey(
                    label = "(",
                    modifier = Modifier.weight(1f),
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.primary,
                    onClick = { onAppendToken("(") }
                )
                CalcKey(
                    label = ")",
                    modifier = Modifier.weight(1f),
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.primary,
                    onClick = { onAppendToken(")") }
                )
                CalcKey(
                    label = "^",
                    modifier = Modifier.weight(1f),
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.primary,
                    onClick = { onAppendToken("^") }
                )
            }

            // Row 3: 7 8 9 ÷ AC
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                DigitKey("7", Modifier.weight(1f)) { onAppendToken("7") }
                DigitKey("8", Modifier.weight(1f)) { onAppendToken("8") }
                DigitKey("9", Modifier.weight(1f)) { onAppendToken("9") }
                OpKey("÷", Modifier.weight(1f)) { onAppendToken("/") }
                CalcKey(
                    label = "AC",
                    modifier = Modifier.weight(1f).testTag("calc_key_ac"),
                    containerColor = cs.errorContainer.copy(alpha = 0.85f),
                    contentColor = cs.onErrorContainer,
                    onClick = onClear
                )
            }

            // Row 4: 4 5 6 × Backspace
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                DigitKey("4", Modifier.weight(1f)) { onAppendToken("4") }
                DigitKey("5", Modifier.weight(1f)) { onAppendToken("5") }
                DigitKey("6", Modifier.weight(1f)) { onAppendToken("6") }
                OpKey("×", Modifier.weight(1f)) { onAppendToken("*") }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onBackspace)
                        .testTag("calc_key_backspace")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = cs.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Row 5: 1 2 3 − i
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                DigitKey("1", Modifier.weight(1f)) { onAppendToken("1") }
                DigitKey("2", Modifier.weight(1f)) { onAppendToken("2") }
                DigitKey("3", Modifier.weight(1f)) { onAppendToken("3") }
                OpKey("−", Modifier.weight(1f)) { onAppendToken("-") }
                CalcKey(
                    label = "i",
                    modifier = Modifier.weight(1f).testTag("calc_key_i"),
                    containerColor = cs.primaryContainer,
                    contentColor = cs.onPrimaryContainer,
                    onClick = { onAppendToken("i") }
                )
            }

            // Row 6: 0 . ∠ + =
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                DigitKey("0", Modifier.weight(1f)) { onAppendToken("0") }
                DigitKey(".", Modifier.weight(1f)) { onAppendToken(".") }
                CalcKey(
                    label = "∠",
                    modifier = Modifier.weight(1f).testTag("calc_key_angle"),
                    containerColor = cs.primaryContainer,
                    contentColor = cs.onPrimaryContainer,
                    onClick = { onAppendToken("∠") }
                )
                OpKey("+", Modifier.weight(1f)) { onAppendToken("+") }
                CalcKey(
                    label = "=",
                    modifier = Modifier.weight(1f).testTag("calc_key_equals"),
                    containerColor = cs.secondary,
                    contentColor = cs.onSecondary,
                    isBold = true,
                    onClick = onEvaluate
                )
            }
        }
    }

    if (state.showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { onShowHistory(false) },
            containerColor = cs.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Calculation History",
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (state.history.isEmpty()) {
                    Text(
                        text = "Press = to save expressions here for one-tap recall.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        items(state.history) { entry ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.surfaceContainer,
                                border = BorderStroke(1.dp, cs.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onRecallHistory(entry) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = entry.expression,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = cs.onSurface
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        color = cs.outlineVariant
                                    )
                                    Text(
                                        text = "= ${entry.rectResult}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = cs.primary
                                        )
                                    )
                                    Text(
                                        text = "POLAR  ${entry.polarResult}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onSurfaceVariant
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

@Composable
private fun StatusTogglePill(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    FilterChip(
        selected = active,
        onClick = onClick,
        label = {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                )
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = cs.primaryContainer,
            selectedLabelColor = cs.onPrimaryContainer
        ),
        modifier = Modifier
            .height(32.dp)
            .testTag(testTag)
    )
}

@Composable
private fun DigitKey(label: String, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    CalcKey(
        label = label,
        modifier = modifier.testTag("calc_digit_$label"),
        containerColor = cs.surfaceContainer,
        contentColor = cs.onSurface,
        isBold = true,
        onClick = onClick
    )
}

@Composable
private fun OpKey(label: String, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    CalcKey(
        label = label,
        modifier = modifier.testTag("calc_op_$label"),
        containerColor = cs.surfaceContainerHigh,
        contentColor = cs.primary,
        isBold = true,
        onClick = onClick
    )
}

@Composable
private fun CalcKey(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color,
    contentColor: Color,
    isBold: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
                    fontSize = if (label.length <= 2) 19.sp else 13.sp,
                    color = contentColor
                ),
                maxLines = 1
            )
        }
    }
}
