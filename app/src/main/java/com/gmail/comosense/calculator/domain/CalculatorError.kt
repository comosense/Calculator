package com.gmail.comosense.calculator.domain

internal enum class CalculatorError {
    Unsupported,
    ResultTooLarge,
    InvalidExpression,
    DivisionByZero,
    FactorialInvalidArgument,
    FactorialArgumentTooLarge,
    SqrtInvalidArgument,
    ExpArgumentTooLarge,
    PowInvalidArgument,
    PowExponentTooLarge,
    LogInvalidArgument,
    TanInvalidArgument,
    ArcsinInvalidArgument,
    ArccosInvalidArgument,
    CalculationLimitExceeded,
    Arithmetic,
}
