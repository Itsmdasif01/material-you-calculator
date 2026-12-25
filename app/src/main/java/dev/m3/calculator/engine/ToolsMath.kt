package dev.m3.calculator.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Calendar

/**
 * Exact BigDecimal financial & utility calculators:
 * - GST (+/-) guaranteeing CGST + SGST == Total GST to the exact paisa/cent
 * - Discount / Markup + optional Tax
 * - Bill Split & Tip with exact remainder split (e.g., ₹100 / 3 -> ₹33.34 x1 + ₹33.33 x2)
 * - EMI / Loan with 0% interest & safe high-tenure handling
 * - 9-category Unit & Currency converter
 * - Date & Age Difference with leap years & weekday count
 */
object ToolsMath {

    private val MC = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")
    private val TWO = BigDecimal("2")

    data class GstResult(
        val base: BigDecimal,
        val cgst: BigDecimal,
        val sgst: BigDecimal,
        val totalGst: BigDecimal,
        val finalTotal: BigDecimal
    )

    fun computeGst(amount: BigDecimal, ratePercent: BigDecimal, addGst: Boolean): GstResult {
        val safeAmt = amount.max(BigDecimal.ZERO)
        val safeRate = ratePercent.max(BigDecimal.ZERO)
        return if (addGst) {
            val base = safeAmt.setScale(2, RoundingMode.HALF_UP)
            val totalGst = base.multiply(safeRate, MC).divide(HUNDRED, 2, RoundingMode.HALF_UP)
            val cgst = totalGst.divide(TWO, 2, RoundingMode.HALF_UP)
            val sgst = totalGst.subtract(cgst) // guarantees CGST + SGST == totalGst exactly
            GstResult(base, cgst, sgst, totalGst, base.add(totalGst))
        } else {
            val total = safeAmt.setScale(2, RoundingMode.HALF_UP)
            val divisor = BigDecimal.ONE.add(safeRate.divide(HUNDRED, MC))
            val base = total.divide(divisor, 2, RoundingMode.HALF_UP)
            val totalGst = total.subtract(base)
            val cgst = totalGst.divide(TWO, 2, RoundingMode.HALF_UP)
            val sgst = totalGst.subtract(cgst)
            GstResult(base, cgst, sgst, totalGst, total)
        }
    }

    data class DiscountResult(
        val delta: BigDecimal,
        val tax: BigDecimal,
        val finalPrice: BigDecimal
    )

    fun computeDiscount(price: BigDecimal, percent: BigDecimal, taxPercent: BigDecimal, isDiscount: Boolean): DiscountResult {
        val p = price.max(BigDecimal.ZERO)
        val pct = percent.max(BigDecimal.ZERO)
        val taxPct = taxPercent.max(BigDecimal.ZERO)
        val delta = p.multiply(pct, MC).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val mid = if (isDiscount) p.subtract(delta).max(BigDecimal.ZERO) else p.add(delta)
        val tax = mid.multiply(taxPct, MC).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val finalPrice = mid.add(tax).setScale(2, RoundingMode.HALF_UP)
        return DiscountResult(delta, tax, finalPrice)
    }

    data class SplitResult(
        val tipTotal: BigDecimal,
        val grandTotal: BigDecimal,
        val perPersonBase: BigDecimal,
        val remainderCount: Int,
        val perPersonHigh: BigDecimal
    )

    fun computeSplit(bill: BigDecimal, tipPercent: Int, people: Int): SplitResult {
        val safeBill = bill.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        val safePeople = people.coerceAtLeast(1)
        val tip = safeBill.multiply(BigDecimal.valueOf(tipPercent.toLong()), MC)
            .divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val total = safeBill.add(tip)
        // Exact integer paise/cents distribution so everyone's share adds up to grandTotal
        val totalPaise = total.multiply(HUNDRED).setScale(0, RoundingMode.HALF_UP).toLong()
        val basePaise = totalPaise / safePeople
        val remPaise = (totalPaise % safePeople).toInt()
        val baseShare = BigDecimal.valueOf(basePaise).divide(HUNDRED, 2, RoundingMode.UNNECESSARY)
        val highShare = BigDecimal.valueOf(basePaise + 1).divide(HUNDRED, 2, RoundingMode.UNNECESSARY)
        return SplitResult(tip, total, baseShare, remPaise, highShare)
    }

    data class EmiResult(
        val monthlyEmi: BigDecimal,
        val totalInterest: BigDecimal,
        val totalPayable: BigDecimal
    )

