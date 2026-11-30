package com.gmail.comosense.calculator.presentation

sealed interface AppEvent {
    sealed interface Error : AppEvent {
        data class AppViewModelError(
            val appViewModelError: com.gmail.comosense.calculator.presentation.AppViewModelError,
        ) : Error

        data class SettingsRepositoryError(
            val settingsRepositoryError: com.gmail.comosense.calculator.data.SettingsRepositoryError,
        ) : Error

        data class HistoryRepositoryError(
            val historyRepositoryError: com.gmail.comosense.calculator.data.HistoryRepositoryError,
        ) : Error

        data class CalculatorError(
            val calculatorError: com.gmail.comosense.calculator.domain.CalculatorError,
        ) : Error
    }

    data object HistoryAdded : AppEvent
}
