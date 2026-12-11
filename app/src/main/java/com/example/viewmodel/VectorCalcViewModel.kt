package com.example.viewmodel

import androidx.lifecycle.ViewModel
import com.example.engine.BaseAndBitEngine
import com.example.engine.BaseConversionResult
import com.example.engine.BitWidth
import com.example.engine.BitwiseOp
import com.example.engine.BooleanSimplificationResult
import com.example.engine.BooleanSimplifier
import com.example.engine.CellState
import com.example.engine.Complex
import com.example.engine.ComplexMatrix
import com.example.engine.ExpressionEngine
import com.example.engine.NumberBase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

enum class WorkspaceTab {
    CALC, MATRIX, LOGIC, PLOT
}

data class CalcHistoryEntry(
    val expression: String,
    val rectResult: String,
    val polarResult: String
)

data class CalcUiState(
    val expression: String = "(3 + 4i) * exp(i * pi / 3)",
    val liveRect: String = "",
    val livePolar: String = "",
    val lastResult: Complex = Complex.ZERO,
    val lastAns: Complex = Complex.ZERO,
    val useDegrees: Boolean = false,
    val showPolarPrimary: Boolean = false,
    val showSecondFunctions: Boolean = false,
    val error: String? = null,
    val history: List<CalcHistoryEntry> = emptyList(),
    val showHistorySheet: Boolean = false
)

enum class MatrixEditorTarget { A, B }

enum class MatrixOp(val label: String, val badge: String) {
    EXPM("e^(A·t)", "Matrix Exponential"),
    ADD("A + B", "Sum"),
    SUB("A − B", "Difference"),
    MUL("A × B", "Product"),
    INV("A⁻¹", "Inverse"),
    DET("det(A)", "Determinant"),
    TRACE("tr(A)", "Trace"),
    RANK("rank(A)", "Rank"),
    TRANSPOSE("Aᵀ", "Transpose"),
    HERMITIAN("Aᴴ", "Conjugate Transpose"),
    POWER("Aⁿ", "Matrix Power"),
    EIGEN("λ(A)", "Eigenvalues"),
    SOLVE("Ax = B", "Linear System")
}

data class MatrixUiState(
    val rowsA: Int = 2,
    val colsA: Int = 2,
    val rowsB: Int = 2,
    val colsB: Int = 2,
    val gridA: List<List<String>> = listOf(
        listOf("0", "1"),
        listOf("-4", "-0.6")
    ),
    val gridB: List<List<String>> = listOf(
        listOf("1", "0"),
        listOf("0", "1")
    ),
    val activeEditor: MatrixEditorTarget = MatrixEditorTarget.A,
    val tScalarText: String = "1.0",
    val tSliderValue: Float = 1.0f,
    val powerN: Int = 2,
    val lastOp: MatrixOp = MatrixOp.EXPM,
    val resultTitle: String = "e^(A·t) at t = 1.0",
    val resultMatrix: ComplexMatrix? = null,
    val resultScalar: String? = null,
    val resultEigenvalues: List<Complex>? = null,
    val error: String? = null
)

enum class LogicSubTab { BASE_CALC, BOOL_SIMPLIFY }

data class LogicUiState(
    val subTab: LogicSubTab = LogicSubTab.BASE_CALC,
    val activeBase: NumberBase = NumberBase.HEX,
    val bitWidth: BitWidth = BitWidth.BIT_16,
    val isSigned: Boolean = false,
    val inputText: String = "A5",
    val currentUnsigned: ULong = 0xA5UL,
    val conversion: BaseConversionResult = BaseAndBitEngine.convert(0xA5UL, BitWidth.BIT_16, false),
    val operandA: ULong? = null,
    val pendingOp: BitwiseOp? = null,
    val lastOpSummary: String? = null,
    val lastOpBinaryA: String? = null,
    val lastOpBinaryB: String? = null,
    val lastOpBinaryRes: String? = null,
    val baseError: String? = null,
    // Boolean Simplification / K-Map
    val numVars: Int = 3,
    val boolExpressionInput: String = "A'B'C + A'BC + AB'C + ABC",
    val truthTable: List<CellState> = listOf(
        CellState.ZERO, CellState.ONE, CellState.ZERO, CellState.ONE,
        CellState.ZERO, CellState.ONE, CellState.ZERO, CellState.ONE
    ),
    val simplification: BooleanSimplificationResult? = null,
    val boolError: String? = null
)

