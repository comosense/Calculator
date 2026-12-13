package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.domain.Symbol
import com.gmail.comosense.calculator.toSymbols
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SymbolFormatterTest {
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
        val expected: Map<Symbol, String> = mapOf(
            Symbol.Sign.Positive to "+",
            Symbol.Sign.Negative to "-",
            Symbol.Numeric.Digit(7) to "7",
            Symbol.Numeric.Point to ".",
            Symbol.Constant.Euler to "e",
            Symbol.Constant.Pi to "π",
            Symbol.PrefixFunction.Sqrt to "√",
            Symbol.GroupStart.OpeningParenthesis to "(",
            Symbol.GroupStart.Function.Exp to "exp",
            Symbol.GroupStart.Function.Ln to "ln",
            Symbol.GroupStart.Function.Log to "log",
            Symbol.GroupStart.Function.Sin to "sin",
            Symbol.GroupStart.Function.Cos to "cos",
            Symbol.GroupStart.Function.Tan to "tan",
            Symbol.GroupStart.Function.Arcsin to "asin",
            Symbol.GroupStart.Function.Arccos to "acos",
            Symbol.GroupStart.Function.Arctan to "atan",
            Symbol.GroupEnd.ClosingParenthesis to ")",
            Symbol.Operator.Add to "+",
            Symbol.Operator.Subtract to "-",
            Symbol.Operator.Multiply to "×",
            Symbol.Operator.Divide to "÷",
            Symbol.Operator.Power to "^",
            Symbol.PostfixOperator.Factorial to "!",
        )

        expected.forEach { (symbol, text) ->
            assertEquals(
                text,
                formatter.text(symbol),
            )
        }
    }
}
