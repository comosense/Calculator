package com.gmail.comosense.calculator.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit

@Immutable
internal data class SettingsScreenDimensions(
    val labelMinFontSize: TextUnit,
    val labelMaxFontSize: TextUnit,
    val subLabelMinFontSize: TextUnit,
    val subLabelMaxFontSize: TextUnit,
    val pickerFontSize: TextUnit,
)

@Immutable
internal data class HistoryScreenDimensions(
    val textFontSize: TextUnit,
    val expressionFontSize: TextUnit,
    val resultFontSize: TextUnit,
    val buttonMinFontSize: TextUnit,
    val buttonMaxFontSize: TextUnit,
)

@Immutable
internal data class CalculatorScreenDimensions(
    val expressionMinFontSize: TextUnit,
    val expressionMaxFontSize: TextUnit,
    val keyMinFontSize: TextUnit,
    val keyMaxFontSize: TextUnit,
    val keySpacing: Dp,
    val keyIconSize: Dp,
    val keyIconSizeLarge: Dp,
)

@Immutable
internal data class AppDimensions(
    val settingsScreen: SettingsScreenDimensions,
    val historyScreen: HistoryScreenDimensions,
    val calculatorScreen: CalculatorScreenDimensions,
)
