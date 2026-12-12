package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.toPlainText
import com.gmail.comosense.calculator.toSymbols
import org.junit.Assert.assertEquals
import org.junit.Test

class AppStateExtensionsTest {
    @Test
    fun appendExpression_insertsImplicitMultiplyBeforePi() {
        val state = AppState(
            input = "2".toSymbols(),
        )

        val result: AppStateUpdateResult.Success = state.appendExpression(
            symbols = "pi".toSymbols(),
        ) as AppStateUpdateResult.Success

        assertEquals(
            "2*pi",
            result.state.input.toPlainText(),
        )
    }
}
