package dev.m3.calculator

import dev.m3.calculator.engine.BigMathEngine
import dev.m3.calculator.engine.NumberFormatter
import dev.m3.calculator.engine.ToolsMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Calendar

class BigMathEngineTest {

    @Test
    fun standardArithmeticAndPrecision() {
        assertEquals("0.3", BigMathEngine.evaluate("0.1+0.2").formatted)
        assertEquals("0.2", BigMathEngine.evaluate("0.3−0.1").formatted)
        assertEquals("3.3", BigMathEngine.evaluate("1.1+2.2").formatted)
        assertEquals("14", BigMathEngine.evaluate("2+3×4").formatted)
        assertEquals("20", BigMathEngine.evaluate("(2+3)×4").formatted)
        assertEquals("16", BigMathEngine.evaluate("2(5+3)").formatted)
        assertEquals("25", BigMathEngine.evaluate("(2+3)(4+1)").formatted)
        assertEquals("220", BigMathEngine.evaluate("200+10%").formatted)
        assertEquals("400", BigMathEngine.evaluate("500−20%").formatted)
        assertEquals("10", BigMathEngine.evaluate("100×10%").formatted)
        assertEquals("132", BigMathEngine.evaluate("(100+20%)+10%").formatted)
        assertEquals("1", BigMathEngine.evaluate("(1÷3)×3").formatted)
        assertEquals("15", BigMathEngine.evaluate("−5×−3").formatted)
        assertEquals("14", BigMathEngine.evaluate("2(3+4").formatted)
        assertEquals("123457", BigMathEngine.evaluate("1,23,456+1").formatted)
        assertEquals("123500", BigMathEngine.evaluate(" 123,456 + 44 ").formatted)
    }

    @Test
    fun detailedInlineErrors() {
        val div0 = BigMathEngine.evaluate("5÷0")
        assertFalse(div0.isOk)
        assertEquals(BigMathEngine.ErrorType.DIVIDE_BY_ZERO, div0.error)
        assertEquals("Can't divide by 0", div0.errorMessage)

        val trail = BigMathEngine.evaluate("5+")
        assertFalse(trail.isOk)
        assertEquals("Missing number after +", trail.errorMessage)

        val negSqrt = BigMathEngine.evaluate("√(−9)")
        assertFalse(negSqrt.isOk)
        assertEquals("Square root of negative", negSqrt.errorMessage)

        val tan90 = BigMathEngine.evaluate("tan(90)", degrees = true)
        assertFalse(tan90.isOk)
        assertEquals("Undefined: tan(90°)", tan90.errorMessage)

        val badClose = BigMathEngine.evaluate("2+3)")
        assertFalse(badClose.isOk)
        assertEquals("Unmatched ')'", badClose.errorMessage)

        assertFalse(BigMathEngine.evaluate("5++3").isOk)
        assertFalse(BigMathEngine.evaluate("8×÷2").isOk)
        assertFalse(BigMathEngine.evaluate("12.3.4").isOk)
        assertFalse(BigMathEngine.evaluate("ln(0)").isOk)
    }

    @Test
    fun scientificAndBigIntegerFactorials() {
        assertEquals("1", BigMathEngine.evaluate("sin(90)", degrees = true).formatted)
        assertEquals("1", BigMathEngine.evaluate("cos(0)", degrees = true).formatted)
        assertEquals("1", BigMathEngine.evaluate("tan(45)", degrees = true).formatted)
        assertEquals("0", BigMathEngine.evaluate("sin(180)", degrees = true).formatted)
        assertEquals("0", BigMathEngine.evaluate("cos(90)", degrees = true).formatted)
        assertEquals("1", BigMathEngine.evaluate("sin(π÷2)", degrees = false).formatted)
        assertFalse(BigMathEngine.evaluate("tan(π÷2)", degrees = false).isOk)
        assertEquals("30", BigMathEngine.evaluate("sin⁻¹(0.5)", degrees = true).formatted)
        assertEquals("0", BigMathEngine.evaluate("cos⁻¹(1)", degrees = true).formatted)
        assertEquals("45", BigMathEngine.evaluate("tan⁻¹(1)", degrees = true).formatted)
        assertEquals("12", BigMathEngine.evaluate("√(144)").formatted)
        assertEquals("1024", BigMathEngine.evaluate("2^10").formatted)
        assertEquals("1", BigMathEngine.evaluate("0!").formatted)
        assertEquals("120", BigMathEngine.evaluate("5!").formatted)
        val fact100 = BigMathEngine.evaluate("100!")
        assertTrue(fact100.isOk)
        assertTrue(fact100.formatted.contains("E157"))
        val fact500 = BigMathEngine.evaluate("500!")
        assertTrue(fact500.isOk)
        assertTrue(fact500.formatted.contains("E1134"))
        assertFalse(BigMathEngine.evaluate("1001!").isOk)
        assertEquals("1", BigMathEngine.evaluate("ln(e)").formatted)
        assertEquals("3", BigMathEngine.evaluate("log(1000)").formatted)
    }

