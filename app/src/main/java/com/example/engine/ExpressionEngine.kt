package com.example.engine

import kotlin.math.PI

sealed class ExprNode {
    abstract fun eval(vars: Map<String, Complex>, useDegrees: Boolean): Complex

    data class Const(val value: Complex) : ExprNode() {
        override fun eval(vars: Map<String, Complex>, useDegrees: Boolean) = value
    }

    data class Var(val name: String) : ExprNode() {
        override fun eval(vars: Map<String, Complex>, useDegrees: Boolean): Complex =
            vars[name] ?: throw IllegalArgumentException("Unknown symbol: $name")
    }

    data class UnaryOp(val op: Char, val child: ExprNode) : ExprNode() {
        override fun eval(vars: Map<String, Complex>, useDegrees: Boolean): Complex {
            val v = child.eval(vars, useDegrees)
            return when (op) {
                '-' -> -v
                '+' -> v
                '!' -> Complex.factorial(v)
                else -> throw IllegalArgumentException("Unknown unary op: $op")
            }
        }
    }

    data class BinaryOp(val op: Char, val left: ExprNode, val right: ExprNode) : ExprNode() {
        override fun eval(vars: Map<String, Complex>, useDegrees: Boolean): Complex {
            val a = left.eval(vars, useDegrees)
            val b = right.eval(vars, useDegrees)
            return when (op) {
                '+' -> a + b
                '-' -> a - b
                '*' -> a * b
                '/' -> a / b
                '^' -> a.pow(b)
                '∠' -> {
                    if (!a.isReal || !b.isReal) {
                        throw IllegalArgumentException("Phasor r∠θ expects real magnitude and angle")
                    }
                    val angleRad = if (useDegrees) b.re * PI / 180.0 else b.re
                    Complex.fromPolar(a.re, angleRad)
                }
                else -> throw IllegalArgumentException("Unknown binary op: $op")
            }
        }
    }

    data class FuncCall(val name: String, val args: List<ExprNode>) : ExprNode() {
        override fun eval(vars: Map<String, Complex>, useDegrees: Boolean): Complex {
            if (args.isEmpty()) throw IllegalArgumentException("$name() requires an argument")
            val x = args[0].eval(vars, useDegrees)
            val toRad = if (useDegrees) PI / 180.0 else 1.0
            val fromRad = if (useDegrees) 180.0 / PI else 1.0
            return when (name) {
                "sin" -> (if (x.isReal) Complex(x.re * toRad) else x).sin()
                "cos" -> (if (x.isReal) Complex(x.re * toRad) else x).cos()
                "tan" -> (if (x.isReal) Complex(x.re * toRad) else x).tan()
                "asin" -> x.asin().let { if (it.isReal) Complex(it.re * fromRad) else it }
                "acos" -> x.acos().let { if (it.isReal) Complex(it.re * fromRad) else it }
                "atan" -> x.atan().let { if (it.isReal) Complex(it.re * fromRad) else it }
                "sinh" -> x.sinh()
                "cosh" -> x.cosh()
                "tanh" -> x.tanh()
                "exp" -> x.exp()
                "ln" -> x.ln()
                "log" -> x.log10()
                "sqrt" -> x.sqrt()
                "abs" -> Complex(x.abs)
                "arg", "phase", "angle" -> Complex(if (useDegrees) x.argDeg else x.argRad)
                "conj" -> x.conjugate()
                "re", "real" -> Complex(x.re)
                "im", "imag" -> Complex(x.im)
                "pow" -> {
                    if (args.size < 2) throw IllegalArgumentException("pow(a, b) needs 2 args")
                    x.pow(args[1].eval(vars, useDegrees))
                }
                "polar" -> {
                    if (args.size < 2) throw IllegalArgumentException("polar(r, θ) needs 2 args")
                    val angle = args[1].eval(vars, useDegrees)
                    Complex.fromPolar(x.re, angle.re * toRad)
                }
                else -> throw IllegalArgumentException("Unknown function: $name")
            }
        }
    }
}

object ExpressionEngine {

    private sealed class Token {
        data class Number(val value: Double) : Token()
        data class Ident(val name: String) : Token()
        data class Op(val ch: Char) : Token()
        data object LParen : Token()
        data object RParen : Token()
        data object Comma : Token()
    }

    private val FUNCTIONS = setOf(
        "sin", "cos", "tan", "asin", "acos", "atan",
        "sinh", "cosh", "tanh", "exp", "ln", "log",
        "sqrt", "abs", "arg", "phase", "angle", "conj",
        "re", "real", "im", "imag", "pow", "polar"
    )

