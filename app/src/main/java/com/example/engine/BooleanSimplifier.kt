package com.example.engine

/**
 * Exact Boolean Logic Simplifier using Quine-McCluskey + Petrick's Method.
 * Supports 2, 3, or 4 variables (A, B, C, D), don't-care cells (X),
 * algebraic Boolean expression parsing, minimal SOP & POS, and K-Map group data.
 */
enum class CellState(val symbol: String) {
    ZERO("0"),
    ONE("1"),
    DONT_CARE("X");

    fun next(): CellState = when (this) {
        ZERO -> ONE
        ONE -> DONT_CARE
        DONT_CARE -> ZERO
    }
}

data class ImplicantGroup(
    val termLabel: String,
    val bits: Int,
    val mask: Int,
    val coveredMinterms: Set<Int>,
    val isEssential: Boolean
)

data class BooleanSimplificationResult(
    val numVars: Int,
    val varNames: List<String>,
    val truthTable: List<CellState>,
    val sopExpression: String,
    val posExpression: String,
    val minterms: List<Int>,
    val dontCares: List<Int>,
    val groups: List<ImplicantGroup>
)

object BooleanSimplifier {

    val DEFAULT_VARS = listOf("A", "B", "C", "D")

    /**
     * Parses an algebraic Boolean expression such as:
     *   A'B'C + A'BC + AB'C + ABC
     *   (A + B)(A' + C)
     *   !A & B | C ^ D
     * and returns the truth table (length 2^numVars) + detected variable count (2..4).
     */
    fun parseExpressionToTruthTable(expr: String, requestedVars: Int? = null): Pair<Int, List<CellState>> {
        val cleaned = expr.trim()
            .replace("·", "*")
            .replace("×", "*")
            .replace("¬", "!")
            .replace("~", "!")
            .replace("⊕", "^")
            .replace("+", "|")
            .replace("&&", "&")
            .replace("||", "|")
            .uppercase()
        if (cleaned.isEmpty()) throw IllegalArgumentException("Expression is empty")

        val usedVars = sortedSetOf<Char>()
        for (ch in cleaned) {
            if (ch in 'A'..'D') usedVars.add(ch)
            else if (ch in 'E'..'Z') throw IllegalArgumentException("Use variables A, B, C, D (max 4 vars)")
        }
        val inferredCount = when {
            'D' in usedVars -> 4
            'C' in usedVars -> 3
            else -> 2
        }
        val numVars = maxOf(requestedVars ?: inferredCount, inferredCount).coerceIn(2, 4)

        val tokens = tokenizeBool(cleaned)
        val ast = BoolParser(tokens).parseOr()

        val size = 1 shl numVars
        val table = List(size) { m ->
            val env = BooleanArray(4)
            for (v in 0 until numVars) {
                val bitPos = numVars - 1 - v
                env[v] = ((m shr bitPos) and 1) == 1
            }
            if (ast.eval(env)) CellState.ONE else CellState.ZERO
        }
        return numVars to table
    }

    fun simplifyFromTruthTable(numVars: Int, table: List<CellState>): BooleanSimplificationResult {
        require(numVars in 2..4) { "Supports 2 to 4 variables" }
        val expected = 1 shl numVars
        require(table.size == expected) { "Truth table must have $expected rows" }

        val varNames = DEFAULT_VARS.take(numVars)
        val ones = mutableListOf<Int>()
        val zeros = mutableListOf<Int>()
        val dontCares = mutableListOf<Int>()

        for (i in table.indices) {
            when (table[i]) {
                CellState.ONE -> ones.add(i)
                CellState.ZERO -> zeros.add(i)
                CellState.DONT_CARE -> dontCares.add(i)
            }
        }

        val sopGroups = solveQuineMcCluskey(numVars, ones, dontCares, varNames, isPos = false)
        val sopExpr = when {
            ones.isEmpty() -> "0"
            zeros.isEmpty() -> "1"
            else -> sopGroups.joinToString(" + ") { it.termLabel }
        }

        val posGroups = solveQuineMcCluskey(numVars, zeros, dontCares, varNames, isPos = true)
        val posExpr = when {
            zeros.isEmpty() -> "1"
            ones.isEmpty() -> "0"
            else -> posGroups.joinToString("") { "(${it.termLabel})" }
        }

        return BooleanSimplificationResult(
            numVars = numVars,
            varNames = varNames,
            truthTable = table,
            sopExpression = sopExpr,
            posExpression = posExpr,
            minterms = ones,
            dontCares = dontCares,
            groups = if (ones.isEmpty()) emptyList() else sopGroups
        )
    }

    private data class QMImplicant(val bits: Int, val mask: Int, val minterms: Set<Int>)

