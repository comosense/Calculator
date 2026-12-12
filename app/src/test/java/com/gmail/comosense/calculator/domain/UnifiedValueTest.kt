package com.gmail.comosense.calculator.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class UnifiedValueTest {
    private val mc8: MathContext = MathContext(8, RoundingMode.HALF_UP)

    @Test
    fun toBigDecimal_exactOnly_isNOtRoundedByMathContext() =
        runTest {
            val exactValue = "12345678901234567890.0001"
            val value: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = exactValue.toBigDecimal(),
            )

            assertBigDecimalEquals(
                expected = exactValue,
                actual = value.toBigDecimal(mc8),
            )
            assertBigDecimalEquals(
                expected = "1",
                actual = "1".toBigDecimal(mc8),
            )
        }

    private fun assertBigDecimalEquals(
        expected: String,
        actual: BigDecimal,
    ) {
        val normalized: String = if (actual.signum() == 0) {
            "0"
        } else {
            actual.stripTrailingZeros().toPlainString()
        }
        assertEquals(expected, normalized)
    }
}
