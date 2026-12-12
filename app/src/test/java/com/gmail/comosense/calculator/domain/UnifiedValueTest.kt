package com.gmail.comosense.calculator.domain

import com.gmail.comosense.calculator.domain.Rational.Companion.toRational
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
        }

    @Test
    fun toBigDecimal_withoutPi_absorbsTinyExactValueIntoApproximateRounding() =
        runTest {
            val oneThird: UnifiedValue = UnifiedValue.fromApproximateValue(
                approximateValue = 1.toRational() / 3.toRational(),
            )

            val tinyAdded: UnifiedValue = oneThird.add(
                UnifiedValue.fromExactValue(
                    exactValue = ("0." + "0".repeat(19) + "1").toBigDecimal(),
                ),
            )
            assertBigDecimalEquals(
                expected = "0." + "3".repeat(8),
                actual = tinyAdded.toBigDecimal(mc8),
            )

            val significantAdded: UnifiedValue = oneThird.add(
                UnifiedValue.fromExactValue(
                    exactValue = ("0." + "0".repeat(7) + "1").toBigDecimal(),
                ),
            )
            assertBigDecimalEquals(
                expected = "0." + "3".repeat(7) + "4",
                actual = significantAdded.toBigDecimal(mc8),
            )

            val largeApprox: UnifiedValue = UnifiedValue.fromApproximateValue(
                approximateValue = 100000000.toRational() / 3.toRational(),
            )
            val plusOne: UnifiedValue = largeApprox.add(UnifiedValue.ONE)
            assertBigDecimalEquals(
                expected = "33333334",
                actual = plusOne.toBigDecimal(mc8),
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