    @Test
    fun formatterAndPasteSanitizer() {
        assertEquals("12,34,567", NumberFormatter.groupInteger("1234567", NumberFormatter.FORMAT_INDIAN))
        assertEquals("1,234,567", NumberFormatter.groupInteger("1234567", NumberFormatter.FORMAT_INTERNATIONAL))
        assertEquals("1,23,456.78901", NumberFormatter.formatExpression("123456.78901", NumberFormatter.FORMAT_INDIAN))
        assertEquals("123456.78", NumberFormatter.sanitizePaste("₹ 1,23,456.78"))
        assertEquals("500+20%", NumberFormatter.sanitizePaste(" 500 + 20% = "))
        assertNull(NumberFormatter.sanitizePaste("hello world"))
    }

    @Test
    fun exactToolsMath() {
        // GST exactness: CGST + SGST == totalGst for odd rates/amounts
        for (rate in listOf(5, 12, 18, 28)) {
            val add = ToolsMath.computeGst(BigDecimal("999.99"), BigDecimal.valueOf(rate.toLong()), addGst = true)
            assertEquals(add.totalGst, add.cgst.add(add.sgst))
            assertEquals(add.finalTotal, add.base.add(add.totalGst))

            val rem = ToolsMath.computeGst(BigDecimal("1180.01"), BigDecimal.valueOf(rate.toLong()), addGst = false)
            assertEquals(rem.totalGst, rem.cgst.add(rem.sgst))
            assertEquals(rem.finalTotal, rem.base.add(rem.totalGst))
        }

        // Exact Bill Split: ₹100 / 3 -> ₹33.34 x 1 + ₹33.33 x 2 == ₹100.00
        val split = ToolsMath.computeSplit(BigDecimal("100"), tipPercent = 0, people = 3)
        assertEquals(BigDecimal("33.33"), split.perPersonBase)
        assertEquals(BigDecimal("33.34"), split.perPersonHigh)
        assertEquals(1, split.remainderCount)

        // EMI 0% & standard
        val emi0 = ToolsMath.computeEmi(BigDecimal("120000"), BigDecimal.ZERO, 12)
        assertEquals(BigDecimal("10000.00"), emi0.monthlyEmi)
        assertEquals(BigDecimal("0.00"), emi0.totalInterest)

        val emiStd = ToolsMath.computeEmi(BigDecimal("500000"), BigDecimal("9.5"), 60)
        assertEquals(BigDecimal("10500.93"), emiStd.monthlyEmi)

        // Data conversion 1 B -> MB must be non-zero
        val mb = ToolsMath.convert(5, 0, 2, 1.0, ToolsMath.UNIT_FACTORS[7])
        val mbStr = NumberFormatter.formatDouble(mb, NumberFormatter.FORMAT_INDIAN, NumberFormatter.PRECISION_AUTO)
        assertTrue(mbStr != "0" && mbStr != "0.00")

        // Leap year diff
        val c1 = Calendar.getInstance().apply { clear(); set(2024, Calendar.FEBRUARY, 28) }
        val c2 = Calendar.getInstance().apply { clear(); set(2024, Calendar.MARCH, 1) }
        assertEquals(2L, ToolsMath.computeDateDiff(c1.timeInMillis, c2.timeInMillis).totalDays)
        assertNotNull(ToolsMath.computeDateDiff(c1.timeInMillis, c2.timeInMillis).weekdays)
    }
}
