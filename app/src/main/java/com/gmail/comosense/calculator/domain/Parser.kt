package com.gmail.comosense.calculator.domain

import com.gmail.comosense.calculator.common.Constraints
import java.math.BigDecimal
import java.math.MathContext
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class IllegalFactorException : IllegalArgumentException()

internal class InvalidNumericFormatException : IllegalArgumentException()

internal class MissingFactorException : IllegalArgumentException()

internal class Parser(
    private val expression: List<Symbol>,
    private val angleUnit: AngleUnit,
) {
    companion object {
        private const val EXTRA_PRECISION_FOR_WORKING: Int =
            Constraints.EXTRA_PRECISION_FOR_WORKING
    }

    private class Cursor(
        private val symbols: List<Symbol>,
    ) {
        private var position: Int = 0

        fun isEnd(): Boolean =
            position >= symbols.size

        fun peek(): Symbol? =
            symbols.getOrNull(position)

        fun consume() {
            if (!isEnd()) {
                position++
            }
        }
    }

    suspend fun parse(
        mc: MathContext,
    ): UnifiedValue {
        val cursor = Cursor(expression)

        val parsed: UnifiedValue = parseExpression(
            cursor = cursor,
            mc = mc,
        )

        if (!cursor.isEnd()) {
            throw IllegalFactorException()
        }

        return parsed
    }

    private suspend fun parseExpression(
        cursor: Cursor,
        mc: MathContext,
    ): UnifiedValue {
        val coroutineContext: CoroutineContext = currentCoroutineContext()

        var value: UnifiedValue = parseTerm(
            cursor = cursor,
            mc = mc,
        )

        while (!cursor.isEnd()) {
            coroutineContext.ensureActive()

            value = when (cursor.peek()) {
                is Symbol.Operator.Add -> {
                    cursor.consume()

                    value.add(
                        other = parseTerm(
                            cursor = cursor,
                            mc = mc,
                        ),
                    )
                }

                is Symbol.Operator.Subtract -> {
                    cursor.consume()

                    value.subtract(
                        other = parseTerm(
                            cursor = cursor,
                            mc = mc,
                        ),
                    )
                }

                else -> {
                    break
                }
            }
        }

        return value
    }

    private suspend fun parseTerm(
        cursor: Cursor,
        mc: MathContext,
    ): UnifiedValue {
        val coroutineContext: CoroutineContext = currentCoroutineContext()

        var value: UnifiedValue = parseSign(
            cursor = cursor,
            mc = mc,
        )

        while (!cursor.isEnd()) {
            coroutineContext.ensureActive()

            value = when (cursor.peek()) {
                is Symbol.Operator.Multiply -> {
                    cursor.consume()

                    value.multiply(
                        other = parseSign(
                            cursor = cursor,
                            mc = mc,
                        ),
                        mc = mc,
                    )
                }

                is Symbol.Operator.Divide -> {
                    cursor.consume()

                    value.divide(
                        other = parseSign(
                            cursor = cursor,
                            mc = mc,
                        ),
                        mc = mc,
                    )
                }

                else -> {
                    break
                }
            }
        }

        return value
    }

    private suspend fun parseSign(
        cursor: Cursor,
        mc: MathContext,
    ): UnifiedValue {
        val coroutineContext: CoroutineContext = currentCoroutineContext()

        var negative = false

        while (!cursor.isEnd()) {
            coroutineContext.ensureActive()

            when (cursor.peek()) {
                is Symbol.Sign.Positive -> {
                    cursor.consume()
                }

                is Symbol.Sign.Negative -> {
                    cursor.consume()

                    negative = !negative
                }

                else -> {
                    break
                }
            }
        }

        val value: UnifiedValue = parsePower(
            cursor = cursor,
            mc = mc,
        )

        return if (negative) {
            value.negate()
        } else {
            value
        }
    }

    private suspend fun parsePower(
        cursor: Cursor,
        mc: MathContext,
    ): UnifiedValue {
        val base: UnifiedValue = parsePostfixOperation(
            cursor = cursor,
            mc = mc,
        )

        return when (cursor.peek()) {
            is Symbol.Operator.Power -> {
                cursor.consume()

                base.pow(
                    exponent = parseSign(
                        cursor = cursor,
                        mc = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING),
                    ),
                    mc = mc,
                )
            }

            else -> {
                base
            }
        }
    }

    private suspend fun parsePostfixOperation(
        cursor: Cursor,
        mc: MathContext,
    ): UnifiedValue {
        val coroutineContext: CoroutineContext = currentCoroutineContext()

        var value: UnifiedValue = parseFactor(
            cursor = cursor,
            mc = mc,
        )

        while (!cursor.isEnd()) {
            coroutineContext.ensureActive()

            when (cursor.peek()) {
                is Symbol.PostfixOperator.Factorial -> {
                    cursor.consume()

                    value = value.factorial()
                }

                else -> {
                    break
                }
            }
        }

        return value
    }

    private suspend fun parseFactor(
        cursor: Cursor,
        mc: MathContext,
    ): UnifiedValue =
        when (val symbol: Symbol? = cursor.peek()) {
            is Symbol.Numeric -> {
                parseNumeric(
                    cursor = cursor,
                )
            }

            is Symbol.Constant -> {
                cursor.consume()

                parseConstant(
                    constant = symbol,
                    mc = mc,
                )
            }

            is Symbol.PrefixFunction -> {
                cursor.consume()

                applyFunction(
                    function = symbol,
                    value = parseSign(
                        cursor = cursor,
                        mc = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING),
                    ),
                    mc = mc,
                )
            }

            is Symbol.GroupStart.OpeningParenthesis -> {
                cursor.consume()

                parseGroupedExpression(
                    cursor = cursor,
                    mc = mc,
                )
            }

            is Symbol.GroupStart.Function -> {
                cursor.consume()

                applyFunction(
                    function = symbol,
                    value = parseGroupedExpression(
                        cursor = cursor,
                        mc = mc.withExtraPrecision(EXTRA_PRECISION_FOR_WORKING),
                    ),
                    mc = mc,
                )
            }

            else -> {
                throw MissingFactorException()
            }
        }

    private suspend fun parseGroupedExpression(
        cursor: Cursor,
        mc: MathContext,
    ): UnifiedValue {
        val value: UnifiedValue = parseExpression(
            cursor = cursor,
            mc = mc,
        )

        if (cursor.peek() !is Symbol.GroupEnd) {
            throw IllegalFactorException()
        }
        cursor.consume()

        return value
    }

    private suspend fun parseNumeric(
        cursor: Cursor,
    ): UnifiedValue {
        val coroutineContext: CoroutineContext = currentCoroutineContext()
        val buffer = StringBuilder()

        while (!cursor.isEnd()) {
            coroutineContext.ensureActive()

            when (val symbol: Symbol? = cursor.peek()) {
                is Symbol.Numeric.Digit -> {
                    cursor.consume()

                    buffer.append(symbol.value)
                }

                is Symbol.Numeric.Point -> {
                    cursor.consume()

                    buffer.append('.')
                }

                else -> {
                    break
                }
            }
        }

        val value: BigDecimal = buffer.toString().toBigDecimalOrNull()
            ?: throw InvalidNumericFormatException()

        return UnifiedValue.fromExactValue(
            exactValue = value,
        )
    }

    private suspend fun parseConstant(
        constant: Symbol.Constant,
        mc: MathContext,
    ): UnifiedValue =
        when (constant) {
            Symbol.Constant.Pi -> {
                UnifiedValue.pi()
            }

            Symbol.Constant.Euler -> {
                UnifiedValue.e(
                    mc = mc,
                )
            }
        }

    private suspend fun applyFunction(
        function: Symbol.PrefixFunction,
        value: UnifiedValue,
        mc: MathContext,
    ): UnifiedValue =
        when (function) {
            Symbol.PrefixFunction.Sqrt -> {
                value.sqrt(
                    mc = mc,
                )
            }
        }

    private suspend fun applyFunction(
        function: Symbol.GroupStart.Function,
        value: UnifiedValue,
        mc: MathContext,
    ): UnifiedValue =
        when (function) {
            Symbol.GroupStart.Function.Exp -> {
                value.exp(
                    mc = mc,
                )
            }

            Symbol.GroupStart.Function.Ln -> {
                value.ln(
                    mc = mc,
                )
            }

            Symbol.GroupStart.Function.Log -> {
                value.log(
                    mc = mc,
                )
            }

            Symbol.GroupStart.Function.Sin -> {
                value.sin(
                    angleUnit = angleUnit,
                    mc = mc,
                )
            }

            Symbol.GroupStart.Function.Cos -> {
                value.cos(
                    angleUnit = angleUnit,
                    mc = mc,
                )
            }

            Symbol.GroupStart.Function.Tan -> {
                value.tan(
                    angleUnit = angleUnit,
                    mc = mc,
                )
            }

            Symbol.GroupStart.Function.Arcsin -> {
                value.arcsin(
                    angleUnit = angleUnit,
                    mc = mc,
                )
            }

            Symbol.GroupStart.Function.Arccos -> {
                value.arccos(
                    angleUnit = angleUnit,
                    mc = mc,
                )
            }

            Symbol.GroupStart.Function.Arctan -> {
                value.arctan(
                    angleUnit = angleUnit,
                    mc = mc,
                )
            }
        }
}
