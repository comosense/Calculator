package com.gmail.comosense.calculator.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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

internal object AppTheme {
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
internal fun AppTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme {
        val background: Color = MaterialTheme.colorScheme.background
        val onBackground: Color = MaterialTheme.colorScheme.onBackground
        val primaryContainer: Color = MaterialTheme.colorScheme.primaryContainer
        val onPrimaryContainer: Color = MaterialTheme.colorScheme.onPrimaryContainer
        val primary: Color = MaterialTheme.colorScheme.primary
        val primaryDim: Color = MaterialTheme.colorScheme.primaryDim
        val surfaceContainer: Color = MaterialTheme.colorScheme.surfaceContainer
        val surfaceContainerLow: Color = MaterialTheme.colorScheme.surfaceContainerLow
        val onSurface: Color = MaterialTheme.colorScheme.onSurface
        val tertiaryContainer: Color = MaterialTheme.colorScheme.tertiaryContainer
        val onTertiaryContainer: Color = MaterialTheme.colorScheme.onTertiaryContainer
        val tertiary: Color = MaterialTheme.colorScheme.tertiary
        val tertiaryDim: Color = MaterialTheme.colorScheme.tertiaryDim
        val errorContainer: Color = MaterialTheme.colorScheme.errorContainer
        val onErrorContainer: Color = MaterialTheme.colorScheme.onErrorContainer

        val settingsScreenColors = SettingsScreenColors(
            background = background,
            label = onBackground,
            subLabel = onBackground.copy(alpha = 0.5f),
            picker = onBackground,
            backButtonContainer = primaryContainer,
            backButtonContent = onPrimaryContainer,
        )
        val historyScreenColors = HistoryScreenColors(
            background = background,
            emptyState = onBackground.copy(alpha = 0.5f),
            entryContainer = surfaceContainerLow,
            entryContent = onSurface,
            entryExpression = onSurface.copy(alpha = 0.5f),
            entryResult = onSurface,
            deleteEntryContainer = tertiaryContainer,
            deleteEntryContent = onTertiaryContainer,
            deleteEntryIcon = tertiaryDim,
            deleteEntryExpression = onTertiaryContainer.copy(alpha = 0.5f),
            deleteEntryResult = onTertiaryContainer,
            backButtonContainer = primaryContainer,
            backButtonContent = onPrimaryContainer,
            clearButtonContainer = errorContainer,
            clearButtonContent = onErrorContainer,
        )
        val calculatorScreenColors = CalculatorScreenColors(
            background = background,
            expression = onBackground,
            expressionBlinkBackground = primaryDim,
            digitKeyContainer = background,
            digitKeyContent = onBackground,
            operatorKeyContainer = surfaceContainerLow,
            operatorKeyContent = onSurface,
            commandKeyContainer = surfaceContainer,
            commandKeyContent = onSurface,
            modeKeyContainer = background,
            modeKeyContent = onBackground.copy(alpha = 0.5f),
            cancelButton = primary,
            keySwitcher = tertiary,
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
