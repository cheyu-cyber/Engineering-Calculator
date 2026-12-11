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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.BitWidth
import com.example.engine.BitwiseOp
import com.example.engine.CellState
import com.example.engine.NumberBase
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlotCurveColors
import com.example.viewmodel.LogicSubTab
import com.example.viewmodel.LogicUiState

@Composable
fun LogicBaseScreen(
    state: LogicUiState,
    onSelectSubTab: (LogicSubTab) -> Unit,
    onSelectBase: (NumberBase) -> Unit,
    onSelectBitWidth: (BitWidth) -> Unit,
    onToggleSigned: () -> Unit,
    onAppendDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearBase: () -> Unit,
    onToggleBit: (Int) -> Unit,
    onBitwiseOp: (BitwiseOp) -> Unit,
    onCommitBitwise: () -> Unit,
    onSetBoolVars: (Int) -> Unit,
    onToggleKMapCell: (Int) -> Unit,
    onClearKMap: () -> Unit,
    onUpdateBoolExpr: (String) -> Unit,
    onApplyBoolExpr: () -> Unit,
    onLoadBoolPreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = state.subTab == LogicSubTab.BASE_CALC,
                onClick = { onSelectSubTab(LogicSubTab.BASE_CALC) },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                modifier = Modifier.testTag("logic_tab_base")
            ) {
                Text("Base & Binary Calc", style = MaterialTheme.typography.labelLarge)
            }
            SegmentedButton(
                selected = state.subTab == LogicSubTab.BOOL_SIMPLIFY,
                onClick = { onSelectSubTab(LogicSubTab.BOOL_SIMPLIFY) },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                modifier = Modifier.testTag("logic_tab_bool")
            ) {
                Text("Boolean & K-Map", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (state.subTab == LogicSubTab.BASE_CALC) {
            BaseAndBinaryContent(
                state = state,
                onSelectBase = onSelectBase,
                onSelectBitWidth = onSelectBitWidth,
                onToggleSigned = onToggleSigned,
                onAppendDigit = onAppendDigit,
                onBackspace = onBackspace,
                onClearBase = onClearBase,
                onToggleBit = onToggleBit,
                onBitwiseOp = onBitwiseOp,
                onCommitBitwise = onCommitBitwise
            )
        } else {
            BooleanSimplifierContent(
                state = state,
                onSetBoolVars = onSetBoolVars,
                onToggleKMapCell = onToggleKMapCell,
                onClearKMap = onClearKMap,
                onUpdateBoolExpr = onUpdateBoolExpr,
                onApplyBoolExpr = onApplyBoolExpr,
                onLoadBoolPreset = onLoadBoolPreset
            )
        }
    }
}

