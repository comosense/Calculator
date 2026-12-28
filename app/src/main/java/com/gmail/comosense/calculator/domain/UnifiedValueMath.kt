package com.gmail.comosense.calculator.domain

import com.gmail.comosense.calculator.common.Constraints
import com.gmail.comosense.calculator.domain.Rational.Companion.toRational
import com.gmail.comosense.calculator.domain.Rational.Companion.toReciprocalRational
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import kotlin.math.abs

internal class FactorialInvalidArgumentException : ArithmeticException()

internal class FactorialArgumentTooLargeException : IllegalArgumentException()

internal class PowInvalidArgumentException : ArithmeticException()

internal class PowExponentTooLargeException : IllegalArgumentException()

internal class ExpArgumentTooLargeException : IllegalArgumentException()

internal class TanInvalidArgumentException : ArithmeticException()

internal class TrigonometricArgumentTooLargeException : IllegalArgumentException()

private const val EXTRA_PRECISION_FOR_WORKING: Int =
    Constraints.EXTRA_PRECISION_FOR_WORKING
private const val MAX_DECIMAL_SCALE: Long =
    Constraints.MAX_DECIMAL_SCALE.toLong()
private const val MAX_DECIMAL_BITS: Long =
    Constraints.MAX_DECIMAL_BITS.toLong()
private val MAX_FACTORIAL_ARGUMENT_BIG_INTEGER: BigInteger =
    Constraints.MAX_FACTORIAL_ARGUMENT.toBigInteger()
private val MAX_INTEGER_EXPONENT_BIG_INTEGER: BigInteger =
    Constraints.MAX_INTEGER_EXPONENT.toBigInteger()
private val MAX_NON_INTEGER_EXPONENT: BigDecimal =
    Constraints.MAX_NON_INTEGER_EXPONENT.toBigDecimal()
private val MAX_EXPONENTIAL_ARGUMENT: BigDecimal =
    Constraints.MAX_EXPONENTIAL_ARGUMENT.toBigDecimal()
private val MAX_TRIGONOMETRIC_ARGUMENT: BigDecimal =
    Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toBigDecimal()
private val NEGATIVE_ONE: UnifiedValue = UnifiedValue.ONE.negate()
private val ZERO: UnifiedValue = UnifiedValue.ZERO
private val ONE: UnifiedValue = UnifiedValue.ONE
private val BIG_DECIMAL_NEGATIVE_ONE: BigDecimal = BigDecimal.ONE.negate()
private val BIG_DECIMAL_ZERO: BigDecimal = BigDecimal.ZERO
private val BIG_DECIMAL_ONE: BigDecimal = BigDecimal.ONE
private val BIG_DECIMAL_ONE_HUNDRED_EIGHTY: BigDecimal = 180.toBigDecimal()
private val BIG_DECIMAL_THREE_HUNDRED_SIXTY: BigDecimal = 360.toBigDecimal()
private val RATIONAL_NEGATIVE_HALF: Rational = Rational.HALF.negate()
private val RATIONAL_ZERO: Rational = Rational.ZERO
private val RATIONAL_HALF: Rational = Rational.HALF
private val RATIONAL_ONE: Rational = Rational.ONE
private val RATIONAL_THREE_HALVES: Rational = Rational.ONE + Rational.HALF
private val RATIONAL_TWO: Rational = 2.toRational()
private val RATIONAL_ONE_HUNDRED_EIGHTY: Rational = 180.toRational()
private val SIN_SPECIAL_ANGLES: Map<Rational, UnifiedValue> = mapOf(
    RATIONAL_ZERO to ZERO,
    RATIONAL_ONE to ZERO,
    RATIONAL_HALF to ONE,
    RATIONAL_THREE_HALVES to NEGATIVE_ONE,
)
private val COS_SPECIAL_ANGLES: Map<Rational, UnifiedValue> = mapOf(
    RATIONAL_HALF to ZERO,
    RATIONAL_THREE_HALVES to ZERO,
    RATIONAL_ZERO to ONE,
    RATIONAL_ONE to NEGATIVE_ONE,
)
private val ARCSIN_SPECIAL_VALUES: List<Pair<BigDecimal, Rational>> = listOf(
    BIG_DECIMAL_ZERO to RATIONAL_ZERO,
    BIG_DECIMAL_ONE to RATIONAL_HALF,
    BIG_DECIMAL_NEGATIVE_ONE to RATIONAL_NEGATIVE_HALF,
)
private val ARCCOS_SPECIAL_VALUES: List<Pair<BigDecimal, Rational>> = listOf(
    BIG_DECIMAL_ZERO to RATIONAL_HALF,
    BIG_DECIMAL_ONE to RATIONAL_ZERO,
    BIG_DECIMAL_NEGATIVE_ONE to RATIONAL_ONE,
)
private val ARCTAN_SPECIAL_VALUES: List<Pair<BigDecimal, Rational>> = listOf(
    BIG_DECIMAL_ZERO to RATIONAL_ZERO,
)

