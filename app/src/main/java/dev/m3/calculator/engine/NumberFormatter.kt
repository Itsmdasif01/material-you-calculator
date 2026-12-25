package dev.m3.calculator.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale

/**
 * Indian (12,34,567) & International (1,234,567) number formatting, cursor offset mapping,
 * and smart clipboard paste sanitization.
 */
object NumberFormatter {

    const val FORMAT_INDIAN = 0
    const val FORMAT_INTERNATIONAL = 1
    const val PRECISION_AUTO = -1

    fun groupInteger(digits: String, format: Int): String {
        if (digits.length <= 3) return digits
        val out = StringBuilder(digits.length + digits.length / 2)
        val len = digits.length
        if (format == FORMAT_INDIAN) {
            val rem = len - 3
            var i = 0
            if (rem % 2 != 0) {
                out.append(digits[0]).append(',')
                i = 1
            }
            while (i < rem) {
                out.append(digits, i, i + 2).append(',')
                i += 2
            }
            out.append(digits, rem, len)
        } else {
            var first = len % 3
            if (first == 0) first = 3
            out.append(digits, 0, first)
            var i = first
            while (i < len) {
                out.append(',').append(digits, i, i + 3)
                i += 3
            }
        }
        return out.toString()
    }

    fun formatNumericString(num: String, format: Int): String {
        if (num.isEmpty()) return ""
        if ('E' in num || 'e' in num) return num.replace('-', '\u2212')
        val neg = num.startsWith('-') || num.startsWith('\u2212')
        val sign = if (neg) "\u2212" else ""
        val body = if (neg) num.substring(1) else num
        val dot = body.indexOf('.')
        val intPart = if (dot >= 0) body.substring(0, dot) else body
        val fracPart = if (dot >= 0) body.substring(dot) else ""
        return sign + groupInteger(intPart, format) + fracPart
    }

    fun formatBigDecimal(bd: BigDecimal, format: Int, precision: Int = PRECISION_AUTO): String {
        if (bd.compareTo(BigDecimal.ZERO) == 0) {
            return if (precision > 0) "0." + "0".repeat(precision) else "0"
        }
        val rounded = if (precision >= 0) {
            bd.setScale(precision, RoundingMode.HALF_UP)
        } else {
            bd.round(MathContext(12, RoundingMode.HALF_UP)).stripTrailingZeros()
        }
        return formatNumericString(rounded.toPlainString(), format)
    }

    fun formatDouble(value: Double, format: Int, precision: Int = PRECISION_AUTO): String {
        if (value.isNaN()) return "Math error"
        if (value.isInfinite()) return "Value too large"
        val cleanVal = if (kotlin.math.abs(value) < 1e-14) 0.0 else value
        if (cleanVal == 0.0) {
            return if (precision > 0) "0." + "0".repeat(precision) else "0"
        }
        val abs = kotlin.math.abs(cleanVal)
        if (abs >= 1e12 || (precision == PRECISION_AUTO && abs < 1e-9)) {
            val bd = BigDecimal.valueOf(cleanVal).round(MathContext(10, RoundingMode.HALF_UP))
            val sci = String.format(Locale.US, "%.9E", bd.toDouble())
            val eIdx = sci.indexOf('E')
            if (eIdx > 0) {
                var mantissa = sci.substring(0, eIdx)
                var exp = sci.substring(eIdx)
                while (mantissa.contains('.') && (mantissa.endsWith('0') || mantissa.endsWith('.'))) {
                    mantissa = mantissa.dropLast(1)
                }
                exp = exp.replace("E+", "E").replace(Regex("E(-?)0+(\\d)"), "E$1$2")
                return (mantissa + exp).replace('-', '\u2212')
            }
            return sci.replace('-', '\u2212')
        }
        val bd = if (precision >= 0) {
            BigDecimal.valueOf(cleanVal).setScale(precision, RoundingMode.HALF_UP)
        } else {
            BigDecimal.valueOf(cleanVal).round(MathContext(12, RoundingMode.HALF_UP)).stripTrailingZeros()
        }
        var plain = bd.toPlainString()
        if (plain == "-0" || plain.matches(Regex("-0\\.0+"))) plain = plain.substring(1)
        return formatNumericString(plain, format)
    }

    fun formatExpression(raw: String, format: Int): String {
        if (raw.isEmpty()) return ""
        val out = StringBuilder(raw.length + 8)
        var i = 0
        val n = raw.length
        while (i < n) {
            val c = raw[i]
            if (c in '0'..'9') {
                val start = i
                while (i < n && raw[i] in '0'..'9') i++
                val intRun = raw.substring(start, i)
                val afterDot = start > 0 && raw[start - 1] == '.'
                val afterExp = isAfterExponent(raw, start)
                out.append(if (afterDot || afterExp) intRun else groupInteger(intRun, format))
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString()
    }

    private fun isAfterExponent(s: String, digitStart: Int): Boolean {
        if (digitStart <= 0) return false
        var p = digitStart - 1
        if (p >= 0 && (s[p] == '-' || s[p] == '\u2212' || s[p] == '+')) p--
        return p >= 0 && (s[p] == 'E' || s[p] == 'e')
    }

    /** Sanitizes pasted clipboard text into a clean calculator expression, or null if invalid. */
    fun sanitizePaste(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val cleaned = text.trim()
            .replace(",", "")
            .replace(" ", "")
            .replace("₹", "")
            .replace("$", "")
            .replace("€", "")
            .replace("£", "")
            .replace("¥", "")
            .replace("\u2013", "\u2212") // en-dash
            .replace("-", "\u2212")
            .replace("*", "\u00d7")
            .replace("/", "\u00f7")
            .replace("=", "")
        if (cleaned.isEmpty() || cleaned.length > 64) return null
        // Must contain at least one digit and only allowed expression characters
        val allowed = Regex("^[0-9.+\\-\u2212\u00d7\u00f7()%^!\u03c0eE]+$")
        if (!cleaned.any { it in '0'..'9' } || !allowed.matches(cleaned)) return null
        return cleaned
    }
}
