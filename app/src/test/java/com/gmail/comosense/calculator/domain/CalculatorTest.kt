package com.gmail.comosense.calculator.domain

import com.gmail.comosense.calculator.common.Result
import com.gmail.comosense.calculator.toPlainText
import com.gmail.comosense.calculator.toSymbols
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorTest {
    @Test
    fun calculate_basicArithmetic() =
        runTest {
            assertCalculates("1 + 2 * 3", "7")
            assertCalculates("(1 + 2) * 3", "9")
            assertCalculates("-5 + 2", "-3")
        }

    @Test
    fun calculate_errors() =
        runTest {
            assertCalculatorError("1 / 0", CalculatorError.DivisionByZero)
            assertCalculatorError("√-1", CalculatorError.SqrtInvalidArgument)
            assertCalculatorError("tan(pi / 2)", CalculatorError.TanInvalidArgument)
            assertCalculatorError("tan(90)", CalculatorError.TanInvalidArgument, isRadians = false)
            assertCalculatorError("259!", CalculatorError.FactorialArgumentTooLarge)
        }

    private suspend fun assertCalculates(
        expression: String,
        expected: String,
        isRadians: Boolean = true,
        precision: Int = 16,
    ) {
        val result: Result<List<Symbol>, CalculatorError> = calculate(
            expression = expression.toSymbols(),
            isRadians = isRadians,
            precision = precision,
        )

        assertTrue("Expected Ok($expected) but was $result", result is Result.Ok)
        val okResult: Result.Ok<List<Symbol>> = result as Result.Ok
        assertEquals(expected, okResult.value.toPlainText())
    }

    private suspend fun assertCalculatorError(
        expression: String,
        expectedError: CalculatorError,
        isRadians: Boolean = true,
        precision: Int = 16,
    ) {
        val result: Result<List<Symbol>, CalculatorError> = calculate(
            expression = expression.toSymbols(),
            isRadians = isRadians,
            precision = precision,
        )

        assertEquals(Result.Err(expectedError), result)
    }
}
