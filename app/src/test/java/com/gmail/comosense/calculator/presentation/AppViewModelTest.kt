package com.gmail.comosense.calculator.presentation

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import com.gmail.comosense.calculator.FakeDataStore
import com.gmail.comosense.calculator.data.HistoryRepository
import com.gmail.comosense.calculator.data.HistoryRepositoryError
import com.gmail.comosense.calculator.data.SettingsConstraints
import com.gmail.comosense.calculator.data.SettingsRepository
import com.gmail.comosense.calculator.data.SettingsRepositoryError
import com.gmail.comosense.calculator.data.proto.HistoryStore
import com.gmail.comosense.calculator.domain.CalculatorError
import com.gmail.comosense.calculator.domain.Symbol
import com.gmail.comosense.calculator.toPlainText
import com.gmail.comosense.calculator.toSymbols
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {
    private data class TestModel(
        val appViewModel: AppViewModel,
        val settingsDataStore: FakeDataStore<Preferences>,
    )

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun init_repairsInvalidPrecisionInSettings() =
        runTest {
            val precisionKey: Preferences.Key<Int> = intPreferencesKey("precision")
            val testModel: TestModel = createTestModel(
                initialPreferences = preferencesOf(precisionKey to 999),
            )

            assertEquals(
                SettingsConstraints.DEFAULT_PRECISION,
                testModel.settingsDataStore.data.first()[precisionKey],
            )
            testModel.appViewModel.appState.value.assertState(
                precision = SettingsConstraints.DEFAULT_PRECISION,
            )
        }

    @Test
    fun calculate_updatesResultAndAddsHistoryEntry() =
        runTest {
            val expression = "2+3*4"
            val result = "14"
            val appViewModel: AppViewModel = createTestModel().appViewModel

            appViewModel.append(expression)
            val settledState: AppState = appViewModel.calculateAndAwaitHistory(
                expectedCount = 1,
            )

            settledState.assertState(
                result = result,
            )
            assertEquals(
                expression,
                settledState.historyEntries.first().expression.toPlainText(),
            )
            assertEquals(
                result,
                settledState.historyEntries.first().result.toPlainText(),
            )
            assertEquals(
                AppEvent.HistoryEntryAdded,
                appViewModel.appEvents.first(),
            )
        }

    @Test
    fun calculate_emitsCalculatorErrorWithoutClearingInput() =
        runTest {
            val expression = "1/0"
            val appViewModel: AppViewModel = createTestModel().appViewModel

            appViewModel.append(expression)
            val settledState: AppState = appViewModel.calculateAndAwait()

            settledState.assertState(
                input = expression,
            )
            assertTrue(
                settledState.historyEntries.isEmpty(),
            )
            assertEquals(
                AppEvent.Error.Calculator(CalculatorError.DivisionByZero),
                appViewModel.appEvents.first(),
            )
        }

    @Test
    fun calculate_ignoresWhenInputIsEmpty() =
        runTest {
            val appViewModel: AppViewModel = createTestModel().appViewModel

            appViewModel.onAppAction(AppAction.Calculate)
            appViewModel.appState.value.assertState()

            appViewModel.append("1+2")
            appViewModel.calculateAndAwaitHistory(expectedCount = 1)
            appViewModel.onAppAction(AppAction.Calculate)
            assertEquals(
                1,
                appViewModel.appState.value.historyEntries.size,
            )
        }

    @Test
    fun actions_areIgnoredWhileCalculating() =
        runTest {
            val appViewModel: AppViewModel = createTestModel(
                testDispatcher = StandardTestDispatcher(testScheduler),
            ).appViewModel
            testScheduler.runCurrent()

            appViewModel.onAppAction(AppAction.AppendExpressionSymbol(Symbol.Numeric.Digit(1)))
            appViewModel.onAppAction(AppAction.Calculate)
            appViewModel.appState.value.assertState(
                input = "1",
                isCalculating = true,
            )

            appViewModel.onAppAction(AppAction.AppendExpressionSymbol(Symbol.Numeric.Digit(2)))
            appViewModel.onAppAction(AppAction.ToggleAngleMode)
            appViewModel.onAppAction(AppAction.ClearExpression)

            appViewModel.appState.value.assertState(
                input = "1",
                isRadians = true,
                isCalculating = true,
            )

            testScheduler.advanceUntilIdle()
            appViewModel.appState.first { state -> !state.isCalculating }
        }

    @Test
    fun calculate_autoClosesOpenParenthesesWhenSavingHistory() =
        runTest {
            val appViewModel: AppViewModel = createTestModel().appViewModel

            appViewModel.append("(1+2")
            val settledState: AppState = appViewModel.calculateAndAwaitHistory(expectedCount = 1)

            settledState.assertState(
                result = "3",
            )
            assertEquals(
                "(1+2)",
                settledState.historyEntries.first().expression.toPlainText(),
            )
        }

    @Test
    fun calculate_cancelStopsCalculationAndPreservesInput() =
        runTest {
            val appViewModel: AppViewModel = createTestModel(
                testDispatcher = StandardTestDispatcher(testScheduler),
            ).appViewModel
            testScheduler.runCurrent()

            appViewModel.append("1+2")
            appViewModel.onAppAction(AppAction.Calculate)
            appViewModel.appState.value.assertState(
                input = "1+2",
                isCalculating = true,
            )

            appViewModel.onAppAction(AppAction.CancelCalculation)
            testScheduler.advanceUntilIdle()

            appViewModel.appState.value.assertState(
                input = "1+2",
                isCalculating = false,
            )
            assertTrue(
                appViewModel.appState.value.historyEntries.isEmpty(),
            )
        }

    @Test
    fun historyActions_applyDeleteAndClearEntries() =
        runTest {
            val appViewModel: AppViewModel = createTestModel().appViewModel

            appViewModel.append("1+2")
            val state1: AppState = appViewModel.calculateAndAwaitHistory(expectedCount = 1)
            val entryId1: String = state1.historyEntries.first().id

            appViewModel.onAppAction(AppAction.ApplyHistoryEntry(entryId1))
            appViewModel.appState.value.assertState(
                result = "3",
            )

            appViewModel.append("4*5")
            appViewModel.calculateAndAwaitHistory(expectedCount = 2)

            appViewModel.onAppAction(AppAction.DeleteHistoryEntry(entryId1))
            assertEquals(
                1,
                appViewModel.appState.value.historyEntries.size,
            )

            appViewModel.onAppAction(AppAction.ClearHistory)
            assertTrue(appViewModel.appState.value.historyEntries.isEmpty())
        }

    @Test
    fun appActions_emitViewModelAndRepositoryErrorEvents() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher()
            Dispatchers.setMain(dispatcher)

            val failingSettingsStore = FakeDataStore(
                initialValue = emptyPreferences(),
                writeError = RuntimeException("settings write error"),
            )
            val failingHistoryStore = FakeDataStore<HistoryStore>(
                initialValue = HistoryStore.getDefaultInstance(),
                writeError = RuntimeException("history write error"),
            )
            val viewModel = AppViewModel(
                settingsRepository = SettingsRepository(failingSettingsStore),
                historyRepository = HistoryRepository(failingHistoryStore),
            )

            viewModel.onAppAction(AppAction.ApplyHistoryEntry("missing"))
            assertEquals(
                AppEvent.Error.AppViewModel(AppViewModelError.HistoryEntryNotFound),
                viewModel.appEvents.first(),
            )

            viewModel.onAppAction(AppAction.SetPrecision(32))
            assertEquals(
                AppEvent.Error.SettingsRepository(SettingsRepositoryError.PrecisionUpdateFailed),
                viewModel.appEvents.first(),
            )

            viewModel.onAppAction(AppAction.ClearHistory)
            assertEquals(
                AppEvent.Error.HistoryRepository(HistoryRepositoryError.ClearHistoryFailed),
                viewModel.appEvents.first(),
            )
        }

    @Test
    fun historyAndSettingsActions_updateAppState() =
        runTest {
            val appViewModel: AppViewModel = createTestModel().appViewModel

            appViewModel.onAppAction(AppAction.SetPrecision(32))
            appViewModel.onAppAction(AppAction.ToggleAngleMode)
            appViewModel.appState.value.assertState(
                isRadians = false,
                precision = 32,
            )

            appViewModel.append("1+2")
            val stateAfterCalc1: AppState = appViewModel.calculateAndAwaitHistory(
                expectedCount = 1,
            )
            val entryId1: String = stateAfterCalc1.historyEntries.first().id

            appViewModel.onAppAction(AppAction.ClearExpression)
            appViewModel.onAppAction(AppAction.ApplyHistoryEntry(entryId1))
            appViewModel.appState.value.assertState(
                result = "3",
                isRadians = false,
                precision = 32,
            )

            appViewModel.append("1*2")
            val stateAfterCalc2: AppState = appViewModel.calculateAndAwaitHistory(
                expectedCount = 2,
            )
            val entryId2: String = stateAfterCalc2.historyEntries.first().id

            appViewModel.onAppAction(AppAction.ClearExpression)
            appViewModel.onAppAction(AppAction.ApplyHistoryEntry(entryId2))
            appViewModel.appState.value.assertState(
                result = "2",
                isRadians = false,
                precision = 32,
            )

            appViewModel.onAppAction(AppAction.DeleteHistoryEntry(entryId1))
            assertTrue(
                appViewModel.appState.value.historyEntries.size == 1,
            )
            appViewModel.onAppAction(AppAction.DeleteHistoryEntry(entryId2))
            assertTrue(
                appViewModel.appState.value.historyEntries.isEmpty(),
            )
        }

    private fun createTestModel(
        testDispatcher: TestDispatcher = UnconfinedTestDispatcher(),
        initialPreferences: Preferences = emptyPreferences(),
    ): TestModel {
        Dispatchers.setMain(testDispatcher)
        val settingsDataStore: FakeDataStore<Preferences> =
            FakeDataStore(initialPreferences)
        val historyDataStore: FakeDataStore<HistoryStore> =
            FakeDataStore(HistoryStore.getDefaultInstance())
        val appViewModel = AppViewModel(
            settingsRepository = SettingsRepository(settingsDataStore),
            historyRepository = HistoryRepository(historyDataStore),
        )

        return TestModel(
            appViewModel = appViewModel,
            settingsDataStore = settingsDataStore,
        )
    }

    private fun AppViewModel.append(
        expression: String,
    ) {
        onAppAction(AppAction.AppendExpressionSymbols(expression.toSymbols()))
    }

    private suspend fun AppViewModel.calculateAndAwait(): AppState {
        onAppAction(AppAction.Calculate)
        return appState.first { state -> !state.isCalculating }
    }

    private suspend fun AppViewModel.calculateAndAwaitHistory(
        expectedCount: Int,
    ): AppState {
        onAppAction(AppAction.Calculate)
        return appState.first { state ->
            !state.isCalculating && state.historyEntries.size == expectedCount
        }
    }

    private fun AppState.assertState(
        input: String = "",
        result: String = "",
        isRadians: Boolean? = null,
        precision: Int? = null,
        isCalculating: Boolean = false,
    ) {
        assertEquals(
            input,
            this.input.toPlainText(),
        )
        assertEquals(
            result,
            this.result.toPlainText(),
        )
        assertEquals(
            isCalculating,
            this.isCalculating,
        )
        isRadians?.let {
            assertEquals(
                it,
                this.isRadians,
            )
        }
        precision?.let {
            assertEquals(
                it,
                this.settings.precision,
            )
        }
    }
}
