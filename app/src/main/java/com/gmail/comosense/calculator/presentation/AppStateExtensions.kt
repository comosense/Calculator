package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.common.Constraints
import com.gmail.comosense.calculator.domain.Symbol

sealed interface AppStateUpdateResult {
    data class Success(val state: AppState) : AppStateUpdateResult
    data object HistoryNotFound : AppStateUpdateResult
    data object HistoryInsertionNotAllowed : AppStateUpdateResult
    data object ExpressionTooLarge : AppStateUpdateResult
    data object InvalidInput : AppStateUpdateResult
}

private const val MAX_EXPRESSION_SIZE: Int = Constraints.MAX_EXPRESSION_SIZE
private const val MAX_NESTING_DEPTH: Int = Constraints.MAX_NESTING_DEPTH

val AppState.baseExpression: List<Symbol>
    get() = input.ifEmpty { result }
val AppState.completionExpression: List<Symbol>
    get() = List(input.nestingDepth().coerceAtLeast(0)) {
        Symbol.GroupEnd.ClosingParenthesis
    }
val AppState.expression: List<Symbol>
    get() = baseExpression + completionExpression
val AppState.hasInput: Boolean
    get() = input.isNotEmpty()

fun AppState.appendExpression(
    symbols: List<Symbol>,
): AppStateUpdateResult {
    val firstSymbol: Symbol = symbols.firstOrNull()
        ?: return AppStateUpdateResult.InvalidInput

    val currentInput: List<Symbol> = if (
        firstSymbol is Symbol.Operator ||
        firstSymbol is Symbol.PostfixOperator ||
        hasInput
    ) {
        result + input
    } else {
        input
    }

    val baseInput: List<Symbol> = if (
        (firstSymbol is Symbol.Operator ||
                firstSymbol is Symbol.PostfixOperator) &&
        currentInput.lastOrNull() is Symbol.Operator
    ) {
        currentInput.dropLast(1)
    } else {
        currentInput
    }

    val appendingAppState: AppState = copy(
        result = emptyList(),
        input = baseInput,
    )
    val symbolsToAppend: List<Symbol> = appendingAppState.symbolsToAppendOrNull(symbols)
        ?: return AppStateUpdateResult.InvalidInput
    val nextState: AppState = appendingAppState.copy(
        input = baseInput + symbolsToAppend,
    )

    if (nextState.expression.size > MAX_EXPRESSION_SIZE) {
        return AppStateUpdateResult.ExpressionTooLarge
    }

    return AppStateUpdateResult.Success(
        state = nextState,
    )
}

fun AppState.applyResult(
    symbols: List<Symbol>,
): AppStateUpdateResult {
    if (symbols.size > MAX_EXPRESSION_SIZE) {
        return AppStateUpdateResult.ExpressionTooLarge
    }

    return AppStateUpdateResult.Success(
        state = copy(
            result = symbols,
            input = emptyList(),
        ),
    )
}

fun AppState.applyHistory(
    id: String,
): AppStateUpdateResult {
    val symbols: List<Symbol> = historyEntries
        .firstOrNull { entry -> entry.id == id }
        ?.result
        ?: return AppStateUpdateResult.HistoryNotFound

    if (!hasInput) {
        return applyResult(symbols)
    }

    if (!canAppend(symbols)) {
        return AppStateUpdateResult.HistoryInsertionNotAllowed
    }

    if (expression.size + symbols.size > MAX_EXPRESSION_SIZE) {
        return AppStateUpdateResult.ExpressionTooLarge
    }

    return AppStateUpdateResult.Success(
        state = copy(
            input = input + symbols,
        ),
    )
}

fun AppState.clearExpression(): AppStateUpdateResult =
    AppStateUpdateResult.Success(
        state = copy(
            result = emptyList(),
            input = emptyList(),
        ),
    )