enum class PlotMode(val label: String) {
    PLOT_2D("2D f(x)"),
    SURFACE_3D("3D z(x,y)"),
    PARAMETRIC_3D("3D / Φ(t)"),
    COMPLEX_DOMAIN("Complex f(z)")
}

data class Curve2D(
    val id: Int,
    val expression: String,
    val enabled: Boolean = true
)

data class TrajectoryPoint3D(val x: Float, val y: Float, val z: Float, val t: Float)

data class PlotUiState(
    val mode: PlotMode = PlotMode.PLOT_2D,
    val curves2D: List<Curve2D> = listOf(
        Curve2D(1, "exp(-0.25*x) * cos(3*x)", true),
        Curve2D(2, "0.5 * sin(x)", true)
    ),
    val surfaceExpr: String = "sin(sqrt(x^2 + y^2)) * exp(-0.08*(x^2 + y^2))",
    val surfaceWireframe: Boolean = true,
    val paramXExpr: String = "cos(t) * exp(-0.08*t)",
    val paramYExpr: String = "sin(t) * exp(-0.08*t)",
    val paramZExpr: String = "t / 4 - 2",
    val paramTMin: Float = 0f,
    val paramTMax: Float = 16f,
    val matrixTrajectoryLabel: String? = null,
    val matrixTrajectoryPoints: List<TrajectoryPoint3D>? = null,
    val complexExpr: String = "(z^2 - 1) / (z + 0.5i)",
    val xMin: Double = -6.0,
    val xMax: Double = 6.0,
    val yMin: Double = -4.0,
    val yMax: Double = 4.0,
    val azimuthDeg: Float = 38f,
    val elevationDeg: Float = 28f,
    val zoom3D: Float = 1.0f,
    val traceX: Double? = null
)

class VectorCalcViewModel : ViewModel() {

    private val _darkTheme = MutableStateFlow(true)
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _selectedTab = MutableStateFlow(WorkspaceTab.CALC)
    val selectedTab: StateFlow<WorkspaceTab> = _selectedTab.asStateFlow()

    private val _calcState = MutableStateFlow(CalcUiState())
    val calcState: StateFlow<CalcUiState> = _calcState.asStateFlow()

    private val _matrixState = MutableStateFlow(MatrixUiState())
    val matrixState: StateFlow<MatrixUiState> = _matrixState.asStateFlow()

    private val _logicState = MutableStateFlow(LogicUiState())
    val logicState: StateFlow<LogicUiState> = _logicState.asStateFlow()

    private val _plotState = MutableStateFlow(PlotUiState())
    val plotState: StateFlow<PlotUiState> = _plotState.asStateFlow()

    init {
        evaluateCalcLive()
        runMatrixOperation(MatrixOp.EXPM)
        recomputeSimplification()
    }

    fun toggleTheme() {
        _darkTheme.update { !it }
    }

    fun selectTab(tab: WorkspaceTab) {
        _selectedTab.value = tab
    }

    // =========================================================================
    // 1. COMPLEX & SCIENTIFIC CALCULATOR
    // =========================================================================

    fun appendCalcToken(token: String) {
        _calcState.update { it.copy(expression = it.expression + token, error = null) }
        evaluateCalcLive()
    }

    fun setCalcExpression(expr: String) {
        _calcState.update { it.copy(expression = expr, error = null) }
        evaluateCalcLive()
    }

    fun backspaceCalc() {
        _calcState.update { state ->
            if (state.expression.isEmpty()) state
            else state.copy(expression = state.expression.dropLast(1), error = null)
        }
        evaluateCalcLive()
    }

    fun clearCalc() {
        _calcState.update {
            it.copy(expression = "", liveRect = "", livePolar = "", error = null)
        }
    }

