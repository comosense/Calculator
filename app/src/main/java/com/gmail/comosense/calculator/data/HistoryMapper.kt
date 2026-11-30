package com.gmail.comosense.calculator.data

import com.gmail.comosense.calculator.domain.Symbol
import com.gmail.comosense.calculator.data.proto.History as ProtoHistory
import com.gmail.comosense.calculator.data.proto.Symbol as ProtoSymbol

internal fun ProtoSymbol.toSymbolOrNull(): Symbol? =
    when (valueCase) {
        ProtoSymbol.ValueCase.POSITIVE -> Symbol.Sign.Positive
        ProtoSymbol.ValueCase.NEGATIVE -> Symbol.Sign.Negative
        ProtoSymbol.ValueCase.DIGIT -> if (digit in 0..9) Symbol.Numeric.Digit(digit) else null
        ProtoSymbol.ValueCase.POINT -> Symbol.Numeric.Point
        ProtoSymbol.ValueCase.EULER -> Symbol.Constant.Euler
        ProtoSymbol.ValueCase.PI -> Symbol.Constant.Pi
        ProtoSymbol.ValueCase.SQRT -> Symbol.Factor.Function.Sqrt
        ProtoSymbol.ValueCase.OPENING_PARENTHESIS -> Symbol.FactorStart.OpeningParenthesis
        ProtoSymbol.ValueCase.EXP -> Symbol.FactorStart.Function.Exp
        ProtoSymbol.ValueCase.LN -> Symbol.FactorStart.Function.Ln
        ProtoSymbol.ValueCase.LOG -> Symbol.FactorStart.Function.Log
        ProtoSymbol.ValueCase.SIN -> Symbol.FactorStart.Function.Sin
        ProtoSymbol.ValueCase.COS -> Symbol.FactorStart.Function.Cos
        ProtoSymbol.ValueCase.TAN -> Symbol.FactorStart.Function.Tan
        ProtoSymbol.ValueCase.ARCSIN -> Symbol.FactorStart.Function.Arcsin
        ProtoSymbol.ValueCase.ARCCOS -> Symbol.FactorStart.Function.Arccos
        ProtoSymbol.ValueCase.ARCTAN -> Symbol.FactorStart.Function.Arctan
        ProtoSymbol.ValueCase.CLOSING_PARENTHESIS -> Symbol.FactorEnd.ClosingParenthesis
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
            Symbol.Factor.Function.Sqrt -> sqrt = true
            Symbol.FactorStart.OpeningParenthesis -> openingParenthesis = true
            Symbol.FactorStart.Function.Exp -> exp = true
            Symbol.FactorStart.Function.Ln -> ln = true
            Symbol.FactorStart.Function.Log -> log = true
            Symbol.FactorStart.Function.Sin -> sin = true
            Symbol.FactorStart.Function.Cos -> cos = true
            Symbol.FactorStart.Function.Tan -> tan = true
            Symbol.FactorStart.Function.Arcsin -> arcsin = true
            Symbol.FactorStart.Function.Arccos -> arccos = true
            Symbol.FactorStart.Function.Arctan -> arctan = true
            Symbol.FactorEnd.ClosingParenthesis -> closingParenthesis = true
            Symbol.Operator.Add -> add = true
            Symbol.Operator.Subtract -> subtract = true
            Symbol.Operator.Multiply -> multiply = true
            Symbol.Operator.Divide -> divide = true
            Symbol.Operator.Power -> power = true
            Symbol.PostfixOperator.Factorial -> factorial = true
        }
    }.build()

internal fun ProtoHistory.toHistoryOrNull(): History? {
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

    return History(
        id = id,
        expression = expression,
        result = result,
    )
}

internal fun History.toProtoHistory(): ProtoHistory =
    ProtoHistory
        .newBuilder()
        .setId(id)
        .addAllExpression(
            expression.map { symbol ->
                symbol.toProtoSymbol()
            }
        )
        .addAllResult(
            result.map { symbol ->
                symbol.toProtoSymbol()
            }
        )
        .build()