    private fun solveQuineMcCluskey(
        numVars: Int,
        targets: List<Int>,
        dontCares: List<Int>,
        varNames: List<String>,
        isPos: Boolean
    ): List<ImplicantGroup> {
        if (targets.isEmpty()) return emptyList()
        val allTerms = (targets + dontCares).distinct().sorted()
        if (allTerms.size == (1 shl numVars)) {
            val fullMask = (1 shl numVars) - 1
            return listOf(
                ImplicantGroup(
                    termLabel = if (isPos) "0" else "1",
                    bits = 0,
                    mask = fullMask,
                    coveredMinterms = targets.toSet(),
                    isEssential = true
                )
            )
        }

        var current = allTerms.map { m -> QMImplicant(m, 0, setOf(m)) }.toSet()
        val primeImplicants = mutableSetOf<QMImplicant>()

        while (current.isNotEmpty()) {
            val grouped = current.groupBy { Integer.bitCount(it.bits and it.mask.inv()) }
            val next = mutableSetOf<QMImplicant>()
            val combined = mutableSetOf<QMImplicant>()

            for ((onesCount, groupA) in grouped) {
                val groupB = grouped[onesCount + 1] ?: continue
                for (a in groupA) {
                    for (b in groupB) {
                        if (a.mask == b.mask) {
                            val diff = (a.bits xor b.bits) and a.mask.inv()
                            if (diff != 0 && (diff and (diff - 1)) == 0) {
                                combined.add(a)
                                combined.add(b)
                                next.add(
                                    QMImplicant(
                                        bits = a.bits and diff.inv(),
                                        mask = a.mask or diff,
                                        minterms = a.minterms + b.minterms
                                    )
                                )
                            }
                        }
                    }
                }
            }
            for (imp in current) {
                if (imp !in combined) primeImplicants.add(imp)
            }
            current = next
        }

        // Filter to prime implicants that cover at least one target (non don't-care)
        val targetSet = targets.toSet()
        val relevantPIs = primeImplicants
            .filter { pi -> pi.minterms.any { it in targetSet } }
            .distinctBy { it.bits to it.mask }

        // Step 1: Extract Essential Prime Implicants
        val chosen = mutableListOf<Pair<QMImplicant, Boolean>>()
        val uncovered = targetSet.toMutableSet()
        val remainingPIs = relevantPIs.toMutableList()

        var foundEssential = true
        while (foundEssential && uncovered.isNotEmpty()) {
            foundEssential = false
            for (m in uncovered.toList()) {
                val covering = remainingPIs.filter { m in it.minterms }
                if (covering.size == 1) {
                    val epi = covering.first()
                    chosen.add(epi to true)
                    uncovered.removeAll(epi.minterms)
                    remainingPIs.remove(epi)
                    foundEssential = true
                    break
                }
            }
        }

        // Step 2: Petrick's Method for any remaining cyclic uncovered targets
        if (uncovered.isNotEmpty()) {
            val activePIs = remainingPIs.filter { pi -> pi.minterms.any { it in uncovered } }
            val bestCoverIndices = petrickCover(uncovered.toList(), activePIs, numVars)
            for (idx in bestCoverIndices) {
                chosen.add(activePIs[idx] to false)
            }
        }

        return chosen.map { (imp, essential) ->
            ImplicantGroup(
                termLabel = formatImplicant(imp.bits, imp.mask, numVars, varNames, isPos),
                bits = imp.bits,
                mask = imp.mask,
                coveredMinterms = imp.minterms.intersect(targetSet + dontCares.toSet()),
                isEssential = essential
            )
        }.sortedBy { it.termLabel }
    }

    private fun petrickCover(
        uncovered: List<Int>,
        pis: List<QMImplicant>,
        numVars: Int
    ): Set<Int> {
        var products: List<Set<Int>> = listOf(emptySet())
        for (m in uncovered) {
            val options = pis.indices.filter { m in pis[it].minterms }
            if (options.isEmpty()) continue
            val next = mutableListOf<Set<Int>>()
            for (p in products) {
                for (opt in options) {
                    next.add(p + opt)
                }
            }
            // Prune supersets to keep Petrick expansion tiny (guaranteed fast for <= 4 vars)
            val distinct = next.distinct().sortedBy { it.size }
            val pruned = mutableListOf<Set<Int>>()
            for (cand in distinct) {
                if (pruned.none { existing -> cand.containsAll(existing) }) {
                    pruned.add(cand)
                }
            }
            products = pruned
        }
        return products.minWithOrNull(
            compareBy<Set<Int>> { it.size }
                .thenBy { cover -> cover.sumOf { numVars - Integer.bitCount(pis[it].mask) } }
        ) ?: emptySet()
    }

    private fun formatImplicant(
        bits: Int,
        mask: Int,
        numVars: Int,
        varNames: List<String>,
        isPos: Boolean
    ): String {
        val parts = mutableListOf<String>()
        for (v in 0 until numVars) {
            val bitPos = numVars - 1 - v
            if (((mask shr bitPos) and 1) == 1) continue
            val bitVal = (bits shr bitPos) and 1
            if (!isPos) {
                parts.add(if (bitVal == 1) varNames[v] else "${varNames[v]}'")
            } else {
                parts.add(if (bitVal == 0) varNames[v] else "${varNames[v]}'")
            }
        }
        if (parts.isEmpty()) return if (isPos) "0" else "1"
        return if (!isPos) parts.joinToString("") else parts.joinToString(" + ")
    }

