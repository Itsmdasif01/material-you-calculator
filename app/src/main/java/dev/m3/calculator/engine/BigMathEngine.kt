package dev.m3.calculator.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale

/**
 * Arbitrary-precision recursive-descent math engine using BigDecimal (DECIMAL128)
 * and exact BigInteger factorials (up to 1000!).
 * Provides human-readable inline error messages and compound percentage handling.
 */
object BigMathEngine {

    private val MC = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")
    private val MAX_SCI = BigDecimal("1E12")
    private val MIN_SCI = BigDecimal("1E-9")
    private val ZERO_SNAP = BigDecimal("1E-28")
    private val MAX_DOUBLE_BD = BigDecimal("1E308")

    enum class ErrorType {
        NONE,
        FORMAT,
        DIVIDE_BY_ZERO,
        DOMAIN,
        OVERFLOW
    }

    data class EvalResult(
        val value: Double,
        val decimal: BigDecimal?,
        val formatted: String,
        val error: ErrorType = ErrorType.NONE,
        val errorMessage: String? = null
    ) {
        val isOk: Boolean get() = error == ErrorType.NONE
    }

    private class CalcException(val type: ErrorType, val detail: String) : RuntimeException(detail)

    private class NumVal(val bd: BigDecimal?, val dbl: Double, val exact: Boolean) {
        constructor(bd: BigDecimal) : this(bd, bd.toDouble(), true)
        constructor(d: Double) : this(null, d, false)

        fun toBigDecimal(): BigDecimal {
            if (exact && bd != null) return bd
            if (dbl.isNaN()) throw CalcException(ErrorType.DOMAIN, "Math error")
            if (dbl.isInfinite()) throw CalcException(ErrorType.OVERFLOW, "Value too large")
            val snapped = if (kotlin.math.abs(dbl) < 1e-14) 0.0 else dbl
            return BigDecimal.valueOf(snapped)
        }

        fun toDouble(): Double = if (exact && bd != null) bd.toDouble() else dbl
    }

    fun evaluate(raw: String?, degrees: Boolean = true, precision: Int = NumberFormatter.PRECISION_AUTO): EvalResult {
        if (raw == null) return error(ErrorType.FORMAT, "Format error")
        val normalized = normalize(raw)
        if (normalized.isEmpty()) return EvalResult(0.0, BigDecimal.ZERO, "")

        // Reject unmatched closing parens immediately with clear error
        var depth = 0
        for (c in normalized) {
            if (c == '(') depth++
            else if (c == ')') {
                depth--
                if (depth < 0) return error(ErrorType.FORMAT, "Unmatched ')'")
            }
        }
        val input = buildString(normalized.length + depth) {
            append(normalized)
            repeat(depth) { append(')') }
        }

        val parser = Parser(input, degrees)
        return try {
            val result = parser.parseExpression()
            if (parser.pos != input.length) {
                val bad = input[parser.pos]
                return error(ErrorType.FORMAT, "Unexpected '$bad'")
            }
            if (!result.exact) {
                if (result.dbl.isNaN()) return error(ErrorType.DOMAIN, "Math error")
                if (result.dbl.isInfinite()) return error(ErrorType.OVERFLOW, "Value too large")
            }
            var bd = result.toBigDecimal()
            if (bd.abs() < ZERO_SNAP) bd = BigDecimal.ZERO
            val dbl = bd.toDouble()
            if (dbl.isInfinite() && bd.abs() > MAX_DOUBLE_BD) {
                val sci = formatBigDecimalSci(bd)
                return EvalResult(dbl, bd, sci)
            }
            val fmt = if (result.exact) {
                formatBigDecimal(bd, precision)
            } else {
                if (precision >= 0) formatWithPrecision(dbl, precision) else formatNumber(dbl)
            }
            EvalResult(dbl, bd, fmt)
        } catch (e: CalcException) {
            error(e.type, e.detail)
        } catch (_: ArithmeticException) {
            error(ErrorType.OVERFLOW, "Value too large")
        } catch (_: RuntimeException) {
            error(ErrorType.FORMAT, "Format error")
        }
    }

    private fun error(type: ErrorType, msg: String) =
        EvalResult(Double.NaN, null, "", type, msg)

