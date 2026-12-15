package com.gmail.comosense.calculator.data

import com.gmail.comosense.calculator.data.proto.HistoryEntry as ProtoHistoryEntry
import com.gmail.comosense.calculator.data.proto.Symbol as ProtoSymbol
import com.gmail.comosense.calculator.domain.Symbol
import com.gmail.comosense.calculator.toSymbols
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoryMapperTest {
    @Test
    fun symbolMapping_roundTripsAllSupportedSymbols() {
        val allSymbols: List<Symbol> = listOf(
            Symbol.Sign.Positive,
            Symbol.Sign.Negative,
            Symbol.Numeric.Digit(0),
            Symbol.Numeric.Digit(9),
            Symbol.Numeric.Point,
            Symbol.Constant.Euler,
            Symbol.Constant.Pi,
            Symbol.PrefixFunction.Sqrt,
            Symbol.GroupStart.OpeningParenthesis,
            Symbol.GroupStart.Function.Exp,
            Symbol.GroupStart.Function.Ln,
            Symbol.GroupStart.Function.Log,
            Symbol.GroupStart.Function.Sin,
            Symbol.GroupStart.Function.Cos,
            Symbol.GroupStart.Function.Tan,
            Symbol.GroupStart.Function.Arcsin,
            Symbol.GroupStart.Function.Arccos,
            Symbol.GroupStart.Function.Arctan,
            Symbol.GroupEnd.ClosingParenthesis,
            Symbol.Operator.Add,
            Symbol.Operator.Subtract,
            Symbol.Operator.Multiply,
            Symbol.Operator.Divide,
            Symbol.Operator.Power,
            Symbol.PostfixOperator.Factorial,
        )

        allSymbols.forEach { symbol ->
            assertEquals(
                symbol,
                symbol.toProtoSymbol().toSymbolOrNull(),
            )
        }
    }

    @Test
    fun historyEntryMapping_roundTripsAndValidatesBounds() {
        val entry = HistoryEntry(
            id = "id-1",
            expression = "1 + 2".toSymbols(),
            result = "3".toSymbols(),
        )
        assertEquals(
            entry,
            entry.toProtoHistoryEntry().toHistoryEntryOrNull(),
        )

        val validProto: ProtoHistoryEntry = entry.toProtoHistoryEntry()
        assertNull(
            validProto.toBuilder().setId("").build().toHistoryEntryOrNull(),
        )
        assertNull(
            validProto.toBuilder().clearExpression().build().toHistoryEntryOrNull(),
        )
        assertNull(
            validProto.toBuilder().clearResult().build().toHistoryEntryOrNull(),
        )
        assertNull(
            validProto.toBuilder().addExpression(ProtoSymbol.getDefaultInstance()).build()
                .toHistoryEntryOrNull(),
        )

        val tooLongExpression: ProtoHistoryEntry.Builder = validProto.toBuilder().clearExpression()
        repeat(HistoryConstraints.MAX_EXPRESSION_SIZE + 1) {
            tooLongExpression.addExpression(Symbol.Numeric.Digit(1).toProtoSymbol())
        }
        assertNull(
            tooLongExpression.build().toHistoryEntryOrNull(),
        )

        val tooLongResult: ProtoHistoryEntry.Builder = validProto.toBuilder().clearResult()
        repeat(HistoryConstraints.MAX_RESULT_SIZE + 1) {
            tooLongResult.addResult(Symbol.Numeric.Digit(1).toProtoSymbol())
        }
        assertNull(
            tooLongResult.build().toHistoryEntryOrNull(),
        )
    }
}
