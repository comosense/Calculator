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

internal enum class AppViewModelError {
    HistoryEntryNotFound,
    HistoryEntryNotAppendable,
    ExpressionTooLarge,
    InvalidInput,
}

internal sealed interface AppAction {
    data class SetPrecision(
        val value: Int,
    ) : AppAction

    data class ApplyHistoryEntry(
        val id: String,
    ) : AppAction

    data class DeleteHistoryEntry(
        val id: String,
    ) : AppAction

    data object ClearHistory : AppAction

    data object Calculate : AppAction

    data object CancelCalculation : AppAction

    data class AppendExpressionSymbol(
        val symbol: Symbol,
    ) : AppAction

    data class AppendExpressionSymbols(
        val symbols: List<Symbol>,
    ) : AppAction

    data object ClearExpression : AppAction

    data object RemoveLastExpressionSymbol : AppAction

    data object ToggleAngleMode : AppAction
}

internal class AppViewModel(
    private val settingsRepository: SettingsRepository,
    private val historyRepository: HistoryRepository,
) : ViewModel() {
    internal class Factory(
        private val application: Application,
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(
            modelClass: Class<T>,
        ): T {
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
                "Unknown ViewModel class: ${modelClass.name}",
            )
        }
    }

    private data class AppStateTransition(
        val state: AppState,
        val event: AppEvent? = null,
    )

    private val _appState: MutableStateFlow<AppState> = MutableStateFlow(AppState())
    private val _appEvents: Channel<AppEvent> = Channel(
        capacity = Channel.BUFFERED,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    @Volatile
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
            historyRepository.historyEntries.collect { entries ->
                _appState.update { state ->
                    state.copy(
                        historyEntries = entries,
                    )
                }
            }
        }
    }

    val appState: StateFlow<AppState> = _appState.asStateFlow()
    val appEvents: Flow<AppEvent> = _appEvents.receiveAsFlow()

    override fun onCleared() {
        _appEvents.close()
    }

    fun onAppAction(
        action: AppAction,
    ) {
        if (_appState.value.isCalculating && !action.isAllowedWhileCalculating()) {
            return
        }

        when (action) {
            is AppAction.SetPrecision -> updatePrecision(action.value)
            is AppAction.ApplyHistoryEntry -> applyHistoryEntry(action.id)
            is AppAction.DeleteHistoryEntry -> deleteHistoryEntry(action.id)
            is AppAction.ClearHistory -> clearHistory()
            is AppAction.Calculate -> calculate()
            is AppAction.CancelCalculation -> cancelCalculation()
            is AppAction.AppendExpressionSymbol -> appendExpression(action.symbol)
            is AppAction.AppendExpressionSymbols -> appendExpression(action.symbols)
            is AppAction.ClearExpression -> clearExpression()
            is AppAction.RemoveLastExpressionSymbol -> removeLastExpressionSymbol()
            is AppAction.ToggleAngleMode -> toggleAngleMode()
        }
    }

    private fun AppAction.isAllowedWhileCalculating(): Boolean =
        when (this) {
            is AppAction.CancelCalculation -> true
            else -> false
        }

    private fun updatePrecision(
        value: Int,
    ) {
        launchSettingsRepositoryAction {
            settingsRepository.updatePrecision(value)
        }
    }

    private fun applyHistoryEntry(
        id: String,
    ) {
        updateAppState { state -> state.applyHistoryEntry(id) }
    }

    private fun deleteHistoryEntry(
        id: String,
    ) {
        launchHistoryRepositoryAction {
            historyRepository.deleteHistoryEntry(id)
        }
    }

    private fun clearHistory() {
        launchHistoryRepositoryAction {
            historyRepository.clearHistory()
        }
    }

    private fun calculate() {
        val currentState: AppState = _appState.value

        if (!currentState.hasInput || currentState.isCalculating) {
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
                is Result.Ok -> {
                    calculatedResult.value
                }

                is Result.Err -> {
                    _appEvents.trySend(AppEvent.Error.Calculator(calculatedResult.error))
                    return@launch
                }
            }

            val updateResult: AppStateUpdateResult = updateAppState { state ->
                when (val applied: AppStateUpdateResult = state.applyResult(result)) {
                    is AppStateUpdateResult.Success -> {
                        AppStateUpdateResult.Success(
                            state = applied.state.copy(
                                isCalculating = false,
                            ),
                        )
                    }

                    else -> {
                        applied
                    }
                }
            }

            if (updateResult is AppStateUpdateResult.Success) {
                launchHistoryRepositoryAction(
                    successEvent = AppEvent.HistoryEntryAdded,
                ) {
                    historyRepository.addHistoryEntry(
                        expression = expression,
                        result = result,
                    )
                }
            }
        }

        calculateJob = job
        job.invokeOnCompletion {
            if (calculateJob === job) {
                calculateJob = null

                _appState.update { state ->
                    state.copy(
                        isCalculating = false,
                    )
                }
            }
        }

        job.start()
    }

    private fun cancelCalculation() {
        calculateJob?.cancel()
    }

    private fun appendExpression(
        symbol: Symbol,
    ) {
        appendExpression(listOf(symbol))
    }

    private fun appendExpression(
        symbols: List<Symbol>,
    ) {
        updateAppState { state -> state.appendExpression(symbols) }
    }

    private fun clearExpression() {
        updateAppState { state -> state.clearExpression() }
    }

    private fun removeLastExpressionSymbol() {
        updateAppState { state -> state.removeLastExpressionSymbol() }
    }

    private fun toggleAngleMode() {
        updateAppState { state -> state.toggleAngleMode() }
    }

    private inline fun updateAppState(
        crossinline update: (AppState) -> AppStateUpdateResult,
    ): AppStateUpdateResult {
        while (true) {
            val state: AppState = _appState.value
            val result: AppStateUpdateResult = update(state)
            val nextTransition: AppStateTransition = resolveAppStateUpdate(
                state = state,
                appStateUpdateResult = result,
            )

            if (_appState.compareAndSet(
                    expect = state,
                    update = nextTransition.state,
                )
            ) {
                nextTransition.event?.let { event ->
                    _appEvents.trySend(event)
                }

                return result
            }
        }
    }

    private fun resolveAppStateUpdate(
        state: AppState,
        appStateUpdateResult: AppStateUpdateResult,
    ): AppStateTransition =
        when (appStateUpdateResult) {
            is AppStateUpdateResult.Success -> {
                AppStateTransition(
                    state = appStateUpdateResult.state,
                )
            }

            is AppStateUpdateResult.HistoryEntryNotFound -> {
                AppStateTransition(
                    state = state,
                    event = AppEvent.Error.AppViewModel(
                        error = AppViewModelError.HistoryEntryNotFound,
                    ),
                )
            }

            is AppStateUpdateResult.HistoryEntryNotAppendable -> {
                AppStateTransition(
                    state = state,
                    event = AppEvent.Error.AppViewModel(
                        error = AppViewModelError.HistoryEntryNotAppendable,
                    ),
                )
            }

            is AppStateUpdateResult.ExpressionTooLarge -> {
                AppStateTransition(
                    state = state,
                    event = AppEvent.Error.AppViewModel(
                        error = AppViewModelError.ExpressionTooLarge,
                    ),
                )
            }

            is AppStateUpdateResult.InvalidInput -> {
                AppStateTransition(
                    state = state,
                    event = AppEvent.Error.AppViewModel(
                        error = AppViewModelError.InvalidInput,
                    ),
                )
            }
        }

    private fun launchSettingsRepositoryAction(
        successEvent: AppEvent? = null,
        action: suspend () -> Result<Unit, SettingsRepositoryError>,
    ) {
        launchRepositoryAction(
            action = action,
            toAppEvent = { result ->
                when (result) {
                    is Result.Ok -> successEvent
                    is Result.Err -> AppEvent.Error.SettingsRepository(result.error)
                }
            },
        )
    }

    private fun launchHistoryRepositoryAction(
        successEvent: AppEvent? = null,
        action: suspend () -> Result<Unit, HistoryRepositoryError>,
    ) {
        launchRepositoryAction(
            action = action,
            toAppEvent = { result ->
                when (result) {
                    is Result.Ok -> successEvent
                    is Result.Err -> AppEvent.Error.HistoryRepository(result.error)
                }
            },
        )
    }

    private fun <E> launchRepositoryAction(
        action: suspend () -> Result<Unit, E>,
        toAppEvent: (Result<Unit, E>) -> AppEvent?,
    ) {
        viewModelScope.launch {
            toAppEvent(action())?.let { event ->
                _appEvents.trySend(event)
            }
        }
    }
}
