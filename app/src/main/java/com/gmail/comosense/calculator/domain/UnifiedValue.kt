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
        private const val MAX_INTERMEDIATE_PRECISION: Int =
            Constraints.MAX_INTERMEDIATE_PRECISION
        private const val MAX_DECIMAL_SCALE: Long =
            Constraints.MAX_DECIMAL_SCALE.toLong()
        private const val EXTRA_PRECISION_FOR_WORKING: Int =
            Constraints.EXTRA_PRECISION_FOR_WORKING
        private val BIG_DECIMAL_ZERO: BigDecimal = BigDecimal.ZERO
        private val BIG_DECIMAL_ONE: BigDecimal = BigDecimal.ONE
        private val RATIONAL_ZERO: Rational = Rational.ZERO
        private val RATIONAL_HALF: Rational = Rational.HALF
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
        if (other.isExactZero()) {
            return this
        }

        if (isExactZero()) {
            return other
        }

        return UnifiedValue(
            exactValue = exactValue.add(other.exactValue),
            approximateValue = withRational { approximateValue + other.approximateValue },
            piCoefficient = withRational { piCoefficient + other.piCoefficient },
        )
    }

    fun subtract(
        other: UnifiedValue,
    ): UnifiedValue =
        add(other = other.negate())

    suspend fun multiply(
        other: UnifiedValue,
        mc: MathContext,
    ): UnifiedValue {
        if (other.isExactZero() || isExactZero()) {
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

        if ((!hasApproximateValue() && !hasPiCoefficient()) &&
            (!other.hasApproximateValue() && !other.hasPiCoefficient())
        ) {
            return UnifiedValue(
                exactValue = newExactValue,
            )
        }

        val piSquared: BigDecimal? =
            if (hasPiCoefficient() && other.hasPiCoefficient()) {
                val workingMc: MathContext = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)
                val pi: BigDecimal = BigDecimalMath.pi(workingMc)

                pi.multiply(pi, mc)
            } else {
                null
            }

        return withRational {
            val piSquaredTerm: Rational = if (piSquared != null) {
                piCoefficient * other.piCoefficient * piSquared.toRational()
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
        if (other.isExactZero()) {
            throw DivisionByZeroException()
        }

        if (isExactZero()) {
            return ZERO
        }

        other.toRationalOrNull()?.let { denominator ->
            return withRational {
                UnifiedValue(
                    approximateValue = (exactValue.toRational() + approximateValue) / denominator,
                    piCoefficient = piCoefficient / denominator,
                )
            }
        }

        val workingMc: MathContext = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)
        val divisor: BigDecimal = other.toBigDecimal(workingMc)

        if (divisor.signum() == 0) {
            throw DivisionByZeroException()
        }

        return fromApproximateValue(
            approximateValue = toBigDecimal(workingMc).divide(divisor, mc),
        )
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

    fun isExactZero(): Boolean {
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
            return toBigDecimalWithoutPiTerm(mc)
        }

        return toBigDecimalWithPiTerm(mc)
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

    private fun toBigDecimalWithoutPiTerm(
        mc: MathContext,
    ): BigDecimal {
        if (!hasExactValue()) {
            return approximateValue.toBigDecimal(mc)
        }

        val exactValueRational: Rational = withRational { exactValue.toRational() }
        val rationalTerm: Rational = withRational { exactValueRational + approximateValue }
        if (rationalTerm.isZero()) {
            return BIG_DECIMAL_ZERO
        }

        val approximateValueAbs: Rational = approximateValue.abs()
        if (exactValueRational.abs() <= approximateValueAbs ||
            rationalTerm.abs() < approximateValueAbs
        ) {
            return rationalTerm.toBigDecimal(mc)
        }

        val roundedApproximateValue: BigDecimal = approximateValue.toBigDecimal(mc)
        if (exactValue.scale() > roundedApproximateValue.scale()) {
            val workingApproximateValue: BigDecimal = approximateValue.toBigDecimal(
                mc = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING),
            )
            val isApproximateValueRounded: Boolean =
                roundedApproximateValue.precision() >= mc.precision ||
                    workingApproximateValue.compareTo(roundedApproximateValue) != 0

            if (isApproximateValueRounded) {
                return exactValue
                    .add(workingApproximateValue)
                    .setScale(roundedApproximateValue.scale(), mc.roundingMode)
            }
        }

        return exactValue.add(roundedApproximateValue)
    }

    private suspend fun toBigDecimalWithPiTerm(
        mc: MathContext,
    ): BigDecimal {
        val workingMc: MathContext = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)
        val piTerm: BigDecimal = piTerm(workingMc)

        if (hasExactValue() && hasApproximateValue()) {
            val rationalTerm: Rational = rationalTerm()
            if (rationalTerm.isZero() ||
                withRational { rationalTerm.abs() < approximateValue.abs() * RATIONAL_HALF }
            ) {
                return rationalTerm.toBigDecimal(workingMc)
                    .add(piTerm)
                    .round(mc)
            }
        }

        val termsWithoutExactValue: BigDecimal =
            approximateValue.toBigDecimal(workingMc)
                .add(piTerm)

        if (!hasExactValue()) {
            return termsWithoutExactValue.round(mc)
        }

        if (termsWithoutExactValue.signum() == 0) {
            return exactValue
        }

        val total: BigDecimal = exactValue.add(termsWithoutExactValue)
        val termsWithoutExactValueAbs: BigDecimal = termsWithoutExactValue.abs()
        if (exactValue.abs() <= termsWithoutExactValueAbs || (
                exactValue.signum() != termsWithoutExactValue.signum() &&
                    total.abs() < termsWithoutExactValueAbs
                )
        ) {
            return total.round(mc)
        }

        val roundedTermsWithoutExactValue: BigDecimal = termsWithoutExactValue.round(mc)
        if (exactValue.scale() > roundedTermsWithoutExactValue.scale()) {
            return total.setScale(roundedTermsWithoutExactValue.scale(), mc.roundingMode)
        }

        return exactValue.add(roundedTermsWithoutExactValue)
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