internal suspend fun UnifiedValue.factorial(): UnifiedValue =
    UnifiedValue.fromExactValue(
        exactValue = BigDecimalMath.factorial(
            value = toFactorialArgument(),
        ),
    )

internal suspend fun UnifiedValue.pow(
    exponent: UnifiedValue,
    mc: MathContext,
): UnifiedValue {
    val workingMc: MathContext = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)
    val baseSignum: Int = signum(workingMc)
    val exponentSignum: Int = exponent.signum(workingMc)

    if (baseSignum == 0) {
        if (exponentSignum > 0) {
            return ZERO
        }
        throw PowInvalidArgumentException()
    }

    if (exponentSignum == 0) {
        return ONE
    }

    return exponent.toIntegerExponentOrNull()?.let { integerExponent ->
        powIntegerExponent(
            exponent = integerExponent,
            mc = mc,
        )
    } ?: powNonIntegerValueExponent(
        exponent = exponent,
        mc = mc,
    )
}

internal suspend fun UnifiedValue.sqrt(
    mc: MathContext,
): UnifiedValue =
    UnifiedValue.fromApproximateValue(
        approximateValue = BigDecimalMath.sqrt(
            value = toBigDecimal(
                mc = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING),
            ),
            mc = mc,
        ),
    )

internal suspend fun UnifiedValue.exp(
    mc: MathContext,
): UnifiedValue {
    val value: BigDecimal = toBigDecimal(
        mc = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING),
    )

    if (value.abs() > MAX_EXPONENTIAL_ARGUMENT) {
        throw ExpArgumentTooLargeException()
    }

    return UnifiedValue.fromApproximateValue(
        approximateValue = BigDecimalMath.exp(
            value = value,
            mc = mc,
        ),
    )
}

internal suspend fun UnifiedValue.ln(
    mc: MathContext,
): UnifiedValue =
    UnifiedValue.fromApproximateValue(
        approximateValue = BigDecimalMath.ln(
            value = toBigDecimal(
                mc = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING),
            ),
            mc = mc,
        ),
    )

internal suspend fun UnifiedValue.log(
    mc: MathContext,
): UnifiedValue =
    UnifiedValue.fromApproximateValue(
        approximateValue = BigDecimalMath.log(
            value = toBigDecimal(
                mc = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING),
            ),
            mc = mc,
        ),
    )

internal suspend fun UnifiedValue.sin(
    angleUnit: AngleUnit,
    mc: MathContext,
): UnifiedValue =
    trigonometricFunction(
        angleUnit = angleUnit,
        mc = mc,
        specialAngles = SIN_SPECIAL_ANGLES,
        calculate = BigDecimalMath::sin,
    )

internal suspend fun UnifiedValue.cos(
    angleUnit: AngleUnit,
    mc: MathContext,
): UnifiedValue =
    trigonometricFunction(
        angleUnit = angleUnit,
        mc = mc,
        specialAngles = COS_SPECIAL_ANGLES,
        calculate = BigDecimalMath::cos,
    )

