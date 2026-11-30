package com.gmail.comosense.calculator.presentation

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gmail.comosense.calculator.common.Result
import com.gmail.comosense.calculator.data.HistoryRepository
import com.gmail.comosense.calculator.data.HistoryRepositoryError
import com.gmail.comosense.calculator.data.Settings
import com.gmail.comosense.calculator.data.SettingsRepository
import com.gmail.comosense.calculator.data.SettingsRepositoryError
import com.gmail.comosense.calculator.data.historyDataStore
import com.gmail.comosense.calculator.data.settingsDataStore
import com.gmail.comosense.calculator.domain.CalculatorError
import com.gmail.comosense.calculator.domain.Symbol
import com.gmail.comosense.calculator.domain.calculate
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppViewModelError {
    HistoryNotFound,
    InvalidSymbol,
    ExpressionInsertionNotAllowed,
    ExpressionTooLarge,
}

sealed interface AppAction {
    data class SetPrecision(val value: Int) : AppAction
    data class SelectHistory(val id: String) : AppAction
    data class DeleteHistory(val id: String) : AppAction
    data object DeleteAllHistory : AppAction
    data object Calculate : AppAction
    data object CancelCalculation : AppAction
    data class Input(val symbol: Symbol) : AppAction
    data class InputMultiple(val symbols: List<Symbol>) : AppAction
    data object Clear : AppAction
    data object Backspace : AppAction
    data object ToggleAngleMode : AppAction
}

