package com.gmail.comosense.calculator.domain

import com.gmail.comosense.calculator.common.Constraints
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import kotlin.math.abs

internal class RationalLimitExceededException : ArithmeticException()

internal class Rational private constructor(
    private val numerator: BigInteger,
    private val denominator: BigInteger,
) {
    init {
        require(denominator.signum() > 0)
    }

    companion object {
        private const val MAX_DECIMAL_SCALE: Long = Constraints.MAX_DECIMAL_SCALE.toLong()
        private const val MAX_DECIMAL_BITS: Long = Constraints.MAX_DECIMAL_BITS.toLong()
        private const val MAX_RATIONAL_BITS: Long = Constraints.MAX_RATIONAL_BITS.toLong()
        private val BIG_INTEGER_NEGATIVE_ONE: BigInteger = BigInteger.ONE.negate()
        private val BIG_INTEGER_ZERO: BigInteger = BigInteger.ZERO
        private val BIG_INTEGER_ONE: BigInteger = BigInteger.ONE
        private val BIG_INTEGER_TWO: BigInteger = 2.toBigInteger()
        private val BIG_INTEGER_TEN: BigInteger = BigInteger.TEN

        val ZERO: Rational = Rational(
            numerator = BIG_INTEGER_ZERO,
            denominator = BIG_INTEGER_ONE,
        )
        val HALF: Rational = Rational(
            numerator = BIG_INTEGER_ONE,
            denominator = BIG_INTEGER_TWO,
        )
        val ONE: Rational = Rational(
            numerator = BIG_INTEGER_ONE,
            denominator = BIG_INTEGER_ONE,
        )

        fun BigInteger.toReciprocalRational(): Rational {
            val signum: Int = signum()
            require(signum != 0)

            return if (signum > 0) {
                createWithBitLimit(
                    numerator = BIG_INTEGER_ONE,
                    denominator = this,
                )
            } else {
                createWithBitLimit(
                    numerator = BIG_INTEGER_NEGATIVE_ONE,
                    denominator = negate(),
                )
            }
        }

        fun Int.toRational(): Rational =
            if (this == 0) {
                ZERO
            } else {
                toBigInteger().toRational()
            }

        fun BigDecimal.toRational(): Rational {
            if (signum() == 0) {
                return ZERO
            }

            val stripped: BigDecimal = stripTrailingZeros()
            val scale: Int = stripped.scale()
            require(scale != Int.MIN_VALUE)

            if (abs(scale.toLong()) > MAX_DECIMAL_SCALE) {
                throw RationalLimitExceededException()
            }

            return if (scale >= 0) {
                of(
                    numerator = stripped
                        .unscaledValue(),
                    denominator = BIG_INTEGER_TEN
                        .pow(scale),
                )
            } else {
                of(
                    numerator = stripped
                        .unscaledValue()
                        .multiply(BIG_INTEGER_TEN.pow(-scale)),
                    denominator = BIG_INTEGER_ONE,
                )
            }
        }

        private fun BigInteger.toRational(): Rational =
            if (signum() == 0) {
                ZERO
            } else {
                createWithBitLimit(
                    numerator = this,
                    denominator = BIG_INTEGER_ONE,
                )
            }

        private fun of(
            numerator: BigInteger,
            denominator: BigInteger = BIG_INTEGER_ONE,
        ): Rational {
            require(denominator.signum() != 0)

            if (numerator.signum() == 0) {
                return ZERO
            }

            if (denominator == BIG_INTEGER_ONE) {
                return createWithBitLimit(
                    numerator = numerator,
                    denominator = denominator,
                )
            }

            val gcd: BigInteger = numerator.gcd(denominator)

            var n: BigInteger = numerator.divide(gcd)
            var d: BigInteger = denominator.divide(gcd)

            if (d.signum() < 0) {
                n = n.negate()
                d = d.negate()
            }

            return createWithBitLimit(
                numerator = n,
                denominator = d,
            )
        }

        private fun createWithBitLimit(
            numerator: BigInteger,
            denominator: BigInteger,
        ): Rational {
            if (maxOf(numerator.bitLength(), denominator.bitLength()).toLong()
                > MAX_RATIONAL_BITS
            ) {
                throw RationalLimitExceededException()
            }

            return Rational(
                numerator = numerator,
                denominator = denominator,
            )
        }
    }

    override fun equals(
        other: Any?,
    ): Boolean =
        this === other || (
            other is Rational &&
                numerator == other.numerator &&
                denominator == other.denominator
            )

    override fun hashCode(): Int =
        31 * numerator.hashCode() + denominator.hashCode()

    operator fun plus(
        other: Rational,
    ): Rational {
        if (other.isZero()) {
            return this
        }

        if (isZero()) {
            return other
        }

        val gcd: BigInteger = denominator.gcd(other.denominator)
        val leftMultiplier: BigInteger = other.denominator.divide(gcd)
        val rightMultiplier: BigInteger = denominator.divide(gcd)

        return of(
            numerator = numerator
                .multiply(leftMultiplier)
                .add(other.numerator.multiply(rightMultiplier)),
            denominator = denominator
                .multiply(leftMultiplier),
        )
    }

    operator fun minus(
        other: Rational,
    ): Rational =
        plus(other.negate())

    operator fun times(
        other: Rational,
    ): Rational {
        if (other.isZero() || isZero()) {
            return ZERO
        }

        val gcd1: BigInteger = numerator.abs().gcd(other.denominator)
        val gcd2: BigInteger = other.numerator.abs().gcd(denominator)

        return of(
            numerator = numerator
                .divide(gcd1)
                .multiply(other.numerator.divide(gcd2)),
            denominator = denominator
                .divide(gcd2)
                .multiply(other.denominator.divide(gcd1)),
        )
    }

    operator fun div(
        other: Rational,
    ): Rational {
        require(!other.isZero())

        if (isZero()) {
            return ZERO
        }

        val gcd1: BigInteger = numerator.abs().gcd(other.numerator.abs())
        val gcd2: BigInteger = denominator.gcd(other.denominator)

        return of(
            numerator = numerator
                .divide(gcd1)
                .multiply(other.denominator.divide(gcd2)),
            denominator = denominator
                .divide(gcd2)
                .multiply(other.numerator.divide(gcd1)),
        )
    }

    operator fun compareTo(
        other: Rational,
    ): Int =
        numerator
            .multiply(other.denominator)
            .compareTo(other.numerator.multiply(denominator))

    fun abs(): Rational =
        if (signum() < 0) {
            negate()
        } else {
            this
        }

    fun modulo(
        other: Rational,
    ): Rational {
        require(!other.isZero())

        val result: Rational = remainder(other)

        return if (result.isZero() || result.signum() == other.signum()) {
            result
        } else {
            result + other
        }
    }

    suspend fun powOrNull(
        exponent: Int,
    ): Rational? {
        require(exponent != Int.MIN_VALUE)

        val estimatedBits: Long = maxOf(
            numerator.bitLength(),
            denominator.bitLength(),
        ).toLong() * abs(exponent.toLong())

        return if (estimatedBits > MAX_DECIMAL_BITS) {
            null
        } else {
            pow(exponent)
        }
    }

    fun negate(): Rational =
        if (isZero()) {
            this
        } else {
            Rational(
                numerator = numerator.negate(),
                denominator = denominator,
            )
        }

    fun signum(): Int =
        numerator.signum()

    fun isZero(): Boolean =
        numerator.signum() == 0

    fun toBigDecimal(
        mc: MathContext,
    ): BigDecimal {
        if (isZero()) {
            return BigDecimal.ZERO
        }

        if (isInteger()) {
            return numerator.toBigDecimal(
                mathContext = mc,
            )
        }

        return numerator.toBigDecimal()
            .divide(denominator.toBigDecimal(), mc)
    }

    fun toBigIntegerExactOrNull(): BigInteger? =
        if (isInteger()) {
            numerator
        } else {
            null
        }

    private fun isInteger(): Boolean =
        denominator == BIG_INTEGER_ONE

    private suspend fun pow(
        exponent: Int,
    ): Rational {
        require(exponent != Int.MIN_VALUE)

        if (exponent < 0) {
            require(!isZero())
        }

        if (exponent == 0) {
            return ONE
        }

        val n: Int = abs(exponent)

        val newNumerator: BigInteger =
            BigDecimalMath.pow(
                base = numerator,
                exponent = n,
            )

        val newDenominator: BigInteger =
            BigDecimalMath.pow(
                base = denominator,
                exponent = n,
            )

        return if (exponent > 0) {
            of(
                numerator = newNumerator,
                denominator = newDenominator,
            )
        } else {
            of(
                numerator = newDenominator,
                denominator = newNumerator,
            )
        }
    }

    private fun remainder(
        other: Rational,
    ): Rational {
        require(!other.isZero())

        val quotient: BigInteger = numerator
            .multiply(other.denominator)
            .divide(denominator.multiply(other.numerator))

        return minus(
            other.times(
                of(
                    numerator = quotient,
                    denominator = BIG_INTEGER_ONE,
                ),
            ),
        )
    }
}
