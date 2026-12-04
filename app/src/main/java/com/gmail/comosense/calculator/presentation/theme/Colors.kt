package com.gmail.comosense.calculator.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class SettingsScreenColors(
    val background: Color,
    val label: Color,
    val subLabel: Color,
    val picker: Color,
    val backButtonContainer: Color,
    val backButtonContent: Color,
)

@Immutable
data class HistoryScreenColors(
    val background: Color,
    val emptyState: Color,
    val historyEntryContainer: Color,
    val historyEntryContent: Color,
    val historyEntryExpression: Color,
    val historyEntryResult: Color,
    val deleteHistoryEntryContainer: Color,
    val deleteHistoryEntryContent: Color,
    val deleteHistoryEntryIcon: Color,
    val deleteHistoryEntryExpression: Color,
    val deleteHistoryEntryResult: Color,
    val backButtonContainer: Color,
    val backButtonContent: Color,
    val clearHistoryButtonContainer: Color,
    val clearHistoryButtonContent: Color,
)

@Immutable
data class CalculatorScreenColors(
    val background: Color,
    val expression: Color,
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
