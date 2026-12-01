package com.gmail.comosense.calculator.domain

import com.gmail.comosense.calculator.common.Result
import java.math.BigDecimal

internal enum class SymbolizerError {
    TooLarge,
    Unsupported,
}

internal fun BigDecimal.toSymbols(
    maxLength: Int,
): Result<List<Symbol>, SymbolizerError> {
    require(maxLength >= 0)

    val plainString: String = toPlainStringOrNull(maxLength)
        ?: return Result.Err(SymbolizerError.TooLarge)

    val symbols: List<Symbol> = plainString.map { c ->
        when (c) {
            in '0'..'9' -> Symbol.Numeric.Digit(c.digitToInt())
            '.' -> Symbol.Numeric.Point
            '-' -> Symbol.Sign.Negative
            else -> return Result.Err(SymbolizerError.Unsupported)
        }
    }

    return Result.Ok(symbols)
}

private fun BigDecimal.toPlainStringOrNull(
    maxLength: Int,
): String? {
    if (signum() == 0) {
        return if (maxLength >= 1) {
            "0"
        } else {
            null
        }
    }

    val stripped: BigDecimal = stripTrailingZeros()
    val sign: Long = if (stripped.signum() < 0) {
        1L
    } else {
        0L
    }
    val precision: Long = stripped.precision().toLong()
    val scale: Long = stripped.scale().toLong()

    val length: Long = sign + when {
        scale <= 0 -> precision - scale
        precision > scale -> precision + 1
        else -> scale + 2
    }

    return if (length <= maxLength.toLong()) {
        stripped.toPlainString()
    } else {
        null
    }
}
