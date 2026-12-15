package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.common.Constraints
import com.gmail.comosense.calculator.data.HistoryEntry
import com.gmail.comosense.calculator.domain.Symbol
import com.gmail.comosense.calculator.toPlainText
import com.gmail.comosense.calculator.toSymbols
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppStateExtensionsTest {
    @Test
    fun appendExpression_insertsImplicitMultiplyBeforePiAndGroup() {
        assertAppendSuccess(
            initialInput = "2",
            append = "pi",
            expectedInput = "2*pi",
        )
        assertAppendSuccess(
            initialInput = "2",
            append = "(",
            expectedInput = "2*(",
        )
        assertAppendSuccess(
            initialInput = "2",
            append = "sin(",
            expectedInput = "2*sin(",
        )
    }

    @Test
    fun appendExpression_continuesOrReplacesPreviousResultAppropriately() {
        assertAppendSuccess(
            initialResult = "5",
            append = Symbol.Operator.Add,
            expectedInput = "5+",
        )
        assertAppendSuccess(
            initialResult = "5",
            append = "3",
            expectedInput = "3",
        )
    }

    @Test
    fun appendExpression_replacesTrailingOperatorWithOperatorOrPostfix() {
        assertAppendSuccess(
            initialInput = "5+",
            append = Symbol.Operator.Multiply,
            expectedInput = "5*",
        )
        assertAppendSuccess(
            initialInput = "5+",
            append = Symbol.PostfixOperator.Factorial,
            expectedInput = "5!",
        )
    }

    @Test
    fun appendExpression_allowsUnarySignAfterOperatorButNotConsecutiveSigns() {
        assertAppendSuccess(
            initialInput = "5+",
            append = Symbol.Sign.Negative,
            expectedInput = "5+-",
        )
        assertAppendSuccess(
            initialInput = "5+",
            append = Symbol.Sign.Positive,
            expectedInput = "5++",
        )
        assertAppendFailure(
            initialInput = "5+-",
            append = Symbol.Sign.Negative,
            expected = AppStateUpdateResult.InvalidInput,
        )
        assertAppendSuccess(
            initialInput = "5-",
            append = Symbol.Sign.Positive,
            expectedInput = "5-+",
        )
        assertAppendSuccess(
            initialInput = "5-",
            append = Symbol.Sign.Negative,
            expectedInput = "5--",
        )
        assertAppendFailure(
            initialInput = "5-+",
            append = Symbol.Sign.Positive,
            expected = AppStateUpdateResult.InvalidInput,
        )
    }

    @Test
    fun appendExpression_handlesMultiSymbolKeys() {
        assertAppendSuccess(
            initialResult = "5",
            append = "^2",
            expectedInput = "5^2",
        )
    }

    @Test
    fun appendExpression_enforcesMaxNestingDepthAndMaxSize() {
        assertAppendFailure(
            initialInput = "(".repeat(Constraints.MAX_NESTING_DEPTH),
            append = "(",
            expected = AppStateUpdateResult.InvalidInput,
        )
        assertAppendFailure(
            initialInput = "1".repeat(Constraints.MAX_EXPRESSION_SIZE),
            append = "2",
            expected = AppStateUpdateResult.ExpressionTooLarge,
        )
        assertAppendSuccess(
            initialInput = "1".repeat(Constraints.MAX_EXPRESSION_SIZE - 2) + "+",
            append = "1",
            expectedInput = "1".repeat(Constraints.MAX_EXPRESSION_SIZE - 2) + "+1",
        )
        assertAppendFailure(
            initialInput = "1".repeat(Constraints.MAX_EXPRESSION_SIZE - 2) + "+",
            append = "(",
            expected = AppStateUpdateResult.ExpressionTooLarge,
        )
        assertAppendSuccess(
            initialInput = "1".repeat(Constraints.MAX_EXPRESSION_SIZE - 3) + "+",
            append = "(",
            expectedInput = "1".repeat(Constraints.MAX_EXPRESSION_SIZE - 3) + "+(",
        )
    }

    @Test
    fun completionExpression_closesOpenGroup() {
        val state = AppState(
            input = "sin(1+(2*3".toSymbols(),
        )

        assertEquals(
            "))",
            state.completionExpression.toPlainText(),
        )
        assertEquals(
            "sin(1+(2*3))",
            state.expression.toPlainText(),
        )
    }

    @Test
    fun canAppend_checkClosingParenthesisBalance() {
        assertFalse(
            AppState(
                input = "(1+2)".toSymbols(),
            ).canAppend(Symbol.GroupEnd.ClosingParenthesis),
        )
        assertTrue(
            AppState(
                input = "(1+2".toSymbols(),
            ).canAppend(Symbol.GroupEnd.ClosingParenthesis),
        )
    }

    @Test
    fun applyHistoryEntry_handlesReplaceAppendAndErrors() {
        assertApplyHistorySuccess(
            historyResult = "-3",
            expectedResult = "-3",
        )
        assertApplyHistorySuccess(
            initialInput = "10+",
            historyResult = "-5",
            expectedInput = "10+-5",
        )
        assertApplyHistoryFailure(
            initialInput = "10",
            historyResult = "-3",
            expected = AppStateUpdateResult.HistoryEntryNotAppendable,
        )
        assertApplyHistoryFailure(
            historyResult = "-5",
            targetId = "missing",
            expected = AppStateUpdateResult.HistoryEntryNotFound,
        )
    }

    @Test
    fun clearRemoveAndToggleAngleMode_updateState() {
        val state = AppState(
            result = "10".toSymbols(),
            input = "1+2".toSymbols(),
            isRadians = true,
        )

        val removed: AppState = assertSuccess(
            state.removeLastExpressionSymbol(),
        )
        assertEquals(
            "1+",
            removed.input.toPlainText(),
        )

        val cleared: AppState = assertSuccess(
            state.clearExpression(),
        )
        assertTrue(
            cleared.result.isEmpty(),
        )
        assertTrue(
            cleared.input.isEmpty(),
        )

        val toggled: AppState = assertSuccess(
            state.toggleAngleMode(),
        )
        assertFalse(
            toggled.isRadians,
        )
    }

    private fun assertAppendSuccess(
        initialInput: String = "",
        initialResult: String = "",
        append: String,
        expectedInput: String = "",
        expectedResult: String = "",
    ) =
        assertAppendSuccess(
            initialInput = initialInput,
            initialResult = initialResult,
            append = append.toSymbols(),
            expectedInput = expectedInput,
            expectedResult = expectedResult,
        )

    private fun assertAppendSuccess(
        initialInput: String = "",
        initialResult: String = "",
        append: Symbol,
        expectedInput: String = "",
        expectedResult: String = "",
    ) =
        assertAppendSuccess(
            initialInput = initialInput,
            initialResult = initialResult,
            append = listOf(append),
            expectedInput = expectedInput,
            expectedResult = expectedResult,
        )

    private fun assertAppendSuccess(
        initialInput: String = "",
        initialResult: String = "",
        append: List<Symbol>,
        expectedInput: String = "",
        expectedResult: String = "",
    ) {
        val state = AppState(
            result = initialResult.toSymbols(),
            input = initialInput.toSymbols(),
        )
        val nextState: AppState = assertSuccess(
            state.appendExpression(append),
        )

        assertEquals(
            expectedInput,
            nextState.input.toPlainText(),
        )
        assertEquals(
            expectedResult,
            nextState.result.toPlainText(),
        )
    }

    private fun assertAppendFailure(
        initialInput: String = "",
        initialResult: String = "",
        append: String,
        expected: AppStateUpdateResult,
    ) =
        assertAppendFailure(
            initialInput = initialInput,
            initialResult = initialResult,
            append = append.toSymbols(),
            expected = expected,
        )

    private fun assertAppendFailure(
        initialInput: String = "",
        initialResult: String = "",
        append: Symbol,
        expected: AppStateUpdateResult,
    ) =
        assertAppendFailure(
            initialInput = initialInput,
            initialResult = initialResult,
            append = listOf(append),
            expected = expected,
        )

    private fun assertAppendFailure(
        initialInput: String = "",
        initialResult: String = "",
        append: List<Symbol>,
        expected: AppStateUpdateResult,
    ) {
        val state = AppState(
            result = initialResult.toSymbols(),
            input = initialInput.toSymbols(),
        )
        assertEquals(
            expected,
            state.appendExpression(append),
        )
    }

    private fun assertApplyHistorySuccess(
        initialInput: String = "",
        historyResult: String,
        expectedInput: String = "",
        expectedResult: String = "",
    ) {
        val id = "id-1"
        val expression = "1+2"
        val entry = HistoryEntry(
            id = id,
            expression = expression.toSymbols(),
            result = historyResult.toSymbols(),
        )
        val state = AppState(
            historyEntries = listOf(entry),
            input = initialInput.toSymbols(),
        )
        val nextState: AppState = assertSuccess(
            state.applyHistoryEntry(id),
        )

        assertEquals(
            expectedInput,
            nextState.input.toPlainText(),
        )
        assertEquals(
            expectedResult,
            nextState.result.toPlainText(),
        )
    }

    private fun assertApplyHistoryFailure(
        initialInput: String = "",
        historyResult: String,
        targetId: String = "id-1",
        expected: AppStateUpdateResult,
    ) {
        val id = "id-1"
        val expression = "1+2"
        val entry = HistoryEntry(
            id = id,
            expression = expression.toSymbols(),
            result = historyResult.toSymbols(),
        )
        val state = AppState(
            historyEntries = listOf(entry),
            input = initialInput.toSymbols(),
        )
        assertEquals(
            expected,
            state.applyHistoryEntry(targetId),
        )
    }

    private fun assertSuccess(
        updateResult: AppStateUpdateResult,
    ): AppState {
        assertTrue(
            "Expected success but was $updateResult",
            updateResult is AppStateUpdateResult.Success,
        )
        return (updateResult as AppStateUpdateResult.Success).state
    }
}
