package com.gmail.comosense.calculator.domain

import com.gmail.comosense.calculator.common.Constraints
import com.gmail.comosense.calculator.domain.Rational.Companion.toRational
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import kotlin.math.abs

internal class DivisionByZeroException : ArithmeticException()
internal class CalculationLimitExceededException : ArithmeticException()

internal class UnifiedValue private constructor(
    private val exactValue: BigDecimal = BIG_DECIMAL_ZERO,
    private val approximateValue: Rational = RATIONAL_ZERO,
    private val piCoefficient: Rational = RATIONAL_ZERO,
) {
    companion object {
        private const val MAX_INTERMEDIATE_PRECISION: Int = Constraints.MAX_INTERMEDIATE_PRECISION
        private const val MAX_DECIMAL_SCALE: Long = Constraints.MAX_DECIMAL_SCALE.toLong()
        private const val EXTRA_PRECISION_FOR_WORKING: Int = 2
        private val BIG_DECIMAL_ZERO: BigDecimal = BigDecimal.ZERO
        private val BIG_DECIMAL_ONE: BigDecimal = BigDecimal.ONE
        private val RATIONAL_ZERO: Rational = Rational.ZERO
        private val RATIONAL_ONE: Rational = Rational.ONE

        val ZERO: UnifiedValue = UnifiedValue()
        val ONE: UnifiedValue = UnifiedValue(
            exactValue = BIG_DECIMAL_ONE,
        )

        fun fromExactValue(
            exactValue: BigDecimal,
        ): UnifiedValue =
            UnifiedValue(
                exactValue = exactValue,
            )

        fun fromExactValue(
            exactValue: BigInteger,
        ): UnifiedValue =
            UnifiedValue(
                exactValue = exactValue.toBigDecimal(),
            )

        fun fromApproximateValue(
            approximateValue: BigDecimal,
        ): UnifiedValue =
            withRational {
                UnifiedValue(
                    approximateValue = approximateValue.toRational(),
                )
            }

        fun fromApproximateValue(
            approximateValue: Rational,
        ): UnifiedValue =
            UnifiedValue(
                approximateValue = approximateValue,
            )

        fun fromPiCoefficient(
            piCoefficient: Rational,
        ): UnifiedValue =
            UnifiedValue(
                piCoefficient = piCoefficient,
            )

        fun pi(): UnifiedValue =
            fromPiCoefficient(
                piCoefficient = RATIONAL_ONE,
            )

        suspend fun e(
            mc: MathContext,
        ): UnifiedValue =
            fromApproximateValue(
                approximateValue = BigDecimalMath.e(
                    mc = mc,
                ),
            )

        internal inline fun <T> withRational(
            block: () -> T,
        ): T =
            try {
                block()
            } catch (_: RationalLimitExceededException) {
                throw CalculationLimitExceededException()
            }
    }

    fun add(
        other: UnifiedValue,
    ): UnifiedValue {
        if (other.isZero()) {
            return this
        }

        if (isZero()) {
            return other
        }

        return withRational {
            UnifiedValue(
                exactValue = exactValue.add(other.exactValue),
                approximateValue = approximateValue + other.approximateValue,
                piCoefficient = piCoefficient + other.piCoefficient,
            )
        }
    }

    fun subtract(
        other: UnifiedValue,
    ): UnifiedValue =
        add(other = other.negate())

    suspend fun multiply(
        other: UnifiedValue,
        mc: MathContext,
    ): UnifiedValue {
        if (other.isZero() || isZero()) {
            return ZERO
        }

        val newExactValue: BigDecimal =
            if (!hasExactValue() || !other.hasExactValue()) {
                BIG_DECIMAL_ZERO
            } else {
                if ((exactValue.precision() + other.exactValue.precision())
                    > MAX_INTERMEDIATE_PRECISION
                ) {
                    throw CalculationLimitExceededException()
                }

                val product: BigDecimal = exactValue
                    .multiply(other.exactValue)
                    .stripTrailingZeros()

                if (abs(product.scale().toLong()) > MAX_DECIMAL_SCALE) {
                    throw CalculationLimitExceededException()
                }

                product
            }

        return withRational {
            val piSquaredTerm: Rational =
                if (hasPiCoefficient() && other.hasPiCoefficient()) {
                    val workingMc: MathContext =
                        mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)
                    val pi: BigDecimal = BigDecimalMath.pi(workingMc)
                    val piSquared: Rational = pi.multiply(pi, mc).toRational()

                    piCoefficient * other.piCoefficient * piSquared
                } else {
                    RATIONAL_ZERO
                }
            val exactValueRational: Rational = exactValue.toRational()
            val otherExactValueRational: Rational = other.exactValue.toRational()
            val newApproximateValue: Rational = approximateValue * other.approximateValue +
                    exactValueRational * other.approximateValue +
                    approximateValue * otherExactValueRational +
                    piSquaredTerm

            val newPiCoefficient: Rational =
                (exactValueRational + approximateValue) * other.piCoefficient +
                        (otherExactValueRational + other.approximateValue) * piCoefficient

            UnifiedValue(
                exactValue = newExactValue,
                approximateValue = newApproximateValue,
                piCoefficient = newPiCoefficient,
            )
        }
    }

    suspend fun divide(
        other: UnifiedValue,
        mc: MathContext,
    ): UnifiedValue {
        if (other.isZero()) {
            throw DivisionByZeroException()
        }

        if (isZero()) {
            return ZERO
        }

        return withRational {
            val denominator: Rational? = other.toRationalOrNull()

            if (denominator != null) {
                UnifiedValue(
                    approximateValue = (exactValue.toRational() + approximateValue) / denominator,
                    piCoefficient = piCoefficient / denominator,
                )
            } else {
                val workingMc: MathContext = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)

                UnifiedValue(
                    approximateValue = toBigDecimal(workingMc)
                        .divide(other.toBigDecimal(workingMc), mc)
                        .toRational(),
                )
            }
        }
    }

    fun negate(): UnifiedValue =
        UnifiedValue(
            exactValue = exactValue.negate(),
            approximateValue = approximateValue.negate(),
            piCoefficient = piCoefficient.negate(),
        )

    suspend fun signum(
        mc: MathContext,
    ): Int =
        toRationalOrNull()
            ?.signum()
            ?: toBigDecimal(mc).signum()

    fun isZero(): Boolean {
        if (hasPiCoefficient()) {
            return false
        }

        if (!hasExactValue() && !hasApproximateValue()) {
            return true
        }

        if (!hasExactValue() || !hasApproximateValue()) {
            return false
        }

        return rationalTerm().isZero()
    }

    suspend fun toBigDecimal(
        mc: MathContext,
    ): BigDecimal {
        if (!hasApproximateValue() && !hasPiCoefficient()) {
            return exactValue
        }

        if (!hasPiCoefficient()) {
            if (!hasExactValue()) {
                return approximateValue.toBigDecimal(mc)
            }

            val rationalTerm: Rational = rationalTerm()
            if (rationalTerm.isZero()) {
                return BIG_DECIMAL_ZERO
            }

            val exactValueRational: Rational = withRational { exactValue.toRational() }
            val approximateValueAbs: Rational = approximateValue.abs()
            if (exactValueRational.abs() <= approximateValueAbs ||
                rationalTerm.abs() < approximateValueAbs
            ) {
                return rationalTerm.toBigDecimal(mc)
            }

            val roundedApproximateValue: BigDecimal = approximateValue.toBigDecimal(mc)
            if (exactValue.scale() > roundedApproximateValue.scale()) {
                return exactValue
                    .add(
                        approximateValue.toBigDecimal(
                            mc.withExtraPrecision(
                                EXTRA_PRECISION_FOR_WORKING
                            )
                        )
                    )
                    .setScale(roundedApproximateValue.scale(), mc.roundingMode)
            }

            return exactValue.add(roundedApproximateValue)
        }

        val workingMc: MathContext = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)
        val piTerm: BigDecimal = piTerm(workingMc)

        if (hasExactValue() && hasApproximateValue()) {
            val rationalTerm: Rational = rationalTerm()
            if (rationalTerm.isZero() ||
                rationalTerm.abs() < approximateValue.abs()
            ) {
                return rationalTerm.toBigDecimal(workingMc)
                    .add(piTerm)
                    .round(mc)
            }
        }

        val approximatePlusPiTerm: BigDecimal = approximateValue.toBigDecimal(workingMc)
            .add(piTerm)

        if (!hasExactValue()) {
            return approximatePlusPiTerm.round(mc)
        }

        if (approximatePlusPiTerm.signum() == 0) {
            return exactValue
        }

        val total: BigDecimal = exactValue.add(approximatePlusPiTerm)
        val approximatePlusPiTermAbs: BigDecimal = approximatePlusPiTerm.abs()
        if (exactValue.abs() <= approximatePlusPiTermAbs ||
            (exactValue.signum() != approximatePlusPiTerm.signum() &&
                    total.abs() < approximatePlusPiTermAbs)
        ) {
            return total.round(mc)
        }

        val roundedApproximatePlusPiTerm: BigDecimal = approximatePlusPiTerm.round(mc)
        if (exactValue.scale() > roundedApproximatePlusPiTerm.scale()) {
            return total.setScale(roundedApproximatePlusPiTerm.scale(), mc.roundingMode)
        }

        return exactValue.add(roundedApproximatePlusPiTerm)
    }

    fun toBigIntegerExactOrNull(): BigInteger? =
        toRationalOrNull()?.toBigIntegerExactOrNull()

    fun toRationalOrNull(): Rational? =
        if (!hasPiCoefficient()) {
            rationalTerm()
        } else {
            null
        }

    fun toPiMultipleOrNull(): Rational? {
        if (!hasPiCoefficient()) {
            return null
        }

        if (!hasExactValue() && !hasApproximateValue()) {
            return piCoefficient
        }

        if (!hasExactValue() || !hasApproximateValue()) {
            return null
        }

        return if (rationalTerm().isZero()) {
            piCoefficient
        } else {
            null
        }
    }

    private fun hasExactValue(): Boolean =
        exactValue.signum() != 0

    private fun hasApproximateValue(): Boolean =
        !approximateValue.isZero()

    private fun hasPiCoefficient(): Boolean =
        !piCoefficient.isZero()

    private fun rationalTerm(): Rational =
        withRational {
            exactValue.toRational() + approximateValue
        }

    private suspend fun piTerm(
        mc: MathContext,
    ): BigDecimal =
        piCoefficient.toBigDecimal(mc)
            .multiply(BigDecimalMath.pi(mc), mc)
}
