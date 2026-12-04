package com.gmail.comosense.calculator.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.MaterialTheme

private val LocalSettingsScreenColors: ProvidableCompositionLocal<SettingsScreenColors> =
    staticCompositionLocalOf {
        error("SettingsScreenColors is not provided")
    }
private val LocalHistoryScreenColors: ProvidableCompositionLocal<HistoryScreenColors> =
    staticCompositionLocalOf {
        error("HistoryScreenColors is not provided")
    }
private val LocalCalculatorScreenColors: ProvidableCompositionLocal<CalculatorScreenColors> =
    staticCompositionLocalOf {
        error("CalculatorScreenColors is not provided")
    }
private val LocalSettingsScreenDimensions: ProvidableCompositionLocal<SettingsScreenDimensions> =
    staticCompositionLocalOf {
        error("SettingsScreenDimensions is not provided")
    }
private val LocalHistoryScreenDimensions: ProvidableCompositionLocal<HistoryScreenDimensions> =
    staticCompositionLocalOf {
        error("HistoryScreenDimensions is not provided")
    }
private val LocalCalculatorScreenDimensions: ProvidableCompositionLocal<CalculatorScreenDimensions> =
    staticCompositionLocalOf {
        error("CalculatorScreenDimensions is not provided")
    }

object AppTheme {
    val settingsScreenColors: SettingsScreenColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSettingsScreenColors.current
    val historyScreenColors: HistoryScreenColors
        @Composable
        @ReadOnlyComposable
        get() = LocalHistoryScreenColors.current
    val calculatorScreenColors: CalculatorScreenColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCalculatorScreenColors.current
    val settingsScreenDimensions: SettingsScreenDimensions
        @Composable
        @ReadOnlyComposable
        get() = LocalSettingsScreenDimensions.current
    val historyScreenDimensions: HistoryScreenDimensions
        @Composable
        @ReadOnlyComposable
        get() = LocalHistoryScreenDimensions.current
    val calculatorScreenDimensions: CalculatorScreenDimensions
        @Composable
        @ReadOnlyComposable
        get() = LocalCalculatorScreenDimensions.current
}

@Composable
fun AppTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme {
        val settingsScreenColors = SettingsScreenColors(
            background = MaterialTheme.colorScheme.background,
            label = MaterialTheme.colorScheme.onBackground,
            subLabel = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
            picker = MaterialTheme.colorScheme.onBackground,
            backButtonContainer = MaterialTheme.colorScheme.primaryContainer,
            backButtonContent = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        val historyScreenColors = HistoryScreenColors(
            background = MaterialTheme.colorScheme.background,
            emptyState = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
            historyEntryContainer = MaterialTheme.colorScheme.surfaceContainerLow,
            historyEntryContent = MaterialTheme.colorScheme.onSurface,
            historyEntryExpression = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            historyEntryResult = MaterialTheme.colorScheme.onSurface,
            deleteHistoryEntryContainer = MaterialTheme.colorScheme.tertiaryContainer,
            deleteHistoryEntryContent = MaterialTheme.colorScheme.onTertiaryContainer,
            deleteHistoryEntryIcon = MaterialTheme.colorScheme.tertiaryDim,
            deleteHistoryEntryExpression = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.5f),
            deleteHistoryEntryResult = MaterialTheme.colorScheme.onTertiaryContainer,
            backButtonContainer = MaterialTheme.colorScheme.primaryContainer,
            backButtonContent = MaterialTheme.colorScheme.onPrimaryContainer,
            clearHistoryButtonContainer = MaterialTheme.colorScheme.errorContainer,
            clearHistoryButtonContent = MaterialTheme.colorScheme.onErrorContainer,
        )
        val calculatorScreenColors = CalculatorScreenColors(
            background = MaterialTheme.colorScheme.background,
            expression = MaterialTheme.colorScheme.onBackground,
            expressionBlinkBackground = MaterialTheme.colorScheme.primaryDim,
            digitKeyContainer = MaterialTheme.colorScheme.background,
            digitKeyContent = MaterialTheme.colorScheme.onBackground,
            operatorKeyContainer = MaterialTheme.colorScheme.surfaceContainerLow,
            operatorKeyContent = MaterialTheme.colorScheme.onSurface,
            commandKeyContainer = MaterialTheme.colorScheme.surfaceContainer,
            commandKeyContent = MaterialTheme.colorScheme.onSurface,
            modeKeyContainer = MaterialTheme.colorScheme.background,
            modeKeyContent = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
            cancelButton = MaterialTheme.colorScheme.primary,
            keySwitcher = MaterialTheme.colorScheme.tertiary,
        )
        val settingsScreenDimensions = SettingsScreenDimensions(
            labelMinFontSize = 8.sp,
            labelMaxFontSize = 18.sp,
            subLabelMinFontSize = 6.sp,
            subLabelMaxFontSize = 12.sp,
            pickerFontSize = 32.sp,
        )
        val historyScreenDimensions = HistoryScreenDimensions(
            textFontSize = 18.sp,
            expressionFontSize = 16.sp,
            resultFontSize = 18.sp,
            buttonFontSize = 18.sp,
        )
        val calculatorScreenDimensions = CalculatorScreenDimensions(
            expressionMinFontSize = 16.sp,
            expressionMaxFontSize = 32.sp,
            keyMinFontSize = 8.sp,
            keyMaxFontSize = 18.sp,
            keyIconSize = 20.dp,
            keyIconSizeLarge = 26.dp,
        )

        CompositionLocalProvider(
            LocalSettingsScreenColors provides settingsScreenColors,
            LocalHistoryScreenColors provides historyScreenColors,
            LocalCalculatorScreenColors provides calculatorScreenColors,
            LocalSettingsScreenDimensions provides settingsScreenDimensions,
            LocalHistoryScreenDimensions provides historyScreenDimensions,
            LocalCalculatorScreenDimensions provides calculatorScreenDimensions,
        ) {
            content()
        }
    }
}