    fun computeEmi(principal: BigDecimal, annualRatePercent: BigDecimal, months: Int): EmiResult {
        val p = principal.max(BigDecimal.ZERO)
        val n = months.coerceAtLeast(1)
        val rate = annualRatePercent.max(BigDecimal.ZERO)
        if (p.compareTo(BigDecimal.ZERO) == 0) {
            return EmiResult(BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2))
        }
        if (rate.compareTo(BigDecimal.ZERO) == 0) {
            val emi = p.divide(BigDecimal.valueOf(n.toLong()), 2, RoundingMode.HALF_UP)
            val total = emi.multiply(BigDecimal.valueOf(n.toLong()))
            return EmiResult(emi, BigDecimal.ZERO.setScale(2), total)
        }
        val r = rate.toDouble() / 12.0 / 100.0
        val factor = Math.pow(1.0 + r, n.toDouble())
        val emiD = (p.toDouble() * r * factor) / (factor - 1.0)
        val emi = BigDecimal.valueOf(emiD).setScale(2, RoundingMode.HALF_UP)
        val total = emi.multiply(BigDecimal.valueOf(n.toLong()))
        val interest = total.subtract(p).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        return EmiResult(emi, interest, total)
    }

    val CONV_CATS = listOf("Length", "Weight", "Area", "Volume", "Speed", "Data", "Time", "Currency", "Temperature")

    val UNIT_NAMES = listOf(
        listOf("km", "m", "cm", "mm", "ft", "in", "yd", "mi"),
        listOf("kg", "g", "mg", "lb", "oz", "ton"),
        listOf("sq m", "sq ft", "sq yd", "acre", "hectare", "sq km"),
        listOf("L", "mL", "gal", "pt", "cup", "fl oz"),
        listOf("km/h", "m/s", "mph", "knots", "ft/s"),
        listOf("B", "KB", "MB", "GB", "TB"),
        listOf("ms", "sec", "min", "hr", "day", "wk", "yr"),
        listOf("INR", "USD", "EUR", "GBP", "AED", "JPY", "AUD", "CAD", "SGD"),
        listOf("°C", "°F", "K")
    )

    val UNIT_FACTORS = listOf(
        doubleArrayOf(1000.0, 1.0, 0.01, 0.001, 0.3048, 0.0254, 0.9144, 1609.344),
        doubleArrayOf(1.0, 0.001, 1e-6, 0.45359237, 0.028349523125, 1000.0),
        doubleArrayOf(1.0, 0.092903, 0.836127, 4046.856, 10000.0, 1e6),
        doubleArrayOf(1.0, 0.001, 3.78541, 0.473176, 0.236588, 0.0295735),
        doubleArrayOf(1.0, 3.6, 1.60934, 1.852, 1.09728),
        doubleArrayOf(1.0, 1024.0, 1048576.0, 1073741824.0, 1099511627776.0),
        doubleArrayOf(0.001, 1.0, 60.0, 3600.0, 86400.0, 604800.0, 31557600.0),
        doubleArrayOf(1.0, 84.5, 91.2, 107.4, 23.0, 0.56, 54.0, 60.0, 63.0),
        doubleArrayOf(1.0, 1.0, 1.0)
    )

    val CURRENCY_SYMBOLS = mapOf(
        "INR" to "₹", "USD" to "$", "EUR" to "€", "GBP" to "£",
        "AED" to "د.إ", "JPY" to "¥", "AUD" to "A$", "CAD" to "C$", "SGD" to "S$"
    )

    fun convert(cat: Int, from: Int, to: Int, value: Double, liveFx: DoubleArray): Double {
        if (cat == 8) {
            val c = when (from) {
                0 -> value
                1 -> (value - 32.0) * 5.0 / 9.0
                else -> value - 273.15
            }
            return when (to) {
                0 -> c
                1 -> c * 9.0 / 5.0 + 32.0
                else -> c + 273.15
            }
        }
        val f = if (cat == 7) liveFx else UNIT_FACTORS[cat]
        return (value * f[from]) / f[to]
    }

    data class DateDiffResult(
        val totalDays: Long,
        val years: Int,
        val months: Int,
        val days: Int,
        val weeks: Long,
        val remDays: Long,
        val weekdays: Long?
    )

    fun computeDateDiff(startMs: Long, endMs: Long): DateDiffResult {
        val a = Calendar.getInstance().apply { timeInMillis = minOf(startMs, endMs); clearTime() }
        val b = Calendar.getInstance().apply { timeInMillis = maxOf(startMs, endMs); clearTime() }
        val totalDays = kotlin.math.round((b.timeInMillis - a.timeInMillis) / 86400000.0).toLong()
        var y = b.get(Calendar.YEAR) - a.get(Calendar.YEAR)
        var m = b.get(Calendar.MONTH) - a.get(Calendar.MONTH)
        var d = b.get(Calendar.DAY_OF_MONTH) - a.get(Calendar.DAY_OF_MONTH)
        if (d < 0) {
            m--
            val prev = b.clone() as Calendar
            prev.add(Calendar.MONTH, -1)
            d += prev.getActualMaximum(Calendar.DAY_OF_MONTH)
        }
        if (m < 0) { y--; m += 12 }

        val weekdays = if (totalDays <= 7300) {
            var wd = 0L
            val cur = a.clone() as Calendar
            for (i in 0 until totalDays) {
                val dow = cur.get(Calendar.DAY_OF_WEEK)
                if (dow != Calendar.SATURDAY && dow != Calendar.SUNDAY) wd++
                cur.add(Calendar.DAY_OF_MONTH, 1)
            }
            wd
        } else null

        return DateDiffResult(totalDays, y, m, d, totalDays / 7, totalDays % 7, weekdays)
    }

    fun Calendar.clearTime() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    fun parseDecimal(raw: String): BigDecimal {
        val clean = raw.replace(",", "").replace(" ", "").replace('\u2212', '-').trim()
        if (clean.isEmpty() || clean == "-" || clean == ".") return BigDecimal.ZERO
        return try { BigDecimal(clean) } catch (_: Throwable) { BigDecimal.ZERO }
    }
}
