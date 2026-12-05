package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.domain.Symbol

internal class NestingDepthTracker(
    symbols: List<Symbol> = emptyList(),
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
            is Symbol.GroupStart -> {
                groupUnaryCounts.add(0)
            }

            is Symbol.GroupEnd -> {
                if (groupUnaryCounts.size > 1) {
                    groupUnaryCounts.removeAt(groupUnaryCounts.lastIndex)
                }
            }

            is Symbol.PrefixFunction,
            is Symbol.Operator.Power,
            -> {
                groupUnaryCounts[groupUnaryCounts.lastIndex]++
            }

            is Symbol.Operator.Add,
            is Symbol.Operator.Subtract,
            is Symbol.Operator.Multiply,
            is Symbol.Operator.Divide,
            -> {
                groupUnaryCounts[groupUnaryCounts.lastIndex] = 0
            }

            else -> {}
        }
    }
}