    fun compile(rawInput: String): ExprNode {
        val cleaned = rawInput
            .replace('×', '*')
            .replace('·', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace("π", "pi")
            .replace("√", "sqrt")
            .trim()
        if (cleaned.isEmpty()) throw IllegalArgumentException("Empty expression")
        val tokens = insertImplicitMultiplication(tokenize(cleaned))
        val parser = Parser(tokens)
        val node = parser.parseExpression()
        if (!parser.isAtEnd()) {
            throw IllegalArgumentException("Unexpected token near end of expression")
        }
        return node
    }

    fun evaluate(
        input: String,
        vars: Map<String, Complex> = emptyMap(),
        useDegrees: Boolean = true
    ): Complex {
        val node = compile(input)
        return node.eval(vars, useDegrees).clean()
    }

    fun parseComplexLiteral(input: String, useDegrees: Boolean = true): Complex {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return Complex.ZERO
        return evaluate(trimmed, emptyMap(), useDegrees)
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    while (i < input.length && (input[i].isDigit() || input[i] == '.')) i++
                    // Scientific notation e.g. 1e-5 or 2.5E+3
                    if (i < input.length && (input[i] == 'e' || input[i] == 'E')) {
                        val nextIdx = i + 1
                        val hasSign = nextIdx < input.length && (input[nextIdx] == '+' || input[nextIdx] == '-')
                        val digitIdx = if (hasSign) nextIdx + 1 else nextIdx
                        if (digitIdx < input.length && input[digitIdx].isDigit()) {
                            i = digitIdx
                            while (i < input.length && input[i].isDigit()) i++
                        }
                    }
                    val numStr = input.substring(start, i)
                    val value = numStr.toDoubleOrNull()
                        ?: throw IllegalArgumentException("Invalid number: $numStr")
                    tokens.add(Token.Number(value))
                }
                ch.isLetter() || ch == '_' -> {
                    val start = i
                    while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) i++
                    tokens.add(Token.Ident(input.substring(start, i).lowercase()))
                }
                ch == '(' -> { tokens.add(Token.LParen); i++ }
                ch == ')' -> { tokens.add(Token.RParen); i++ }
                ch == ',' -> { tokens.add(Token.Comma); i++ }
                ch == '+' || ch == '-' || ch == '*' || ch == '/' || ch == '^' || ch == '!' || ch == '∠' -> {
                    tokens.add(Token.Op(ch)); i++
                }
                ch == '<' -> {
                    // Convenience ASCII alias for phasor angle ∠ when written like 5<30
                    tokens.add(Token.Op('∠')); i++
                }
                else -> throw IllegalArgumentException("Unsupported character: '$ch'")
            }
        }
        return tokens
    }

    private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
        if (tokens.size < 2) return tokens
        val out = mutableListOf<Token>()
        for (idx in tokens.indices) {
            val curr = tokens[idx]
            if (idx > 0) {
                val prev = tokens[idx - 1]
                val prevIsValue = prev is Token.Number || prev is Token.RParen ||
                    (prev is Token.Op && prev.ch == '!') ||
                    (prev is Token.Ident && prev.name !in FUNCTIONS)
                val currStartsFactor = curr is Token.Ident || curr is Token.LParen || curr is Token.Number
                if (prevIsValue && currStartsFactor) {
                    // Don't insert '*' between function name and '(' (already handled because prev.name !in FUNCTIONS)
                    out.add(Token.Op('*'))
                }
            }
            out.add(curr)
        }
        return out
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): Token? = tokens.getOrNull(pos)
        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): ExprNode = parseAddSub()

        private fun parseAddSub(): ExprNode {
            var left = parseMulDiv()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && (tok.ch == '+' || tok.ch == '-')) {
                    consume()
                    val right = parseMulDiv()
                    left = ExprNode.BinaryOp(tok.ch, left, right)
                } else break
            }
            return left
        }

        private fun parseMulDiv(): ExprNode {
            var left = parsePhasor()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && (tok.ch == '*' || tok.ch == '/')) {
                    consume()
                    val right = parsePhasor()
                    left = ExprNode.BinaryOp(tok.ch, left, right)
                } else break
            }
            return left
        }

        private fun parsePhasor(): ExprNode {
            var left = parseUnary()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && tok.ch == '∠') {
                    consume()
                    val right = parseUnary()
                    left = ExprNode.BinaryOp('∠', left, right)
                } else break
            }
            return left
        }

        private fun parseUnary(): ExprNode {
            val tok = peek()
            if (tok is Token.Op && (tok.ch == '+' || tok.ch == '-')) {
                consume()
                return ExprNode.UnaryOp(tok.ch, parseUnary())
            }
            return parsePower()
        }

        private fun parsePower(): ExprNode {
            val base = parsePostfix()
            val tok = peek()
            if (tok is Token.Op && tok.ch == '^') {
                consume()
                val exponent = parseUnary() // right-associative, supports 2^-3
                return ExprNode.BinaryOp('^', base, exponent)
            }
            return base
        }

        private fun parsePostfix(): ExprNode {
            var node = parsePrimary()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && tok.ch == '!') {
                    consume()
                    node = ExprNode.UnaryOp('!', node)
                } else break
            }
            return node
        }

        private fun parsePrimary(): ExprNode {
            val tok = peek() ?: throw IllegalArgumentException("Unexpected end of expression")
            return when (tok) {
                is Token.Number -> {
                    consume()
                    ExprNode.Const(Complex(tok.value))
                }
                is Token.Ident -> {
                    consume()
                    if (tok.name in FUNCTIONS) {
                        if (peek() is Token.LParen) {
                            consume()
                            val args = mutableListOf<ExprNode>()
                            if (peek() !is Token.RParen) {
                                args.add(parseExpression())
                                while (peek() is Token.Comma) {
                                    consume()
                                    args.add(parseExpression())
                                }
                            }
                            if (peek() is Token.RParen) consume()
                            ExprNode.FuncCall(tok.name, args)
                        } else {
                            // Allow shorthand like sin x
                            ExprNode.FuncCall(tok.name, listOf(parseUnary()))
                        }
                    } else {
                        when (tok.name) {
                            "pi" -> ExprNode.Const(Complex(PI))
                            "e" -> ExprNode.Const(Complex(kotlin.math.E))
                            "i", "j" -> ExprNode.Const(Complex.I)
                            else -> ExprNode.Var(tok.name)
                        }
                    }
                }
                is Token.LParen -> {
                    consume()
                    val inner = parseExpression()
                    if (peek() is Token.RParen) consume()
                    inner
                }
                else -> throw IllegalArgumentException("Unexpected token in expression")
            }
        }
    }
}
