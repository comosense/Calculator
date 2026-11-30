package com.gmail.comosense.calculator.common

internal object Constraints {
    const val DEFAULT_PRECISION: Int = 16
    val VALID_PRECISIONS: List<Int> = listOf(8, 16, 24, 32, 40, 48, 56, 64)
    const val MAX_HISTORY_COUNT: Int = 50
    const val MAX_RESULT_SIZE: Int = 512
    const val MAX_EXPRESSION_SIZE: Int = 1024
    const val MAX_NESTING_DEPTH: Int = 64
    const val MAX_INTERMEDIATE_PRECISION: Int = MAX_EXPRESSION_SIZE * 2
    const val MAX_DECIMAL_SCALE: Long =
        MAX_INTERMEDIATE_PRECISION.toLong()
    const val MAX_DECIMAL_BITS: Long =
        MAX_DECIMAL_SCALE * 4L // log2(10) is approximately 3.32, rounded up to 4
    const val MAX_RATIONAL_BITS: Long =
        MAX_DECIMAL_BITS * 4L
    const val MAX_FACTORIAL_ARGUMENT: Int = 258
    const val MAX_EXPONENTIAL_ARGUMENT: Int = 1024
    const val MAX_INTEGER_EXPONENT: Int = 1024
    const val MAX_NON_INTEGER_EXPONENT: Int = MAX_EXPONENTIAL_ARGUMENT

    init {
        require(DEFAULT_PRECISION in VALID_PRECISIONS)
        require(VALID_PRECISIONS.distinct().size == VALID_PRECISIONS.size)
        @Suppress("SimplifyBooleanWithConstants")
        require(MAX_RATIONAL_BITS >= MAX_DECIMAL_BITS)
    }
}
