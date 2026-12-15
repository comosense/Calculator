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
    TrigonometricArgumentTooLarge,
    LogInvalidArgument,
    TanInvalidArgument,
    ArcsinInvalidArgument,
    ArccosInvalidArgument,
    CalculationLimitExceeded,
    Arithmetic,
}
