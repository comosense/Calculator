package com.gmail.comosense.calculator.presentation

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.wear.compose.foundation.SwipeToDismissBoxState
import androidx.wear.compose.foundation.SwipeToDismissValue
import androidx.wear.compose.foundation.rememberSwipeToDismissBoxState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.SwipeToDismissBox
import com.gmail.comosense.calculator.R
import com.gmail.comosense.calculator.data.HistoryRepositoryError
import com.gmail.comosense.calculator.data.SettingsRepositoryError
import com.gmail.comosense.calculator.domain.CalculatorError
import com.gmail.comosense.calculator.presentation.theme.AppTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

internal enum class AppScreen {
    Settings,
    History,
    Calculator,
}

@Composable
fun WearApp(
    appState: AppState,
    appEvents: Flow<AppEvent>,
    onAppAction: (AppAction) -> Unit,
    locale: Locale,
) {
    val calculatorEventChannel: Channel<CalculatorEvent> = remember {
        Channel(
            capacity = Channel.BUFFERED,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
    }
    val calculatorEvents: Flow<CalculatorEvent> = remember(calculatorEventChannel) {
        calculatorEventChannel.receiveAsFlow()
    }
    val coroutineScope: CoroutineScope = rememberCoroutineScope()
    val swipeToDismissBoxState: SwipeToDismissBoxState = rememberSwipeToDismissBoxState()
    val symbolFormatter: SymbolFormatter = remember(locale) { SymbolFormatter(locale) }

    var currentScreen: AppScreen by remember { mutableStateOf(AppScreen.Calculator) }
    var isHistoryDeleteMode: Boolean by remember { mutableStateOf(false) }

    fun changeScreen(
        appScreen: AppScreen,
    ) {
        coroutineScope.launch {
            when (appScreen) {
                AppScreen.Calculator ->
                    swipeToDismissBoxState.snapTo(
                        targetValue = SwipeToDismissValue.Dismissed,
                    )

                AppScreen.Settings,
                AppScreen.History -> {
                    swipeToDismissBoxState.snapTo(
                        targetValue = SwipeToDismissValue.Default,
                    )
                    currentScreen = appScreen
                }
            }
        }
    }

    HandleEvent(
        appEvents = appEvents,
        onCalculatorEvent = { event ->
            calculatorEventChannel.trySend(event)
        },
    )

    DisposableEffect(calculatorEventChannel) {
        onDispose {
            calculatorEventChannel.close()
        }
    }

    LaunchedEffect(swipeToDismissBoxState.currentValue) {
        if (swipeToDismissBoxState.currentValue == SwipeToDismissValue.Dismissed) {
            currentScreen = AppScreen.Calculator
            isHistoryDeleteMode = false
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Ltr,
    ) {
        AppScaffold {
            CalculatorScreen(
                appState = appState,
                calculatorEvents = calculatorEvents,
                onAppAction = onAppAction,
                onNavigate = { screen -> changeScreen(screen) },
                symbolFormatter = symbolFormatter,
            )

            AnimatedVisibility(
                visible = (currentScreen != AppScreen.Calculator),
                enter = fadeIn(
                    animationSpec = tween(180),
                ) + scaleIn(
                    initialScale = 0.875f,
                    animationSpec = tween(180),
                ),
                exit = ExitTransition.None,
                modifier = Modifier.fillMaxSize(),
            ) {
                SwipeToDismissBox(
                    state = swipeToDismissBoxState,
                    userSwipeEnabled = !isHistoryDeleteMode,
                    backgroundScrimColor = AppTheme.calculatorScreenColors.background,
                    backgroundKey = "CalculatorScreen",
                    contentKey = currentScreen,
                ) { isBackground ->
                    if (isBackground) {
                        CalculatorScreen(
                            appState = appState,
                            calculatorEvents = emptyFlow(),
                            onAppAction = onAppAction,
                            onNavigate = {},
                            symbolFormatter = symbolFormatter,
                        )
                    } else {
                        val onBack: () -> Unit = { changeScreen(AppScreen.Calculator) }

                        when (currentScreen) {
                            AppScreen.Settings ->
                                SettingsScreen(
                                    settings = appState.settings,
                                    onAppAction = onAppAction,
                                    onBack = onBack,
                                )

                            AppScreen.History ->
                                HistoryScreen(
                                    historyEntries = appState.historyEntries,
                                    onAppAction = onAppAction,
                                    onBack = onBack,
                                    onDeleteModeChanged = { deleteMode ->
                                        isHistoryDeleteMode = deleteMode
                                    },
                                    symbolFormatter = symbolFormatter,
                                )

                            AppScreen.Calculator -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HandleEvent(
    appEvents: Flow<AppEvent>,
    onCalculatorEvent: (CalculatorEvent) -> Unit,
) {
    val context: Context = LocalContext.current
    val view: View = LocalView.current
    val lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
    val currentOnCalculatorEvent: (CalculatorEvent) -> Unit by rememberUpdatedState(
        onCalculatorEvent
    )

    var currentToast: Toast? by remember { mutableStateOf(null) }

    LaunchedEffect(
        appEvents,
        lifecycleOwner,
    ) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            withContext(Dispatchers.Main.immediate) {
                appEvents.collect { event ->
                    when (event) {
                        is AppEvent.Error -> {
                            view.performHapticFeedback(
                                HapticFeedbackConstants.REJECT,
                                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING,
                            )

                            event.messageResourceId()?.let { resId ->
                                currentToast?.cancel()

                                currentToast = Toast.makeText(
                                    context,
                                    resId,
                                    Toast.LENGTH_SHORT,
                                ).apply { show() }
                            }
                        }

                        is AppEvent.HistoryEntryAdded ->
                            currentOnCalculatorEvent(CalculatorEvent.HistoryEntryAdded)
                    }
                }
            }
        }
    }
}

private fun AppEvent.Error.messageResourceId(): Int? =
    when (this) {
        is AppEvent.Error.AppViewModel -> error.messageResourceId()
        is AppEvent.Error.SettingsRepository -> error.messageResourceId()
        is AppEvent.Error.HistoryRepository -> error.messageResourceId()
        is AppEvent.Error.Calculator -> error.messageResourceId()
    }

private fun AppViewModelError.messageResourceId(): Int? =
    when (this) {
        AppViewModelError.HistoryEntryNotFound -> R.string.app_view_model_error_history_entry_not_found
        AppViewModelError.HistoryEntryInsertionNotAllowed -> R.string.app_view_model_error_history_entry_insertion_not_allowed
        AppViewModelError.ExpressionTooLarge -> R.string.app_view_model_error_expression_too_large
        AppViewModelError.InvalidInput -> null
    }

private fun SettingsRepositoryError.messageResourceId(): Int? =
    when (this) {
        SettingsRepositoryError.RepairFailed -> null
        SettingsRepositoryError.PrecisionUpdateFailed -> R.string.settings_repository_error_precision_update_failed
    }

private fun HistoryRepositoryError.messageResourceId(): Int =
    when (this) {
        HistoryRepositoryError.AddHistoryEntryFailed -> R.string.history_repository_error_add_history_entry_failed
        HistoryRepositoryError.DeleteHistoryEntryFailed -> R.string.history_repository_error_delete_history_entry_failed
        HistoryRepositoryError.ClearHistoryFailed -> R.string.history_repository_error_clear_history_failed
        HistoryRepositoryError.TooLarge -> R.string.history_repository_error_too_large
        HistoryRepositoryError.InvalidHistoryEntry -> R.string.history_repository_error_invalid_history
    }

private fun CalculatorError.messageResourceId(): Int =
    when (this) {
        CalculatorError.Unsupported -> R.string.calculator_error_unsupported
        CalculatorError.ResultTooLarge -> R.string.calculator_error_result_too_large
        CalculatorError.InvalidExpression -> R.string.calculator_error_invalid_expression
        CalculatorError.DivisionByZero -> R.string.calculator_error_division_by_zero
        CalculatorError.FactorialInvalidArgument -> R.string.calculator_error_factorial_invalid_argument
        CalculatorError.FactorialArgumentTooLarge -> R.string.calculator_error_factorial_argument_too_large
        CalculatorError.SqrtInvalidArgument -> R.string.calculator_error_sqrt_invalid_argument
        CalculatorError.ExpArgumentTooLarge -> R.string.calculator_error_exp_argument_too_large
        CalculatorError.PowInvalidArgument -> R.string.calculator_error_pow_invalid_argument
        CalculatorError.PowExponentTooLarge -> R.string.calculator_error_pow_exponent_too_large
        CalculatorError.LogInvalidArgument -> R.string.calculator_error_log_invalid_argument
        CalculatorError.TanInvalidArgument -> R.string.calculator_error_tan_invalid_argument
        CalculatorError.ArcsinInvalidArgument -> R.string.calculator_error_arcsin_invalid_argument
        CalculatorError.ArccosInvalidArgument -> R.string.calculator_error_arccos_invalid_argument
        CalculatorError.CalculationLimitExceeded -> R.string.calculator_error_calculation_limit_exceeded
        CalculatorError.Arithmetic -> R.string.calculator_error_arithmetic
    }
