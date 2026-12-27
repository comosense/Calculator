package com.gmail.comosense.calculator.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.wear.compose.foundation.SwipeToDismissBoxState
import androidx.wear.compose.foundation.SwipeToDismissValue
import androidx.wear.compose.foundation.rememberSwipeToDismissBoxState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal enum class AppScreen {
    Settings,
    History,
    Calculator,
}

internal enum class CalculatorKeypad {
    Standard,
    Function,
}

internal data class CalculatorState(
    val keypad: CalculatorKeypad = CalculatorKeypad.Standard,
    val isInverse: Boolean = false,
)

@Stable
internal class WearAppState(
    val swipeToDismissBoxState: SwipeToDismissBoxState,
    private val coroutineScope: CoroutineScope,
    initialScreen: AppScreen = AppScreen.Calculator,
    initialHistoryDeleteMode: Boolean = false,
    initialCalculatorState: CalculatorState = CalculatorState(),
) {
    private data object EmptyBackgroundKey

    var currentScreen: AppScreen by mutableStateOf(initialScreen)
        private set
    var isHistoryDeleteMode: Boolean by mutableStateOf(
        initialScreen == AppScreen.History && initialHistoryDeleteMode,
    )
        private set
    var calculatorState: CalculatorState by mutableStateOf(initialCalculatorState)
        private set

    val previousScreen: AppScreen?
        get() = when (currentScreen) {
            AppScreen.Settings -> {
                AppScreen.Calculator
            }

            AppScreen.History -> {
                if (isHistoryDeleteMode) {
                    AppScreen.History
                } else {
                    AppScreen.Calculator
                }
            }

            AppScreen.Calculator -> {
                null
            }
        }
    val isSwipeDismissEnabled: Boolean
        get() = currentScreen != AppScreen.Calculator
    val backgroundKey: Any
        get() = when (previousScreen) {
            AppScreen.Calculator -> AppScreen.Calculator
            else -> EmptyBackgroundKey
        }
    val contentKey: Any
        get() = currentScreen

    fun navigateTo(
        screen: AppScreen,
    ) {
        coroutineScope.launch {
            changeScreen(screen)
        }
    }

    fun navigateBack() {
        navigateTo(AppScreen.Calculator)
    }

    suspend fun onSwipeDismissed() {
        previousScreen?.let { screen ->
            changeScreen(screen)
        }
    }

    fun updateHistoryDeleteMode(
        isDeleteMode: Boolean,
    ) {
        if (currentScreen == AppScreen.History) {
            isHistoryDeleteMode = isDeleteMode
        }
    }

    fun onHistoryEmptyChanged(
        isEmpty: Boolean,
    ) {
        if (currentScreen == AppScreen.History &&
            isEmpty &&
            isHistoryDeleteMode
        ) {
            isHistoryDeleteMode = false
        }
    }

    fun updateCalculatorState(
        transform: (CalculatorState) -> CalculatorState,
    ) {
        calculatorState = transform(calculatorState)
    }

    private suspend fun changeScreen(
        screen: AppScreen,
    ) {
        swipeToDismissBoxState.snapTo(
            targetValue = SwipeToDismissValue.Default,
        )
        currentScreen = screen
        isHistoryDeleteMode = false
    }
}

@Composable
internal fun rememberWearAppState(
    swipeToDismissBoxState: SwipeToDismissBoxState = rememberSwipeToDismissBoxState(),
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
): WearAppState =
    remember(swipeToDismissBoxState, coroutineScope) {
        WearAppState(
            swipeToDismissBoxState = swipeToDismissBoxState,
            coroutineScope = coroutineScope,
        )
    }