fun AppState.dropLastExpressionSymbol(): AppStateUpdateResult =
    AppStateUpdateResult.Success(
        state = if (hasInput) {
            copy(
                input = input.dropLast(1),
            )
        } else {
            this
        },
    )

fun AppState.toggleAngleMode(): AppStateUpdateResult =
    AppStateUpdateResult.Success(
        state = copy(
            isRadians = !isRadians,
        ),
    )

fun AppState.canAppend(
    symbol: Symbol,
): Boolean =
    canAppend(listOf(symbol))

fun AppState.canAppend(
    symbols: List<Symbol>,
): Boolean {
    val tempInput: MutableList<Symbol> = input.toMutableList()

    var nestingDepth: Int = input.nestingDepth()

    for (symbol in symbols) {
        if (when (symbol) {
                is Symbol.Numeric.Point ->
                    symbol.isAppendableAfter(tempInput.lastOrNull()) &&
                            tempInput
                                .takeLastWhile { joiningSymbol -> joiningSymbol is Symbol.Numeric }
                                .none { joiningSymbol -> joiningSymbol is Symbol.Numeric.Point }

                is Symbol.GroupStart ->
                    symbol.isAppendableAfter(tempInput.lastOrNull()) &&
                            nestingDepth < MAX_NESTING_DEPTH

                is Symbol.GroupEnd ->
                    symbol.isAppendableAfter(tempInput.lastOrNull()) &&
                            nestingDepth > 0

                is Symbol.Operator,
                is Symbol.PostfixOperator ->
                    symbol.isAppendableAfter(tempInput.lastOrNull() ?: result.lastOrNull())

                else ->
                    symbol.isAppendableAfter(tempInput.lastOrNull())
            }
        ) {
            tempInput.add(symbol)

            when (symbol) {
                is Symbol.GroupStart -> nestingDepth++
                is Symbol.GroupEnd -> nestingDepth--
                else -> Unit
            }
        } else {
            return false
        }
    }
    return true
}

private fun AppState.symbolsToAppendOrNull(
    symbols: List<Symbol>,
): List<Symbol>? =
    if (canAppend(symbols)) {
        symbols
    } else {
        when (symbols.firstOrNull()) {
            is Symbol.Numeric.Point ->
                listOf(Symbol.Numeric.Digit(0)) + symbols

            is Symbol.Numeric.Digit,
            is Symbol.Constant,
            is Symbol.PrefixFunction,
            is Symbol.GroupStart ->
                listOf(Symbol.Operator.Multiply) + symbols

            else ->
                return null
        }.takeIf(::canAppend)
    }

private fun Symbol.isAppendableAfter(
    previous: Symbol?,
): Boolean =
    when (this) {
        is Symbol.Sign ->
            previous == null ||
                    previous is Symbol.PrefixFunction ||
                    previous is Symbol.GroupStart ||
                    previous is Symbol.Operator

        is Symbol.Numeric.Digit ->
            previous !is Symbol.Constant &&
                    previous !is Symbol.GroupEnd &&
                    previous !is Symbol.PostfixOperator

        is Symbol.Numeric.Point ->
            previous is Symbol.Numeric.Digit

        is Symbol.Constant,
        is Symbol.PrefixFunction,
        is Symbol.GroupStart ->
            previous == null ||
                    previous is Symbol.Sign ||
                    previous is Symbol.PrefixFunction ||
                    previous is Symbol.GroupStart ||
                    previous is Symbol.Operator

        is Symbol.GroupEnd,
        is Symbol.Operator,
        is Symbol.PostfixOperator ->
            previous is Symbol.Numeric.Digit ||
                    previous is Symbol.Constant ||
                    previous is Symbol.GroupEnd ||
                    previous is Symbol.PostfixOperator
    }

private fun Iterable<Symbol>.nestingDepth(): Int =
    sumOf { symbol ->
        when (symbol) {
            is Symbol.GroupStart -> 1
            is Symbol.GroupEnd -> -1
            else -> 0
        }
    }
