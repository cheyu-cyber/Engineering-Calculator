package com.example.engine

enum class NumberBase(val radix: Int, val label: String, val prefix: String) {
    BIN(2, "BIN", "0b"),
    OCT(8, "OCT", "0o"),
    DEC(10, "DEC", ""),
    HEX(16, "HEX", "0x")
}

enum class BitWidth(val bits: Int, val label: String) {
    BIT_8(8, "8-bit"),
    BIT_16(16, "16-bit"),
    BIT_32(32, "32-bit"),
    BIT_64(64, "64-bit");

    val mask: ULong
        get() = if (bits == 64) ULong.MAX_VALUE else (1UL shl bits) - 1UL

    val signBit: ULong
        get() = 1UL shl (bits - 1)
}

enum class BitwiseOp(val symbol: String, val label: String, val isUnary: Boolean = false) {
    ADD("+", "ADD"),
    SUB("-", "SUB"),
    MUL("×", "MUL"),
    DIV("÷", "DIV"),
    AND("&", "AND"),
    OR("|", "OR"),
    XOR("^", "XOR"),
    NAND("⊼", "NAND"),
    NOR("⊽", "NOR"),
    SHL("<<", "SHL"),
    SHR(">>", "SHR"),
    ROL("↺", "ROL"),
    ROR("↻", "ROR"),
    NOT("~", "NOT", isUnary = true),
    TWOS_COMP("2's", "2's Comp", isUnary = true)
}

data class BaseConversionResult(
    val rawUnsigned: ULong,
    val binGrouped: String,
    val binRaw: String,
    val oct: String,
    val dec: String,
    val hex: String
)

object BaseAndBitEngine {

    fun parseToUnsigned(
        input: String,
        base: NumberBase,
        bitWidth: BitWidth,
        signed: Boolean
    ): ULong {
        val cleaned = input.trim()
            .replace(" ", "")
            .replace("_", "")
            .removePrefix("0x").removePrefix("0X")
            .removePrefix("0b").removePrefix("0B")
            .removePrefix("0o").removePrefix("0O")
        if (cleaned.isEmpty() || cleaned == "-") return 0UL

        return if (base == NumberBase.DEC && cleaned.startsWith("-")) {
            val signedLong = cleaned.toLongOrNull()
                ?: throw IllegalArgumentException("Invalid decimal integer")
            signedLong.toULong() and bitWidth.mask
        } else {
            val unsigned = cleaned.toULongOrNull(base.radix)
                ?: throw IllegalArgumentException("Invalid ${base.label} value")
            unsigned and bitWidth.mask
        }
    }

    fun convert(raw: ULong, bitWidth: BitWidth, signed: Boolean): BaseConversionResult {
        val masked = raw and bitWidth.mask
        val binRaw = masked.toString(2).padStart(minOf(bitWidth.bits, 64), '0')
        val binGrouped = binRaw.chunked(4).joinToString(" ")
        val oct = masked.toString(8)
        val hex = masked.toString(16).uppercase()
        val dec = if (signed && (masked and bitWidth.signBit) != 0UL) {
            // Sign-extend to 64-bit signed Long
            val shift = 64 - bitWidth.bits
            val signedVal = (masked.toLong() shl shift) shr shift
            signedVal.toString()
        } else {
            masked.toString()
        }
        return BaseConversionResult(
            rawUnsigned = masked,
            binGrouped = binGrouped,
            binRaw = binRaw,
            oct = oct,
            dec = dec,
            hex = hex
        )
    }

    fun toggleBit(raw: ULong, bitIndex: Int, bitWidth: BitWidth): ULong {
        if (bitIndex !in 0 until bitWidth.bits) return raw and bitWidth.mask
        return (raw xor (1UL shl bitIndex)) and bitWidth.mask
    }

    fun applyOperation(
        a: ULong,
        b: ULong,
        op: BitwiseOp,
        bitWidth: BitWidth,
        signed: Boolean
    ): ULong {
        val mask = bitWidth.mask
        val ma = a and mask
        val mb = b and mask
        val bits = bitWidth.bits
        val result: ULong = when (op) {
            BitwiseOp.ADD -> ma + mb
            BitwiseOp.SUB -> ma - mb
            BitwiseOp.MUL -> ma * mb
            BitwiseOp.DIV -> {
                if (mb == 0UL) throw ArithmeticException("Division by zero")
                if (signed) {
                    val shift = 64 - bits
                    val sa = (ma.toLong() shl shift) shr shift
                    val sb = (mb.toLong() shl shift) shr shift
                    (sa / sb).toULong()
                } else {
                    ma / mb
                }
            }
            BitwiseOp.AND -> ma and mb
            BitwiseOp.OR -> ma or mb
            BitwiseOp.XOR -> ma xor mb
            BitwiseOp.NAND -> (ma and mb).inv()
            BitwiseOp.NOR -> (ma or mb).inv()
            BitwiseOp.NOT -> ma.inv()
            BitwiseOp.TWOS_COMP -> ma.inv() + 1UL
            BitwiseOp.SHL -> {
                val shiftAmt = (mb.toInt()).coerceIn(0, bits)
                if (shiftAmt >= bits) 0UL else ma shl shiftAmt
            }
            BitwiseOp.SHR -> {
                val shiftAmt = (mb.toInt()).coerceIn(0, bits)
                if (shiftAmt >= bits) {
                    if (signed && (ma and bitWidth.signBit) != 0UL) mask else 0UL
                } else if (signed) {
                    val pad = 64 - bits
                    val sa = (ma.toLong() shl pad) shr pad
                    (sa shr shiftAmt).toULong()
                } else {
                    ma shr shiftAmt
                }
            }
            BitwiseOp.ROL -> {
                val s = (mb.toInt() % bits + bits) % bits
                if (s == 0) ma else ((ma shl s) or (ma shr (bits - s)))
            }
            BitwiseOp.ROR -> {
                val s = (mb.toInt() % bits + bits) % bits
                if (s == 0) ma else ((ma shr s) or (ma shl (bits - s)))
            }
        }
        return result and mask
    }
}
