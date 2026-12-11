package com.example.engine

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt

data class Complex(val re: Double, val im: Double = 0.0) {

    val abs: Double get() = hypot(re, im)
    val absSquared: Double get() = re * re + im * im
    val argRad: Double get() = atan2(im, re)
    val argDeg: Double get() = argRad * 180.0 / PI
    val isFinite: Boolean get() = re.isFinite() && im.isFinite()
    val isZero: Boolean get() = abs(re) < EPSILON && abs(im) < EPSILON
    val isReal: Boolean get() = abs(im) < EPSILON

    fun conjugate(): Complex = Complex(re, -im)

    operator fun unaryMinus(): Complex = Complex(-re, -im)

    operator fun plus(other: Complex): Complex = Complex(re + other.re, im + other.im)
    operator fun plus(scalar: Double): Complex = Complex(re + scalar, im)

    operator fun minus(other: Complex): Complex = Complex(re - other.re, im - other.im)
    operator fun minus(scalar: Double): Complex = Complex(re - scalar, im)

    operator fun times(other: Complex): Complex = Complex(
        re * other.re - im * other.im,
        re * other.im + im * other.re
    )

    operator fun times(scalar: Double): Complex = Complex(re * scalar, im * scalar)

    operator fun div(other: Complex): Complex {
        // Smith's algorithm to avoid overflow/underflow
        val c = other.re
        val d = other.im
        if (c == 0.0 && d == 0.0) {
            throw ArithmeticException("Division by zero")
        }
        return if (abs(c) >= abs(d)) {
            val r = d / c
            val denom = c + d * r
            Complex((re + im * r) / denom, (im - re * r) / denom)
        } else {
            val r = c / d
            val denom = d + c * r
            Complex((re * r + im) / denom, (im * r - re) / denom)
        }
    }

    operator fun div(scalar: Double): Complex {
        if (scalar == 0.0) throw ArithmeticException("Division by zero")
        return Complex(re / scalar, im / scalar)
    }

    fun exp(): Complex {
        val eRe = exp(re)
        return Complex(eRe * cos(im), eRe * sin(im))
    }

    fun ln(): Complex {
        if (isZero) throw ArithmeticException("Logarithm of zero")
        return Complex(ln(abs), argRad)
    }

    fun log10(): Complex = ln() / LN10

    fun sqrt(): Complex {
        val r = abs
        if (r == 0.0) return ZERO
        val realPart = sqrt((r + abs(re)) / 2.0)
        val imagPart = abs(im) / (2.0 * realPart)
        return if (re >= 0.0) {
            Complex(realPart, if (im >= 0.0) imagPart else -imagPart)
        } else {
            Complex(imagPart, if (im >= 0.0) realPart else -realPart)
        }
    }

    fun pow(exponent: Complex): Complex {
        if (isZero) {
            if (exponent.isZero) return ONE
            if (exponent.re > 0.0) return ZERO
            throw ArithmeticException("Zero raised to negative or imaginary power")
        }
        if (exponent.isReal) {
            val expInt = round(exponent.re)
            if (abs(exponent.re - expInt) < 1e-12 && abs(expInt) <= 1000.0) {
                return powInt(expInt.toInt())
            }
        }
        return (this.ln() * exponent).exp()
    }

    fun powInt(n: Int): Complex {
        if (n == 0) return ONE
        var base = if (n < 0) ONE / this else this
        var exp = if (n < 0) -n else n
        var result = ONE
        while (exp > 0) {
            if ((exp and 1) == 1) result *= base
            base *= base
            exp = exp shr 1
        }
        return result
    }

    fun sin(): Complex = Complex(sin(re) * cosh(im), cos(re) * sinh(im))

    fun cos(): Complex = Complex(cos(re) * cosh(im), -sin(re) * sinh(im))

    fun tan(): Complex = sin() / cos()

    fun sinh(): Complex = Complex(sinh(re) * cos(im), cosh(re) * sin(im))

    fun cosh(): Complex = Complex(cosh(re) * cos(im), sinh(re) * sin(im))

    fun tanh(): Complex = sinh() / cosh()

    fun asin(): Complex {
        // -i * ln(i*z + sqrt(1 - z^2))
        val inner = I * this + (ONE - this * this).sqrt()
        return (-I) * inner.ln()
    }

    fun acos(): Complex {
        // -i * ln(z + i * sqrt(1 - z^2))
        val inner = this + I * (ONE - this * this).sqrt()
        return (-I) * inner.ln()
    }

    fun atan(): Complex {
        // (i/2) * ln((i + z) / (i - z))
        return Complex(0.0, 0.5) * ((I + this) / (I - this)).ln()
    }