    fun toggleAngleMode() {
        _calcState.update { it.copy(useDegrees = !it.useDegrees) }
        evaluateCalcLive()
    }

    fun togglePolarPrimary() {
        _calcState.update { it.copy(showPolarPrimary = !it.showPolarPrimary) }
    }

    fun toggleSecondFunctions() {
        _calcState.update { it.copy(showSecondFunctions = !it.showSecondFunctions) }
    }

    fun setHistorySheetVisible(visible: Boolean) {
        _calcState.update { it.copy(showHistorySheet = visible) }
    }

    fun recallHistoryEntry(entry: CalcHistoryEntry) {
        _calcState.update {
            it.copy(expression = entry.expression, showHistorySheet = false, error = null)
        }
        evaluateCalcLive()
    }

    fun evaluateCalcCommit() {
        val st = _calcState.value
        val expr = st.expression.trim()
        if (expr.isEmpty()) return
        try {
            val res = ExpressionEngine.evaluate(
                input = expr,
                vars = mapOf("ans" to st.lastAns),
                useDegrees = st.useDegrees
            )
            val rect = res.formatRect()
            val polar = res.formatPolar(st.useDegrees)
            val entry = CalcHistoryEntry(expr, rect, polar)
            _calcState.update {
                it.copy(
                    liveRect = rect,
                    livePolar = polar,
                    lastResult = res,
                    lastAns = res,
                    error = null,
                    history = (listOf(entry) + it.history).take(30)
                )
            }
        } catch (e: Exception) {
            _calcState.update { it.copy(error = e.message ?: "Syntax error") }
        }
    }

    private fun evaluateCalcLive() {
        val st = _calcState.value
        val expr = st.expression.trim()
        if (expr.isEmpty()) {
            _calcState.update { it.copy(liveRect = "", livePolar = "", error = null) }
            return
        }
        try {
            val res = ExpressionEngine.evaluate(
                input = expr,
                vars = mapOf("ans" to st.lastAns),
                useDegrees = st.useDegrees
            )
            _calcState.update {
                it.copy(
                    liveRect = res.formatRect(),
                    livePolar = res.formatPolar(st.useDegrees),
                    lastResult = res,
                    error = null
                )
            }
        } catch (_: Exception) {
            // While typing incomplete expressions like "sin(", suppress noisy red errors
            _calcState.update { it.copy(liveRect = "", livePolar = "") }
        }
    }

    // =========================================================================
    // 2. MATRIX ALGEBRA & e^(A·t) WORKSPACE
    // =========================================================================

    fun selectMatrixEditor(target: MatrixEditorTarget) {
        _matrixState.update { it.copy(activeEditor = target) }
    }

    fun resizeMatrix(target: MatrixEditorTarget, newRows: Int, newCols: Int) {
        val r = newRows.coerceIn(1, 5)
        val c = newCols.coerceIn(1, 5)
        _matrixState.update { st ->
            val oldGrid = if (target == MatrixEditorTarget.A) st.gridA else st.gridB
            val newGrid = List(r) { row ->
                List(c) { col ->
                    oldGrid.getOrNull(row)?.getOrNull(col)
                        ?: if (row == col) "1" else "0"
                }
            }
            if (target == MatrixEditorTarget.A) {
                st.copy(rowsA = r, colsA = c, gridA = newGrid, error = null)
            } else {
                st.copy(rowsB = r, colsB = c, gridB = newGrid, error = null)
            }
        }
    }

    fun updateMatrixCell(target: MatrixEditorTarget, row: Int, col: Int, value: String) {
        _matrixState.update { st ->
            val grid = if (target == MatrixEditorTarget.A) st.gridA else st.gridB
            val updated = grid.mapIndexed { r, rowList ->
                if (r != row) rowList else rowList.mapIndexed { c, cell ->
                    if (c != col) cell else value
                }
            }
            if (target == MatrixEditorTarget.A) st.copy(gridA = updated, error = null)
            else st.copy(gridB = updated, error = null)
        }
    }

