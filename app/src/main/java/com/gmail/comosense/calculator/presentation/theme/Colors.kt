package com.gmail.comosense.calculator.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
internal data class SettingsScreenColors(
    val background: Color,
    val label: Color,
    val subLabel: Color,
    val picker: Color,
    val backButtonContainer: Color,
    val backButtonContent: Color,
)

@Immutable
internal data class HistoryScreenColors(
    val background: Color,
    val emptyState: Color,
    val entryContainer: Color,
    val entryContent: Color,
    val entryExpression: Color,
    val entryResult: Color,
    val deleteEntryContainer: Color,
    val deleteEntryContent: Color,
    val deleteEntryIcon: Color,
    val deleteEntryExpression: Color,
    val deleteEntryResult: Color,
    val backButtonContainer: Color,
    val backButtonContent: Color,
    val cancelButtonContainer: Color,
    val cancelButtonContent: Color,
    val clearButtonContainer: Color,
    val clearButtonContent: Color,
    val clearDialogIcon: Color,
)

@Immutable
internal data class CalculatorScreenColors(
    val background: Color,
    val expression: Color,
    val expressionInCalculating: Color,
    val expressionBlinkBackground: Color,
    val digitKeyContainer: Color,
    val digitKeyContent: Color,
    val operatorKeyContainer: Color,
    val operatorKeyContent: Color,
    val commandKeyContainer: Color,
    val commandKeyContent: Color,
    val modeKeyContainer: Color,
    val modeKeyContent: Color,
    val cancelButton: Color,
    val keySwitcher: Color,
)

@Immutable
internal data class AppColors(
    val settingsScreen: SettingsScreenColors,
    val historyScreen: HistoryScreenColors,
    val calculatorScreen: CalculatorScreenColors,
)
