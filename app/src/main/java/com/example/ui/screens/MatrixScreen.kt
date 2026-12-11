package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ComplexMatrix
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.MatrixEditorTarget
import com.example.viewmodel.MatrixOp
import com.example.viewmodel.MatrixUiState

@Composable
fun MatrixScreen(
    state: MatrixUiState,
    onSelectEditor: (MatrixEditorTarget) -> Unit,
    onResize: (MatrixEditorTarget, Int, Int) -> Unit,
    onCellChange: (MatrixEditorTarget, Int, Int, String) -> Unit,
    onUpdateTText: (String) -> Unit,
    onUpdateTSlider: (Float) -> Unit,
    onUpdatePowerN: (Int) -> Unit,
    onRunOp: (MatrixOp) -> Unit,
    onLoadPreset: (String) -> Unit,
    onUseResultAsA: () -> Unit,
    onPlotTrajectory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val presets = listOf("Damped Oscillator", "3D Rotation", "Complex Hermitian", "Jordan Block", "Identity")

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- Presets Strip ---
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(presets) { preset ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onLoadPreset(preset) }
                        .testTag("matrix_preset_$preset")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurface
                        )
                    }
                }
            }
        }

        // --- Matrix A / B Editor Card ---
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SingleChoiceSegmentedButtonRow {
                        SegmentedButton(
                            selected = state.activeEditor == MatrixEditorTarget.A,
                            onClick = { onSelectEditor(MatrixEditorTarget.A) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("matrix_tab_a")
                        ) {
                            Text("A (${state.rowsA}×${state.colsA})", style = MaterialTheme.typography.labelMedium)
                        }
                        SegmentedButton(
                            selected = state.activeEditor == MatrixEditorTarget.B,
                            onClick = { onSelectEditor(MatrixEditorTarget.B) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("matrix_tab_b")
                        ) {
                            Text("B (${state.rowsB}×${state.colsB})", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Rows & Cols Steppers
                    val activeRows = if (state.activeEditor == MatrixEditorTarget.A) state.rowsA else state.rowsB
                    val activeCols = if (state.activeEditor == MatrixEditorTarget.A) state.colsA else state.colsB
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DimStepper(
                            label = "R",
                            value = activeRows,
                            onDec = { onResize(state.activeEditor, activeRows - 1, activeCols) },
                            onInc = { onResize(state.activeEditor, activeRows + 1, activeCols) }
                        )
                        DimStepper(
                            label = "C",
                            value = activeCols,
                            onDec = { onResize(state.activeEditor, activeRows, activeCols - 1) },
                            onInc = { onResize(state.activeEditor, activeRows, activeCols + 1) }
                        )
                    }
                }

                Text(
                    text = "Supports real or complex cells (e.g. 2+3i, -0.5, 4∠30)",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )

                val activeGrid = if (state.activeEditor == MatrixEditorTarget.A) state.gridA else state.gridB
                BracketedContainer(bracketColor = cs.primary) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        activeGrid.forEachIndexed { r, rowCells ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowCells.forEachIndexed { c, cellVal ->
                                    MatrixCellInput(
                                        value = cellVal,
                                        onValueChange = { onCellChange(state.activeEditor, r, c, it) },
                                        testTag = "matrix_cell_${state.activeEditor.name}_${r}_${c}"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- Featured Matrix Exponential e^(A·t) Panel ---
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Matrix Exponential  Φ(t) = e^(A·t)",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface
                        )
                        Text(
                            text = "Padé [6/6] scaling & squaring • real & complex A",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { onRunOp(MatrixOp.EXPM) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.secondary,
                            contentColor = cs.onSecondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("matrix_btn_expm")
                    ) {
                        Text("e^(At)", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "t =",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = cs.secondary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outline),
                        modifier = Modifier.width(68.dp).height(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            BasicTextField(
                                value = state.tScalarText,
                                onValueChange = onUpdateTText,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = cs.onSurface,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(cs.secondary),
                                modifier = Modifier.fillMaxWidth().testTag("matrix_t_input")
                            )
                        }
                    }
                    Slider(
                        value = state.tSliderValue.coerceIn(-2f, 8f),
                        onValueChange = onUpdateTSlider,
                        valueRange = -2f..8f,
                        colors = SliderDefaults.colors(
                            thumbColor = cs.secondary,
                            activeTrackColor = cs.secondary
                        ),
                        modifier = Modifier.weight(1f).testTag("matrix_t_slider")
                    )
                }

                OutlinedButton(
                    onClick = onPlotTrajectory,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().testTag("matrix_plot_expm_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoGraph,
                        contentDescription = "Plot state trajectory",
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Plot State Trajectory  x(t) = e^(A·t)·x₀",
                        color = cs.primary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // --- Linear Algebra Operations Grid ---
        val opsRows = listOf(
            listOf(MatrixOp.ADD, MatrixOp.SUB, MatrixOp.MUL, MatrixOp.INV),
            listOf(MatrixOp.DET, MatrixOp.TRACE, MatrixOp.RANK, MatrixOp.EIGEN),
            listOf(MatrixOp.TRANSPOSE, MatrixOp.HERMITIAN, MatrixOp.POWER, MatrixOp.SOLVE)
        )
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            opsRows.forEach { rowOps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    rowOps.forEach { op ->
                        val isSelected = state.lastOp == op
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) cs.primaryContainer else cs.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) cs.primary else cs.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onRunOp(op) }
                                .testTag("matrix_op_${op.name}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                val text = if (op == MatrixOp.POWER) "A^${state.powerN}" else op.label
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        color = if (isSelected) cs.onPrimaryContainer else cs.onSurface
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (state.lastOp == MatrixOp.POWER) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = "Exponent n:",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant
                    )
                    DimStepper(
                        label = "n",
                        value = state.powerN,
                        onDec = { onUpdatePowerN(state.powerN - 1) },
                        onInc = { onUpdatePowerN(state.powerN + 1) }
                    )
                }
            }
        }

        // --- Result Output Card ---
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, if (state.error != null) cs.error else cs.primary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (state.error != null) "Error" else state.resultTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = if (state.error != null) cs.error else cs.primary
                    )
                    if (state.resultMatrix != null && state.error == null) {
                        FilledTonalButton(
                            onClick = onUseResultAsA,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp).testTag("matrix_use_result_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = "Use result as Matrix A",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Use as A", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                when {
                    state.error != null -> {
                        Text(
                            text = state.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.error
                        )
                    }
                    state.resultMatrix != null -> {
                        MatrixResultGrid(state.resultMatrix)
                    }
                    state.resultScalar != null -> {
                        Text(
                            text = state.resultScalar,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                color = cs.onSurface
                            ),
                            modifier = Modifier.testTag("matrix_scalar_result")
                        )
                    }
                    state.resultEigenvalues != null -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.resultEigenvalues.forEachIndexed { idx, eig ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cs.surfaceContainer)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "λ${idx + 1} = ${eig.formatRect(5)}",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface
                                        )
                                    )
                                    Text(
                                        text = "|λ| = ${com.example.engine.Complex.formatDouble(eig.abs, 4)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.tertiary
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
private fun DimStepper(
    label: String,
    value: Int,
    onDec: () -> Unit,
    onInc: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onDec,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(16.dp))
            }
            Text(
                text = "$label:$value",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = cs.onSurface
            )
            IconButton(
                onClick = onInc,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase $label", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun MatrixCellInput(
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outline),
        modifier = Modifier
            .widthIn(min = 66.dp, max = 96.dp)
            .height(44.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 14.sp,
                    color = cs.onSurface,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(cs.primary),
                modifier = Modifier.fillMaxWidth().testTag(testTag)
            )
        }
    }
}

@Composable
private fun MatrixResultGrid(matrix: ComplexMatrix) {
    val cs = MaterialTheme.colorScheme
    BracketedContainer(bracketColor = cs.secondary) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("matrix_result_grid")
        ) {
            for (r in 0 until matrix.rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0 until matrix.cols) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = cs.surfaceContainer,
                            modifier = Modifier.widthIn(min = 78.dp)
                        ) {
                            Text(
                                text = matrix[r, c].formatCompact(4),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 13.sp,
                                    color = cs.onSurface
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BracketedContainer(
    bracketColor: Color,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 2.5.dp.toPx()
            val lip = 10.dp.toPx()
            // Left bracket
            drawLine(bracketColor, Offset(0f, 0f), Offset(0f, size.height), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(0f, 0f), Offset(lip, 0f), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(0f, size.height), Offset(lip, size.height), stroke, StrokeCap.Round)
            // Right bracket
            drawLine(bracketColor, Offset(size.width, 0f), Offset(size.width, size.height), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(size.width - lip, 0f), Offset(size.width, 0f), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(size.width - lip, size.height), Offset(size.width, size.height), stroke, StrokeCap.Round)
        }
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            content()
        }
    }
}