@Composable
private fun BaseAndBinaryContent(
    state: LogicUiState,
    onSelectBase: (NumberBase) -> Unit,
    onSelectBitWidth: (BitWidth) -> Unit,
    onToggleSigned: () -> Unit,
    onAppendDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearBase: () -> Unit,
    onToggleBit: (Int) -> Unit,
    onBitwiseOp: (BitwiseOp) -> Unit,
    onCommitBitwise: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Bit width & Signed/Unsigned toggles
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(BitWidth.entries) { width ->
                FilterChip(
                    selected = state.bitWidth == width,
                    onClick = { onSelectBitWidth(width) },
                    label = { Text(width.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.height(34.dp).testTag("bitwidth_${width.bits}")
                )
            }
            item {
                FilterChip(
                    selected = state.isSigned,
                    onClick = onToggleSigned,
                    label = {
                        Text(
                            if (state.isSigned) "SIGNED (2's)" else "UNSIGNED",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cs.secondaryContainer,
                        selectedLabelColor = cs.onSecondaryContainer
                    ),
                    modifier = Modifier.height(34.dp).testTag("toggle_signed")
                )
            }
        }

        // Simultaneous Base Conversion Display
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.pendingOp != null && state.operandA != null) {
                    val opAFormatted = when (state.activeBase) {
                        NumberBase.HEX -> state.operandA.toString(16).uppercase()
                        NumberBase.DEC -> state.operandA.toString()
                        NumberBase.OCT -> state.operandA.toString(8)
                        NumberBase.BIN -> state.operandA.toString(2)
                    }
                    Text(
                        text = "Pending: $opAFormatted ${state.pendingOp.symbol}  (enter B and tap =)",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = cs.secondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                BaseRow(NumberBase.HEX, state.conversion.hex, state.activeBase == NumberBase.HEX) {
                    onSelectBase(NumberBase.HEX)
                }
                BaseRow(NumberBase.DEC, state.conversion.dec, state.activeBase == NumberBase.DEC) {
                    onSelectBase(NumberBase.DEC)
                }
                BaseRow(NumberBase.OCT, state.conversion.oct, state.activeBase == NumberBase.OCT) {
                    onSelectBase(NumberBase.OCT)
                }
                BaseRow(NumberBase.BIN, state.conversion.binGrouped, state.activeBase == NumberBase.BIN) {
                    onSelectBase(NumberBase.BIN)
                }

                if (state.baseError != null) {
                    Text(
                        text = state.baseError,
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.error,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        // Interactive Bit-Flipper Register (tap bits directly!)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Interactive Bit Register (tap bit to flip)",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
                val visibleBits = minOf(state.bitWidth.bits, 32)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val nibbleCount = visibleBits / 4
                    for (nibble in (nibbleCount - 1) downTo 0) {
                        val highBit = nibble * 4 + 3
                        val lowBit = nibble * 4
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                for (b in highBit downTo lowBit) {
                                    val isOne = ((state.currentUnsigned shr b) and 1UL) == 1UL
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isOne) cs.tertiaryContainer else cs.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isOne) cs.tertiary else cs.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onToggleBit(b) }
                                            .testTag("bit_toggle_$b")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (isOne) "1" else "0",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isOne) cs.tertiary else cs.onSurfaceVariant
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "$highBit..$lowBit",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Last Bitwise Operation Aligned Bit Visualization
        if (state.lastOpSummary != null && state.lastOpBinaryRes != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = state.lastOpSummary,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = cs.primary
                    )
                    Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        state.lastOpBinaryA?.let {
                            Text("A : $it", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        state.lastOpBinaryB?.let {
                            Text("B : $it", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        Text(
                            "R : ${state.lastOpBinaryRes}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.tertiary
                        )
                    }
                }
            }
        }

        // Bitwise & Arithmetic Ops Ribbon
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(BitwiseOp.entries) { op ->
                val isActive = state.pendingOp == op
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isActive) cs.secondaryContainer else cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, if (isActive) cs.secondary else cs.outlineVariant),
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onBitwiseOp(op) }
                        .testTag("bitop_${op.name}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = op.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isActive) cs.onSecondaryContainer else cs.onSurface
                            )
                        )
                    }
                }
            }
        }

        // Adaptive Base Keypad (Hex / Dec / Oct / Bin)
        val radix = state.activeBase.radix
        val keyRows = listOf(
            listOf("A", "B", "C", "D"),
            listOf("E", "F", "AC", "⌫"),
            listOf("7", "8", "9", "+"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "0"),
            listOf("AND", "OR", "XOR", "=")
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            keyRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { key ->
                        val digitVal = key.toIntOrNull(16)
                        val isHexDigit = key.length == 1 && digitVal != null
                        val enabled = !isHexDigit || digitVal < radix
                        val isEquals = key == "="
                        val isAction = key in listOf("AC", "⌫", "+", "-", "AND", "OR", "XOR")

                        val bg = when {
                            isEquals -> cs.secondary
                            key == "AC" -> cs.errorContainer
                            isAction -> cs.surfaceContainerHigh
                            !enabled -> cs.surfaceContainerLowest
                            else -> cs.surfaceContainer
                        }
                        val fg = when {
                            isEquals -> cs.onSecondary
                            key == "AC" -> cs.onErrorContainer
                            !enabled -> cs.onSurfaceVariant.copy(alpha = 0.25f)
                            isAction -> cs.primary
                            else -> cs.onSurface
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bg,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (enabled) 0.8f else 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = enabled) {
                                    when (key) {
                                        "AC" -> onClearBase()
                                        "⌫" -> onBackspace()
                                        "=" -> onCommitBitwise()
                                        "+" -> onBitwiseOp(BitwiseOp.ADD)
                                        "-" -> onBitwiseOp(BitwiseOp.SUB)
                                        "AND" -> onBitwiseOp(BitwiseOp.AND)
                                        "OR" -> onBitwiseOp(BitwiseOp.OR)
                                        "XOR" -> onBitwiseOp(BitwiseOp.XOR)
                                        else -> onAppendDigit(key)
                                    }
                                }
                                .testTag("base_key_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "⌫") {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Backspace",
                                        tint = fg,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = fg
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun BaseRow(
    base: NumberBase,
    value: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) cs.primaryContainer.copy(alpha = 0.65f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("base_row_${base.label}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = base.label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = if (active) cs.primary else cs.onSurfaceVariant
            ),
            modifier = Modifier.width(36.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) cs.onPrimaryContainer else cs.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Visible
            )
        }
    }
}