    fun updateMatrixTText(text: String) {
        val parsed = text.toFloatOrNull()
        _matrixState.update {
            it.copy(
                tScalarText = text,
                tSliderValue = parsed?.coerceIn(-5f, 10f) ?: it.tSliderValue
            )
        }
        if (parsed != null && _matrixState.value.lastOp == MatrixOp.EXPM) {
            runMatrixOperation(MatrixOp.EXPM)
        }
    }

    fun updateMatrixTSlider(t: Float) {
        val rounded = (kotlin.math.round(t * 20f) / 20f)
        _matrixState.update {
            it.copy(tSliderValue = rounded, tScalarText = String.format(java.util.Locale.US, "%.2f", rounded))
        }
        runMatrixOperation(MatrixOp.EXPM)
    }

    fun updateMatrixPowerN(n: Int) {
        _matrixState.update { it.copy(powerN = n.coerceIn(-10, 20)) }
        if (_matrixState.value.lastOp == MatrixOp.POWER) {
            runMatrixOperation(MatrixOp.POWER)
        }
    }

    fun loadMatrixPreset(presetName: String) {
        val grid: List<List<String>> = when (presetName) {
            "Damped Oscillator" -> listOf(
                listOf("0", "1"),
                listOf("-4", "-0.6")
            )
            "3D Rotation" -> listOf(
                listOf("0", "-1", "0.2"),
                listOf("1", "0", "-0.5"),
                listOf("-0.2", "0.5", "-0.3")
            )
            "Complex Hermitian" -> listOf(
                listOf("2", "1-i"),
                listOf("1+i", "3")
            )
            "Jordan Block" -> listOf(
                listOf("-1", "1", "0"),
                listOf("0", "-1", "1"),
                listOf("0", "0", "-1")
            )
            else -> listOf(
                listOf("1", "0"),
                listOf("0", "1")
            )
        }
        _matrixState.update {
            it.copy(
                activeEditor = MatrixEditorTarget.A,
                rowsA = grid.size,
                colsA = grid[0].size,
                gridA = grid,
                error = null
            )
        }
        runMatrixOperation(MatrixOp.EXPM)
    }

    fun useResultAsMatrixA() {
        val res = _matrixState.value.resultMatrix ?: return
        val newGrid = List(res.rows) { r ->
            List(res.cols) { c -> res[r, c].formatCompact(4) }
        }
        _matrixState.update {
            it.copy(
                activeEditor = MatrixEditorTarget.A,
                rowsA = res.rows,
                colsA = res.cols,
                gridA = newGrid,
                error = null
            )
        }
    }

    fun runMatrixOperation(op: MatrixOp) {
        val st = _matrixState.value
        val useDeg = _calcState.value.useDegrees
        try {
            val matA = ComplexMatrix.fromStrings(st.gridA, useDeg)
            val matB by lazy { ComplexMatrix.fromStrings(st.gridB, useDeg) }
            val tVal = st.tScalarText.toDoubleOrNull() ?: 1.0

            when (op) {
                MatrixOp.EXPM -> {
                    val res = matA.expm(tVal)
                    _matrixState.update {
                        it.copy(
                            lastOp = op,
                            resultTitle = "e^(A·t)  [t = ${Complex.formatDouble(tVal, 3)}]",
                            resultMatrix = res,
                            resultScalar = null,
                            resultEigenvalues = null,
                            error = null
                        )
                    }
                }
                MatrixOp.ADD -> setMatrixRes(op, "A + B", matA + matB)
                MatrixOp.SUB -> setMatrixRes(op, "A − B", matA - matB)
                MatrixOp.MUL -> setMatrixRes(op, "A × B", matA * matB)
                MatrixOp.INV -> setMatrixRes(op, "A⁻¹", matA.inverse())
                MatrixOp.TRANSPOSE -> setMatrixRes(op, "Aᵀ", matA.transpose())
                MatrixOp.HERMITIAN -> setMatrixRes(op, "Aᴴ (Conjugate Transpose)", matA.conjugateTranspose())
                MatrixOp.POWER -> setMatrixRes(op, "A^${st.powerN}", matA.power(st.powerN))
                MatrixOp.SOLVE -> setMatrixRes(op, "X = A⁻¹B  (Solve AX = B)", matA.solve(matB))
                MatrixOp.DET -> {
                    val d = matA.determinant()
                    _matrixState.update {
                        it.copy(
                            lastOp = op,
                            resultTitle = "det(A)",
                            resultMatrix = null,
                            resultScalar = d.formatRect(6),
                            resultEigenvalues = null,
                            error = null
                        )
                    }
                }
                MatrixOp.TRACE -> {
                    val tr = matA.trace()
                    _matrixState.update {
                        it.copy(
                            lastOp = op,
                            resultTitle = "tr(A)",
                            resultMatrix = null,
                            resultScalar = tr.formatRect(6),
                            resultEigenvalues = null,
                            error = null
                        )
                    }
                }
                MatrixOp.RANK -> {
                    val rk = matA.rank()
                    _matrixState.update {
                        it.copy(
                            lastOp = op,
                            resultTitle = "rank(A)",
                            resultMatrix = null,
                            resultScalar = rk.toString(),
                            resultEigenvalues = null,
                            error = null
                        )
                    }
                }
                MatrixOp.EIGEN -> {
                    val eigs = matA.eigenvalues()
                    _matrixState.update {
                        it.copy(
                            lastOp = op,
                            resultTitle = "Eigenvalues λ(A)",
                            resultMatrix = null,
                            resultScalar = null,
                            resultEigenvalues = eigs,
                            error = null
                        )
                    }
                }
            }
        } catch (e: Exception) {
            _matrixState.update { it.copy(error = e.message ?: "Matrix calculation error") }
        }
    }

