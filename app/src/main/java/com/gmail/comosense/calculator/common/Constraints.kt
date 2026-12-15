package com.gmail.comosense.calculator.common

internal object Constraints {
    const val DEFAULT_PRECISION: Int = 16
    val VALID_PRECISIONS: List<Int> = listOf(8, 16, 24, 32, 40, 48, 56, 64)
    const val EXTRA_PRECISION_FOR_CALCULATIONS: Int = 8
    const val EXTRA_PRECISION_FOR_PARSE: Int = 4
    const val EXTRA_PRECISION_FOR_WORKING: Int = 2

    const val MAX_HISTORY_ENTRY_COUNT: Int = 50
    const val MAX_RESULT_SIZE: Int = 512
    const val MAX_EXPRESSION_SIZE: Int = 1024
    const val MAX_NESTING_DEPTH: Int = 64

    // log2(10) is approx. 3.32, rounded up to 4.
    private const val BITS_PER_DECIMAL_DIGIT: Int = 4
    private const val RATIONAL_BITS_OVERHEAD_FACTOR: Int = 4
    const val MAX_INTERMEDIATE_PRECISION: Int = MAX_EXPRESSION_SIZE * 2
    const val MAX_DECIMAL_SCALE: Int = MAX_INTERMEDIATE_PRECISION
    const val MAX_DECIMAL_BITS: Int = MAX_DECIMAL_SCALE * BITS_PER_DECIMAL_DIGIT
    const val MAX_RATIONAL_BITS: Int = MAX_DECIMAL_BITS * RATIONAL_BITS_OVERHEAD_FACTOR

    // 258! has 512 digits (fits within MAX_RESULT_SIZE).
    const val MAX_FACTORIAL_ARGUMENT: Int = 258

    // exp(-1024) has 510 chars at precision 64 (fits within MAX_RESULT_SIZE).
    const val MAX_EXPONENTIAL_ARGUMENT: Int = 1024
    const val MAX_INTEGER_EXPONENT: Int = 1024
    const val MAX_NON_INTEGER_EXPONENT: Int = MAX_EXPONENTIAL_ARGUMENT

    // 9 digits (EXTRA_PRECISION_FOR_CALCULATIONS + 1), keeping parse guard digits.
    const val MAX_TRIGONOMETRIC_ARGUMENT: Int = 100_000_000

    init {
        require(DEFAULT_PRECISION in VALID_PRECISIONS)
        require(VALID_PRECISIONS.distinct().size == VALID_PRECISIONS.size)
        @Suppress("SimplifyBooleanWithConstants")
        require(MAX_RATIONAL_BITS >= MAX_DECIMAL_BITS)
    }
}
