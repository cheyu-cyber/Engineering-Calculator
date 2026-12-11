package com.example

import com.example.engine.BaseAndBitEngine
import com.example.engine.BitWidth
import com.example.engine.BitwiseOp
import com.example.engine.BooleanSimplifier
import com.example.engine.CellState
import com.example.engine.Complex
import com.example.engine.ComplexMatrix
import com.example.engine.ExpressionEngine
import com.example.engine.NumberBase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

class EngineeringEngineTest {

    @Test
    fun complexEulerAndPhasorEvaluation() {
        // e^(i*pi) + 1 == 0
        val euler = ExpressionEngine.evaluate("exp(i * pi) + 1", useDegrees = false)
        assertEquals(0.0, euler.re, 1e-9)
        assertEquals(0.0, euler.im, 1e-9)

        // Phasor: 10∠60 in degrees == 5 + 8.660254i
        val phasor = ExpressionEngine.evaluate("10∠60", useDegrees = true)
        assertEquals(5.0, phasor.re, 1e-6)
        assertEquals(5.0 * kotlin.math.sqrt(3.0), phasor.im, 1e-6)

        // sqrt(-16) == 4i
        val sq = ExpressionEngine.evaluate("sqrt(-16)", useDegrees = false)
        assertEquals(0.0, sq.re, 1e-9)
        assertEquals(4.0, sq.im, 1e-9)
    }

    @Test
    fun matrixExponentialRotationAndJordanBlock() {
        // Skew-symmetric rotation generator A = [[0, -1], [1, 0]]
        // e^(A*t) == [[cos(t), -sin(t)], [sin(t), cos(t)]]
        val rotGen = ComplexMatrix.fromStrings(
            listOf(listOf("0", "-1"), listOf("1", "0"))
        )
        val t = 1.7
        val expRot = rotGen.expm(t)
        assertEquals(cos(t), expRot[0, 0].re, 1e-11)
        assertEquals(-sin(t), expRot[0, 1].re, 1e-11)
        assertEquals(sin(t), expRot[1, 0].re, 1e-11)
        assertEquals(cos(t), expRot[1, 1].re, 1e-11)

        // Defective 3x3 Jordan block J = [[-1, 1, 0], [0, -1, 1], [0, 0, -1]]
        // Exact e^(J*t) = e^(-t) * [[1, t, t^2/2], [0, 1, t], [0, 0, 1]]
        val jordan = ComplexMatrix.fromStrings(
            listOf(
                listOf("-1", "1", "0"),
                listOf("0", "-1", "1"),
                listOf("0", "0", "-1")
            )
        )
        val jt = 2.5
        val expJ = jordan.expm(jt)
        val factor = exp(-jt)
        assertEquals(factor, expJ[0, 0].re, 1e-10)
        assertEquals(factor * jt, expJ[0, 1].re, 1e-10)
        assertEquals(factor * jt * jt / 2.0, expJ[0, 2].re, 1e-10)
        assertEquals(factor, expJ[1, 1].re, 1e-10)
        assertEquals(factor * jt, expJ[1, 2].re, 1e-10)
        assertEquals(0.0, expJ[2, 0].abs, 1e-10)
    }

    @Test
    fun complexMatrixInverseAndEigenvalues() {
        // Hermitian matrix [[2, 1-i], [1+i, 3]] -> det = 6 - 2 = 4, eigenvalues = (5 +- sqrt(9))/2 = 4 and 1
        val herm = ComplexMatrix.fromStrings(
            listOf(listOf("2", "1-i"), listOf("1+i", "3"))
        )
        val det = herm.determinant()
        assertEquals(4.0, det.re, 1e-9)
        assertEquals(0.0, det.im, 1e-9)

        val prod = herm * herm.inverse()
        assertEquals(1.0, prod[0, 0].re, 1e-9)
        assertEquals(0.0, prod[0, 1].abs, 1e-9)
        assertEquals(0.0, prod[1, 0].abs, 1e-9)
        assertEquals(1.0, prod[1, 1].re, 1e-9)

        val eigs = herm.eigenvalues()
        assertEquals(2, eigs.size)
        assertTrue(eigs.any { abs(it.re - 4.0) < 1e-6 && abs(it.im) < 1e-6 })
        assertTrue(eigs.any { abs(it.re - 1.0) < 1e-6 && abs(it.im) < 1e-6 })
    }

    @Test
    fun baseConversionAndBitwiseOperations() {
        val raw = BaseAndBitEngine.parseToUnsigned("FF", NumberBase.HEX, BitWidth.BIT_8, signed = true)
        val convSigned = BaseAndBitEngine.convert(raw, BitWidth.BIT_8, signed = true)
        assertEquals("-1", convSigned.dec)
        assertEquals("FF", convSigned.hex)
        assertEquals("377", convSigned.oct)
        assertEquals("1111 1111", convSigned.binGrouped)

        val xorRes = BaseAndBitEngine.applyOperation(0b1010UL, 0b1100UL, BitwiseOp.XOR, BitWidth.BIT_8, false)
        assertEquals(0b0110UL, xorRes)

        val rolRes = BaseAndBitEngine.applyOperation(0x81UL, 1UL, BitwiseOp.ROL, BitWidth.BIT_8, false)
        assertEquals(0x03UL, rolRes)
    }

    @Test
    fun booleanQuineMcCluskeySimplification() {
        // A'B'C + A'BC + AB'C + ABC simplifies strictly to "C"
        val (nVars, table) = BooleanSimplifier.parseExpressionToTruthTable("A'B'C + A'BC + AB'C + ABC")
        assertEquals(3, nVars)
        val res = BooleanSimplifier.simplifyFromTruthTable(nVars, table)
        assertEquals("C", res.sopExpression)

        // 4-var K-Map with don't cares: m(0, 2, 8, 10) -> B'D'
        val t4 = MutableList(16) { CellState.ZERO }
        listOf(0, 2, 8, 10).forEach { t4[it] = CellState.ONE }
        val res4 = BooleanSimplifier.simplifyFromTruthTable(4, t4)
        assertEquals("B'D'", res4.sopExpression)
    }
}