    private fun setMatrixRes(op: MatrixOp, title: String, matrix: ComplexMatrix) {
        _matrixState.update {
            it.copy(
                lastOp = op,
                resultTitle = title,
                resultMatrix = matrix,
                resultScalar = null,
                resultEigenvalues = null,
                error = null
            )
        }
    }

    /** Computes state trajectory x(t) = e^(A·t) * x0 and sends it directly to the 3D Plotter! */
    fun plotMatrixExponentialTrajectory() {
        val st = _matrixState.value
        val useDeg = _calcState.value.useDegrees
        try {
            val matA = ComplexMatrix.fromStrings(st.gridA, useDeg)
            if (!matA.isSquare || matA.rows < 2) {
                _matrixState.update { it.copy(error = "Need at least a 2×2 square matrix to plot e^(At) trajectory") }
                return
            }
            val n = matA.rows
            // Initial state vector x0 = [1, 0, ..., 0]^T (or [1, 0.5, 0.5] for 3D)
            val x0 = ComplexMatrix.build(n, 1) { r, _ ->
                if (r == 0) Complex.ONE else Complex(0.25)
            }
            val steps = 140
            val tMax = 8.0
            val pts = ArrayList<TrajectoryPoint3D>(steps + 1)
            for (i in 0..steps) {
                val t = (i.toDouble() / steps) * tMax
                val xt = matA.expm(t) * x0
                val px = xt[0, 0].re.toFloat()
                val py = xt[1, 0].re.toFloat()
                val pz = if (n >= 3) xt[2, 0].re.toFloat() else (t / tMax * 4.0 - 2.0).toFloat()
                if (px.isFinite() && py.isFinite() && pz.isFinite() &&
                    abs(px) < 1e4f && abs(py) < 1e4f && abs(pz) < 1e4f
                ) {
                    pts.add(TrajectoryPoint3D(px, py, pz, t.toFloat()))
                }
            }
            _plotState.update {
                it.copy(
                    mode = PlotMode.PARAMETRIC_3D,
                    matrixTrajectoryLabel = "x(t) = e^(A·t)·x₀  (${n}×${n} state response, t ∈ [0, 8])",
                    matrixTrajectoryPoints = pts
                )
            }
            _selectedTab.value = WorkspaceTab.PLOT
        } catch (e: Exception) {
            _matrixState.update { it.copy(error = e.message ?: "Unable to plot e^(At) trajectory") }
        }
    }