    private fun normalize(raw: String): String {
        return raw.replace(" ", "")
            .replace(",", "")
            .replace('\u2212', '-')
            .replace('\u00d7', '*')
            .replace('\u00f7', '/')
            .replace("sin\u207b\u00b9", "asin")
            .replace("cos\u207b\u00b9", "acos")
            .replace("tan\u207b\u00b9", "atan")
            .replace("x", "*")
    }

    fun formatBigDecimal(bd: BigDecimal?, precision: Int): String {
        if (bd == null || bd.compareTo(BigDecimal.ZERO) == 0) {
            return if (precision > 0) BigDecimal.ZERO.setScale(precision, RoundingMode.HALF_UP).toPlainString() else "0"
        }
        val abs = bd.abs()
        if (abs >= MAX_SCI || (precision == NumberFormatter.PRECISION_AUTO && abs < MIN_SCI)) {
            return formatBigDecimalSci(bd)
        }
        if (precision >= 0) {
            val plain = bd.setScale(precision, RoundingMode.HALF_UP).toPlainString()
            return if (plain == "-0" || plain.matches(Regex("-0\\.0+"))) plain.substring(1) else plain
        }
        val plain = bd.round(MathContext(16, RoundingMode.HALF_UP)).stripTrailingZeros().toPlainString()
        return if (plain == "-0") "0" else plain
    }

    private fun formatBigDecimalSci(bd: BigDecimal): String {
        val rounded = bd.round(MathContext(10, RoundingMode.HALF_UP)).stripTrailingZeros()
        val raw = rounded.toString()
        // Ensure clean E notation without trailing zeros or E+
        return raw.replace("E+", "E").replace(Regex("E(-?)0+(\\d)"), "E$1$2")
    }

    fun formatNumber(value: Double): String {
        if (value == 0.0) return "0"
        val abs = kotlin.math.abs(value)
        if (abs >= 1e12 || abs < 1e-9) {
            val bd = BigDecimal.valueOf(value).round(MathContext(10, RoundingMode.HALF_UP))
            val sci = String.format(Locale.US, "%.9E", bd.toDouble())
            val eIdx = sci.indexOf('E')
            if (eIdx > 0) {
                var mantissa = sci.substring(0, eIdx)
                var exp = sci.substring(eIdx)
                while (mantissa.contains('.') && (mantissa.endsWith('0') || mantissa.endsWith('.'))) {
                    mantissa = mantissa.dropLast(1)
                }
                exp = exp.replace("E+", "E").replace(Regex("E(-?)0+(\\d)"), "E$1$2")
                return mantissa + exp
            }
            return sci
        }
        val plain = BigDecimal.valueOf(value)
            .round(MathContext(12, RoundingMode.HALF_UP))
            .stripTrailingZeros()
            .toPlainString()
        return if (plain == "-0") "0" else plain
    }

    private fun formatWithPrecision(value: Double, precision: Int): String {
        if (kotlin.math.abs(value) >= 1e12) return formatNumber(value)
        val plain = BigDecimal.valueOf(value).setScale(precision, RoundingMode.HALF_UP).toPlainString()
        return if (plain == "-0" || plain.matches(Regex("-0\\.0+"))) plain.substring(1) else plain
    }

    private class Parser(private val input: String, private val degrees: Boolean) {
        var pos: Int = 0

        private fun peek(): Char = if (pos < input.length) input[pos] else '\u0000'
        private fun eat(ch: Char): Boolean {
            if (peek() == ch) { pos++; return true }
            return false
        }

        fun parseExpression(): NumVal {
            var x = parseTerm()
            while (true) {
                val c = peek()
                if (c == '+' || c == '-') {
                    pos++
                    val next = peek()
                    if (next == '\u0000') {
                        val disp = if (c == '-') '−' else c
                        throw CalcException(ErrorType.FORMAT, "Missing number after $disp")
                    }
                    if (next == '+' || next == '*' || next == '/') {
                        throw CalcException(ErrorType.FORMAT, "Invalid operator sequence")
                    }
                    val termStart = pos
                    var y = parseTerm()
                    if (isStandaloneTrailingPercent(termStart, pos)) {
                        y = mulVals(x, y)
                    }
                    x = if (c == '+') addVals(x, y) else subVals(x, y)
                } else {
                    return x
                }
            }
        }

        private fun isStandaloneTrailingPercent(start: Int, end: Int): Boolean {
            if (end - start < 2 || input[end - 1] != '%') return false
            for (i in start until end - 1) {
                val c = input[i]
                if (c !in '0'..'9' && c != '.') return false
            }
            return true
        }