private suspend fun UnifiedValue.trigonometricFunction(
    angleUnit: AngleUnit,
    mc: MathContext,
    specialAngles: Map<Rational, UnifiedValue>,
    calculate: suspend (BigDecimal, MathContext) -> BigDecimal,
): UnifiedValue {
    val normalizedPiMultiple: Rational? = toNormalizedPiMultipleOrNull(angleUnit)

    if (normalizedPiMultiple != null) {
        specialAngles[normalizedPiMultiple]?.let { value ->
            return value
        }

        val signedPiMultiple: Rational = UnifiedValue.withRational {
            if (normalizedPiMultiple > RATIONAL_ONE) {
                normalizedPiMultiple - RATIONAL_TWO
            } else {
                normalizedPiMultiple
            }
        }
        val workingMc: MathContext = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)
        val normalizedRadians: BigDecimal = signedPiMultiple
            .toBigDecimal(workingMc)
            .multiply(BigDecimalMath.pi(workingMc), workingMc)

        return UnifiedValue.fromApproximateValue(
            approximateValue = calculate(normalizedRadians, mc),
        )
    }

    val workingMc: MathContext = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)
    val value: BigDecimal = toBigDecimal(workingMc)

    if (value.abs() > MAX_TRIGONOMETRIC_ARGUMENT) {
        throw TrigonometricArgumentTooLargeException()
    }

    val radians: BigDecimal = when (angleUnit) {
        AngleUnit.RADIANS -> {
            value
        }

        AngleUnit.DEGREES -> {
            value
                .remainder(BIG_DECIMAL_THREE_HUNDRED_SIXTY)
                .multiply(BigDecimalMath.pi(workingMc))
                .divide(BIG_DECIMAL_ONE_HUNDRED_EIGHTY, workingMc)
        }
    }

    return UnifiedValue.fromApproximateValue(
        approximateValue = calculate(radians, mc),
    )
}

internal suspend fun UnifiedValue.tan(
    angleUnit: AngleUnit,
    mc: MathContext,
): UnifiedValue {
    val workingMc: MathContext = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)

    val cos: UnifiedValue = cos(
        angleUnit = angleUnit,
        mc = workingMc,
    )

    if (cos.isExactZero()) {
        throw TanInvalidArgumentException()
    }

    val sin: UnifiedValue = sin(
        angleUnit = angleUnit,
        mc = workingMc,
    )

    return try {
        sin.divide(cos, mc)
    } catch (_: DivisionByZeroException) {
        throw TanInvalidArgumentException()
    }
}

internal suspend fun UnifiedValue.arcsin(
    angleUnit: AngleUnit,
    mc: MathContext,
): UnifiedValue =
    inverseTrigonometricFunction(
        angleUnit = angleUnit,
        mc = mc,
        specialValues = ARCSIN_SPECIAL_VALUES,
        calculate = BigDecimalMath::arcsin,
    )

internal suspend fun UnifiedValue.arccos(
    angleUnit: AngleUnit,
    mc: MathContext,
): UnifiedValue =
    inverseTrigonometricFunction(
        angleUnit = angleUnit,
        mc = mc,
        specialValues = ARCCOS_SPECIAL_VALUES,
        calculate = BigDecimalMath::arccos,
    )

internal suspend fun UnifiedValue.arctan(
    angleUnit: AngleUnit,
    mc: MathContext,
): UnifiedValue =
    inverseTrigonometricFunction(
        angleUnit = angleUnit,
        mc = mc,
        specialValues = ARCTAN_SPECIAL_VALUES,
        calculate = BigDecimalMath::arctan,
    )

private suspend fun UnifiedValue.inverseTrigonometricFunction(
    angleUnit: AngleUnit,
    mc: MathContext,
    specialValues: List<Pair<BigDecimal, Rational>>,
    calculate: suspend (BigDecimal, MathContext) -> BigDecimal,
): UnifiedValue {
    val workingMc: MathContext = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)
    val value: BigDecimal = toBigDecimal(workingMc)

    value.toSpecialAngleOrNull(
        angleUnit = angleUnit,
        specialValues = specialValues,
    )?.let { angle ->
        return angle
    }

    return UnifiedValue.fromApproximateValue(
        approximateValue = when (angleUnit) {
            AngleUnit.RADIANS -> {
                calculate(value, mc)
            }

            AngleUnit.DEGREES -> {
                calculate(value, workingMc).multiply(BIG_DECIMAL_ONE_HUNDRED_EIGHTY)
                    .divide(BigDecimalMath.pi(workingMc), mc)
            }
        },
    )
}

private fun UnifiedValue.toFactorialArgument(): Int {
    val argument: BigInteger =
        toBigIntegerExactOrNull() ?: throw FactorialInvalidArgumentException()

    if (argument.signum() < 0) {
        throw FactorialInvalidArgumentException()
    }

    if (argument > MAX_FACTORIAL_ARGUMENT_BIG_INTEGER) {
        throw FactorialArgumentTooLargeException()
    }

    return argument.toInt()
}

private fun UnifiedValue.toIntegerExponentOrNull(): Int? {
    val exponent: BigInteger = toBigIntegerExactOrNull() ?: return null

    if (exponent.abs() > MAX_INTEGER_EXPONENT_BIG_INTEGER) {
        throw PowExponentTooLargeException()
    }

    return exponent.toInt()
}

