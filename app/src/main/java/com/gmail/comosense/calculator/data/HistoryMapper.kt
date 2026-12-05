package com.gmail.comosense.calculator.data

import com.gmail.comosense.calculator.data.proto.HistoryEntry as ProtoHistoryEntry
import com.gmail.comosense.calculator.data.proto.Symbol as ProtoSymbol
import com.gmail.comosense.calculator.domain.Symbol

internal fun ProtoSymbol.toSymbolOrNull(): Symbol? =
    when (valueCase) {
        ProtoSymbol.ValueCase.POSITIVE -> Symbol.Sign.Positive
        ProtoSymbol.ValueCase.NEGATIVE -> Symbol.Sign.Negative
        ProtoSymbol.ValueCase.DIGIT -> if (digit in 0..9) Symbol.Numeric.Digit(digit) else null
        ProtoSymbol.ValueCase.POINT -> Symbol.Numeric.Point
        ProtoSymbol.ValueCase.EULER -> Symbol.Constant.Euler
        ProtoSymbol.ValueCase.PI -> Symbol.Constant.Pi
        ProtoSymbol.ValueCase.SQRT -> Symbol.PrefixFunction.Sqrt
        ProtoSymbol.ValueCase.OPENING_PARENTHESIS -> Symbol.GroupStart.OpeningParenthesis
        ProtoSymbol.ValueCase.EXP -> Symbol.GroupStart.Function.Exp
        ProtoSymbol.ValueCase.LN -> Symbol.GroupStart.Function.Ln
        ProtoSymbol.ValueCase.LOG -> Symbol.GroupStart.Function.Log
        ProtoSymbol.ValueCase.SIN -> Symbol.GroupStart.Function.Sin
        ProtoSymbol.ValueCase.COS -> Symbol.GroupStart.Function.Cos
        ProtoSymbol.ValueCase.TAN -> Symbol.GroupStart.Function.Tan
        ProtoSymbol.ValueCase.ARCSIN -> Symbol.GroupStart.Function.Arcsin
        ProtoSymbol.ValueCase.ARCCOS -> Symbol.GroupStart.Function.Arccos
        ProtoSymbol.ValueCase.ARCTAN -> Symbol.GroupStart.Function.Arctan
        ProtoSymbol.ValueCase.CLOSING_PARENTHESIS -> Symbol.GroupEnd.ClosingParenthesis
        ProtoSymbol.ValueCase.ADD -> Symbol.Operator.Add
        ProtoSymbol.ValueCase.SUBTRACT -> Symbol.Operator.Subtract
        ProtoSymbol.ValueCase.MULTIPLY -> Symbol.Operator.Multiply
        ProtoSymbol.ValueCase.DIVIDE -> Symbol.Operator.Divide
        ProtoSymbol.ValueCase.POWER -> Symbol.Operator.Power
        ProtoSymbol.ValueCase.FACTORIAL -> Symbol.PostfixOperator.Factorial
        ProtoSymbol.ValueCase.VALUE_NOT_SET -> null
    }

internal fun Symbol.toProtoSymbol(): ProtoSymbol =
    ProtoSymbol.newBuilder().apply {
        when (this@toProtoSymbol) {
            Symbol.Sign.Positive -> positive = true
            Symbol.Sign.Negative -> negative = true
            is Symbol.Numeric.Digit -> digit = value
            Symbol.Numeric.Point -> point = true
            Symbol.Constant.Euler -> euler = true
            Symbol.Constant.Pi -> pi = true
            Symbol.PrefixFunction.Sqrt -> sqrt = true
            Symbol.GroupStart.OpeningParenthesis -> openingParenthesis = true
            Symbol.GroupStart.Function.Exp -> exp = true
            Symbol.GroupStart.Function.Ln -> ln = true
            Symbol.GroupStart.Function.Log -> log = true
            Symbol.GroupStart.Function.Sin -> sin = true
            Symbol.GroupStart.Function.Cos -> cos = true
            Symbol.GroupStart.Function.Tan -> tan = true
            Symbol.GroupStart.Function.Arcsin -> arcsin = true
            Symbol.GroupStart.Function.Arccos -> arccos = true
            Symbol.GroupStart.Function.Arctan -> arctan = true
            Symbol.GroupEnd.ClosingParenthesis -> closingParenthesis = true
            Symbol.Operator.Add -> add = true
            Symbol.Operator.Subtract -> subtract = true
            Symbol.Operator.Multiply -> multiply = true
            Symbol.Operator.Divide -> divide = true
            Symbol.Operator.Power -> power = true
            Symbol.PostfixOperator.Factorial -> factorial = true
        }
    }.build()

internal fun ProtoHistoryEntry.toHistoryEntryOrNull(): HistoryEntry? {
    if (id.isEmpty()) {
        return null
    }

    if (expressionCount > HistoryConstraints.MAX_EXPRESSION_SIZE ||
        resultCount > HistoryConstraints.MAX_RESULT_SIZE
    ) {
        return null
    }

    val expression: List<Symbol> = expressionList.map { protoSymbol ->
        protoSymbol.toSymbolOrNull() ?: return null
    }

    val result: List<Symbol> = resultList.map { protoSymbol ->
        protoSymbol.toSymbolOrNull() ?: return null
    }

    if (expression.isEmpty() || result.isEmpty()) {
        return null
    }

    return HistoryEntry(
        id = id,
        expression = expression,
        result = result,
    )
}

internal fun HistoryEntry.toProtoHistoryEntry(): ProtoHistoryEntry =
    ProtoHistoryEntry
        .newBuilder()
        .setId(id)
        .addAllExpression(
            expression.map { symbol ->
                symbol.toProtoSymbol()
            },
        )
        .addAllResult(
            result.map { symbol ->
                symbol.toProtoSymbol()
            },
        )
        .build()