        private fun parseTerm(): NumVal {
            var x = parsePower()
            while (true) {
                val c = peek()
                when {
                    c == '*' -> {
                        pos++
                        if (peek() == '\u0000') throw CalcException(ErrorType.FORMAT, "Missing number after ×")
                        x = mulVals(x, parsePower())
                    }
                    c == '/' -> {
                        pos++
                        if (peek() == '\u0000') throw CalcException(ErrorType.FORMAT, "Missing number after ÷")
                        x = divVals(x, parsePower())
                    }
                    startsImplicitFactor(c) -> x = mulVals(x, parsePower())
                    else -> return x
                }
            }
        }

        private fun startsImplicitFactor(c: Char): Boolean =
            c == '(' || c == '\u03c0' || c == 'e' || c == '\u221a' ||
                c == 's' || c == 'c' || c == 't' || c == 'l' || c == 'a'

        private fun parsePower(): NumVal {
            val base = parseUnary()
            if (eat('^')) {
                if (peek() == '\u0000') throw CalcException(ErrorType.FORMAT, "Missing exponent after ^")
                return powVals(base, parseUnaryPower())
            }
            return base
        }

        private fun parseUnaryPower(): NumVal {
            val base = parseUnary()
            if (eat('^')) return powVals(base, parseUnaryPower())
            return base
        }

        private fun parseUnary(): NumVal {
            if (eat('+')) return parseUnary()
            if (eat('-')) {
                val v = parseUnary()
                return if (v.exact && v.bd != null) NumVal(v.bd.negate()) else NumVal(-v.dbl)
            }
            if (eat('\u221a')) {
                val v = parseUnary()
                val d = v.toDouble()
                if (d < 0.0) throw CalcException(ErrorType.DOMAIN, "Square root of negative")
                val root = kotlin.math.sqrt(d)
                if (v.exact && v.bd != null && v.bd.stripTrailingZeros().scale() <= 0) {
                    val r = kotlin.math.round(root).toLong()
                    val rbd = BigDecimal.valueOf(r)
                    if (rbd.multiply(rbd).compareTo(v.bd) == 0) return NumVal(rbd)
                }
                return NumVal(root)
            }
            return parsePostfix()
        }

        private fun parsePostfix(): NumVal {
            var x = parsePrimary()
            while (true) {
                when {
                    eat('!') -> x = factorialVal(x)
                    eat('%') -> x = if (x.exact && x.bd != null) {
                        NumVal(x.bd.divide(HUNDRED, MC))
                    } else {
                        NumVal(x.dbl / 100.0)
                    }
                    else -> return x
                }
            }
        }

        private fun factorialVal(v: NumVal): NumVal {
            val n = v.toDouble()
            if (n < 0.0 || n != kotlin.math.floor(n)) {
                throw CalcException(ErrorType.DOMAIN, "Factorial needs integer ≥ 0")
            }
            if (n > 1000.0) throw CalcException(ErrorType.OVERFLOW, "Factorial limit is 1000!")
            val k = n.toInt()
            var acc = BigInteger.ONE
            for (i in 2..k) {
                acc = acc.multiply(BigInteger.valueOf(i.toLong()))
            }
            return NumVal(BigDecimal(acc, MC))
        }