    // =========================================================================
    // 3. BASE CONVERSION, BINARY CALC & BOOLEAN SIMPLIFICATION
    // =========================================================================

    fun selectLogicSubTab(subTab: LogicSubTab) {
        _logicState.update { it.copy(subTab = subTab) }
    }

    fun selectBase(base: NumberBase) {
        _logicState.update { st ->
            val formatted = when (base) {
                NumberBase.BIN -> st.conversion.binRaw.trimStart('0').ifEmpty { "0" }
                NumberBase.OCT -> st.conversion.oct
                NumberBase.DEC -> st.conversion.dec
                NumberBase.HEX -> st.conversion.hex
            }
            st.copy(activeBase = base, inputText = formatted, baseError = null)
        }
    }

    fun selectBitWidth(width: BitWidth) {
        _logicState.update { st ->
            val conv = BaseAndBitEngine.convert(st.currentUnsigned, width, st.isSigned)
            val formatted = formatForBase(conv, st.activeBase)
            st.copy(
                bitWidth = width,
                currentUnsigned = conv.rawUnsigned,
                conversion = conv,
                inputText = formatted,
                baseError = null
            )
        }
    }

    fun toggleSigned() {
        _logicState.update { st ->
            val newSigned = !st.isSigned
            val conv = BaseAndBitEngine.convert(st.currentUnsigned, st.bitWidth, newSigned)
            val formatted = formatForBase(conv, st.activeBase)
            st.copy(isSigned = newSigned, conversion = conv, inputText = formatted)
        }
    }

    fun updateBaseInput(text: String) {
        val st = _logicState.value
        try {
            val raw = BaseAndBitEngine.parseToUnsigned(text, st.activeBase, st.bitWidth, st.isSigned)
            val conv = BaseAndBitEngine.convert(raw, st.bitWidth, st.isSigned)
            _logicState.update {
                it.copy(
                    inputText = text.uppercase(),
                    currentUnsigned = conv.rawUnsigned,
                    conversion = conv,
                    baseError = null
                )
            }
        } catch (e: Exception) {
            _logicState.update { it.copy(inputText = text.uppercase(), baseError = e.message) }
        }
    }

    fun appendBaseDigit(digit: String) {
        val st = _logicState.value
        val baseText = if (st.inputText == "0") digit else st.inputText + digit
        updateBaseInput(baseText)
    }

    fun backspaceBase() {
        val st = _logicState.value
        val next = if (st.inputText.length <= 1) "0" else st.inputText.dropLast(1)
        updateBaseInput(next)
    }

    fun clearBase() {
        val st = _logicState.value
        val conv = BaseAndBitEngine.convert(0UL, st.bitWidth, st.isSigned)
        _logicState.update {
            it.copy(
                inputText = "0",
                currentUnsigned = 0UL,
                conversion = conv,
                operandA = null,
                pendingOp = null,
                lastOpSummary = null,
                lastOpBinaryA = null,
                lastOpBinaryB = null,
                lastOpBinaryRes = null,
                baseError = null
            )
        }
    }

    fun toggleBit(bitIndex: Int) {
        _logicState.update { st ->
            val updated = BaseAndBitEngine.toggleBit(st.currentUnsigned, bitIndex, st.bitWidth)
            val conv = BaseAndBitEngine.convert(updated, st.bitWidth, st.isSigned)
            st.copy(
                currentUnsigned = conv.rawUnsigned,
                conversion = conv,
                inputText = formatForBase(conv, st.activeBase),
                baseError = null
            )
        }
    }

