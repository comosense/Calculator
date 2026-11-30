package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.R
import com.gmail.comosense.calculator.domain.Symbol

internal enum class Style {
    Digit,
    Operator,
    Command,
    Mode,
}

internal sealed interface Display {
    data class Text(
        val text: String,
    ) : Display

    data class Icon(
        val iconResId: Int,
        val contentDescriptionResId: Int,
    ) : Display
}

private val SQUARE_SYMBOLS: List<Symbol> = listOf(
    Symbol.Operator.Power,
    Symbol.Numeric.Digit(2),
)
private val POW10_SYMBOLS: List<Symbol> = listOf(
    Symbol.Numeric.Digit(1),
    Symbol.Numeric.Digit(0),
    Symbol.Operator.Power,
)

internal val Key.calculatorAction: CalculatorAction
    get() = when (this) {
        is Key.Positive ->
            CalculatorAction.App(AppAction.Input(Symbol.Sign.Positive))

        is Key.Negative ->
            CalculatorAction.App(AppAction.Input(Symbol.Sign.Negative))

        is Key.Digit ->
            CalculatorAction.App(AppAction.Input(Symbol.Numeric.Digit(value)))

        is Key.Point ->
            CalculatorAction.App(AppAction.Input(Symbol.Numeric.Point))

        is Key.OpeningParenthesis ->
            CalculatorAction.App(AppAction.Input(Symbol.FactorStart.OpeningParenthesis))

        is Key.ClosingParenthesis ->
            CalculatorAction.App(AppAction.Input(Symbol.FactorEnd.ClosingParenthesis))

        is Key.Add ->
            CalculatorAction.App(AppAction.Input(Symbol.Operator.Add))

        is Key.Subtract ->
            CalculatorAction.App(AppAction.Input(Symbol.Operator.Subtract))

        is Key.Multiply ->
            CalculatorAction.App(AppAction.Input(Symbol.Operator.Multiply))

        is Key.Divide ->
            CalculatorAction.App(AppAction.Input(Symbol.Operator.Divide))

        is Key.Equal ->
            CalculatorAction.App(AppAction.Calculate)

        is Key.Clear ->
            CalculatorAction.App(AppAction.Clear)

        is Key.Backspace ->
            CalculatorAction.App(AppAction.Backspace)

        is Key.Euler ->
            CalculatorAction.App(AppAction.Input(Symbol.Constant.Euler))

        is Key.Pi ->
            CalculatorAction.App(AppAction.Input(Symbol.Constant.Pi))

        is Key.Sqrt ->
            CalculatorAction.App(AppAction.Input(Symbol.Factor.Function.Sqrt))

        is Key.Power ->
            CalculatorAction.App(AppAction.Input(Symbol.Operator.Power))

        is Key.Factorial ->
            CalculatorAction.App(AppAction.Input(Symbol.PostfixOperator.Factorial))

        is Key.Log ->
            CalculatorAction.App(AppAction.Input(Symbol.FactorStart.Function.Log))

        is Key.Ln ->
            CalculatorAction.App(AppAction.Input(Symbol.FactorStart.Function.Ln))

        is Key.Sin ->
            CalculatorAction.App(AppAction.Input(Symbol.FactorStart.Function.Sin))

        is Key.Cos ->
            CalculatorAction.App(AppAction.Input(Symbol.FactorStart.Function.Cos))

        is Key.Tan ->
            CalculatorAction.App(AppAction.Input(Symbol.FactorStart.Function.Tan))

        is Key.Square ->
            CalculatorAction.App(AppAction.InputMultiple(SQUARE_SYMBOLS))

        is Key.Pow10 ->
            CalculatorAction.App(AppAction.InputMultiple(POW10_SYMBOLS))

        is Key.Exp ->
            CalculatorAction.App(AppAction.Input(Symbol.FactorStart.Function.Exp))

        is Key.Arcsin ->
            CalculatorAction.App(AppAction.Input(Symbol.FactorStart.Function.Arcsin))

        is Key.Arccos ->
            CalculatorAction.App(AppAction.Input(Symbol.FactorStart.Function.Arccos))

        is Key.Arctan ->
            CalculatorAction.App(AppAction.Input(Symbol.FactorStart.Function.Arctan))

        is Key.FunctionMode ->
            CalculatorAction.Ui(UiAction.ToggleFunctionMode)

        is Key.AngleMode ->
            CalculatorAction.App(AppAction.ToggleAngleMode)
    }

internal val Key.altKeyOrNull: Key?
    get() = when (this) {
        is Key.ClosingParenthesis -> Key.OpeningParenthesis
        is Key.Backspace -> Key.Clear
        is Key.Sqrt -> Key.Square
        is Key.Log -> Key.Pow10
        is Key.Ln -> Key.Exp
        is Key.Sin -> Key.Arcsin
        is Key.Cos -> Key.Arccos
        is Key.Tan -> Key.Arctan
        is Key.Square -> Key.Sqrt
        is Key.Pow10 -> Key.Log
        is Key.Exp -> Key.Ln
        is Key.Arcsin -> Key.Sin
        is Key.Arccos -> Key.Cos
        is Key.Arctan -> Key.Tan
        else -> null
    }

internal val Key.style: Style
    get() = when (this) {
        is Key.Digit,
        is Key.Point,
        is Key.OpeningParenthesis,
        is Key.ClosingParenthesis -> Style.Digit

        is Key.Positive,
        is Key.Negative,
        is Key.Add,
        is Key.Subtract,
        is Key.Multiply,
        is Key.Divide -> Style.Operator

        is Key.Equal,
        is Key.Clear,
        is Key.Backspace -> Style.Command

        is Key.Euler,
        is Key.Pi,
        is Key.Sqrt,
        is Key.Power,
        is Key.Factorial,
        is Key.Log,
        is Key.Ln,
        is Key.Sin,
        is Key.Cos,
        is Key.Tan,
        is Key.Square,
        is Key.Pow10,
        is Key.Exp,
        is Key.Arcsin,
        is Key.Arccos,
        is Key.Arctan -> Style.Digit

        is Key.FunctionMode,
        is Key.AngleMode -> Style.Mode
    }

