package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.domain.Symbol
import com.gmail.comosense.calculator.toSymbols
import org.junit.Assert.assertEquals
import org.junit.Test

class NestingDepthTrackerTest {
    @Test
    fun emptySymbols_startsAtZeroDepthAndOpenGroupCount() {
        val tracker = NestingDepthTracker()

        assertEquals(
            0,
            tracker.depth,
        )
        assertEquals(
            0,
            tracker.openGroupCount,
        )
    }

    @Test
    fun parenthesesAndFunctions_trackOpenGroupCountSafely() {
        val tracker = NestingDepthTracker()

        tracker.advance(Symbol.GroupStart.OpeningParenthesis)
        tracker.advance(Symbol.GroupStart.Function.Sin)
        assertEquals(
            2,
            tracker.openGroupCount,
        )
        assertEquals(
            2,
            tracker.depth,
        )

        tracker.advance(Symbol.GroupEnd.ClosingParenthesis)
        assertEquals(
            1,
            tracker.openGroupCount,
        )
        assertEquals(
            1,
            tracker.depth,
        )

        tracker.advance(Symbol.GroupEnd.ClosingParenthesis)
        assertEquals(
            0,
            tracker.openGroupCount,
        )
        assertEquals(
            0,
            tracker.depth,
        )

        tracker.advance(Symbol.GroupEnd.ClosingParenthesis)
        assertEquals(
            0,
            tracker.openGroupCount,
        )
        assertEquals(
            0,
            tracker.depth,
        )
    }

    @Test
    fun prefixFunctionsAndPower_incrementDepthAndResetOnBinaryOperators() {
        val tracker = NestingDepthTracker("√√2^3".toSymbols())
        assertEquals(
            3,
            tracker.depth,
        )
        assertEquals(
            0,
            tracker.openGroupCount,
        )

        tracker.advance(Symbol.Operator.Add)
        assertEquals(
            0,
            tracker.depth,
        )
    }

    @Test
    fun nestedGroups_preserveOuterUnaryCountsWhileResettingInnerScope() {
        val tracker = NestingDepthTracker("√(".toSymbols())
        assertEquals(
            1,
            tracker.openGroupCount,
        )
        assertEquals(
            2,
            tracker.depth,
        )

        "√1+2".toSymbols().forEach(tracker::advance)
        assertEquals(
            1,
            tracker.openGroupCount,
        )
        assertEquals(
            2,
            tracker.depth,
        )

        tracker.advance(Symbol.GroupEnd.ClosingParenthesis)
        assertEquals(
            0,
            tracker.openGroupCount,
        )
        assertEquals(
            1,
            tracker.depth,
        )

        tracker.advance(Symbol.Operator.Multiply)
        assertEquals(
            0,
            tracker.depth,
        )
    }
}