    fun triggerBitwiseOp(op: BitwiseOp) {
        val st = _logicState.value
        if (op.isUnary) {
            try {
                val res = BaseAndBitEngine.applyOperation(st.currentUnsigned, 0UL, op, st.bitWidth, st.isSigned)
                val convA = BaseAndBitEngine.convert(st.currentUnsigned, st.bitWidth, st.isSigned)
                val convR = BaseAndBitEngine.convert(res, st.bitWidth, st.isSigned)
                _logicState.update {
                    it.copy(
                        currentUnsigned = convR.rawUnsigned,
                        conversion = convR,
                        inputText = formatForBase(convR, st.activeBase),
                        lastOpSummary = "${op.label}(${formatForBase(convA, st.activeBase)}) = ${formatForBase(convR, st.activeBase)}",
                        lastOpBinaryA = convA.binGrouped,
                        lastOpBinaryB = null,
                        lastOpBinaryRes = convR.binGrouped,
                        baseError = null
                    )
                }
            } catch (e: Exception) {
                _logicState.update { it.copy(baseError = e.message) }
            }
        } else {
            _logicState.update {
                it.copy(
                    operandA = st.currentUnsigned,
                    pendingOp = op,
                    inputText = "0",
                    baseError = null
                )
            }
        }
    }

    fun commitBitwiseOp() {
        val st = _logicState.value
        val a = st.operandA ?: return
        val op = st.pendingOp ?: return
        val b = st.currentUnsigned
        try {
            val res = BaseAndBitEngine.applyOperation(a, b, op, st.bitWidth, st.isSigned)
            val convA = BaseAndBitEngine.convert(a, st.bitWidth, st.isSigned)
            val convB = BaseAndBitEngine.convert(b, st.bitWidth, st.isSigned)
            val convR = BaseAndBitEngine.convert(res, st.bitWidth, st.isSigned)
            _logicState.update {
                it.copy(
                    currentUnsigned = convR.rawUnsigned,
                    conversion = convR,
                    inputText = formatForBase(convR, st.activeBase),
                    operandA = null,
                    pendingOp = null,
                    lastOpSummary = "${formatForBase(convA, st.activeBase)} ${op.symbol} ${formatForBase(convB, st.activeBase)} = ${formatForBase(convR, st.activeBase)}",
                    lastOpBinaryA = convA.binGrouped,
                    lastOpBinaryB = convB.binGrouped,
                    lastOpBinaryRes = convR.binGrouped,
                    baseError = null
                )
            }
        } catch (e: Exception) {
            _logicState.update { it.copy(baseError = e.message) }
        }
    }

    private fun formatForBase(conv: BaseConversionResult, base: NumberBase): String = when (base) {
        NumberBase.BIN -> conv.binRaw.trimStart('0').ifEmpty { "0" }
        NumberBase.OCT -> conv.oct
        NumberBase.DEC -> conv.dec
        NumberBase.HEX -> conv.hex
    }

    // --- Boolean Logic & K-Map ---

    fun setBoolVarCount(vars: Int) {
        val n = vars.coerceIn(2, 4)
        val newTable = List(1 shl n) { CellState.ZERO }
        _logicState.update { it.copy(numVars = n, truthTable = newTable, boolError = null) }
        recomputeSimplification()
    }

    fun toggleKMapCell(minterm: Int) {
        _logicState.update { st ->
            val updated = st.truthTable.toMutableList()
            if (minterm in updated.indices) {
                updated[minterm] = updated[minterm].next()
            }
            st.copy(truthTable = updated, boolError = null)
        }
        recomputeSimplification()
    }

    fun clearKMap() {
        _logicState.update { st ->
            st.copy(truthTable = List(1 shl st.numVars) { CellState.ZERO }, boolError = null)
        }
        recomputeSimplification()
    }

    fun updateBoolExpressionText(text: String) {
        _logicState.update { it.copy(boolExpressionInput = text, boolError = null) }
    }

    fun applyBoolExpression() {
        val expr = _logicState.value.boolExpressionInput
        try {
            val (nVars, table) = BooleanSimplifier.parseExpressionToTruthTable(expr)
            _logicState.update {
                it.copy(numVars = nVars, truthTable = table, boolError = null)
            }
            recomputeSimplification()
        } catch (e: Exception) {
            _logicState.update { it.copy(boolError = e.message ?: "Invalid Boolean expression") }
        }
    }

    fun loadBoolPreset(expr: String) {
        _logicState.update { it.copy(boolExpressionInput = expr) }
        applyBoolExpression()
    }