        private fun parsePrimary(): NumVal {
            if (eat('(')) {
                if (peek() == ')') throw CalcException(ErrorType.FORMAT, "Empty parentheses")
                val x = parseExpression()
                if (!eat(')')) throw CalcException(ErrorType.FORMAT, "Unclosed '('")
                return x
            }
            if (eat('\u03c0')) return NumVal(Math.PI)
            if (eat('e')) return NumVal(Math.E)

            if (matchKeyword("asin")) {
                val v = parseFuncArg().toDouble()
                if (v < -1.0 || v > 1.0) throw CalcException(ErrorType.DOMAIN, "sin⁻¹ needs −1 to 1")
                return NumVal(fromRad(kotlin.math.asin(v)))
            }
            if (matchKeyword("acos")) {
                val v = parseFuncArg().toDouble()
                if (v < -1.0 || v > 1.0) throw CalcException(ErrorType.DOMAIN, "cos⁻¹ needs −1 to 1")
                return NumVal(fromRad(kotlin.math.acos(v)))
            }
            if (matchKeyword("atan")) {
                return NumVal(fromRad(kotlin.math.atan(parseFuncArg().toDouble())))
            }
            if (matchKeyword("sin")) {
                return NumVal(kotlin.math.sin(toRad(parseFuncArg().toDouble())))
            }
            if (matchKeyword("cos")) {
                return NumVal(kotlin.math.cos(toRad(parseFuncArg().toDouble())))
            }
            if (matchKeyword("tan")) {
                val rad = toRad(parseFuncArg().toDouble())
                val cos = kotlin.math.cos(rad)
                if (kotlin.math.abs(cos) < 1e-15) {
                    throw CalcException(ErrorType.DOMAIN, if (degrees) "Undefined: tan(90°)" else "Undefined: tan(π/2)")
                }
                return NumVal(kotlin.math.sin(rad) / cos)
            }
            if (matchKeyword("ln")) {
                val v = parseFuncArg().toDouble()
                if (v <= 0.0) throw CalcException(ErrorType.DOMAIN, "ln requires value > 0")
                return NumVal(kotlin.math.ln(v))
            }
            if (matchKeyword("log")) {
                val v = parseFuncArg().toDouble()
                if (v <= 0.0) throw CalcException(ErrorType.DOMAIN, "log requires value > 0")
                return NumVal(kotlin.math.log10(v))
            }

            val start = pos
            var seenDot = false
            var seenDigit = false
            while (pos < input.length) {
                val c = input[pos]
                when {
                    c in '0'..'9' -> { seenDigit = true; pos++ }
                    c == '.' && !seenDot -> { seenDot = true; pos++ }
                    else -> break
                }
            }
            if (!seenDigit) throw CalcException(ErrorType.FORMAT, "Format error")

            if (pos < input.length && input[pos] == 'E') {
                val save = pos
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                val expStart = pos
                while (pos < input.length && input[pos] in '0'..'9') pos++
                if (pos == expStart) pos = save
            }
            return NumVal(BigDecimal(input.substring(start, pos), MC))
        }

        private fun parseFuncArg(): NumVal = if (peek() == '(') parsePrimary() else parseUnary()
        private fun matchKeyword(kw: String): Boolean {
            if (input.startsWith(kw, pos)) { pos += kw.length; return true }
            return false
        }

        private fun addVals(a: NumVal, b: NumVal): NumVal =
            if (a.exact && b.exact && a.bd != null && b.bd != null) NumVal(a.bd.add(b.bd, MC))
            else NumVal(a.toDouble() + b.toDouble())

        private fun subVals(a: NumVal, b: NumVal): NumVal =
            if (a.exact && b.exact && a.bd != null && b.bd != null) NumVal(a.bd.subtract(b.bd, MC))
            else NumVal(a.toDouble() - b.toDouble())

        private fun mulVals(a: NumVal, b: NumVal): NumVal =
            if (a.exact && b.exact && a.bd != null && b.bd != null) NumVal(a.bd.multiply(b.bd, MC))
            else NumVal(a.toDouble() * b.toDouble())

        private fun divVals(a: NumVal, b: NumVal): NumVal {
            if (a.exact && b.exact && a.bd != null && b.bd != null) {
                if (b.bd.compareTo(BigDecimal.ZERO) == 0) {
                    throw CalcException(ErrorType.DIVIDE_BY_ZERO, "Can't divide by 0")
                }
                return NumVal(a.bd.divide(b.bd, MC))
            }
            val d = b.toDouble()
            if (d == 0.0) throw CalcException(ErrorType.DIVIDE_BY_ZERO, "Can't divide by 0")
            return NumVal(a.toDouble() / d)
        }

        private fun powVals(base: NumVal, exp: NumVal): NumVal {
            if (base.exact && exp.exact && base.bd != null && exp.bd != null) {
                val stripped = exp.bd.stripTrailingZeros()
                if (stripped.scale() <= 0 && stripped.abs() <= BigDecimal("999")) {
                    val e = stripped.toInt()
                    if (e >= 0) return NumVal(base.bd.pow(e, MC))
                }
            }
            val res = Math.pow(base.toDouble(), exp.toDouble())
            if (res.isNaN()) throw CalcException(ErrorType.DOMAIN, "Math error")
            if (res.isInfinite()) throw CalcException(ErrorType.OVERFLOW, "Value too large")
            return NumVal(res)
        }

        private fun toRad(angle: Double) = if (degrees) Math.toRadians(angle) else angle
        private fun fromRad(rad: Double) = if (degrees) Math.toDegrees(rad) else rad
    }
}
