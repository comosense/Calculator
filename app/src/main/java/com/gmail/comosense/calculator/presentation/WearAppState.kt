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

internal sealed interface AppScreen {
    data object Settings : AppScreen

    data class History(
        val isDeleteMode: Boolean = false,
    ) : AppScreen

    data object Calculator : AppScreen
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
    initialCalculatorState: CalculatorState = CalculatorState(),
) {
    private enum class ScreenKey {
        Settings,
        History,
        Calculator,
        Background,
    }

    var currentScreen: AppScreen by mutableStateOf(initialScreen)
        private set
    var calculatorState: CalculatorState by mutableStateOf(initialCalculatorState)
        private set

    val previousScreen: AppScreen?
        get() = when (val screen: AppScreen = currentScreen) {
            is AppScreen.Settings -> {
                AppScreen.Calculator
            }

            is AppScreen.History -> {
                if (screen.isDeleteMode) {
                    AppScreen.History(isDeleteMode = false)
                } else {
                    AppScreen.Calculator
                }
            }

            is AppScreen.Calculator -> {
                null
            }
        }
    val isSwipeDismissEnabled: Boolean
        get() = previousScreen != null
    val backgroundKey: Any
        get() = when (previousScreen) {
            is AppScreen.Calculator -> ScreenKey.Calculator
            else -> ScreenKey.Background
        }
    val contentKey: Any
        get() = when (currentScreen) {
            is AppScreen.Settings -> ScreenKey.Settings
            is AppScreen.History -> ScreenKey.History
            is AppScreen.Calculator -> ScreenKey.Calculator
        }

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
        if (currentScreen is AppScreen.History) {
            currentScreen = AppScreen.History(
                isDeleteMode = isDeleteMode,
            )
        }
    }

    fun onHistoryEmptyChanged(
        isEmpty: Boolean,
    ) {
        val historyScreen: AppScreen.History = currentScreen as? AppScreen.History ?: return
        if (isEmpty && historyScreen.isDeleteMode) {
            currentScreen = historyScreen.copy(
                isDeleteMode = false,
            )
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
