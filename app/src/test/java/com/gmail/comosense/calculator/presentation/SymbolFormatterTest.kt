package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.domain.Symbol
import com.gmail.comosense.calculator.toSymbols
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SymbolFormatterTest {
    private data class SymbolMap(
        val symbol: Symbol,
        val string: String,
    )

    @Test
    fun format_formatsIntegerGroupingAndDecimalSeparatorsByLocale() {
        val usFormatter = SymbolFormatter(Locale.US)
        val germanyFormatter = SymbolFormatter(Locale.GERMANY)
        assertEquals(
            ".",
            usFormatter.text(Symbol.Numeric.Point),
        )
        assertEquals(
            ",",
            germanyFormatter.text(Symbol.Numeric.Point),
        )
        assertEquals(
            "1,234,567.8901",
            usFormatter.format("1234567.8901".toSymbols()),
        )
        assertEquals(
            "1.234.567,8901",
            germanyFormatter.format("1234567.8901".toSymbols()),
        )
        assertEquals(
            "001,234",
            usFormatter.format("001234".toSymbols()),
        )
        assertEquals(
            "001.234",
            germanyFormatter.format("001234".toSymbols()),
        )
        assertEquals(
            "000",
            usFormatter.format("000".toSymbols()),
        )
        assertEquals(
            "000",
            germanyFormatter.format("000".toSymbols()),
        )
    }

    @Test
    fun format_usesLatinDigitsEvenInNonLatinNumeralLocales() {
        val arabicEgyptFormatter = SymbolFormatter(Locale.forLanguageTag("ar-EG"))
        val formatted: String = arabicEgyptFormatter.format("12345".toSymbols())

        assertTrue(formatted.contains('1'))
        assertTrue(formatted.contains('5'))
        assertTrue(formatted.none { c -> c in '٠'..'٩' })
    }

    @Test
    fun format_formatsExpressionsAndFunctions() {
        val formatter = SymbolFormatter(Locale.US)

        assertEquals(
            "-1,234.5+sin(π)×√2",
            formatter.format("-1234.5+sin(pi)*√2".toSymbols()),
        )
        assertEquals(
            "exp(e)+ln(1)+log(10)+cos(0)+tan(0)+asin(0)+acos(1)+atan(0)+2^3!",
            formatter.format(
                "exp(e)+ln(1)+log(10)+cos(0)+tan(0)+asin(0)+acos(1)+atan(0)+2^3!".toSymbols(),
            ),
        )
    }

    @Test
    fun text_handlesAllSymbolVariants() {
        val formatter = SymbolFormatter(Locale.US)
        val symbolMaps: List<SymbolMap> = listOf(
            SymbolMap(Symbol.Sign.Positive, "+"),
            SymbolMap(Symbol.Sign.Negative, "-"),
            SymbolMap(Symbol.Numeric.Digit(7), "7"),
            SymbolMap(Symbol.Numeric.Point, "."),
            SymbolMap(Symbol.Constant.Euler, "e"),
            SymbolMap(Symbol.Constant.Pi, "π"),
            SymbolMap(Symbol.PrefixFunction.Sqrt, "√"),
            SymbolMap(Symbol.GroupStart.OpeningParenthesis, "("),
            SymbolMap(Symbol.GroupStart.Function.Exp, "exp"),
            SymbolMap(Symbol.GroupStart.Function.Ln, "ln"),
            SymbolMap(Symbol.GroupStart.Function.Log, "log"),
            SymbolMap(Symbol.GroupStart.Function.Sin, "sin"),
            SymbolMap(Symbol.GroupStart.Function.Cos, "cos"),
            SymbolMap(Symbol.GroupStart.Function.Tan, "tan"),
            SymbolMap(Symbol.GroupStart.Function.Arcsin, "asin"),
            SymbolMap(Symbol.GroupStart.Function.Arccos, "acos"),
            SymbolMap(Symbol.GroupStart.Function.Arctan, "atan"),
            SymbolMap(Symbol.GroupEnd.ClosingParenthesis, ")"),
            SymbolMap(Symbol.Operator.Add, "+"),
            SymbolMap(Symbol.Operator.Subtract, "-"),
            SymbolMap(Symbol.Operator.Multiply, "×"),
            SymbolMap(Symbol.Operator.Divide, "÷"),
            SymbolMap(Symbol.Operator.Power, "^"),
            SymbolMap(Symbol.PostfixOperator.Factorial, "!"),
        )
        symbolMaps.forEach { map ->
            assertEquals(
                map.string,
                formatter.text(map.symbol),
            )
        }
    }
}
