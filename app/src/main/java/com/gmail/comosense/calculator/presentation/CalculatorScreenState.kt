package com.gmail.comosense.calculator.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

internal enum class CalculatorKeypad {
    Standard,
    Function,
}

internal data class CalculatorKeypadState(
    val keypad: CalculatorKeypad = CalculatorKeypad.Standard,
    val isInverse: Boolean = false,
)

@Stable
internal class CalculatorScreenState(
    initialKeypadState: CalculatorKeypadState = CalculatorKeypadState(),
) {
    var keypadState: CalculatorKeypadState by mutableStateOf(initialKeypadState)
        private set

    fun toggleKeypad() {
        keypadState = keypadState.copy(
            keypad = when (keypadState.keypad) {
                CalculatorKeypad.Standard -> CalculatorKeypad.Function
                CalculatorKeypad.Function -> CalculatorKeypad.Standard
            },
        )
    }

    fun toggleInverseMode() {
        keypadState = keypadState.copy(
            isInverse = !keypadState.isInverse,
        )
    }
}

@Composable
internal fun rememberCalculatorScreenState(): CalculatorScreenState =
    remember { CalculatorScreenState() }
