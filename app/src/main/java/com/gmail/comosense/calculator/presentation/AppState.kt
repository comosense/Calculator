package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.data.HistoryEntry
import com.gmail.comosense.calculator.data.Settings
import com.gmail.comosense.calculator.domain.Symbol

internal data class AppState(
    val settings: Settings = Settings(),
    val historyEntries: List<HistoryEntry> = emptyList(),
    val result: List<Symbol> = emptyList(),
    val input: List<Symbol> = emptyList(),
    val isRadians: Boolean = true,
    val isCalculating: Boolean = false,
)
