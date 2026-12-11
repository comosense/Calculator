package com.gmail.comosense.calculator

import com.gmail.comosense.calculator.domain.Symbol

private val KEYWORD_TOKENS: List<Pair<String, Symbol>> = listOf(
    "pi" to Symbol.Constant.Pi,
    "exp(" to Symbol.GroupStart.Function.Exp,
    "ln(" to Symbol.GroupStart.Function.Ln,
    "log(" to Symbol.GroupStart.Function.Log,
    "sin(" to Symbol.GroupStart.Function.Sin,
    "cos(" to Symbol.GroupStart.Function.Cos,
    "tan(" to Symbol.GroupStart.Function.Tan,
    "asin(" to Symbol.GroupStart.Function.Arcsin,
    "acos(" to Symbol.GroupStart.Function.Arccos,
    "atan(" to Symbol.GroupStart.Function.Arctan,
)

internal fun String.toSymbols(): List<Symbol> {
    val result: MutableList<Symbol> = mutableListOf()
    var index = 0

    while (index < length) {
        val c: Char = this[index]
        if (c.isWhitespace()) {
            index++
            continue
        }

        val matchedToken: Pair<String, Symbol>? = KEYWORD_TOKENS.firstOrNull { tokens ->
            startsWith(tokens.first, startIndex = index)
        }
        if (matchedToken != null) {
            result.add(matchedToken.second)
            index += matchedToken.first.length
            continue
        }

        val previous: Symbol? = result.lastOrNull()
        val isUnaryContext: Boolean = previous == null ||
            previous is Symbol.Sign ||
            previous is Symbol.PrefixFunction ||
            previous is Symbol.GroupStart ||
            previous is Symbol.Operator

        val symbol: Symbol = when (c) {
            in '0'..'9' -> Symbol.Numeric.Digit(c.digitToInt())
            '.' -> Symbol.Numeric.Point
            'e' -> Symbol.Constant.Euler
            '√' -> Symbol.PrefixFunction.Sqrt
            '(' -> Symbol.GroupStart.OpeningParenthesis
            ')' -> Symbol.GroupEnd.ClosingParenthesis
            '+' -> if (isUnaryContext) Symbol.Sign.Positive else Symbol.Operator.Add
            '-' -> if (isUnaryContext) Symbol.Sign.Negative else Symbol.Operator.Subtract
            '*' -> Symbol.Operator.Multiply
            '/' -> Symbol.Operator.Divide
            '^' -> Symbol.Operator.Power
            '!' -> Symbol.PostfixOperator.Factorial
            else -> error("Unknown symbol '$c' at index $index in \"$this\"")
        }

        result.add(symbol)
        index++
    }

    return result
}

internal fun List<Symbol>.toPlainText(): String =
    joinToString(separator = "") { symbol ->
        when (symbol) {
            is Symbol.Sign.Positive -> "+"
            is Symbol.Sign.Negative -> "-"
            is Symbol.Numeric.Digit -> symbol.value.toString()
            is Symbol.Numeric.Point -> "."
            is Symbol.Constant.Euler -> "e"
            is Symbol.Constant.Pi -> "pi"
            is Symbol.PrefixFunction.Sqrt -> "√"
            is Symbol.GroupStart.OpeningParenthesis -> "("
            is Symbol.GroupStart.Function.Exp -> "exp("
            is Symbol.GroupStart.Function.Ln -> "ln("
            is Symbol.GroupStart.Function.Log -> "log("
            is Symbol.GroupStart.Function.Sin -> "sin("
            is Symbol.GroupStart.Function.Cos -> "cos("
            is Symbol.GroupStart.Function.Tan -> "tan("
            is Symbol.GroupStart.Function.Arcsin -> "asin("
            is Symbol.GroupStart.Function.Arccos -> "acos("
            is Symbol.GroupStart.Function.Arctan -> "atan("
            is Symbol.GroupEnd.ClosingParenthesis -> ")"
            is Symbol.Operator.Add -> "+"
            is Symbol.Operator.Subtract -> "-"
            is Symbol.Operator.Multiply -> "*"
            is Symbol.Operator.Divide -> "/"
            is Symbol.Operator.Power -> "^"
            is Symbol.PostfixOperator.Factorial -> "!"
        }
    }
