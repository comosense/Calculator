package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.domain.Symbol

internal sealed interface AppAction {
    data class SetPrecision(
        val value: Int,
    ) : AppAction

    data class ApplyHistoryEntry(
        val id: String,
    ) : AppAction

    data class DeleteHistoryEntry(
        val id: String,
    ) : AppAction

    data object ClearHistory : AppAction

    data object Calculate : AppAction

    data object CancelCalculation : AppAction

    data class AppendExpressionSymbol(
        val symbol: Symbol,
    ) : AppAction

    data class AppendExpressionSymbols(
        val symbols: List<Symbol>,
    ) : AppAction

    data object ClearExpression : AppAction

    data object RemoveLastExpressionSymbol : AppAction

    data object ToggleAngleMode : AppAction
}