private suspend fun UnifiedValue.powIntegerExponent(
    exponent: Int,
    mc: MathContext,
): UnifiedValue {
    require(exponent != Int.MIN_VALUE)

    toBigIntegerExactOrNull()?.let { base ->
        return base.powIntegerExponentOrNull(
            exponent = exponent,
        ) ?: throw CalculationLimitExceededException()
    }

    toRationalOrNull()?.powIntegerExponentOrNull(
        exponent = exponent,
    )?.let { result -> return result }

    val bigDecimalBase: BigDecimal =
        toBigDecimal(mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING))

    return bigDecimalBase.powIntegerExponentOrNull(
        exponent = exponent,
        mc = mc,
    ) ?: throw CalculationLimitExceededException()
}

private suspend fun UnifiedValue.powNonIntegerValueExponent(
    exponent: UnifiedValue,
    mc: MathContext,
): UnifiedValue {
    val workingMc: MathContext = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)
    val bigDecimalBase: BigDecimal = toBigDecimal(workingMc)

    if (bigDecimalBase.signum() < 0) {
        throw PowInvalidArgumentException()
    }

    val bigDecimalExponent: BigDecimal = exponent.toBigDecimal(workingMc)

    if (bigDecimalExponent.abs() > MAX_NON_INTEGER_EXPONENT) {
        throw PowExponentTooLargeException()
    }

    return UnifiedValue.fromApproximateValue(
        approximateValue = BigDecimalMath.pow(
            base = bigDecimalBase,
            exponent = bigDecimalExponent,
            mc = mc,
        ),
    )
}

private suspend fun BigInteger.powIntegerExponentOrNull(
    exponent: Int,
): UnifiedValue? {
    val estimatedBits: Long = bitLength().toLong() * abs(exponent.toLong())

    if (estimatedBits > MAX_DECIMAL_BITS) {
        return null
    }

    val result: BigInteger = BigDecimalMath.pow(
        base = this,
        exponent = abs(exponent),
    )

    return if (exponent >= 0) {
        UnifiedValue.fromExactValue(
            exactValue = result,
        )
    } else {
        UnifiedValue.fromApproximateValue(
            approximateValue = UnifiedValue.withRational { result.toReciprocalRational() },
        )
    }
}

private suspend fun Rational.powIntegerExponentOrNull(
    exponent: Int,
): UnifiedValue? =
    UnifiedValue.withRational { powOrNull(exponent) }
        ?.let(UnifiedValue::fromApproximateValue)

private suspend fun BigDecimal.powIntegerExponentOrNull(
    exponent: Int,
    mc: MathContext,
): UnifiedValue? {
    val result: BigDecimal = BigDecimalMath.pow(
        base = this,
        exponent = abs(exponent),
        mc = if (exponent >= 0) {
            mc
        } else {
            mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING)
        },
    )

    if (abs(result.scale().toLong()) > MAX_DECIMAL_SCALE) {
        return null
    }

    return UnifiedValue.fromApproximateValue(
        approximateValue = if (exponent >= 0) {
            result
        } else {
            BIG_DECIMAL_ONE.divide(result, mc)
        },
    )
}

private fun UnifiedValue.toNormalizedPiMultipleOrNull(
    angleUnit: AngleUnit,
): Rational? {
    val piMultiple: Rational = when (angleUnit) {
        AngleUnit.RADIANS -> {
            toPiMultipleOrNull() ?: return null
        }

        AngleUnit.DEGREES -> {
            toRationalOrNull()?.let { rational ->
                UnifiedValue.withRational { rational / RATIONAL_ONE_HUNDRED_EIGHTY }
            } ?: return null
        }
    }

    return UnifiedValue.withRational {
        piMultiple.modulo(RATIONAL_TWO)
    }
}

private fun BigDecimal.toSpecialAngleOrNull(
    angleUnit: AngleUnit,
    specialValues: List<Pair<BigDecimal, Rational>>,
): UnifiedValue? {
    val piMultiple: Rational = specialValues
        .firstOrNull { entry -> compareTo(entry.first) == 0 }
        ?.second
        ?: return null

    return when (angleUnit) {
        AngleUnit.RADIANS -> {
            UnifiedValue.fromPiCoefficient(
                piCoefficient = piMultiple,
            )
        }

        AngleUnit.DEGREES -> {
            UnifiedValue.fromApproximateValue(
                approximateValue = UnifiedValue.withRational {
                    piMultiple * RATIONAL_ONE_HUNDRED_EIGHTY
                },
            )
        }
    }
}