    private fun recomputeSimplification() {
        val st = _logicState.value
        try {
            val res = BooleanSimplifier.simplifyFromTruthTable(st.numVars, st.truthTable)
            _logicState.update { it.copy(simplification = res, boolError = null) }
        } catch (e: Exception) {
            _logicState.update { it.copy(boolError = e.message) }
        }
    }

    // =========================================================================
    // 4. 2D / 3D / PARAMETRIC / COMPLEX PLOTTER
    // =========================================================================

    fun selectPlotMode(mode: PlotMode) {
        _plotState.update { it.copy(mode = mode, traceX = null) }
    }

    fun updateCurve2D(id: Int, expression: String) {
        _plotState.update { st ->
            st.copy(curves2D = st.curves2D.map { if (it.id == id) it.copy(expression = expression) else it })
        }
    }

    fun toggleCurve2D(id: Int) {
        _plotState.update { st ->
            st.copy(curves2D = st.curves2D.map { if (it.id == id) it.copy(enabled = !it.enabled) else it })
        }
    }

    fun addCurve2D() {
        _plotState.update { st ->
            if (st.curves2D.size >= 4) return@update st
            val nextId = (st.curves2D.maxOfOrNull { it.id } ?: 0) + 1
            val defaults = listOf("x^2 / 4 - 2", "sin(2*x)", "1 / (1 + x^2)", "ln(abs(x) + 0.1)")
            st.copy(curves2D = st.curves2D + Curve2D(nextId, defaults[(nextId - 1) % defaults.size]))
        }
    }

    fun removeCurve2D(id: Int) {
        _plotState.update { st ->
            if (st.curves2D.size <= 1) st else st.copy(curves2D = st.curves2D.filterNot { it.id == id })
        }
    }

    fun panAndZoom2D(dxFraction: Double, dyFraction: Double, zoomFactor: Double) {
        _plotState.update { st ->
            val xSpan = (st.xMax - st.xMin) / zoomFactor
            val ySpan = (st.yMax - st.yMin) / zoomFactor
            val cx = (st.xMin + st.xMax) / 2.0 - dxFraction * (st.xMax - st.xMin)
            val cy = (st.yMin + st.yMax) / 2.0 + dyFraction * (st.yMax - st.yMin)
            val clampedXSpan = xSpan.coerceIn(0.2, 400.0)
            val clampedYSpan = ySpan.coerceIn(0.2, 400.0)
            st.copy(
                xMin = cx - clampedXSpan / 2.0,
                xMax = cx + clampedXSpan / 2.0,
                yMin = cy - clampedYSpan / 2.0,
                yMax = cy + clampedYSpan / 2.0
            )
        }
    }

    fun resetPlotView() {
        _plotState.update {
            it.copy(
                xMin = -6.0, xMax = 6.0, yMin = -4.0, yMax = 4.0,
                azimuthDeg = 38f, elevationDeg = 28f, zoom3D = 1.0f, traceX = null
            )
        }
    }

    fun setTraceX(x: Double?) {
        _plotState.update { it.copy(traceX = x) }
    }

    fun updateSurfaceExpr(expr: String) {
        _plotState.update { it.copy(surfaceExpr = expr) }
    }

    fun toggleSurfaceWireframe() {
        _plotState.update { it.copy(surfaceWireframe = !it.surfaceWireframe) }
    }

    fun orbit3D(deltaAzimuth: Float, deltaElevation: Float, zoomMult: Float = 1f) {
        _plotState.update { st ->
            st.copy(
                azimuthDeg = (st.azimuthDeg + deltaAzimuth) % 360f,
                elevationDeg = (st.elevationDeg + deltaElevation).coerceIn(-85f, 85f),
                zoom3D = (st.zoom3D * zoomMult).coerceIn(0.45f, 2.8f)
            )
        }
    }

    fun updateParametricExprs(x: String, y: String, z: String) {
        _plotState.update {
            it.copy(
                paramXExpr = x,
                paramYExpr = y,
                paramZExpr = z,
                matrixTrajectoryLabel = null,
                matrixTrajectoryPoints = null
            )
        }
    }

    fun updateComplexPlotExpr(expr: String) {
        _plotState.update { it.copy(complexExpr = expr) }
    }
}
