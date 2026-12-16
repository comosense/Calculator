package com.gmail.comosense.calculator.domain

import com.gmail.comosense.calculator.common.Constraints
import com.gmail.comosense.calculator.domain.Rational.Companion.toRational
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnifiedValueTest {
    private val mc8: MathContext = MathContext(8, RoundingMode.HALF_UP)

    @Test
    fun toBigDecimal_exactOnly_isNotRoundedByMathContext() =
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
                approximateValue = ("1" + "0".repeat(8)).toBigDecimal().toRational() /
                    3.toRational(),
            )
            val plusOne: UnifiedValue = largeApprox.add(UnifiedValue.ONE)
            assertBigDecimalEquals(
                expected = "3".repeat(7) + "4",
                actual = plusOne.toBigDecimal(mc8),
            )
        }

    @Test
    fun toBigDecimal_withoutPi_preservesPrecisionWhenLargeTermsCancel() =
        runTest {
            val exactBig: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = ("1" + "0".repeat(20)).toBigDecimal(),
            )
            val approxNegBig: UnifiedValue = UnifiedValue.fromApproximateValue(
                approximateValue = ("-1" + "0".repeat(20)).toBigDecimal().toRational(),
            )
            assertBigDecimalEquals(
                expected = "0",
                actual = exactBig.add(approxNegBig).toBigDecimal(mc8),
            )

            val exactWithHalf: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = ("1" + "0".repeat(8) + ".5").toBigDecimal(),
            )
            val approxAlmostNeg1e8: UnifiedValue = UnifiedValue.fromApproximateValue(
                approximateValue = ("-2" + "9".repeat(8)).toBigDecimal().toRational() /
                    3.toRational(),
            )
            assertBigDecimalEquals(
                expected = "0.8" + "3".repeat(7),
                actual = exactWithHalf.add(approxAlmostNeg1e8).toBigDecimal(mc8),
            )
        }

    @Test
    fun toBigDecimal_withoutPi_handlesScaleMismatchWithoutDoubleRounding() =
        runTest {
            val tenThirds: UnifiedValue = UnifiedValue.fromApproximateValue(
                approximateValue = 10.toRational() / 3.toRational(),
            )
            val roundingUpCase: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = ("100." + "0".repeat(7) + "3").toBigDecimal(),
            ).add(tenThirds)
            assertBigDecimalEquals(
                expected = "103." + "3".repeat(6) + "4",
                actual = roundingUpCase.toBigDecimal(mc8),
            )

            val noiseCutCase: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = ("100." + "0".repeat(7) + "1").toBigDecimal(),
            ).add(tenThirds)
            assertBigDecimalEquals(
                expected = "103." + "3".repeat(6) + "3",
                actual = noiseCutCase.toBigDecimal(mc8),
            )

            val oneThird: UnifiedValue = UnifiedValue.fromApproximateValue(
                approximateValue = 1.toRational() / 3.toRational(),
            )
            val largeExactPlusThird: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = ("1" + "0".repeat(8)).toBigDecimal(),
            ).add(oneThird)
            assertBigDecimalEquals(
                expected = "1" + "0".repeat(8) + "." + "3".repeat(8),
                actual = largeExactPlusThird.toBigDecimal(mc8),
            )
        }

    @Test
    fun toBigDecimal_withoutPi_doesNotRoundExactScaleWhenApproximateIsExact() =
        runTest {
            val half: UnifiedValue = UnifiedValue.fromApproximateValue(
                approximateValue = 1.toRational() / 2.toRational(),
            )
            val exactOnePointTwoFive: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = "1.25".toBigDecimal(),
            )
            assertBigDecimalEquals(
                expected = "1.75",
                actual = exactOnePointTwoFive.add(half).toBigDecimal(mc8),
            )

            val four: UnifiedValue = UnifiedValue.fromApproximateValue(
                approximateValue = 4.toRational(),
            )
            val exactTenPointSevenFive: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = "10.75".toBigDecimal(),
            )
            assertBigDecimalEquals(
                expected = "14.75",
                actual = exactTenPointSevenFive.add(four).toBigDecimal(mc8),
            )

            val exactLargeScale: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = "100.00000001".toBigDecimal(),
            )
            assertBigDecimalEquals(
                expected = "100.50000001",
                actual = exactLargeScale.add(half).toBigDecimal(mc8),
            )
        }

    @Test
    fun toBigDecimal_withPi_preservesPiWhenRationalTermsCancel() =
        runTest {
            val pi: UnifiedValue = UnifiedValue.pi()
            val big: BigDecimal = ("1" + "0".repeat(50)).toBigDecimal()

            val exactBig: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = big,
            )
            val approxNegBig: UnifiedValue = UnifiedValue.fromApproximateValue(
                approximateValue = big.negate().toRational(),
            )
            assertBigDecimalEquals(
                expected = "3.1415927",
                actual = exactBig.add(approxNegBig).add(pi).toBigDecimal(mc8),
            )

            val exactPlusHalf: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = big.add("0.5".toBigDecimal()),
            )
            val approxAlmostNegBig: UnifiedValue = UnifiedValue.fromApproximateValue(
                approximateValue = (big.negate().toRational()) + (1.toRational() / 3.toRational()),
            )
            assertBigDecimalEquals(
                expected = "3.974926",
                actual = exactPlusHalf.add(approxAlmostNegBig).add(pi).toBigDecimal(mc8),
            )
        }

    @Test
    fun toBigDecimal_withPi_handlesTinyExactOppositeSignAndFallback() =
        runTest {
            val pi: UnifiedValue = UnifiedValue.pi()

            val piPlusTiny: UnifiedValue = pi.add(
                UnifiedValue.fromExactValue(
                    exactValue = ("0." + "0".repeat(19) + "1").toBigDecimal(),
                ),
            )
            assertBigDecimalEquals(
                expected = "3.1415927",
                actual = piPlusTiny.toBigDecimal(mc8),
            )

            val piPlusSignificant: UnifiedValue = pi.add(
                UnifiedValue.fromExactValue(
                    exactValue = ("0." + "0".repeat(6) + "1").toBigDecimal(),
                ),
            )
            assertBigDecimalEquals(
                expected = "3.1415928",
                actual = piPlusSignificant.toBigDecimal(mc8),
            )

            val tenMinusThreePi: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = BigDecimal.TEN,
            ).add(UnifiedValue.fromPiCoefficient((-3).toRational()))
            assertBigDecimalEquals(
                expected = "0.57522204",
                actual = tenMinusThreePi.toBigDecimal(mc8),
            )

            val tinyStr: String = ("0." + "0".repeat(9) + "1")
            val tiny: BigDecimal = tinyStr.toBigDecimal()
            val cancelledPiToExact: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = tiny,
            ).add(
                UnifiedValue.fromApproximateValue(
                    approximateValue = "-3.141592654".toBigDecimal().toRational(),
                ),
            ).add(pi)
            assertBigDecimalEquals(
                expected = tinyStr,
                actual = cancelledPiToExact.toBigDecimal(mc8),
            )

            val tinyNegStr = "-$tinyStr"
            val tinyNeg: BigDecimal = tinyNegStr.toBigDecimal()
            val cancelledPiToExactNeg: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = tinyNeg,
            ).add(
                UnifiedValue.fromApproximateValue(
                    approximateValue = "-3.141592654".toBigDecimal().toRational(),
                ),
            ).add(pi)
            assertBigDecimalEquals(
                expected = tinyNegStr,
                actual = cancelledPiToExactNeg.toBigDecimal(mc8),
            )
        }

    @Test
    fun toBigDecimal_withPi_handlesScaleMismatchWithoutDoubleRounding() =
        runTest {
            val tenPi: UnifiedValue = UnifiedValue.fromPiCoefficient(
                piCoefficient = 10.toRational(),
            )

            val roundingDownCase: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = ("99." + "9".repeat(6) + "8").toBigDecimal(),
            ).add(tenPi)
            assertBigDecimalEquals(
                expected = "131.415926",
                actual = roundingDownCase.toBigDecimal(mc8),
            )

            val noiseCutCase: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = ("100." + "0".repeat(6) + "1").toBigDecimal(),
            ).add(tenPi)
            assertBigDecimalEquals(
                expected = "131.415927",
                actual = noiseCutCase.toBigDecimal(mc8),
            )

            val largeExactPlusPi: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = ("1" + "0".repeat(8)).toBigDecimal(),
            ).add(UnifiedValue.pi())
            assertBigDecimalEquals(
                expected = "1" + "0".repeat(7) + "3.1415927",
                actual = largeExactPlusPi.toBigDecimal(mc8),
            )
        }

    @Test
    fun multiply_exactOnly_preservesFullExactPrecision() =
        runTest {
            val left: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = ("123456789." + "0".repeat(7) + "1").toBigDecimal(),
            )
            val right: UnifiedValue = UnifiedValue.fromExactValue(
                exactValue = "2".toBigDecimal(),
            )

            assertBigDecimalEquals(
                expected = "246913578." + "0".repeat(7) + "2",
                actual = left.multiply(right, mc8).toBigDecimal(mc8),
            )
        }

    @Test
    fun multiply_withPi_computesPiSquaredAndCrossTerms() =
        runTest {
            val pi: UnifiedValue = UnifiedValue.pi()
            assertBigDecimalEquals(
                expected = "9.8696044",
                actual = pi.multiply(pi, mc8).toBigDecimal(mc8),
            )

            val left: UnifiedValue = UnifiedValue.fromExactValue(BigDecimal.ONE)
                .add(UnifiedValue.fromPiCoefficient(2.toRational()))
            val right: UnifiedValue = UnifiedValue.fromExactValue(3.toBigDecimal())
                .add(UnifiedValue.fromPiCoefficient(4.toRational()))
            assertBigDecimalEquals(
                expected = "113.37276",
                actual = left.multiply(right, mc8).toBigDecimal(mc8),
            )
        }

    @Test
    fun multiply_exceedsIntermediatePrecisionOrScale_throwsException() =
        runTest {
            val tooManyDigits: UnifiedValue = UnifiedValue.fromExactValue(
                ("1".repeat(Constraints.MAX_INTERMEDIATE_PRECISION / 2 + 1)).toBigDecimal(),
            )
            var threwPrecisionLimit = false
            try {
                tooManyDigits.multiply(tooManyDigits, mc8)
            } catch (_: CalculationLimitExceededException) {
                threwPrecisionLimit = true
            }
            assertTrue(threwPrecisionLimit)

            val tooSmallScale: UnifiedValue = UnifiedValue.fromExactValue(
                ("0." + "0".repeat(Constraints.MAX_DECIMAL_SCALE / 2) + "1").toBigDecimal(),
            )
            var threwScaleLimit = false
            try {
                tooSmallScale.multiply(tooSmallScale, mc8)
            } catch (_: CalculationLimitExceededException) {
                threwScaleLimit = true
            }
            assertTrue(threwScaleLimit)
        }

    @Test
    fun divide_handlesRationalPiAndDivisionByZero() =
        runTest {
            val pi: UnifiedValue = UnifiedValue.pi()

            assertBigDecimalEquals(
                expected = "0",
                actual = UnifiedValue.ZERO
                    .divide(pi, mc8)
                    .toBigDecimal(mc8),
            )
            assertBigDecimalEquals(
                expected = "2",
                actual = UnifiedValue.fromPiCoefficient(2.toRational())
                    .divide(pi, mc8)
                    .toBigDecimal(mc8),
            )

            assertEquals(
                Rational.HALF,
                pi.divide(UnifiedValue.fromExactValue(2.toBigDecimal()), mc8).toPiMultipleOrNull(),
            )

            var threwOnZero = false
            try {
                UnifiedValue.ONE.divide(UnifiedValue.ZERO, mc8)
            } catch (_: DivisionByZeroException) {
                threwOnZero = true
            }
            assertTrue(threwOnZero)

            val cancelledToZero: UnifiedValue = UnifiedValue.ONE.add(
                UnifiedValue.fromApproximateValue((-1).toRational()),
            )
            var threwOnCancelledZero = false
            try {
                UnifiedValue.ONE.divide(cancelledToZero, mc8)
            } catch (_: DivisionByZeroException) {
                threwOnCancelledZero = true
            }
            assertTrue(threwOnCancelledZero)
        }

    @Test
    fun queryMethods_detectZeroRationalAndPiMultipleCorrectly() =
        runTest {
            val cancelledRational: UnifiedValue = UnifiedValue.fromExactValue(5.toBigDecimal())
                .add(UnifiedValue.fromApproximateValue((-5).toRational()))

            assertTrue(UnifiedValue.ZERO.isExactZero())
            assertTrue(cancelledRational.isExactZero())
            assertEquals(Rational.ZERO, cancelledRational.toRationalOrNull())
            assertEquals(BigInteger.ZERO, cancelledRational.toBigIntegerExactOrNull())
            assertNull(cancelledRational.toPiMultipleOrNull())

            val cancelledPlusTwoPi: UnifiedValue = cancelledRational
                .add(UnifiedValue.fromPiCoefficient(2.toRational()))

            assertFalse(cancelledPlusTwoPi.isExactZero())
            assertNull(cancelledPlusTwoPi.toRationalOrNull())
            assertNull(cancelledPlusTwoPi.toBigIntegerExactOrNull())
            assertEquals(2.toRational(), cancelledPlusTwoPi.toPiMultipleOrNull())

            val exactPlusPi: UnifiedValue = UnifiedValue.ONE.add(UnifiedValue.pi())
            assertNull(exactPlusPi.toPiMultipleOrNull())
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
