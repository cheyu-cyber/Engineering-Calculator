package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.engine.Complex
import com.example.engine.ExprNode
import com.example.engine.ExpressionEngine
import com.example.ui.theme.PlotCurveColors
import com.example.viewmodel.Curve2D
import com.example.viewmodel.TrajectoryPoint3D
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// =========================================================================
// 1. 2D MULTI-CURVE PLOTTER CANVAS
// =========================================================================

@Composable
fun Plot2DCanvas(
    curves: List<Curve2D>,
    xMin: Double,
    xMax: Double,
    yMin: Double,
    yMax: Double,
    traceX: Double?,
    onPanZoom: (Double, Double, Double) -> Unit,
    onTraceX: (Double?) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val compiledCurves = remember(curves) {
        curves.mapIndexed { idx, curve ->
            val node = if (curve.enabled && curve.expression.isNotBlank()) {
                runCatching { ExpressionEngine.compile(curve.expression) }.getOrNull()
            } else null
            Triple(curve, node, PlotCurveColors[idx % PlotCurveColors.size])
        }
    }

    val gridColor = cs.outlineVariant.copy(alpha = 0.6f)
    val axisColor = cs.onSurfaceVariant.copy(alpha = 0.85f)
    val labelArgb = cs.onSurfaceVariant.toArgb()
    val traceColor = cs.secondary

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (size.width > 0 && size.height > 0) {
                        onPanZoom(
                            pan.x.toDouble() / size.width,
                            pan.y.toDouble() / size.height,
                            zoom.toDouble().coerceIn(0.7, 1.4)
                        )
                    }
                }
            }
            .pointerInput(xMin, xMax) {
                detectTapGestures { offset ->
                    val wx = xMin + (offset.x / size.width) * (xMax - xMin)
                    onTraceX(wx)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val xSpan = xMax - xMin
        val ySpan = yMax - yMin

        fun worldToScreenX(wx: Double): Float = (((wx - xMin) / xSpan) * w).toFloat()
        fun worldToScreenY(wy: Double): Float = (h - ((wy - yMin) / ySpan) * h).toFloat()

        // Nice grid step
        val xStep = niceStep(xSpan / 6.0)
        val yStep = niceStep(ySpan / 5.0)

        val textPaint = Paint().apply {
            color = labelArgb
            textSize = 26f
            isAntiAlias = true
        }

        // Vertical grid lines
        var gx = floor(xMin / xStep) * xStep
        while (gx <= xMax) {
            val sx = worldToScreenX(gx)
            drawLine(gridColor, Offset(sx, 0f), Offset(sx, h), strokeWidth = 1f)
            if (abs(gx) > xStep * 0.01) {
                val axisY = worldToScreenY(0.0).coerceIn(28f, h - 12f)
                drawIntoCanvas {
                    it.nativeCanvas.drawText(Complex.formatDouble(gx, 2), sx + 4f, axisY - 6f, textPaint)
                }
            }
            gx += xStep
        }

        // Horizontal grid lines
        var gy = floor(yMin / yStep) * yStep
        while (gy <= yMax) {
            val sy = worldToScreenY(gy)
            drawLine(gridColor, Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
            if (abs(gy) > yStep * 0.01) {
                val axisX = worldToScreenX(0.0).coerceIn(8f, w - 60f)
                drawIntoCanvas {
                    it.nativeCanvas.drawText(Complex.formatDouble(gy, 2), axisX + 6f, sy - 4f, textPaint)
                }
            }
            gy += yStep
        }

        // Main X & Y Axes
        val x0 = worldToScreenX(0.0)
        val y0 = worldToScreenY(0.0)
        if (x0 in 0f..w) drawLine(axisColor, Offset(x0, 0f), Offset(x0, h), strokeWidth = 2.5f)
        if (y0 in 0f..h) drawLine(axisColor, Offset(0f, y0), Offset(w, y0), strokeWidth = 2.5f)

        // Plot each compiled curve
        val samples = 260
        val vars = HashMap<String, Complex>(2)
        compiledCurves.forEach { (_, node, color) ->
            if (node == null) return@forEach
            val path = Path()
            var drawing = false
            var prevSy = 0f

            for (i in 0..samples) {
                val wx = xMin + (i.toDouble() / samples) * xSpan
                vars["x"] = Complex(wx)
                val res = runCatching { node.eval(vars, useDegrees = false) }.getOrNull()
                if (res != null && res.isFinite && abs(res.im) < 1e-4) {
                    val sx = worldToScreenX(wx)
                    val sy = worldToScreenY(res.re)
                    val jumpTooLarge = drawing && abs(sy - prevSy) > h * 0.85f
                    if (!drawing || jumpTooLarge) {
                        path.moveTo(sx, sy.coerceIn(-h, 2 * h))
                        drawing = true
                    } else {
                        path.lineTo(sx, sy.coerceIn(-h, 2 * h))
                    }
                    prevSy = sy
                } else {
                    drawing = false
                }
            }
            drawPath(path, color = color, style = Stroke(width = 4.2f, cap = StrokeCap.Round))
        }

        // Crosshair trace marker
        if (traceX != null) {
            val tx = worldToScreenX(traceX)
            if (tx in 0f..w) {
                drawLine(traceColor.copy(alpha = 0.7f), Offset(tx, 0f), Offset(tx, h), strokeWidth = 2f)
                vars["x"] = Complex(traceX)
                compiledCurves.forEach { (_, node, color) ->
                    val res = node?.let { runCatching { it.eval(vars, useDegrees = false) }.getOrNull() }
                    if (res != null && res.isFinite && abs(res.im) < 1e-4) {
                        val ty = worldToScreenY(res.re)
                        if (ty in 0f..h) {
                            drawCircle(color, radius = 9f, center = Offset(tx, ty))
                            drawCircle(Color.White, radius = 4f, center = Offset(tx, ty))
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. 3D SURFACE PLOTTER CANVAS  z = f(x, y)
// =========================================================================

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class SurfaceQuad(
    val p0: Offset,
    val p1: Offset,
    val p2: Offset,
    val p3: Offset,
    val depth: Float,
    val normZ: Float
)

@Composable
fun Surface3DCanvas(
    expression: String,
    wireframe: Boolean,
    azimuthDeg: Float,
    elevationDeg: Float,
    zoom: Float,
    onOrbit: (Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val compiledNode = remember(expression) {
        runCatching { ExpressionEngine.compile(expression) }.getOrNull()
    }

    // Precompute height grid only when expression changes
    val gridN = 24
    val range = 4.0
    val heightGrid = remember(compiledNode) {
        if (compiledNode == null) null else sampleSurfaceGrid(compiledNode, gridN, range)
    }

    val axisColor = cs.onSurfaceVariant.copy(alpha = 0.65f)
    val wireColor = cs.background.copy(alpha = 0.45f)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    onOrbit(pan.x * 0.45f, pan.y * 0.45f, zoomChange)
                }
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val scale = min(size.width, size.height) * 0.095f * zoom
        val az = Math.toRadians(azimuthDeg.toDouble())
        val el = Math.toRadians(elevationDeg.toDouble())
        val cosAz = cos(az).toFloat(); val sinAz = sin(az).toFloat()
        val cosEl = cos(el).toFloat(); val sinEl = sin(el).toFloat()

        fun project(v: Vec3): Pair<Offset, Float> {
            val rx = v.x * cosAz - v.y * sinAz
            val ry = v.x * sinAz + v.y * cosAz
            val py = ry * sinEl - v.z * cosEl
            val depth = ry * cosEl + v.z * sinEl
            return Offset(cx + rx * scale, cy + py * scale) to depth
        }

        // Draw 3D coordinate axes box
        val axisLen = 4.2f
        val origin = project(Vec3(0f, 0f, 0f)).first
        val xEnd = project(Vec3(axisLen, 0f, 0f)).first
        val yEnd = project(Vec3(0f, axisLen, 0f)).first
        val zEnd = project(Vec3(0f, 0f, 2.8f)).first
        drawLine(Color(0xFF00D4FF), origin, xEnd, strokeWidth = 2.5f)
        drawLine(Color(0xFF2EE59D), origin, yEnd, strokeWidth = 2.5f)
        drawLine(Color(0xFFFF7A2F), origin, zEnd, strokeWidth = 2.5f)

        val grid = heightGrid ?: return@Canvas
        val (pts, zMin, zMax) = grid
        val zSpan = max(0.001f, zMax - zMin)

        // Project all grid vertices once
        val proj = Array(gridN) { i ->
            Array(gridN) { j ->
                project(pts[i][j])
            }
        }

        val quads = ArrayList<SurfaceQuad>((gridN - 1) * (gridN - 1))
        for (i in 0 until gridN - 1) {
            for (j in 0 until gridN - 1) {
                val (o0, d0) = proj[i][j]
                val (o1, d1) = proj[i + 1][j]
                val (o2, d2) = proj[i + 1][j + 1]
                val (o3, d3) = proj[i][j + 1]
                val avgZ = (pts[i][j].z + pts[i + 1][j].z + pts[i + 1][j + 1].z + pts[i][j + 1].z) * 0.25f
                val normZ = ((avgZ - zMin) / zSpan).coerceIn(0f, 1f)
                val avgDepth = (d0 + d1 + d2 + d3) * 0.25f
                quads.add(SurfaceQuad(o0, o1, o2, o3, avgDepth, normZ))
            }
        }

        // Painter's algorithm: sort back-to-front
        quads.sortBy { it.depth }

        val path = Path()
        for (q in quads) {
            path.reset()
            path.moveTo(q.p0.x, q.p0.y)
            path.lineTo(q.p1.x, q.p1.y)
            path.lineTo(q.p2.x, q.p2.y)
            path.lineTo(q.p3.x, q.p3.y)
            path.close()
            drawPath(path, color = engineeringColormap(q.normZ))
            if (wireframe) {
                drawPath(path, color = wireColor, style = Stroke(width = 1.1f))
            }
        }

        // Axis letter cues
        val paint = Paint().apply {
            color = axisColor.toArgb()
            textSize = 28f
            isAntiAlias = true
        }
        drawIntoCanvas {
            it.nativeCanvas.drawText("X", xEnd.x + 6f, xEnd.y, paint)
            it.nativeCanvas.drawText("Y", yEnd.x + 6f, yEnd.y, paint)
            it.nativeCanvas.drawText("Z", zEnd.x + 6f, zEnd.y, paint)
        }
    }
}

private fun sampleSurfaceGrid(
    node: ExprNode,
    n: Int,
    range: Double
): Triple<Array<Array<Vec3>>, Float, Float> {
    var zMin = Float.POSITIVE_INFINITY
    var zMax = Float.NEGATIVE_INFINITY
    val vars = HashMap<String, Complex>(4)
    val pts = Array(n) { i ->
        val x = -range + (2.0 * range * i) / (n - 1)
        Array(n) { j ->
            val y = -range + (2.0 * range * j) / (n - 1)
            vars["x"] = Complex(x)
            vars["y"] = Complex(y)
            val rawZ = runCatching { node.eval(vars, false).re }.getOrDefault(0.0)
            val clampedZ = if (rawZ.isFinite()) rawZ.coerceIn(-4.5, 4.5).toFloat() else 0f
            if (clampedZ < zMin) zMin = clampedZ
            if (clampedZ > zMax) zMax = clampedZ
            Vec3(x.toFloat(), y.toFloat(), clampedZ)
        }
    }
    return Triple(pts, zMin, zMax)
}

// =========================================================================
// 3. 3D PARAMETRIC CURVE & MATRIX e^(At) TRAJECTORY CANVAS
// =========================================================================

@Composable
fun Parametric3DCanvas(
    xExpr: String,
    yExpr: String,
    zExpr: String,
    tMin: Float,
    tMax: Float,
    matrixTrajectory: List<TrajectoryPoint3D>?,
    azimuthDeg: Float,
    elevationDeg: Float,
    zoom: Float,
    onOrbit: (Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val points = remember(xExpr, yExpr, zExpr, tMin, tMax, matrixTrajectory) {
        if (matrixTrajectory != null) {
            matrixTrajectory
        } else {
            val nx = runCatching { ExpressionEngine.compile(xExpr) }.getOrNull()
            val ny = runCatching { ExpressionEngine.compile(yExpr) }.getOrNull()
            val nz = runCatching { ExpressionEngine.compile(zExpr) }.getOrNull()
            if (nx == null || ny == null || nz == null) emptyList()
            else {
                val steps = 220
                val vars = HashMap<String, Complex>(2)
                (0..steps).mapNotNull { i ->
                    val t = tMin + (tMax - tMin) * (i.toFloat() / steps)
                    vars["t"] = Complex(t.toDouble())
                    val px = runCatching { nx.eval(vars, false).re.toFloat() }.getOrNull()
                    val py = runCatching { ny.eval(vars, false).re.toFloat() }.getOrNull()
                    val pz = runCatching { nz.eval(vars, false).re.toFloat() }.getOrNull()
                    if (px != null && py != null && pz != null && px.isFinite() && py.isFinite() && pz.isFinite()) {
                        TrajectoryPoint3D(px, py, pz, t)
                    } else null
                }
            }
        }
    }

    val maxExtent = remember(points) {
        val m = points.maxOfOrNull { max(abs(it.x), max(abs(it.y), abs(it.z))) } ?: 2f
        max(1.2f, m)
    }

    val axisColor = cs.onSurfaceVariant.toArgb()

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    onOrbit(pan.x * 0.45f, pan.y * 0.45f, zoomChange)
                }
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val scale = min(size.width, size.height) * 0.34f * zoom / maxExtent
        val az = Math.toRadians(azimuthDeg.toDouble())
        val el = Math.toRadians(elevationDeg.toDouble())
        val cosAz = cos(az).toFloat(); val sinAz = sin(az).toFloat()
        val cosEl = cos(el).toFloat(); val sinEl = sin(el).toFloat()

        fun project(x: Float, y: Float, z: Float): Offset {
            val rx = x * cosAz - y * sinAz
            val ry = x * sinAz + y * cosAz
            val py = ry * sinEl - z * cosEl
            return Offset(cx + rx * scale, cy + py * scale)
        }

        // Draw 3D coordinate axes
        val ax = maxExtent * 1.15f
        val o = project(0f, 0f, 0f)
        val xEnd = project(ax, 0f, 0f)
        val yEnd = project(0f, ax, 0f)
        val zEnd = project(0f, 0f, ax)
        drawLine(Color(0xFF00D4FF).copy(alpha = 0.7f), o, xEnd, strokeWidth = 2f)
        drawLine(Color(0xFF2EE59D).copy(alpha = 0.7f), o, yEnd, strokeWidth = 2f)
        drawLine(Color(0xFFFF7A2F).copy(alpha = 0.7f), o, zEnd, strokeWidth = 2f)

        val paint = Paint().apply {
            color = axisColor
            textSize = 26f
            isAntiAlias = true
        }
        drawIntoCanvas {
            it.nativeCanvas.drawText("x₁", xEnd.x + 4f, xEnd.y, paint)
            it.nativeCanvas.drawText("x₂", yEnd.x + 4f, yEnd.y, paint)
            it.nativeCanvas.drawText("x₃/t", zEnd.x + 4f, zEnd.y, paint)
        }

        if (points.size >= 2) {
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val s0 = project(p0.x, p0.y, p0.z)
                val s1 = project(p1.x, p1.y, p1.z)
                val frac = i.toFloat() / (points.size - 1)
                drawLine(
                    color = engineeringColormap(frac),
                    start = s0,
                    end = s1,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
            // Start (t=0) and End markers
            val startPt = project(points.first().x, points.first().y, points.first().z)
            val endPt = project(points.last().x, points.last().y, points.last().z)
            drawCircle(Color(0xFF2EE59D), radius = 9f, center = startPt)
            drawCircle(Color(0xFFFF7A2F), radius = 9f, center = endPt)
        }
    }
}

// =========================================================================
// 4. COMPLEX DOMAIN COLORING CANVAS  w = f(z)
// =========================================================================

@Composable
fun ComplexDomainCanvas(
    expression: String,
    xMin: Double,
    xMax: Double,
    yMin: Double,
    yMax: Double,
    onPanZoom: (Double, Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val bitmap: ImageBitmap? = remember(expression, xMin, xMax, yMin, yMax) {
        val node = runCatching { ExpressionEngine.compile(expression) }.getOrNull()
        if (node == null) null else renderComplexDomainBitmap(node, xMin, xMax, yMin, yMax)
    }

    val axisColor = cs.onSurface.copy(alpha = 0.5f)
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (size.width > 0 && size.height > 0) {
                        onPanZoom(
                            pan.x.toDouble() / size.width,
                            pan.y.toDouble() / size.height,
                            zoom.toDouble().coerceIn(0.7, 1.4)
                        )
                    }
                }
            }
    ) {
        if (bitmap != null) {
            drawImage(
                image = bitmap,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt(), size.height.toInt())
            )
        }
        // Subtle Real / Imaginary axes overlay
        val x0 = (((0.0 - xMin) / (xMax - xMin)) * size.width).toFloat()
        val y0 = (size.height - ((0.0 - yMin) / (yMax - yMin)) * size.height).toFloat()
        if (x0 in 0f..size.width) drawLine(axisColor, Offset(x0, 0f), Offset(x0, size.height), 2f)
        if (y0 in 0f..size.height) drawLine(axisColor, Offset(0f, y0), Offset(size.width, y0), 2f)
    }
}

private fun renderComplexDomainBitmap(
    node: ExprNode,
    xMin: Double,
    xMax: Double,
    yMin: Double,
    yMax: Double
): ImageBitmap {
    val resW = 180
    val resH = 140
    val pixels = IntArray(resW * resH)
    val hsv = FloatArray(3)
    val vars = HashMap<String, Complex>(2)

    for (py in 0 until resH) {
        val im = yMax - (py.toDouble() / (resH - 1)) * (yMax - yMin)
        for (px in 0 until resW) {
            val re = xMin + (px.toDouble() / (resW - 1)) * (xMax - xMin)
            vars["z"] = Complex(re, im)
            val w = runCatching { node.eval(vars, false) }.getOrNull()
            pixels[py * resW + px] = if (w == null || !w.isFinite) {
                AndroidColor.rgb(20, 24, 32)
            } else {
                val hue = (((w.argRad / (2.0 * PI)) + 1.0) % 1.0 * 360.0).toFloat()
                val mag = w.abs
                val logMag = ln(mag + 1e-9)
                // Contour bands for powers of e so poles and zeros pop visually
                val ring = (logMag - floor(logMag)).toFloat()
                val brightness = (0.35f + 0.55f * (1.0 - 1.0 / (1.0 + sqrt(mag))).toFloat()) * (0.82f + 0.18f * ring)
                val saturation = (0.95f - 0.35f * (mag / (mag + 6.0)).toFloat()).coerceIn(0.35f, 0.95f)
                hsv[0] = hue
                hsv[1] = saturation
                hsv[2] = brightness.coerceIn(0.08f, 1.0f)
                AndroidColor.HSVToColor(hsv)
            }
        }
    }
    val bmp = Bitmap.createBitmap(resW, resH, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, resW, 0, 0, resW, resH)
    return bmp.asImageBitmap()
}

private fun engineeringColormap(t: Float): Color {
    // Deep indigo -> electric cyan -> emerald -> signal orange
    val x = t.coerceIn(0f, 1f)
    return when {
        x < 0.33f -> lerpColor(Color(0xFF1D2B64), Color(0xFF00D4FF), x / 0.33f)
        x < 0.66f -> lerpColor(Color(0xFF00D4FF), Color(0xFF2EE59D), (x - 0.33f) / 0.33f)
        else -> lerpColor(Color(0xFF2EE59D), Color(0xFFFF7A2F), (x - 0.66f) / 0.34f)
    }
}

private fun lerpColor(a: Color, b: Color, f: Float): Color = Color(
    red = a.red + (b.red - a.red) * f,
    green = a.green + (b.green - a.green) * f,
    blue = a.blue + (b.blue - a.blue) * f,
    alpha = 0.92f
)

private fun niceStep(rawStep: Double): Double {
    if (rawStep <= 0.0 || !rawStep.isFinite()) return 1.0
    val exp = floor(log10(rawStep))
    val base = 10.0.pow(exp)
    val frac = rawStep / base
    val nice = when {
        frac < 1.5 -> 1.0
        frac < 3.5 -> 2.0
        frac < 7.5 -> 5.0
        else -> 10.0
    }
    return nice * base
}
