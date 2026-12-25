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

private val LocalColors: ProvidableCompositionLocal<AppColors> =
    staticCompositionLocalOf {
        error("AppColors is not provided")
    }
private val LocalDimensions: ProvidableCompositionLocal<AppDimensions> =
    staticCompositionLocalOf {
        error("AppDimensions is not provided")
    }

internal object AppTheme {
    val settingsScreenColors: SettingsScreenColors
        @Composable
        @ReadOnlyComposable
        get() = LocalColors.current.settingsScreen
    val historyScreenColors: HistoryScreenColors
        @Composable
        @ReadOnlyComposable
        get() = LocalColors.current.historyScreen
    val calculatorScreenColors: CalculatorScreenColors
        @Composable
        @ReadOnlyComposable
        get() = LocalColors.current.calculatorScreen
    val settingsScreenDimensions: SettingsScreenDimensions
        @Composable
        @ReadOnlyComposable
        get() = LocalDimensions.current.settingsScreen
    val historyScreenDimensions: HistoryScreenDimensions
        @Composable
        @ReadOnlyComposable
        get() = LocalDimensions.current.historyScreen
    val calculatorScreenDimensions: CalculatorScreenDimensions
        @Composable
        @ReadOnlyComposable
        get() = LocalDimensions.current.calculatorScreen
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
        val error: Color = MaterialTheme.colorScheme.error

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
            entryExpression = onSurface.copy(alpha = 0.625f),
            entryResult = onSurface,
            deleteEntryContainer = tertiaryContainer,
            deleteEntryContent = onTertiaryContainer,
            deleteEntryIcon = tertiaryDim.copy(alpha = 0.375f),
            deleteEntryExpression = onTertiaryContainer.copy(alpha = 0.625f),
            deleteEntryResult = onTertiaryContainer,
            backButtonContainer = primaryContainer,
            backButtonContent = onPrimaryContainer,
            cancelButtonContainer = tertiaryContainer,
            cancelButtonContent = tertiaryDim,
            clearButtonContainer = errorContainer,
            clearButtonContent = onErrorContainer,
            clearDialogIcon = error,
        )
        val calculatorScreenColors = CalculatorScreenColors(
            background = background,
            expression = onBackground,
            expressionInCalculating = onBackground.copy(alpha = 0.375f),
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
            buttonMinFontSize = 8.sp,
            buttonMaxFontSize = 18.sp,
        )
        val calculatorScreenDimensions = CalculatorScreenDimensions(
            expressionMinFontSize = 16.sp,
            expressionMaxFontSize = 32.sp,
            keyMinFontSize = 8.sp,
            keyMaxFontSize = 18.sp,
            keySpacing = 2.dp,
            keyIconSize = 20.dp,
            keyIconSizeLarge = 26.dp,
        )
        val appColors = AppColors(
            settingsScreen = settingsScreenColors,
            historyScreen = historyScreenColors,
            calculatorScreen = calculatorScreenColors,
        )
        val appDimensions = AppDimensions(
            settingsScreen = settingsScreenDimensions,
            historyScreen = historyScreenDimensions,
            calculatorScreen = calculatorScreenDimensions,
        )

        CompositionLocalProvider(
            LocalColors provides appColors,
            LocalDimensions provides appDimensions,
        ) {
            content()
        }
    }
}