    fun clean(): Complex {
        val cleanRe = if (abs(re) < EPSILON) 0.0 else re
        val cleanIm = if (abs(im) < EPSILON) 0.0 else im
        return Complex(cleanRe, cleanIm)
    }

    fun formatRect(maxDecimals: Int = 6): String {
        val c = clean()
        if (!c.isFinite) return "Undefined"
        val rStr = formatDouble(c.re, maxDecimals)
        val iAbs = abs(c.im)
        if (iAbs < EPSILON) return rStr
        val iStr = if (abs(iAbs - 1.0) < 1e-10) "i" else "${formatDouble(iAbs, maxDecimals)}i"
        if (abs(c.re) < EPSILON) {
            return if (c.im < 0) "-$iStr" else iStr
        }
        val sign = if (c.im < 0) " - " else " + "
        return "$rStr$sign$iStr"
    }

    fun formatCompact(maxDecimals: Int = 4): String {
        val c = clean()
        if (!c.isFinite) return "NaN"
        val rStr = formatDouble(c.re, maxDecimals)
        val iAbs = abs(c.im)
        if (iAbs < EPSILON) return rStr
        val iStr = if (abs(iAbs - 1.0) < 1e-9) "i" else "${formatDouble(iAbs, maxDecimals)}i"
        if (abs(c.re) < EPSILON) {
            return if (c.im < 0) "-$iStr" else iStr
        }
        val sign = if (c.im < 0) "-" else "+"
        return "$rStr$sign$iStr"
    }

    fun formatPolar(useDegrees: Boolean = true, maxDecimals: Int = 5): String {
        val c = clean()
        if (!c.isFinite) return "Undefined"
        val mag = formatDouble(c.abs, maxDecimals)
        val angle = if (useDegrees) c.argDeg else c.argRad
        val unit = if (useDegrees) "°" else " rad"
        return "$mag ∠ ${formatDouble(angle, maxDecimals)}$unit"
    }

    companion object {
        const val EPSILON = 1e-11
        private val LN10 = ln(10.0)

        val ZERO = Complex(0.0, 0.0)
        val ONE = Complex(1.0, 0.0)
        val I = Complex(0.0, 1.0)

        fun fromPolar(magnitude: Double, angleRad: Double): Complex =
            Complex(magnitude * cos(angleRad), magnitude * sin(angleRad))

        fun factorial(z: Complex): Complex {
            if (!z.isReal) throw ArithmeticException("Factorial requires a real non-negative value")
            val x = z.re
            if (x < 0 && abs(x - round(x)) < 1e-10) {
                throw ArithmeticException("Factorial undefined for negative integers")
            }
            val n = round(x).toInt()
            if (abs(x - n) < 1e-10 && n in 0..170) {
                var acc = 1.0
                for (k in 2..n) acc *= k
                return Complex(acc)
            }
            // Lanczos approximation for Gamma(x + 1)
            return Complex(gamma(x + 1.0))
        }

        private fun gamma(z: Double): Double {
            val p = doubleArrayOf(
                676.5203681218851, -1259.1392167224028, 771.32342877765313,
                -176.61502916214059, 12.507343278686905, -0.13857109526572012,
                9.9843695780195716e-6, 1.5056327351493116e-7
            )
            if (z < 0.5) return PI / (sin(PI * z) * gamma(1.0 - z))
            val zm1 = z - 1.0
            var x = 0.99999999999980993
            for (i in p.indices) x += p[i] / (zm1 + i + 1.0)
            val t = zm1 + p.size - 0.5
            return sqrt(2.0 * PI) * t.pow(zm1 + 0.5) * exp(-t) * x
        }

        fun formatDouble(value: Double, maxDecimals: Int = 6): String {
            if (!value.isFinite()) return "NaN"
            val cleaned = if (abs(value) < EPSILON) 0.0 else value
            val absVal = abs(cleaned)
            if (absVal != 0.0 && (absVal >= 1e9 || absVal < 1e-5)) {
                return String.format(Locale.US, "%.${minOf(maxDecimals, 5)}e", cleaned)
                    .replace(Regex("(\\.\\d*?[1-9])0+e"), "$1e")
                    .replace(".0e", "e")
            }
            val rounded = round(cleaned)
            if (abs(cleaned - rounded) < 1e-10 && absVal < 1e12) {
                return rounded.toLong().toString()
            }
            val formatted = String.format(Locale.US, "%.${maxDecimals}f", cleaned)
            return formatted.trimEnd('0').trimEnd('.').let { if (it == "-0") "0" else it }
        }
    }
}
