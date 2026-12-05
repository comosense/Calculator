package com.gmail.comosense.calculator.presentation

import com.gmail.comosense.calculator.R
import com.gmail.comosense.calculator.domain.Symbol

internal enum class KeyStyle {
    Digit,
    Operator,
    Command,
    Mode,
}

internal sealed interface KeyDisplay {
    data class Text(
        val text: String,
    ) : KeyDisplay

    data class Icon(
        val iconResId: Int,
        val contentDescriptionResId: Int,
    ) : KeyDisplay
}

private val SQUARE_SYMBOLS: List<Symbol> = listOf(
    Symbol.Operator.Power,
    Symbol.Numeric.Digit(2),
)
private val POWER_OF_TEN_SYMBOLS: List<Symbol> = listOf(
    Symbol.Numeric.Digit(1),
    Symbol.Numeric.Digit(0),
    Symbol.Operator.Power,
)

internal val Key.calculatorAction: CalculatorAction
    get() = when (this) {
        is Key.Positive -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.Sign.Positive))
        }

        is Key.Negative -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.Sign.Negative))
        }

        is Key.Digit -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.Numeric.Digit(value)))
        }

        is Key.Point -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.Numeric.Point))
        }

        is Key.OpeningParenthesis -> {
            CalculatorAction.App(
                AppAction.AppendExpressionSymbol(Symbol.GroupStart.OpeningParenthesis),
            )
        }

        is Key.ClosingParenthesis -> {
            CalculatorAction.App(
                AppAction.AppendExpressionSymbol(Symbol.GroupEnd.ClosingParenthesis),
            )
        }

        is Key.Add -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.Operator.Add))
        }

        is Key.Subtract -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.Operator.Subtract))
        }

        is Key.Multiply -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.Operator.Multiply))
        }

        is Key.Divide -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.Operator.Divide))
        }

        is Key.Equal -> {
            CalculatorAction.App(AppAction.Calculate)
        }

        is Key.Clear -> {
            CalculatorAction.App(AppAction.ClearExpression)
        }

        is Key.Backspace -> {
            CalculatorAction.App(AppAction.RemoveLastExpressionSymbol)
        }

        is Key.Euler -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.Constant.Euler))
        }

        is Key.Pi -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.Constant.Pi))
        }

        is Key.Sqrt -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.PrefixFunction.Sqrt))
        }

        is Key.Power -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.Operator.Power))
        }

        is Key.Factorial -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.PostfixOperator.Factorial))
        }

        is Key.Log -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.GroupStart.Function.Log))
        }

        is Key.Ln -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.GroupStart.Function.Ln))
        }

        is Key.Sin -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.GroupStart.Function.Sin))
        }

        is Key.Cos -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.GroupStart.Function.Cos))
        }

        is Key.Tan -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.GroupStart.Function.Tan))
        }

        is Key.Square -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbols(SQUARE_SYMBOLS))
        }

        is Key.PowerOfTen -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbols(POWER_OF_TEN_SYMBOLS))
        }

        is Key.Exp -> {
            CalculatorAction.App(AppAction.AppendExpressionSymbol(Symbol.GroupStart.Function.Exp))
        }

        is Key.Arcsin -> {
            CalculatorAction.App(
                AppAction.AppendExpressionSymbol(Symbol.GroupStart.Function.Arcsin),
            )
        }

        is Key.Arccos -> {
            CalculatorAction.App(
                AppAction.AppendExpressionSymbol(Symbol.GroupStart.Function.Arccos),
            )
        }

        is Key.Arctan -> {
            CalculatorAction.App(
                AppAction.AppendExpressionSymbol(Symbol.GroupStart.Function.Arctan),
            )
        }

        is Key.FunctionMode -> {
            CalculatorAction.Ui(UiAction.ToggleFunctionMode)
        }

        is Key.AngleMode -> {
            CalculatorAction.App(AppAction.ToggleAngleMode)
        }
    }

internal val Key.alternateKeyOrNull: Key?
    get() = when (this) {
        is Key.ClosingParenthesis -> Key.OpeningParenthesis
        is Key.Backspace -> Key.Clear
        is Key.Sqrt -> Key.Square
        is Key.Log -> Key.PowerOfTen
        is Key.Ln -> Key.Exp
        is Key.Sin -> Key.Arcsin
        is Key.Cos -> Key.Arccos
        is Key.Tan -> Key.Arctan
        is Key.Square -> Key.Sqrt
        is Key.PowerOfTen -> Key.Log
        is Key.Exp -> Key.Ln
        is Key.Arcsin -> Key.Sin
        is Key.Arccos -> Key.Cos
        is Key.Arctan -> Key.Tan
        else -> null
    }

internal val Key.style: KeyStyle
    get() = when (this) {
        is Key.Digit,
        is Key.Point,
        is Key.OpeningParenthesis,
        is Key.ClosingParenthesis,
        -> KeyStyle.Digit

        is Key.Positive,
        is Key.Negative,
        is Key.Add,
        is Key.Subtract,
        is Key.Multiply,
        is Key.Divide,
        -> KeyStyle.Operator

        is Key.Equal,
        is Key.Clear,
        is Key.Backspace,
        -> KeyStyle.Command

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
        is Key.PowerOfTen,
        is Key.Exp,
        is Key.Arcsin,
        is Key.Arccos,
        is Key.Arctan,
        -> KeyStyle.Digit

        is Key.FunctionMode,
        is Key.AngleMode,
        -> KeyStyle.Mode
    }