@Composable
private fun BooleanSimplifierContent(
    state: LogicUiState,
    onSetBoolVars: (Int) -> Unit,
    onToggleKMapCell: (Int) -> Unit,
    onClearKMap: () -> Unit,
    onUpdateBoolExpr: (String) -> Unit,
    onApplyBoolExpr: () -> Unit,
    onLoadBoolPreset: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val presets = listOf(
        "A'B'C + A'BC + AB'C + ABC",
        "(A + B)(A' + C)",
        "A'B'C'D' + A'B'CD + AB'C'D' + AB'CD",
        "A ^ B ^ C"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Expression input + Simplify trigger
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Boolean Expression (vars A–D, ' or ! for NOT, + OR, ^ XOR)",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.boolExpressionInput,
                        onValueChange = onUpdateBoolExpr,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.weight(1f).testTag("bool_expr_input")
                    )
                    Button(
                        onClick = onApplyBoolExpr,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.secondary,
                            contentColor = cs.onSecondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("bool_simplify_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Simplify expression")
                    }
                }
                if (state.boolError != null) {
                    Text(
                        text = state.boolError,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.error
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { preset ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onLoadBoolPreset(preset) }
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Variable count + Interactive Karnaugh Map
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 3, 4).forEach { n ->
                            FilterChip(
                                selected = state.numVars == n,
                                onClick = { onSetBoolVars(n) },
                                label = { Text("${n}V", style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.height(34.dp).testTag("kmap_vars_$n")
                            )
                        }
                    }
                    FilterChip(
                        selected = false,
                        onClick = onClearKMap,
                        leadingIcon = { Icon(Icons.Default.Clear, contentDescription = "Clear K-Map", modifier = Modifier.size(16.dp)) },
                        label = { Text("Reset", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.height(34.dp).testTag("kmap_reset")
                    )
                }

                Text(
                    text = "Interactive Karnaugh Map — tap cells to toggle 0 → 1 → X (don't care)",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )

                KarnaughMapGrid(
                    numVars = state.numVars,
                    truthTable = state.truthTable,
                    groups = state.simplification?.groups.orEmpty(),
                    onToggleCell = onToggleKMapCell
                )
            }
        }

        // Simplified SOP / POS Output Card
        val simp = state.simplification
        if (simp != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Quine-McCluskey Minimized Result",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface
                    )
                    Column {
                        Text("Minimal SOP (Sum of Products)", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(
                            text = "F = ${simp.sopExpression}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary
                            ),
                            modifier = Modifier.testTag("bool_sop_result")
                        )
                    }
                    Column {
                        Text("Minimal POS (Product of Sums)", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(
                            text = "F = ${simp.posExpression}",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                color = cs.secondary
                            ),
                            modifier = Modifier.testTag("bool_pos_result")
                        )
                    }

                    Text(
                        text = "Σm(${simp.minterms.joinToString(",")})" +
                            if (simp.dontCares.isNotEmpty()) "  + d(${simp.dontCares.joinToString(",")})" else "",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = cs.onSurfaceVariant
                    )

                    if (simp.groups.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(simp.groups.size) { idx ->
                                val group = simp.groups[idx]
                                val accent = PlotCurveColors[idx % PlotCurveColors.size]
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, accent)
                                ) {
                                    Text(
                                        text = "${group.termLabel}  [${group.coveredMinterms.sorted().joinToString(",")}]",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = accent
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun KarnaughMapGrid(
    numVars: Int,
    truthTable: List<CellState>,
    groups: List<com.example.engine.ImplicantGroup>,
    onToggleCell: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val rowLabels: List<String>
    val colLabels: List<String>
    val headerLabel: String
    val rowGray: IntArray
    val colGray: IntArray

    when (numVars) {
        2 -> {
            headerLabel = "A \\ B"
            rowLabels = listOf("0", "1")
            colLabels = listOf("0", "1")
            rowGray = intArrayOf(0, 1)
            colGray = intArrayOf(0, 1)
        }
        3 -> {
            headerLabel = "A \\ BC"
            rowLabels = listOf("0", "1")
            colLabels = listOf("00", "01", "11", "10")
            rowGray = intArrayOf(0, 1)
            colGray = intArrayOf(0, 1, 3, 2)
        }
        else -> {
            headerLabel = "AB \\ CD"
            rowLabels = listOf("00", "01", "11", "10")
            colLabels = listOf("00", "01", "11", "10")
            rowGray = intArrayOf(0, 1, 3, 2)
            colGray = intArrayOf(0, 1, 3, 2)
        }
    }

    val colShift = if (numVars == 2) 1 else 2

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        // Column header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = headerLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = cs.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(54.dp)
            )
            colLabels.forEach { col ->
                Text(
                    text = col,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Data rows
        rowLabels.forEachIndexed { rIdx, rLabel ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(54.dp)
                )
                colLabels.indices.forEach { cIdx ->
                    val minterm = (rowGray[rIdx] shl colShift) or colGray[cIdx]
                    val cellState = truthTable.getOrElse(minterm) { CellState.ZERO }
                    val matchingGroupIdx = groups.indexOfFirst { minterm in it.coveredMinterms }
                    val groupColor = if (matchingGroupIdx >= 0) {
                        PlotCurveColors[matchingGroupIdx % PlotCurveColors.size]
                    } else null

                    val bg = when {
                        cellState == CellState.ONE && groupColor != null -> groupColor.copy(alpha = 0.22f)
                        cellState == CellState.ONE -> cs.primaryContainer
                        cellState == CellState.DONT_CARE -> cs.secondaryContainer.copy(alpha = 0.55f)
                        else -> cs.surfaceContainer
                    }
                    val borderColor = when {
                        groupColor != null -> groupColor
                        cellState == CellState.DONT_CARE -> cs.secondary
                        else -> cs.outlineVariant
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = bg,
                        border = BorderStroke(if (groupColor != null) 1.5.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleCell(minterm) }
                            .testTag("kmap_cell_$minterm")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = "m$minterm",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = cs.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 5.dp, top = 3.dp)
                            )
                            Text(
                                text = cellState.symbol,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = when (cellState) {
                                        CellState.ONE -> groupColor ?: cs.primary
                                        CellState.DONT_CARE -> cs.secondary
                                        CellState.ZERO -> cs.onSurfaceVariant
                                    }
                                ),
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }
        }
    }
}
