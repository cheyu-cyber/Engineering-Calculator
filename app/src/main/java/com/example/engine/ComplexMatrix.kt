package com.example.engine

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.max

class ComplexMatrix(
    val rows: Int,
    val cols: Int,
    private val data: Array<Array<Complex>>
) {
    val isSquare: Boolean get() = rows == cols

    operator fun get(r: Int, c: Int): Complex = data[r][c]

    fun copy(): ComplexMatrix = ComplexMatrix(
        rows, cols,
        Array(rows) { r -> Array(cols) { c -> data[r][c] } }
    )

    operator fun plus(other: ComplexMatrix): ComplexMatrix {
        require(rows == other.rows && cols == other.cols) {
            "Dimension mismatch: ${rows}×${cols} + ${other.rows}×${other.cols}"
        }
        return build(rows, cols) { r, c -> this[r, c] + other[r, c] }
    }

    operator fun minus(other: ComplexMatrix): ComplexMatrix {
        require(rows == other.rows && cols == other.cols) {
            "Dimension mismatch: ${rows}×${cols} - ${other.rows}×${other.cols}"
        }
        return build(rows, cols) { r, c -> this[r, c] - other[r, c] }
    }

    operator fun times(other: ComplexMatrix): ComplexMatrix {
        require(cols == other.rows) {
            "Dimension mismatch: ${rows}×${cols} × ${other.rows}×${other.cols}"
        }
        return build(rows, other.cols) { r, c ->
            var sum = Complex.ZERO
            for (k in 0 until cols) {
                sum += this[r, k] * other[k, c]
            }
            sum.clean()
        }
    }

    operator fun times(scalar: Double): ComplexMatrix =
        build(rows, cols) { r, c -> (this[r, c] * scalar).clean() }

    operator fun times(scalar: Complex): ComplexMatrix =
        build(rows, cols) { r, c -> (this[r, c] * scalar).clean() }

    fun transpose(): ComplexMatrix = build(cols, rows) { r, c -> this[c, r] }

    fun conjugateTranspose(): ComplexMatrix = build(cols, rows) { r, c -> this[c, r].conjugate() }

    fun trace(): Complex {
        require(isSquare) { "Trace requires a square matrix" }
        var sum = Complex.ZERO
        for (i in 0 until rows) sum += this[i, i]
        return sum.clean()
    }

    /** 1-norm: maximum absolute column sum. */
    fun norm1(): Double {
        var maxSum = 0.0
        for (c in 0 until cols) {
            var colSum = 0.0
            for (r in 0 until rows) colSum += this[r, c].abs
            if (colSum > maxSum) maxSum = colSum
        }
        return maxSum
    }

    fun determinant(): Complex {
        require(isSquare) { "Determinant requires a square matrix" }
        val n = rows
        val a = Array(n) { r -> Array(n) { c -> this[r, c] } }
        var det = Complex.ONE
        for (col in 0 until n) {
            var pivot = col
            var maxMag = a[col][col].abs
            for (r in col + 1 until n) {
                val mag = a[r][col].abs
                if (mag > maxMag) {
                    maxMag = mag
                    pivot = r
                }
            }
            if (maxMag < 1e-12) return Complex.ZERO
            if (pivot != col) {
                val tmp = a[col]
                a[col] = a[pivot]
                a[pivot] = tmp
                det = -det
            }
            det *= a[col][col]
            for (r in col + 1 until n) {
                val factor = a[r][col] / a[col][col]
                for (k in col + 1 until n) {
                    a[r][k] = a[r][k] - factor * a[col][k]
                }
            }
        }
        return det.clean()
    }

    fun rank(): Int {
        val a = Array(rows) { r -> Array(cols) { c -> this[r, c] } }
        var rank = 0
        var pivotRow = 0
        for (col in 0 until cols) {
            if (pivotRow >= rows) break
            var best = pivotRow
            var maxMag = a[pivotRow][col].abs
            for (r in pivotRow + 1 until rows) {
                val m = a[r][col].abs
                if (m > maxMag) {
                    maxMag = m
                    best = r
                }
            }
            if (maxMag < 1e-10) continue
            if (best != pivotRow) {
                val tmp = a[pivotRow]
                a[pivotRow] = a[best]
                a[best] = tmp
            }
            val pivotVal = a[pivotRow][col]
            for (r in pivotRow + 1 until rows) {
                val factor = a[r][col] / pivotVal
                for (k in col until cols) {
                    a[r][k] = a[r][k] - factor * a[pivotRow][k]
                }
            }
            pivotRow++
            rank++
        }
        return rank
    }

    /** Solves A * X = B via Gauss-Jordan elimination with partial pivoting. */
    fun solve(rhs: ComplexMatrix): ComplexMatrix {
        require(isSquare) { "Solver requires a square matrix A" }
        require(rows == rhs.rows) { "Row count of B (${rhs.rows}) must match A ($rows)" }
        val n = rows
        val m = rhs.cols
        val a = Array(n) { r -> Array(n) { c -> this[r, c] } }
        val b = Array(n) { r -> Array(m) { c -> rhs[r, c] } }

        for (col in 0 until n) {
            var pivot = col
            var maxMag = a[col][col].abs
            for (r in col + 1 until n) {
                val mag = a[r][col].abs
                if (mag > maxMag) {
                    maxMag = mag
                    pivot = r
                }
            }
            if (maxMag < 1e-12) {
                throw ArithmeticException("Matrix is singular (non-invertible)")
            }
            if (pivot != col) {
                val tmpA = a[col]; a[col] = a[pivot]; a[pivot] = tmpA
                val tmpB = b[col]; b[col] = b[pivot]; b[pivot] = tmpB
            }
            val diag = a[col][col]
            for (k in col until n) a[col][k] = a[col][k] / diag
            for (k in 0 until m) b[col][k] = b[col][k] / diag

            for (r in 0 until n) {
                if (r == col) continue
                val factor = a[r][col]
                if (factor.isZero) continue
                for (k in col until n) a[r][k] = a[r][k] - factor * a[col][k]
                for (k in 0 until m) b[r][k] = b[r][k] - factor * b[col][k]
            }
        }
        return build(n, m) { r, c -> b[r][c].clean() }
    }

    fun inverse(): ComplexMatrix {
        require(isSquare) { "Inverse requires a square matrix" }
        return solve(identity(rows))
    }

    fun power(exponent: Int): ComplexMatrix {
        require(isSquare) { "Matrix power requires a square matrix" }
        if (exponent == 0) return identity(rows)
        var base = if (exponent < 0) inverse() else this
        var exp = abs(exponent)
        var result = identity(rows)
        while (exp > 0) {
            if ((exp and 1) == 1) result *= base
            base *= base
            exp = exp shr 1
        }
        return result
    }

    /**
     * Computes matrix exponential exp(A * t) using Scaling and Squaring
     * with the [6/6] Padé approximant (full IEEE 754 double precision for both
     * real and complex matrices, including non-diagonalizable / defective matrices).
     */
    fun expm(t: Double = 1.0): ComplexMatrix {
        require(isSquare) { "Matrix exponential e^(At) requires a square matrix" }
        val scaledBase = this * t
        val norm = scaledBase.norm1()
        val s = if (norm > 0.25) max(0, ceil(ln(norm / 0.25) / ln(2.0)).toInt()) else 0
        val scaleFactor = if (s == 0) 1.0 else (1.0 / (1L shl minOf(s, 30)).toDouble())
        val b = if (s <= 30) {
            scaledBase * scaleFactor
        } else {
            var tmp = scaledBase
            repeat(s) { tmp *= 0.5 }
            tmp
        }

        val id = identity(rows)
        val b2 = b * b
        val b4 = b2 * b2
        val b6 = b4 * b2

        // Exact [6/6] Padé coefficients for exp(x):
        // c0=1, c1=1/2, c2=5/44, c3=1/66, c4=1/792, c5=1/15840, c6=1/665280
        val v = id + (b2 * (5.0 / 44.0)) + (b4 * (1.0 / 792.0)) + (b6 * (1.0 / 665280.0))
        val u = b * ((id * 0.5) + (b2 * (1.0 / 66.0)) + (b4 * (1.0 / 15840.0)))

        val num = v + u
        val den = v - u
        var res = den.solve(num)

        repeat(s) {
            res *= res
        }
        return build(rows, cols) { r, c -> res[r, c].clean() }
    }

    /**
     * Computes all eigenvalues (real & complex) using closed-form for 1x1/2x2
     * and shifted complex QR iteration with Wilkinson shifts for 3x3..5x5.
     */
    fun eigenvalues(): List<Complex> {
        require(isSquare) { "Eigenvalues require a square matrix" }
        val n = rows
        if (n == 1) return listOf(this[0, 0].clean())
        if (n == 2) return eigenvalues2x2(this[0, 0], this[0, 1], this[1, 0], this[1, 1])

        // Working copy for shifted QR iteration
        val h = Array(n) { r -> Array(n) { c -> this[r, c] } }
        val result = mutableListOf<Complex>()
        var m = n - 1
        var iter = 0
        val maxIter = 300 * n

        while (m >= 0 && iter < maxIter) {
            if (m == 0) {
                result.add(h[0][0].clean())
                break
            }
            // Check deflation on subdiagonal h[m][m-1]
            val subMag = h[m][m - 1].abs
            val diagScale = h[m][m].abs + h[m - 1][m - 1].abs
            if (subMag <= 1e-11 * max(1.0, diagScale)) {
                result.add(h[m][m].clean())
                m--
                continue
            }
            if (m == 1) {
                result.addAll(eigenvalues2x2(h[0][0], h[0][1], h[1][0], h[1][1]))
                break
            }

            // Wilkinson shift from bottom-right 2x2 block
            val eigs2 = eigenvalues2x2(h[m - 1][m - 1], h[m - 1][m], h[m][m - 1], h[m][m])
            val shift = if (iter % 25 == 24) {
                // Exceptional shift to break symmetry cycles (e.g. permutation/rotation matrices)
                Complex(0.75, 0.43) * (h[m][m].abs + 1.0)
            } else {
                val d0 = (eigs2[0] - h[m][m]).abs
                val d1 = (eigs2[1] - h[m][m]).abs
                if (d0 <= d1) eigs2[0] else eigs2[1]
            }

            // H <- H - shift * I
            for (i in 0..m) h[i][i] = h[i][i] - shift

            // Complex QR decomposition via modified Gram-Schmidt on leading (m+1)x(m+1)
            val size = m + 1
            val q = Array(size) { r -> Array(size) { c -> h[r][c] } }
            val rMat = Array(size) { Array(size) { Complex.ZERO } }

            for (j in 0 until size) {
                for (i in 0 until j) {
                    var dot = Complex.ZERO
                    for (k in 0 until size) dot += q[k][i].conjugate() * q[k][j]
                    rMat[i][j] = dot
                    for (k in 0 until size) q[k][j] = q[k][j] - dot * q[k][i]
                }
                var normSq = 0.0
                for (k in 0 until size) normSq += q[k][j].absSquared
                val norm = kotlin.math.sqrt(normSq)
                rMat[j][j] = Complex(norm)
                if (norm > 1e-14) {
                    for (k in 0 until size) q[k][j] = q[k][j] / norm
                }
            }

            // H <- R * Q + shift * I
            for (i in 0 until size) {
                for (j in 0 until size) {
                    var sum = Complex.ZERO
                    for (k in i until size) sum += rMat[i][k] * q[k][j]
                    h[i][j] = if (i == j) sum + shift else sum
                }
            }
            iter++
        }

        // If loop hit maxIter, add remaining diagonal entries
        if (result.size < n) {
            for (i in 0..m) result.add(h[i][i].clean())
        }
        return result.sortedWith(compareByDescending<Complex> { it.re }.thenByDescending { it.im })
    }

    private fun eigenvalues2x2(a: Complex, b: Complex, c: Complex, d: Complex): List<Complex> {
        val tr = a + d
        val det = a * d - b * c
        val disc = (tr * tr - det * 4.0).sqrt()
        return listOf(((tr + disc) * 0.5).clean(), ((tr - disc) * 0.5).clean())
    }

    companion object {
        fun build(rows: Int, cols: Int, init: (Int, Int) -> Complex): ComplexMatrix =
            ComplexMatrix(rows, cols, Array(rows) { r -> Array(cols) { c -> init(r, c) } })

        fun identity(n: Int): ComplexMatrix =
            build(n, n) { r, c -> if (r == c) Complex.ONE else Complex.ZERO }

        fun fromStrings(grid: List<List<String>>, useDegrees: Boolean = true): ComplexMatrix {
            require(grid.isNotEmpty() && grid[0].isNotEmpty()) { "Matrix cannot be empty" }
            val rows = grid.size
            val cols = grid[0].size
            return build(rows, cols) { r, c ->
                ExpressionEngine.parseComplexLiteral(grid[r][c], useDegrees)
            }
        }
    }
}