internal fun Key.toKeyDisplay(
    symbolFormatter: SymbolFormatter,
): KeyDisplay =
    when (this) {
        is Key.Positive -> {
            KeyDisplay.Icon(
                iconResId = R.drawable.ic_add,
                contentDescriptionResId = R.string.content_description_positive,
            )
        }

        is Key.Negative -> {
            KeyDisplay.Icon(
                iconResId = R.drawable.ic_subtract,
                contentDescriptionResId = R.string.content_description_negative,
            )
        }

        is Key.Digit -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.Numeric.Digit(value)),
            )
        }

        is Key.Point -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.Numeric.Point),
            )
        }

        is Key.OpeningParenthesis -> {
            KeyDisplay.Icon(
                iconResId = R.drawable.ic_opening_parenthesis,
                contentDescriptionResId = R.string.content_description_opening_parenthesis,
            )
        }

        is Key.ClosingParenthesis -> {
            KeyDisplay.Icon(
                iconResId = R.drawable.ic_closing_parenthesis,
                contentDescriptionResId = R.string.content_description_closing_parenthesis,
            )
        }

        is Key.Add -> {
            KeyDisplay.Icon(
                iconResId = R.drawable.ic_add,
                contentDescriptionResId = R.string.content_description_add,
            )
        }

        is Key.Subtract -> {
            KeyDisplay.Icon(
                iconResId = R.drawable.ic_subtract,
                contentDescriptionResId = R.string.content_description_subtract,
            )
        }

        is Key.Multiply -> {
            KeyDisplay.Icon(
                iconResId = R.drawable.ic_multiply,
                contentDescriptionResId = R.string.content_description_multiply,
            )
        }

        is Key.Divide -> {
            KeyDisplay.Icon(
                iconResId = R.drawable.ic_divide,
                contentDescriptionResId = R.string.content_description_divide,
            )
        }

        is Key.Equal -> {
            KeyDisplay.Icon(
                iconResId = R.drawable.ic_equal,
                contentDescriptionResId = R.string.content_description_equal,
            )
        }

        is Key.Clear -> {
            KeyDisplay.Icon(
                iconResId = R.drawable.ic_clear,
                contentDescriptionResId = R.string.content_description_clear,
            )
        }

        is Key.Backspace -> {
            KeyDisplay.Icon(
                iconResId = R.drawable.ic_backspace,
                contentDescriptionResId = R.string.content_description_backspace,
            )
        }

        is Key.Euler -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.Constant.Euler),
            )
        }

        is Key.Pi -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.Constant.Pi),
            )
        }

        is Key.Sqrt -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.PrefixFunction.Sqrt),
            )
        }

        is Key.Power -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.Operator.Power),
            )
        }

        is Key.Factorial -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.PostfixOperator.Factorial),
            )
        }

        is Key.Log -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.GroupStart.Function.Log),
            )
        }

        is Key.Ln -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.GroupStart.Function.Ln),
            )
        }

        is Key.Sin -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.GroupStart.Function.Sin),
            )
        }

        is Key.Cos -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.GroupStart.Function.Cos),
            )
        }

        is Key.Tan -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.GroupStart.Function.Tan),
            )
        }

        is Key.Square -> {
            KeyDisplay.Text(
                text = symbolFormatter.format(SQUARE_SYMBOLS),
            )
        }

        is Key.PowerOfTen -> {
            KeyDisplay.Text(
                text = symbolFormatter.format(POWER_OF_TEN_SYMBOLS),
            )
        }

        is Key.Exp -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.GroupStart.Function.Exp),
            )
        }

        is Key.Arcsin -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.GroupStart.Function.Arcsin),
            )
        }

        is Key.Arccos -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.GroupStart.Function.Arccos),
            )
        }

        is Key.Arctan -> {
            KeyDisplay.Text(
                text = symbolFormatter.text(Symbol.GroupStart.Function.Arctan),
            )
        }

        is Key.FunctionMode -> {
            if (isInverse) {
                KeyDisplay.Icon(
                    iconResId = R.drawable.ic_inverse_function,
                    contentDescriptionResId = R.string.content_description_function_mode_inverse,
                )
            } else {
                KeyDisplay.Icon(
                    iconResId = R.drawable.ic_function,
                    contentDescriptionResId = R.string.content_description_function_mode_standard,
                )
            }
        }

        is Key.AngleMode -> {
            if (isRadians) {
                KeyDisplay.Icon(
                    iconResId = R.drawable.ic_radians,
                    contentDescriptionResId = R.string.content_description_angle_mode_radians,
                )
            } else {
                KeyDisplay.Icon(
                    iconResId = R.drawable.ic_degrees,
                    contentDescriptionResId = R.string.content_description_angle_mode_degrees,
                )
            }
        }
    }
