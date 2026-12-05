package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.data.HistoryRepositoryError
import com.gmail.comosense.calculator.data.SettingsRepositoryError
import com.gmail.comosense.calculator.domain.CalculatorError

internal sealed interface AppEvent {
    sealed interface Error : AppEvent {
        data class AppViewModel(
            val error: AppViewModelError,
        ) : Error

        data class SettingsRepository(
            val error: SettingsRepositoryError,
        ) : Error

        data class HistoryRepository(
            val error: HistoryRepositoryError,
        ) : Error

        data class Calculator(
            val error: CalculatorError,
        ) : Error
    }

    data object HistoryEntryAdded : AppEvent
}