internal fun Key.toDisplay(
    symbolFormatter: SymbolFormatter,
): Display =
    when (this) {
        is Key.Positive ->
            Display.Icon(
                iconResId = R.drawable.ic_add,
                contentDescriptionResId = R.string.content_description_positive,
            )

        is Key.Negative ->
            Display.Icon(
                iconResId = R.drawable.ic_subtract,
                contentDescriptionResId = R.string.content_description_negative,
            )

        is Key.Digit ->
            Display.Text(
                text = symbolFormatter.text(Symbol.Numeric.Digit(value)),
            )

        is Key.Point ->
            Display.Text(
                text = symbolFormatter.text(Symbol.Numeric.Point),
            )

        is Key.OpeningParenthesis ->
            Display.Icon(
                iconResId = R.drawable.ic_opening_parenthesis,
                contentDescriptionResId = R.string.content_description_opening_parenthesis,
            )

        is Key.ClosingParenthesis ->
            Display.Icon(
                iconResId = R.drawable.ic_closing_parenthesis,
                contentDescriptionResId = R.string.content_description_closing_parenthesis,
            )

        is Key.Add ->
            Display.Icon(
                iconResId = R.drawable.ic_add,
                contentDescriptionResId = R.string.content_description_add,
            )

        is Key.Subtract ->
            Display.Icon(
                iconResId = R.drawable.ic_subtract,
                contentDescriptionResId = R.string.content_description_subtract,
            )

        is Key.Multiply ->
            Display.Icon(
                iconResId = R.drawable.ic_multiply,
                contentDescriptionResId = R.string.content_description_multiply,
            )

        is Key.Divide ->
            Display.Icon(
                iconResId = R.drawable.ic_divide,
                contentDescriptionResId = R.string.content_description_divide,
            )

        is Key.Equal ->
            Display.Icon(
                iconResId = R.drawable.ic_equal,
                contentDescriptionResId = R.string.content_description_equal,
            )

        is Key.Clear ->
            Display.Icon(
                iconResId = R.drawable.ic_clear,
                contentDescriptionResId = R.string.content_description_clear,
            )

        is Key.Backspace ->
            Display.Icon(
                iconResId = R.drawable.ic_backspace,
                contentDescriptionResId = R.string.content_description_backspace,
            )

        is Key.Euler ->
            Display.Text(
                text = symbolFormatter.text(Symbol.Constant.Euler),
            )

        is Key.Pi ->
            Display.Text(
                text = symbolFormatter.text(Symbol.Constant.Pi),
            )

        is Key.Sqrt ->
            Display.Text(
                text = symbolFormatter.text(Symbol.Factor.Function.Sqrt),
            )

        is Key.Power ->
            Display.Text(
                text = symbolFormatter.text(Symbol.Operator.Power),
            )

        is Key.Factorial ->
            Display.Text(
                text = symbolFormatter.text(Symbol.PostfixOperator.Factorial),
            )

        is Key.Log ->
            Display.Text(
                text = symbolFormatter.text(Symbol.FactorStart.Function.Log),
            )

        is Key.Ln ->
            Display.Text(
                text = symbolFormatter.text(Symbol.FactorStart.Function.Ln),
            )

        is Key.Sin ->
            Display.Text(
                text = symbolFormatter.text(Symbol.FactorStart.Function.Sin),
            )

        is Key.Cos ->
            Display.Text(
                text = symbolFormatter.text(Symbol.FactorStart.Function.Cos),
            )

        is Key.Tan ->
            Display.Text(
                text = symbolFormatter.text(Symbol.FactorStart.Function.Tan),
            )

        is Key.Square ->
            Display.Text(
                text = symbolFormatter.format(SQUARE_SYMBOLS),
            )

        is Key.Pow10 ->
            Display.Text(
                text = symbolFormatter.format(POW10_SYMBOLS),
            )

        is Key.Exp ->
            Display.Text(
                text = symbolFormatter.text(Symbol.FactorStart.Function.Exp),
            )

        is Key.Arcsin ->
            Display.Text(
                text = symbolFormatter.text(Symbol.FactorStart.Function.Arcsin),
            )

        is Key.Arccos ->
            Display.Text(
                text = symbolFormatter.text(Symbol.FactorStart.Function.Arccos),
            )

        is Key.Arctan ->
            Display.Text(
                text = symbolFormatter.text(Symbol.FactorStart.Function.Arctan),
            )

        is Key.FunctionMode ->
            if (isInverseFunctionMode) {
                Display.Icon(
                    iconResId = R.drawable.ic_inverse_function,
                    contentDescriptionResId = R.string.content_description_function_mode_inverse,
                )
            } else {
                Display.Icon(
                    iconResId = R.drawable.ic_function,
                    contentDescriptionResId = R.string.content_description_function_mode_standard,
                )
            }

        is Key.AngleMode ->
            if (isRadians) {
                Display.Icon(
                    iconResId = R.drawable.ic_radians,
                    contentDescriptionResId = R.string.content_description_angle_mode_radians,
                )
            } else {
                Display.Icon(
                    iconResId = R.drawable.ic_degrees,
                    contentDescriptionResId = R.string.content_description_angle_mode_degrees,
                )
            }
    }