class AppViewModel(
    private val settingsRepository: SettingsRepository,
    private val historyRepository: HistoryRepository,
) : ViewModel() {
    class Factory(
        private val application: Application,
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (AppViewModel::class.java.isAssignableFrom(modelClass)) {
                @Suppress("UNCHECKED_CAST")
                return AppViewModel(
                    settingsRepository = SettingsRepository(
                        dataStore = application.settingsDataStore,
                    ),
                    historyRepository = HistoryRepository(
                        dataStore = application.historyDataStore,
                    ),
                ) as T
            }
            throw IllegalArgumentException(
                "Unknown ViewModel class: ${modelClass.name}"
            )
        }
    }

    private data class AppStateTransition(
        val state: AppState,
        val event: AppEvent? = null,
    )

    private val _appState: MutableStateFlow<AppState> = MutableStateFlow(AppState())
    private val _appEvent: Channel<AppEvent> = Channel(
        capacity = Channel.BUFFERED,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private var calculateJob: Job? = null

    init {
        launchSettingsRepositoryAction {
            settingsRepository.repairInvalidSettings()
        }

        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _appState.update { state ->
                    state.copy(
                        settings = settings,
                    )
                }
            }
        }

        viewModelScope.launch {
            historyRepository.histories.collect { histories ->
                _appState.update { state ->
                    state.copy(
                        histories = histories,
                    )
                }
            }
        }
    }

    val appState: StateFlow<AppState> = _appState.asStateFlow()
    val appEvent: Flow<AppEvent> = _appEvent.receiveAsFlow()

    override fun onCleared() {
        super.onCleared()
        _appEvent.close()
    }

    fun onAppAction(
        appAction: AppAction,
    ) {
        if (_appState.value.isCalculating &&
            !appAction.isAllowedWhileCalculating()
        ) {
            return
        }

        when (appAction) {
            is AppAction.SetPrecision -> updatePrecision(appAction.value)
            is AppAction.SelectHistory -> selectHistory(appAction.id)
            is AppAction.DeleteHistory -> deleteHistory(appAction.id)
            is AppAction.DeleteAllHistory -> deleteAllHistory()
            is AppAction.Calculate -> calculate()
            is AppAction.CancelCalculation -> cancelCalculation()
            is AppAction.Input -> input(appAction.symbol)
            is AppAction.InputMultiple -> inputMultiple(appAction.symbols)
            is AppAction.Clear -> clear()
            is AppAction.Backspace -> backspace()
            is AppAction.ToggleAngleMode -> toggleAngleMode()
        }
    }

    private fun AppAction.isAllowedWhileCalculating(): Boolean =
        when (this) {
            is AppAction.CancelCalculation,
            is AppAction.DeleteHistory,
            is AppAction.DeleteAllHistory,
            is AppAction.SetPrecision -> true

            else -> false
        }

    private fun updatePrecision(
        value: Int,
    ) =
        launchSettingsRepositoryAction {
            settingsRepository.updatePrecision(value)
        }

    private fun selectHistory(
        id: String,
    ) =
        updateAppState { state ->
            resolveAppStateUpdate(
                state = state,
                appStateUpdateResult = state.applyHistory(id),
            )
        }

    private fun deleteHistory(
        id: String,
    ) =
        launchHistoryRepositoryAction {
            historyRepository.deleteHistory(id)
        }

    private fun deleteAllHistory() =
        launchHistoryRepositoryAction {
            historyRepository.deleteAllHistory()
        }

    private fun calculate() {
        val currentState: AppState = _appState.value

        if (!currentState.hasInput() || currentState.isCalculating) {
            return
        }

        val settings: Settings = currentState.settings
        val expression: List<Symbol> = currentState.expression
        val isRadians: Boolean = currentState.isRadians

        if (!_appState.compareAndSet(
                expect = currentState,
                update = currentState.copy(
                    isCalculating = true,
                ),
            )
        ) {
            return
        }

        val job: Job = viewModelScope.launch(
            start = CoroutineStart.LAZY,
        ) {
            try {
                val calculatedResult: Result<List<Symbol>, CalculatorError> =
                    withContext(Dispatchers.Default) {
                        calculate(
                            expression = expression,
                            isRadians = isRadians,
                            precision = settings.precision,
                        )
                    }

                currentCoroutineContext().ensureActive()

                val result: List<Symbol> = when (calculatedResult) {
                    is Result.Ok ->
                        calculatedResult.value

                    is Result.Err -> {
                        _appEvent.trySend(AppEvent.Error.CalculatorError(calculatedResult.error))
                        return@launch
                    }
                }

                updateAppState { state ->
                    resolveAppStateUpdate(
                        state = state,
                        appStateUpdateResult = state.applyResult(result),
                    )
                }

                launchHistoryRepositoryAction(
                    successEvent = AppEvent.HistoryAdded,
                ) {
                    historyRepository.addHistory(
                        expression = expression,
                        result = result,
                    )
                }
            } finally {
                finishCalculation(coroutineContext[Job])
            }
        }

        calculateJob = job
        job.start()
    }

    private fun cancelCalculation() =
        calculateJob?.cancel()

    private fun finishCalculation(job: Job?) {
        if (calculateJob !== job) {
            return
        }

        calculateJob = null

        _appState.update { state ->
            state.copy(
                isCalculating = false,
            )
        }
    }

    private fun input(
        symbol: Symbol,
    ) =
        inputMultiple(listOf(symbol))

    private fun inputMultiple(
        symbols: List<Symbol>,
    ) =
        updateAppState { state ->
            resolveAppStateUpdate(
                state = state,
                appStateUpdateResult = state.appendExpression(symbols),
            )
        }

    private fun clear() =
        updateAppState { state ->
            resolveAppStateUpdate(
                state = state,
                appStateUpdateResult = state.clearExpression(),
            )
        }

    private fun backspace() =
        updateAppState { state ->
            resolveAppStateUpdate(
                state = state,
                appStateUpdateResult = state.dropLastExpressionSymbol(),
            )
        }

    private fun toggleAngleMode() =
        updateAppState { state ->
            resolveAppStateUpdate(
                state = state,
                appStateUpdateResult = state.toggleAngleMode(),
            )
        }

    private inline fun updateAppState(
        crossinline transition: (AppState) -> AppStateTransition,
    ) {
        while (true) {
            val state: AppState = _appState.value
            val nextTransition: AppStateTransition = transition(state)

            if (_appState.compareAndSet(
                    expect = state,
                    update = nextTransition.state,
                )
            ) {
                nextTransition.event?.let { event ->
                    _appEvent.trySend(event)
                }

                return
            }
        }
    }

    private fun resolveAppStateUpdate(
        state: AppState,
        appStateUpdateResult: AppStateUpdateResult,
    ): AppStateTransition =
        when (appStateUpdateResult) {
            is AppStateUpdateResult.Success ->
                AppStateTransition(
                    state = appStateUpdateResult.state,
                )

            is AppStateUpdateResult.ExpressionTooLarge ->
                AppStateTransition(
                    state = state,
                    event = AppEvent.Error.AppViewModelError(
                        AppViewModelError.ExpressionTooLarge,
                    ),
                )

            is AppStateUpdateResult.InvalidSymbol ->
                AppStateTransition(
                    state = state,
                    event = AppEvent.Error.AppViewModelError(
                        AppViewModelError.InvalidSymbol,
                    ),
                )

            is AppStateUpdateResult.ExpressionInsertionNotAllowed ->
                AppStateTransition(
                    state = state,
                    event = AppEvent.Error.AppViewModelError(
                        AppViewModelError.ExpressionInsertionNotAllowed,
                    ),
                )

            is AppStateUpdateResult.HistoryNotFound ->
                AppStateTransition(
                    state = state,
                    event = AppEvent.Error.AppViewModelError(
                        AppViewModelError.HistoryNotFound,
                    ),
                )
        }

    private fun launchSettingsRepositoryAction(
        successEvent: AppEvent? = null,
        action: suspend () -> Result<Unit, SettingsRepositoryError>,
    ) =
        launchRepositoryAction(
            action = action,
            toAppEvent = { result ->
                when (result) {
                    is Result.Ok -> successEvent
                    is Result.Err -> AppEvent.Error.SettingsRepositoryError(result.error)
                }
            },
        )

    private fun launchHistoryRepositoryAction(
        successEvent: AppEvent? = null,
        action: suspend () -> Result<Unit, HistoryRepositoryError>,
    ) =
        launchRepositoryAction(
            action = action,
            toAppEvent = { result ->
                when (result) {
                    is Result.Ok -> successEvent
                    is Result.Err -> AppEvent.Error.HistoryRepositoryError(result.error)
                }
            },
        )

    private fun <E> launchRepositoryAction(
        action: suspend () -> Result<Unit, E>,
        toAppEvent: (Result<Unit, E>) -> AppEvent?,
    ) =
        viewModelScope.launch {
            toAppEvent(action())?.let { event ->
                _appEvent.trySend(event)
            }
        }
}
