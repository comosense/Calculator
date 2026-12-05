package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.domain.Symbol
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale

internal class SymbolFormatter(
    locale: Locale,
) {
    companion object {
        private const val INTERNAL_DECIMAL_SEPARATOR: Char = '.'
    }

    private val numberLocale: Locale = runCatching {
        Locale.Builder()
            .setLocale(locale)
            .setUnicodeLocaleKeyword("nu", "latn")
            .build()
    }.getOrDefault(locale)
    private val integerFormatter: DecimalFormat? =
        (NumberFormat.getNumberInstance(numberLocale) as? DecimalFormat)?.apply {
            decimalFormatSymbols = decimalFormatSymbols.apply {
                zeroDigit = '0'
            }
            isGroupingUsed = true
            maximumIntegerDigits = Int.MAX_VALUE
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
    private val decimalSeparator: Char = DecimalFormatSymbols
        .getInstance(numberLocale)
        .decimalSeparator

    fun text(
        symbol: Symbol,
    ): String =
        when (symbol) {
            is Symbol.Sign.Positive -> "+"
            is Symbol.Sign.Negative -> "-"
            is Symbol.Numeric.Digit -> symbol.value.toString()
            is Symbol.Numeric.Point -> decimalSeparator.toString()
            is Symbol.Constant.Euler -> "e"
            is Symbol.Constant.Pi -> "π"
            is Symbol.PrefixFunction.Sqrt -> "√"
            is Symbol.GroupStart.OpeningParenthesis -> "("
            is Symbol.GroupStart.Function.Exp -> "exp"
            is Symbol.GroupStart.Function.Ln -> "ln"
            is Symbol.GroupStart.Function.Log -> "log"
            is Symbol.GroupStart.Function.Sin -> "sin"
            is Symbol.GroupStart.Function.Cos -> "cos"
            is Symbol.GroupStart.Function.Tan -> "tan"
            is Symbol.GroupStart.Function.Arcsin -> "asin"
            is Symbol.GroupStart.Function.Arccos -> "acos"
            is Symbol.GroupStart.Function.Arctan -> "atan"
            is Symbol.GroupEnd.ClosingParenthesis -> ")"
            is Symbol.Operator.Add -> "+"
            is Symbol.Operator.Subtract -> "-"
            is Symbol.Operator.Multiply -> "×"
            is Symbol.Operator.Divide -> "÷"
            is Symbol.Operator.Power -> "^"
            is Symbol.PostfixOperator.Factorial -> "!"
        }

    fun format(
        symbols: List<Symbol>,
    ): String =
        buildString {
            val numericBuffer: StringBuilder = StringBuilder()

            fun flushNumeric() {
                if (numericBuffer.isEmpty()) {
                    return
                }

                append(formatNumericString(numericBuffer.toString()))
                numericBuffer.clear()
            }

            for (symbol in symbols) {
                when (symbol) {
                    is Symbol.Numeric.Digit -> {
                        numericBuffer.append(symbol.value)
                    }

                    is Symbol.Numeric.Point -> {
                        numericBuffer.append(INTERNAL_DECIMAL_SEPARATOR)
                    }

                    else -> {
                        flushNumeric()
                        append(symbol.toFormatText())
                    }
                }
            }
            flushNumeric()
        }

    private fun Symbol.toFormatText(): String =
        when (this) {
            is Symbol.GroupStart.Function -> {
                text(this) + text(Symbol.GroupStart.OpeningParenthesis)
            }

            else -> {
                text(this)
            }
        }

    private fun formatNumericString(
        value: String,
    ): String {
        val pointIndex: Int = value.indexOf(INTERNAL_DECIMAL_SEPARATOR)

        return if (pointIndex >= 0) {
            buildString {
                append(formatIntegerString(value.substring(0, pointIndex)))
                append(decimalSeparator)
                append(value.substring(pointIndex + 1))
            }
        } else {
            formatIntegerString(value)
        }
    }

    private fun formatIntegerString(
        integerString: String,
    ): String {
        if (integerString.isEmpty() || integerFormatter == null) {
            return integerString
        }

        val firstNonZeroIndex: Int =
            integerString.indexOfFirst { c -> c != '0' }

        if (firstNonZeroIndex < 0) {
            return integerString
        }

        val leadingZeros: String =
            integerString.substring(0, firstNonZeroIndex)
        val significantDigits: String =
            integerString.substring(firstNonZeroIndex)

        val formattedDigits: String =
            significantDigits.toBigIntegerOrNull()?.let { integerValue ->
                integerFormatter.format(integerValue)
            } ?: significantDigits

        return leadingZeros + formattedDigits
    }
}
