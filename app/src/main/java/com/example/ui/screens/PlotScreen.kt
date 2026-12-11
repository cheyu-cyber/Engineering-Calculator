package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.Complex
import com.example.engine.ExpressionEngine
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlotCurveColors
import com.example.viewmodel.PlotMode
import com.example.viewmodel.PlotUiState

@Composable
fun PlotScreen(
    state: PlotUiState,
    onSelectMode: (PlotMode) -> Unit,
    onUpdateCurve2D: (Int, String) -> Unit,
    onToggleCurve2D: (Int) -> Unit,
    onAddCurve2D: () -> Unit,
    onRemoveCurve2D: (Int) -> Unit,
    onPanZoom2D: (Double, Double, Double) -> Unit,
    onResetView: () -> Unit,
    onTraceX: (Double?) -> Unit,
    onUpdateSurfaceExpr: (String) -> Unit,
    onToggleWireframe: () -> Unit,
    onOrbit3D: (Float, Float, Float) -> Unit,
    onUpdateParametric: (String, String, String) -> Unit,
    onUpdateComplexExpr: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Mode Switcher (2D / 3D Surface / 3D Parametric & Φ(t) / Complex f(z))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            PlotMode.entries.forEachIndexed { idx, mode ->
                SegmentedButton(
                    selected = state.mode == mode,
                    onClick = { onSelectMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(idx, PlotMode.entries.size),
                    modifier = Modifier.testTag("plot_mode_${mode.name}")
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            }
        }

        // Interactive Graph Viewport
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (state.mode) {
                    PlotMode.PLOT_2D -> Plot2DCanvas(
                        curves = state.curves2D,
                        xMin = state.xMin,
                        xMax = state.xMax,
                        yMin = state.yMin,
                        yMax = state.yMax,
                        traceX = state.traceX,
                        onPanZoom = onPanZoom2D,
                        onTraceX = onTraceX
                    )
                    PlotMode.SURFACE_3D -> Surface3DCanvas(
                        expression = state.surfaceExpr,
                        wireframe = state.surfaceWireframe,
                        azimuthDeg = state.azimuthDeg,
                        elevationDeg = state.elevationDeg,
                        zoom = state.zoom3D,
                        onOrbit = onOrbit3D
                    )
                    PlotMode.PARAMETRIC_3D -> Parametric3DCanvas(
                        xExpr = state.paramXExpr,
                        yExpr = state.paramYExpr,
                        zExpr = state.paramZExpr,
                        tMin = state.paramTMin,
                        tMax = state.paramTMax,
                        matrixTrajectory = state.matrixTrajectoryPoints,
                        azimuthDeg = state.azimuthDeg,
                        elevationDeg = state.elevationDeg,
                        zoom = state.zoom3D,
                        onOrbit = onOrbit3D
                    )
                    PlotMode.COMPLEX_DOMAIN -> ComplexDomainCanvas(
                        expression = state.complexExpr,
                        xMin = state.xMin,
                        xMax = state.xMax,
                        yMin = state.yMin,
                        yMax = state.yMax,
                        onPanZoom = onPanZoom2D
                    )
                }

                // Floating Viewport Controls (Reset + Wireframe for 3D)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (state.mode == PlotMode.SURFACE_3D) {
                        Surface(
                            shape = CircleShape,
                            color = cs.surface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, cs.outline)
                        ) {
                            IconButton(
                                onClick = onToggleWireframe,
                                modifier = Modifier.size(38.dp).testTag("plot_wireframe_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GridOn,
                                    contentDescription = "Toggle 3D wireframe",
                                    tint = if (state.surfaceWireframe) cs.primary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = cs.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, cs.outline)
                    ) {
                        IconButton(
                            onClick = onResetView,
                            modifier = Modifier.size(38.dp).testTag("plot_reset_view")
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = "Reset viewport",
                                tint = cs.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Live Trace / Gesture Hint Chip
                val hintText = when (state.mode) {
                    PlotMode.PLOT_2D -> {
                        if (state.traceX != null) {
                            val xVal = state.traceX
                            val yStr = state.curves2D.firstOrNull { it.enabled }?.let { c ->
                                runCatching {
                                    ExpressionEngine.evaluate(c.expression, mapOf("x" to Complex(xVal)), false).re
                                }.getOrNull()?.let { Complex.formatDouble(it, 3) }
                            } ?: "—"
                            "x = ${Complex.formatDouble(xVal, 3)}   y₁ = $yStr"
                        } else {
                            "Pinch to zoom • Drag to pan • Tap to trace"
                        }
                    }
                    PlotMode.SURFACE_3D, PlotMode.PARAMETRIC_3D ->
                        "Drag to orbit 3D • Pinch to zoom"
                    PlotMode.COMPLEX_DOMAIN ->
                        "Hue = arg(f(z)) • Rings = |f(z)| • Pinch/Drag"
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cs.surface.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = cs.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Mode-Specific Expression Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (state.mode) {
                PlotMode.PLOT_2D -> {
                    state.curves2D.forEachIndexed { idx, curve ->
                        val accent = PlotCurveColors[idx % PlotCurveColors.size]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (curve.enabled) accent else accent.copy(alpha = 0.25f))
                                    .clickable { onToggleCurve2D(curve.id) }
                                    .testTag("plot_curve_toggle_${curve.id}")
                            )
                            OutlinedTextField(
                                value = curve.expression,
                                onValueChange = { onUpdateCurve2D(curve.id, it) },
                                label = { Text("y${idx + 1}(x)", style = MaterialTheme.typography.labelSmall) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                                modifier = Modifier.weight(1f).testTag("plot_curve_input_${curve.id}")
                            )
                            if (state.curves2D.size > 1) {
                                IconButton(onClick = { onRemoveCurve2D(curve.id) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove curve", tint = cs.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (state.curves2D.size < 4) {
                        FilterChip(
                            selected = false,
                            onClick = onAddCurve2D,
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = "Add 2D curve", modifier = Modifier.size(16.dp)) },
                            label = { Text("Add Curve") },
                            modifier = Modifier.testTag("plot_add_curve_btn")
                        )
                    }
                }

                PlotMode.SURFACE_3D -> {
                    OutlinedTextField(
                        value = state.surfaceExpr,
                        onValueChange = onUpdateSurfaceExpr,
                        label = { Text("z = f(x, y)", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.fillMaxWidth().testTag("plot_3d_expr_input")
                    )
                    val presets3D = listOf(
                        "Ripple" to "sin(sqrt(x^2 + y^2)) * exp(-0.08*(x^2 + y^2))",
                        "Saddle" to "(x^2 - y^2) / 5",
                        "Wave" to "cos(x) * sin(y) * 1.6",
                        "Gaussian" to "3 * exp(-(x^2 + y^2) / 4)",
                        "Bowl" to "(x^2 + y^2) / 6 - 2"
                    )
                    PresetChipRow(presets3D) { onUpdateSurfaceExpr(it) }
                }

                PlotMode.PARAMETRIC_3D -> {
                    if (state.matrixTrajectoryLabel != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.secondaryContainer,
                            border = BorderStroke(1.dp, cs.secondary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = state.matrixTrajectoryLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSecondaryContainer
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        onUpdateParametric(state.paramXExpr, state.paramYExpr, state.paramZExpr)
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Switch back to parametric equations",
                                        tint = cs.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.paramXExpr,
                        onValueChange = { onUpdateParametric(it, state.paramYExpr, state.paramZExpr) },
                        label = { Text("x(t)") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.fillMaxWidth().testTag("plot_param_x")
                    )
                    OutlinedTextField(
                        value = state.paramYExpr,
                        onValueChange = { onUpdateParametric(state.paramXExpr, it, state.paramZExpr) },
                        label = { Text("y(t)") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.fillMaxWidth().testTag("plot_param_y")
                    )
                    OutlinedTextField(
                        value = state.paramZExpr,
                        onValueChange = { onUpdateParametric(state.paramXExpr, state.paramYExpr, it) },
                        label = { Text("z(t)") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.fillMaxWidth().testTag("plot_param_z")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            PresetPill("Damped Helix") {
                                onUpdateParametric("cos(t)*exp(-0.08*t)", "sin(t)*exp(-0.08*t)", "t/4 - 2")
                            }
                        }
                        item {
                            PresetPill("Torus Knot") {
                                onUpdateParametric("(2+cos(3*t))*cos(2*t)", "(2+cos(3*t))*sin(2*t)", "sin(3*t)")
                            }
                        }
                        item {
                            PresetPill("Lissajous 3D") {
                                onUpdateParametric("2*sin(t)", "2*sin(2*t + 1)", "2*cos(3*t)")
                            }
                        }
                    }
                }

                PlotMode.COMPLEX_DOMAIN -> {
                    OutlinedTextField(
                        value = state.complexExpr,
                        onValueChange = onUpdateComplexExpr,
                        label = { Text("w = f(z)  (complex variable z)", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.fillMaxWidth().testTag("plot_complex_expr_input")
                    )
                    val complexPresets = listOf(
                        "Rational Pole" to "(z^2 - 1) / (z + 0.5i)",
                        "Roots of Unity" to "z^3 - 1",
                        "sin(z)" to "sin(z)",
                        "Essential Singularity" to "exp(1 / z)",
                        "Branch Cut ln(z)" to "ln(z)"
                    )
                    PresetChipRow(complexPresets) { onUpdateComplexExpr(it) }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PresetChipRow(
    presets: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(presets) { (label, expr) ->
            PresetPill(label) { onSelect(expr) }
        }
    }
}

@Composable
private fun PresetPill(label: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
        }
    }
}