    // --- Minimal Boolean Expression Parser ---

    private sealed class BoolToken {
        data class Var(val idx: Int) : BoolToken()
        data class Const(val value: Boolean) : BoolToken()
        data class Op(val ch: Char) : BoolToken()
        data object LParen : BoolToken()
        data object RParen : BoolToken()
    }

    private sealed class BoolNode {
        abstract fun eval(env: BooleanArray): Boolean
        data class Var(val idx: Int) : BoolNode() { override fun eval(env: BooleanArray) = env[idx] }
        data class Const(val value: Boolean) : BoolNode() { override fun eval(env: BooleanArray) = value }
        data class Not(val child: BoolNode) : BoolNode() { override fun eval(env: BooleanArray) = !child.eval(env) }
        data class And(val a: BoolNode, val b: BoolNode) : BoolNode() { override fun eval(env: BooleanArray) = a.eval(env) && b.eval(env) }
        data class Or(val a: BoolNode, val b: BoolNode) : BoolNode() { override fun eval(env: BooleanArray) = a.eval(env) || b.eval(env) }
        data class Xor(val a: BoolNode, val b: BoolNode) : BoolNode() { override fun eval(env: BooleanArray) = a.eval(env) xor b.eval(env) }
    }

    private fun tokenizeBool(input: String): List<BoolToken> {
        val raw = mutableListOf<BoolToken>()
        for (ch in input) {
            when {
                ch.isWhitespace() -> {}
                ch in 'A'..'D' -> raw.add(BoolToken.Var(ch - 'A'))
                ch == '0' -> raw.add(BoolToken.Const(false))
                ch == '1' -> raw.add(BoolToken.Const(true))
                ch == '(' -> raw.add(BoolToken.LParen)
                ch == ')' -> raw.add(BoolToken.RParen)
                ch == '!' || ch == '\'' || ch == '&' || ch == '*' || ch == '|' || ch == '^' ->
                    raw.add(BoolToken.Op(ch))
                else -> throw IllegalArgumentException("Unsupported Boolean symbol: '$ch'")
            }
        }
        // Insert implicit AND (&) for adjacency like AB, A'B, A(B+C), (A+B)(C+D), A!B
        val out = mutableListOf<BoolToken>()
        for (i in raw.indices) {
            val curr = raw[i]
            if (i > 0) {
                val prev = raw[i - 1]
                val prevEndsAtom = prev is BoolToken.Var || prev is BoolToken.Const ||
                    prev is BoolToken.RParen || (prev is BoolToken.Op && prev.ch == '\'')
                val currStartsAtom = curr is BoolToken.Var || curr is BoolToken.Const ||
                    curr is BoolToken.LParen || (curr is BoolToken.Op && curr.ch == '!')
                if (prevEndsAtom && currStartsAtom) {
                    out.add(BoolToken.Op('&'))
                }
            }
            out.add(curr)
        }
        return out
    }

    private class BoolParser(private val tokens: List<BoolToken>) {
        private var pos = 0
        private fun peek(): BoolToken? = tokens.getOrNull(pos)
        private fun consume(): BoolToken = tokens[pos++]

        fun parseOr(): BoolNode {
            var left = parseXor()
            while (peek().let { it is BoolToken.Op && it.ch == '|' }) {
                consume()
                left = BoolNode.Or(left, parseXor())
            }
            return left
        }

        private fun parseXor(): BoolNode {
            var left = parseAnd()
            while (peek().let { it is BoolToken.Op && it.ch == '^' }) {
                consume()
                left = BoolNode.Xor(left, parseAnd())
            }
            return left
        }

        private fun parseAnd(): BoolNode {
            var left = parseUnary()
            while (peek().let { it is BoolToken.Op && (it.ch == '&' || it.ch == '*') }) {
                consume()
                left = BoolNode.And(left, parseUnary())
            }
            return left
        }

        private fun parseUnary(): BoolNode {
            if (peek().let { it is BoolToken.Op && it.ch == '!' }) {
                consume()
                return BoolNode.Not(parseUnary())
            }
            var node = parsePrimary()
            while (peek().let { it is BoolToken.Op && it.ch == '\'' }) {
                consume()
                node = BoolNode.Not(node)
            }
            return node
        }

        private fun parsePrimary(): BoolNode {
            val tok = peek() ?: throw IllegalArgumentException("Incomplete Boolean expression")
            return when (tok) {
                is BoolToken.Var -> { consume(); BoolNode.Var(tok.idx) }
                is BoolToken.Const -> { consume(); BoolNode.Const(tok.value) }
                is BoolToken.LParen -> {
                    consume()
                    val inner = parseOr()
                    if (peek() is BoolToken.RParen) consume()
                    inner
                }
                else -> throw IllegalArgumentException("Unexpected token in Boolean expression")
            }
        }
    }
}
