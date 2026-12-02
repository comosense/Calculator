package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.common.Constraints
import com.gmail.comosense.calculator.domain.Symbol

sealed interface AppStateUpdateResult {
    data class Success(val state: AppState) : AppStateUpdateResult
    data object HistoryEntryNotFound : AppStateUpdateResult
    data object HistoryEntryInsertionNotAllowed : AppStateUpdateResult
    data object ExpressionTooLarge : AppStateUpdateResult
    data object InvalidInput : AppStateUpdateResult
}

private const val MAX_EXPRESSION_SIZE: Int = Constraints.MAX_EXPRESSION_SIZE
private const val MAX_NESTING_DEPTH: Int = Constraints.MAX_NESTING_DEPTH

private class NestingDepthTracker(
    symbols: List<Symbol>,
) {
    private val groupUnaryCounts: MutableList<Int> = mutableListOf(0)

    val depth: Int
        get() = openGroupCount + groupUnaryCounts.sum()
    val openGroupCount: Int
        get() = groupUnaryCounts.size - 1

    init {
        for (symbol in symbols) {
            advance(symbol)
        }
    }

    fun advance(
        symbol: Symbol,
    ) {
        when (symbol) {
            is Symbol.GroupStart ->
                groupUnaryCounts.add(0)

            is Symbol.GroupEnd ->
                if (groupUnaryCounts.size > 1) {
                    groupUnaryCounts.removeAt(groupUnaryCounts.lastIndex)
                }

            is Symbol.PrefixFunction,
            is Symbol.Operator.Power ->
                groupUnaryCounts[groupUnaryCounts.lastIndex]++

            is Symbol.Operator.Add,
            is Symbol.Operator.Subtract,
            is Symbol.Operator.Multiply,
            is Symbol.Operator.Divide,
                ->
                groupUnaryCounts[groupUnaryCounts.lastIndex] = 0

            else -> Unit
        }
    }
}

val AppState.baseExpression: List<Symbol>
    get() = input.ifEmpty { result }
val AppState.completionExpression: List<Symbol>
    get() = List(NestingDepthTracker(input).openGroupCount) {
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

fun AppState.applyHistoryEntry(
    id: String,
): AppStateUpdateResult {
    val symbols: List<Symbol> = historyEntries
        .firstOrNull { entry -> entry.id == id }
        ?.result
        ?: return AppStateUpdateResult.HistoryEntryNotFound

    if (!hasInput) {
        return applyResult(symbols)
    }

    if (!canAppend(symbols)) {
        return AppStateUpdateResult.HistoryEntryInsertionNotAllowed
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

fun AppState.removeLastExpressionSymbol(): AppStateUpdateResult =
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
    canAppend(
        symbol = symbol,
        nestingDepthTracker = { NestingDepthTracker(input) },
    )

fun AppState.canAppend(
    symbols: List<Symbol>,
): Boolean {
    if (symbols.isEmpty()) {
        return true
    }

    if (symbols.size == 1) {
        return canAppend(symbols[0])
    }

    val tempInput: MutableList<Symbol> = input.toMutableList()
    val tempState: AppState = copy(input = tempInput)
    val nestingDepthTracker = NestingDepthTracker(input)

    for (symbol in symbols) {
        if (!tempState.canAppend(
                symbol = symbol,
                nestingDepthTracker = { nestingDepthTracker },
            )
        ) {
            return false
        }

        tempInput.add(symbol)
        nestingDepthTracker.advance(symbol)
    }

    return true
}

private fun AppState.canAppend(
    symbol: Symbol,
    nestingDepthTracker: () -> NestingDepthTracker,
): Boolean {
    val previous: Symbol? = input.lastOrNull()

    return when (symbol) {
        is Symbol.Numeric.Point ->
            symbol.isAppendableAfter(previous) &&
                    input.takeLastWhile { joiningSymbol -> joiningSymbol is Symbol.Numeric }
                        .none { joiningSymbol -> joiningSymbol is Symbol.Numeric.Point }

        is Symbol.PrefixFunction,
        is Symbol.GroupStart ->
            symbol.isAppendableAfter(previous) &&
                    nestingDepthTracker().depth < MAX_NESTING_DEPTH

        is Symbol.GroupEnd ->
            symbol.isAppendableAfter(previous) &&
                    nestingDepthTracker().openGroupCount > 0

        is Symbol.Operator.Power ->
            symbol.isAppendableAfter(previous ?: result.lastOrNull()) &&
                    nestingDepthTracker().depth < MAX_NESTING_DEPTH

        is Symbol.Operator,
        is Symbol.PostfixOperator ->
            symbol.isAppendableAfter(previous ?: result.lastOrNull())

        else ->
            symbol.isAppendableAfter(previous)
    }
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
