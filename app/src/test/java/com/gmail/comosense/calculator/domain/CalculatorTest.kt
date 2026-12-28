package com.gmail.comosense.calculator.domain

import com.gmail.comosense.calculator.common.Constraints
import com.gmail.comosense.calculator.common.Result
import com.gmail.comosense.calculator.toPlainText
import com.gmail.comosense.calculator.toSymbols
import java.math.BigDecimal
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorTest {
    @Test
    fun calculate_basicArithmetic() =
        runTest {
            assertCalculates(
                expression = "2 + 3",
                expected = "5",
            )
            assertCalculates(
                expression = "-2 + 3",
                expected = "1",
            )
            assertCalculates(
                expression = "2 + -3",
                expected = "-1",
            )
            assertCalculates(
                expression = "-2 + -3",
                expected = "-5",
            )

            assertCalculates(
                expression = "2 - 3",
                expected = "-1",
            )
            assertCalculates(
                expression = "-2 - 3",
                expected = "-5",
            )
            assertCalculates(
                expression = "2 - -3",
                expected = "5",
            )
            assertCalculates(
                expression = "-2 - -3",
                expected = "1",
            )

            assertCalculates(
                expression = "2 * 3",
                expected = "6",
            )
            assertCalculates(
                expression = "-2 * 3",
                expected = "-6",
            )
            assertCalculates(
                expression = "2 * -3",
                expected = "-6",
            )
            assertCalculates(
                expression = "-2 * -3",
                expected = "6",
            )

            assertCalculates(
                expression = "2 / 3",
                expected = "0.6666666666666667",
            )
            assertCalculates(
                expression = "-2 / 3",
                expected = "-0.6666666666666667",
            )
            assertCalculates(
                expression = "2 / -3",
                expected = "-0.6666666666666667",
            )
            assertCalculates(
                expression = "-2 / -3",
                expected = "0.6666666666666667",
            )

            assertCalculates(
                expression = "2 * 3 + 5 / 7 - 11",
                expected = "-4.2857142857142857",
            )
            assertCalculates(
                expression = "2 * (3 + 5) / (7 - 11)",
                expected = "-4",
            )
            assertCalculates(
                expression = "2 * 3 + 5 / 7 - 11 - 13 / 17 + 19 * 23",
                expected = "431.94957983193277311",
            )
            assertCalculates(
                expression = "2 * (3 + (5 / (7 - (11 - (13 / (17 + (19 * 23)))))))",
                expected = "3.481974486966167",
            )

            assertCalculatorError(
                expression = "1 / 0",
                expected = CalculatorError.DivisionByZero,
            )
        }

    @Test
    fun calculate_lazyEvaluation() =
        runTest {
            assertCalculates(
                expression = "1 / 3",
                expected = "0.33333333",
                precision = 8,
            )
            assertCalculates(
                expression = "1 / 3 * 3",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "15!",
                expected = "1307674368000",
                precision = 8,
            )
            assertCalculates(
                expression = "15! + 1 / 3",
                expected = "1307674368000.33333333",
                precision = 8,
            )
            assertCalculates(
                expression = "(15! + 1 / 3) * 3",
                expected = "3923023104001",
                precision = 8,
            )
        }

    @Test
    fun calculate_precision() =
        runTest {
            assertCalculates(
                expression = "1 / 7",
                expected = "0.14285714",
                precision = 8,
            )
            assertCalculates(
                expression = "1 / 7",
                expected = "0.1428571428571428571428571428571428571428571428571428571428571429",
                precision = 64,
            )

            assertCalculates(
                expression = "20!",
                expected = "2432902008176640000",
                precision = 8,
            )
            assertCalculates(
                expression = "20!",
                expected = "2432902008176640000",
                precision = 16,
            )
            assertCalculates(
                expression = "20! + 1 / 7",
                expected = "2432902008176640000" +
                    ".14285714",
                precision = 8,
            )
            assertCalculates(
                expression = "20! + 1 / 7",
                expected = "2432902008176640000" +
                    ".1428571428571428571428571428571428571428571428571428571428571429",
                precision = 64,
            )

            assertCalculates(
                expression = "1.25 + 1 / 2",
                expected = "1.75",
                precision = 8,
            )
            assertCalculates(
                expression = "1.25 + 1 / 2",
                expected = "1.75",
                precision = 64,
            )
            assertCalculates(
                expression = "100.00000001 + 1 / 2",
                expected = "100.50000001",
                precision = 8,
            )
            assertCalculates(
                expression = "10.75 + √16",
                expected = "14.75",
                precision = 8,
            )
            assertCalculates(
                expression = "10.75 + √16",
                expected = "14.75",
                precision = 64,
            )
        }

    @Test
    fun calculate_deepParenthesisNesting() =
        runTest {
            assertCalculates(
                expression = "(".repeat(64) + "1 + 2" + ")".repeat(64),
                expected = "3",
                precision = 8,
            )
            assertCalculates(
                expression = "(".repeat(64) + "1 + 2" + ")".repeat(64),
                expected = "3",
                precision = 64,
            )

            assertCalculates(
                expression = "(".repeat(256) + "0.1 + 0.2" + ")".repeat(256),
                expected = "0.3",
                precision = 8,
            )
            assertCalculates(
                expression = "(".repeat(256) + "0.1 + 0.2" + ")".repeat(256),
                expected = "0.3",
                precision = 64,
            )

            assertCalculatorError(
                expression = "((1 + 2)",
                expected = CalculatorError.InvalidExpression,
            )
            assertCalculatorError(
                expression = "(1 + 2))",
                expected = CalculatorError.InvalidExpression,
            )
            assertCalculatorError(
                expression = "()",
                expected = CalculatorError.InvalidExpression,
            )
        }

    @Test
    fun calculate_deepFunctionNesting() =
        runTest {
            assertCalculates(
                expression = "√".repeat(64) + "100",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "√".repeat(64) + "100",
                expected = "1.000000000000000000249646776015688158631922180949484173770785024",
                precision = 64,
            )

            val deepPowerExpr: String = "(-1) ^ ".repeat(63) + "(-1) ^ 2"
            assertCalculates(
                expression = deepPowerExpr,
                expected = "-1",
                precision = 8,
            )
            assertCalculates(
                expression = deepPowerExpr,
                expected = "-1",
                precision = 64,
            )

            val deepSinExpr: String = "sin(".repeat(64) + "1" + ")".repeat(64)
            for (precision in listOf(8, 64)) {
                val result: Result<List<Symbol>, CalculatorError> = calculate(
                    expression = deepSinExpr.toSymbols(),
                    angleUnit = AngleUnit.RADIANS,
                    precision = precision,
                )
                assertTrue("Expected Ok at precision $precision", result is Result.Ok)
                val value: BigDecimal = (result as Result.Ok).value.toPlainText().toBigDecimal()
                assertTrue(value > "0.2".toBigDecimal() && value < "0.25".toBigDecimal())
            }

            val cacheRebuildExpr = "sin(1) + sin(sin(sin(sin(sin(sin(1))))))"
            assertTrue(
                calculate(
                    expression = cacheRebuildExpr.toSymbols(),
                    angleUnit = AngleUnit.RADIANS,
                    precision = 64,
                ) is Result.Ok,
            )
        }

    @Test
    fun calculate_veryLongExpressions() =
        runTest {
            assertCalculates(
                expression = "1 + ".repeat(511) + "10",
                expected = "521",
                precision = 8,
            )

            assertCalculates(
                expression = "1 + ".repeat(1000) + "1",
                expected = "1001",
                precision = 64,
            )

            assertCalculates(
                expression = "-".repeat(1023) + "1",
                expected = "-1",
                precision = 8,
            )
            assertCalculates(
                expression = "-".repeat(1022) + "1",
                expected = "1",
                precision = 8,
            )

            assertCalculates(
                expression = "0" + "!".repeat(1000),
                expected = "1",
                precision = 8,
            )

            assertCalculates(
                expression = "1".repeat(511) + " - " + "1".repeat(511),
                expected = "0",
                precision = 8,
            )
        }

    @Test
    fun calculate_rationalLimitsAndReduction() =
        runTest {
            assertCalculates(
                expression = "((2 ^ 1024) / (3 ^ 1024)) * (3 ^ 1024) / (2 ^ 1024)",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "((2 ^ 1024) / (3 ^ 1024)) * (3 ^ 1024) / (2 ^ 1024)",
                expected = "1",
                precision = 64,
            )

            val samePrimeSumExpr: String =
                "(" + "1 / (29 ^ 1024) + ".repeat(19) + "1 / (29 ^ 1024)) * (29 ^ 1024)"
            assertTrue(
                calculate(
                    expression = samePrimeSumExpr.toSymbols(),
                    angleUnit = AngleUnit.RADIANS,
                    precision = 64,
                ) is Result.Ok,
            )

            val primeOverflowExpr: String = listOf(2, 3, 5, 7, 11, 13, 17, 19, 23, 29)
                .joinToString(separator = " + ") { prime -> "1 / ($prime ^ 1024)" }
            assertCalculatorError(
                expression = primeOverflowExpr,
                expected = CalculatorError.CalculationLimitExceeded,
            )

            assertCalculates(
                expression = "(0." + "0".repeat(1022) + "1) * (1" + "0".repeat(1023) + ")",
                expected = "1",
                precision = 8,
            )
            assertCalculatorError(
                expression = "(1" + "0".repeat(1024) + ") * (1" + "0".repeat(1024) + ")",
                expected = CalculatorError.CalculationLimitExceeded,
            )
        }

    @Test
    fun calculate_precisionExhaustion() =
        runTest {
            assertCalculates(
                expression = "10 ^ 50 + 1 / 3 - 10 ^ 50",
                expected = "0." + "3".repeat(8),
                precision = 8,
            )
            assertCalculates(
                expression = "10 ^ 50 + 1 / 3 - 10 ^ 50",
                expected = "0." + "3".repeat(64),
                precision = 64,
            )
            assertCalculates(
                expression = "10 ^ 50 + 1 / 3 - (10 ^ 50 + 1 / 7)",
                expected = "0.19047619",
                precision = 8,
            )
            assertCalculates(
                expression = "10 ^ 50 + 1 / 3 - (10 ^ 50 + 1 / 7)",
                expected = "0.1904761904761904761904761904761904761904761904761904761904761905",
                precision = 64,
            )

            assertCalculates(
                expression = "10 ^ 50 + pi - 10 ^ 50",
                expected = "3.1415927",
                precision = 8,
            )
            assertCalculates(
                expression = "1000 * pi - 1000 * pi",
                expected = "0",
                precision = 8,
            )
            assertCalculates(
                expression = "1000 * pi - 1000 * pi",
                expected = "0",
                precision = 64,
            )

            assertCalculates(
                expression = "√4 - 2",
                expected = "0",
                precision = 8,
            )
            assertCalculates(
                expression = "√4 - 2",
                expected = "0",
                precision = 64,
            )
            assertCalculates(
                expression = "√0.09 - 0.3",
                expected = "0",
                precision = 8,
            )
            assertCalculates(
                expression = "√0.09 - 0.3",
                expected = "0",
                precision = 64,
            )

            assertCalculates(
                expression = "√99.99999999",
                expected = "10",
                precision = 8,
            )
            assertCalculates(
                expression = "√99.99999999",
                expected = "9.999999999499999999987499999999374999999960937499997265624999795",
                precision = 64,
            )
        }

    @Test
    fun calculate_zeroNormalization() =
        runTest {
            assertCalculates(
                expression = "-0",
                expected = "0",
                precision = 8,
            )
            assertCalculates(
                expression = "0 * -1",
                expected = "0",
                precision = 8,
            )
            assertCalculates(
                expression = "sin(-pi)",
                expected = "0",
                precision = 64,
            )
            assertCalculates(
                expression = "cos(pi / 2) * -1",
                expected = "0",
                precision = 64,
            )
        }

    @Test
    fun calculate_resultSizeLimit() =
        runTest {
            assertCalculates(
                expression = "10 ^ -510",
                expected = "0." + "0".repeat(509) + "1",
                precision = 8,
            )
            assertCalculatorError(
                expression = "10 ^ -511",
                expected = CalculatorError.ResultTooLarge,
            )
            assertCalculates(
                expression = "-(10 ^ 510)",
                expected = "-1" + "0".repeat(510),
                precision = 8,
            )
            assertCalculatorError(
                expression = "-(10 ^ 511)",
                expected = CalculatorError.ResultTooLarge,
            )
            assertCalculates(
                expression = "-(10 ^ -509)",
                expected = "-0." + "0".repeat(508) + "1",
                precision = 8,
            )
            assertCalculatorError(
                expression = "-(10 ^ -510)",
                expected = CalculatorError.ResultTooLarge,
            )
        }

    @Test
    fun calculate_cancellation() =
        runTest {
            var completedWithResult = false
            val job: Job = launch {
                cancel()
                calculate(
                    expression = "258!".toSymbols(),
                    angleUnit = AngleUnit.RADIANS,
                    precision = 64,
                )
                completedWithResult = true
            }
            job.join()
            assertTrue(job.isCancelled)
            assertFalse(completedWithResult)
        }

    @Test
    fun calculate_syntaxErrors() =
        runTest {
            val invalidExpressions: List<String> = listOf(
                "",
                "1 + ",
                "1 * ",
                "2 ^ ",
                "+",
                "-",
                ".",
                "1..2",
                "1.2.3",
                "sin()",
                "sin(1",
                "√",
                "2 pi",
                "1(2)",
                "2! 3",
                ")",
            )

            invalidExpressions.forEach { expression ->
                assertCalculatorError(
                    expression = expression,
                    expected = CalculatorError.InvalidExpression,
                )
            }

            assertEquals(
                Result.Ok(listOf(Symbol.Numeric.Digit(1))),
                calculate(
                    expression = listOf(Symbol.Sign.Positive, Symbol.Numeric.Digit(1)),
                    angleUnit = AngleUnit.RADIANS,
                    precision = 16,
                ),
            )
            assertEquals(
                Result.Err(CalculatorError.InvalidExpression),
                calculate(
                    expression = listOf(Symbol.Operator.Add, Symbol.Numeric.Digit(1)),
                    angleUnit = AngleUnit.RADIANS,
                    precision = 16,
                ),
            )
        }

    @Test
    fun calculate_operatorPrecedenceAndSigns() =
        runTest {
            assertCalculates(
                expression = "--1",
                expected = "1",
            )
            assertCalculates(
                expression = "+-1",
                expected = "-1",
            )

            assertCalculates(
                expression = "√(-2) ^ 2",
                expected = "2",
            )
            assertCalculates(
                expression = "√0!",
                expected = "1",
            )

            assertCalculates(
                expression = "2 ^ -3 ^ 2",
                expected = "0.001953125",
                precision = 16,
            )
            assertCalculates(
                expression = "(-2) ^ 3!",
                expected = "64",
            )
        }

    @Test
    fun calculate_divisionAndPiEdgeCases() =
        runTest {
            assertCalculatorError(
                expression = "1 / (1 - 1)",
                expected = CalculatorError.DivisionByZero,
            )
            assertCalculatorError(
                expression = "1 / (pi - pi)",
                expected = CalculatorError.DivisionByZero,
            )
            assertCalculatorError(
                expression = "1 / sin(pi)",
                expected = CalculatorError.DivisionByZero,
            )

            assertCalculates(
                expression = "pi / pi",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "1 / pi",
                expected = "0.31830989",
                precision = 8,
            )
            assertCalculates(
                expression = "1 / pi",
                expected = "0.3183098861837907",
                precision = 16,
            )
        }

    @Test
    fun calculate_e() =
        runTest {
            assertCalculates(
                expression = "e",
                expected = "2.7182818",
                precision = 8,
            )
            assertCalculates(
                expression = "e",
                expected = "2.718281828459045235360287471352662497757247093699959574966967628",
                precision = 64,
            )
        }

    @Test
    fun calculate_pi() =
        runTest {
            assertCalculates(
                expression = "pi",
                expected = "3.1415927",
                precision = 8,
            )
            assertCalculates(
                expression = "pi",
                expected = "3.141592653589793238462643383279502884197169399375105820974944592",
                precision = 64,
            )

            assertCalculates(
                expression = "pi * pi",
                expected = "9.8696044",
                precision = 8,
            )
            assertCalculates(
                expression = "pi * pi",
                expected = "9.869604401089358618834490999876151135313699407240790626413349376",
                precision = 64,
            )
            assertCalculates(
                expression = "100." + "0".repeat(7) + "5" + "+ pi * pi",
                expected = "109.8696045",
                precision = 8,
            )
        }

    @Test
    fun calculate_sqrt() =
        runTest {
            assertCalculates(
                expression = "√0",
                expected = "0",
                precision = 8,
            )
            assertCalculates(
                expression = "√0",
                expected = "0",
                precision = 64,
            )
            assertCalculates(
                expression = "√2",
                expected = "1.4142136",
                precision = 8,
            )
            assertCalculates(
                expression = "√2",
                expected = "1.414213562373095048801688724209698078569671875376948073176679738",
                precision = 64,
            )
            assertCalculates(
                expression = "√25",
                expected = "5",
                precision = 8,
            )
            assertCalculates(
                expression = "√25",
                expected = "5",
                precision = 64,
            )
            assertCalculates(
                expression = "√0.25",
                expected = "0.5",
                precision = 8,
            )
            assertCalculates(
                expression = "√0.25",
                expected = "0.5",
                precision = 64,
            )
            assertCalculates(
                expression = "√(258!)",
                expected = "75417813" + "0".repeat(248),
                precision = 8,
            )
            assertCalculates(
                expression = "√(258!)",
                expected = "7541781315570117021398600158695227198619858088682133551997258984" +
                    "0".repeat(192),
                precision = 64,
            )
            assertCalculatorError(
                expression = "√-2",
                expected = CalculatorError.SqrtInvalidArgument,
            )
        }

    @Test
    fun calculate_exp() =
        runTest {
            assertCalculates(
                expression = "exp(0)",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "exp(0)",
                expected = "1",
                precision = 64,
            )
            assertCalculates(
                expression = "exp(0.5)",
                expected = "1.6487213",
                precision = 8,
            )
            assertCalculates(
                expression = "exp(0.5)",
                expected = "1.648721270700128146848650787814163571653776100710148011575079312",
                precision = 64,
            )
            assertCalculates(
                expression = "exp(-0.5)",
                expected = "0.60653066",
                precision = 8,
            )
            assertCalculates(
                expression = "exp(-0.5)",
                expected = "0.6065306597126334236037995349911804534419181354871869556828921587",
                precision = 64,
            )
            assertCalculates(
                expression = "exp(1)",
                expected = "2.7182818",
                precision = 8,
            )
            assertCalculates(
                expression = "exp(1)",
                expected = "2.718281828459045235360287471352662497757247093699959574966967628",
                precision = 64,
            )
            assertCalculates(
                expression = "exp(-1)",
                expected = "0.36787944",
                precision = 8,
            )
            assertCalculates(
                expression = "exp(-1)",
                expected = "0.3678794411714423215955237701614608674458111310317678345078368017",
                precision = 64,
            )
            assertCalculates(
                expression = "exp(2)",
                expected = "7.3890561",
                precision = 8,
            )
            assertCalculates(
                expression = "exp(2)",
                expected = "7.389056098930650227230427460575007813180315570551847324087127823",
                precision = 64,
            )
            assertCalculates(
                expression = "exp(1024)",
                expected = "52185454" + "0".repeat(437),
                precision = 8,
            )
            assertCalculates(
                expression = "exp(1024)",
                expected = "5218545434367434201121209533698016901173987930431095259410683377" +
                    "0".repeat(381),
                precision = 64,
            )
            assertCalculates(
                expression = "exp(-1024)",
                expected = "0." + "0".repeat(444) + "19162428",
                precision = 8,
            )
            assertCalculates(
                expression = "exp(-1024)",
                expected = "0." + "0".repeat(444) + "19162427" +
                    "77947979989883594191447230444219972163390973828931641287",
                precision = 64,
            )

            assertCalculatorError(
                expression = "exp(1024.0001)",
                expected = CalculatorError.ExpArgumentTooLarge,
            )
            assertCalculatorError(
                expression = "exp(1025)",
                expected = CalculatorError.ExpArgumentTooLarge,
            )
            assertCalculatorError(
                expression = "exp(-1025)",
                expected = CalculatorError.ExpArgumentTooLarge,
            )
        }

    @Test
    fun calculate_ln() =
        runTest {
            assertCalculates(
                expression = "ln(1)",
                expected = "0",
                precision = 8,
            )
            assertCalculates(
                expression = "ln(1)",
                expected = "0",
                precision = 64,
            )
            assertCalculates(
                expression = "ln(e)",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "ln(e)",
                expected = "1",
                precision = 64,
            )
            assertCalculates(
                expression = "ln(2)",
                expected = "0.69314718",
                precision = 8,
            )
            assertCalculates(
                expression = "ln(2)",
                expected = "0.6931471805599453094172321214581765680755001343602552541206800095",
                precision = 64,
            )
            assertCalculates(
                expression = "ln(0.8)",
                expected = "-0.22314355",
                precision = 8,
            )
            assertCalculates(
                expression = "ln(0.8)",
                expected = "-0.2231435513142097557662950903098345033746010855480072136712878725",
                precision = 64,
            )
            assertCalculates(
                expression = "ln(0.5)",
                expected = "-0.69314718",
                precision = 8,
            )
            assertCalculates(
                expression = "ln(0.5)",
                expected = "-0.6931471805599453094172321214581765680755001343602552541206800095",
                precision = 64,
            )
            assertCalculates(
                expression = "ln(10)",
                expected = "2.3025851",
                precision = 8,
            )
            assertCalculates(
                expression = "ln(10)",
                expected = "2.302585092994045684017991454684364207601101488628772976033327901",
                precision = 64,
            )

            assertCalculatorError(
                expression = "ln(0)",
                expected = CalculatorError.LogInvalidArgument,
            )
            assertCalculatorError(
                expression = "ln(-1)",
                expected = CalculatorError.LogInvalidArgument,
            )
        }

    @Test
    fun calculate_log() =
        runTest {
            assertCalculates(
                expression = "log(1)",
                expected = "0",
                precision = 8,
            )
            assertCalculates(
                expression = "log(10)",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "log(100)",
                expected = "2",
                precision = 64,
            )
            assertCalculates(
                expression = "log(0.1)",
                expected = "-1",
                precision = 8,
            )
            assertCalculates(
                expression = "log(0.01)",
                expected = "-2",
                precision = 64,
            )
            assertCalculates(
                expression = "log(10 ^ 100)",
                expected = "100",
                precision = 64,
            )
            assertCalculates(
                expression = "log(2)",
                expected = "0.30103",
                precision = 8,
            )
            assertCalculates(
                expression = "log(2)",
                expected = "0.3010299956639811952137388947244930267681898814621085413104274611",
                precision = 64,
            )
            assertCalculates(
                expression = "log(0.5)",
                expected = "-0.30103",
                precision = 8,
            )
            assertCalculates(
                expression = "log(0.5)",
                expected = "-0.3010299956639811952137388947244930267681898814621085413104274611",
                precision = 64,
            )

            assertCalculatorError(
                expression = "log(0)",
                expected = CalculatorError.LogInvalidArgument,
            )
            assertCalculatorError(
                expression = "log(-1)",
                expected = CalculatorError.LogInvalidArgument,
            )
        }

    @Test
    fun calculate_sin() =
        runTest {
            val sin45P8 = "0.70710678"
            val sin45P64 = "0.707106781186547524400844362104849039284835937688474036588339869"
            val sin60P8 = "0.8660254"
            val sin60P64 = "0.8660254037844386467637231707529361834714026269051903140279034897"
            val sin1P8 = "0.84147098"
            val sin1P64 = "0.84147098480789650665250232163029899962256306079837106567275171"

            assertCalculates(
                expression = "sin(0)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(0)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(pi / 2)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(pi / 2)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(pi)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(pi)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(3 * pi / 2)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(3 * pi / 2)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(2 * pi)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(2 * pi)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(-pi / 2)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(-pi / 2)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(5 * pi / 2)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(5 * pi / 2)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "sin(0)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(0)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(90)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(90)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(180)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(180)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(270)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(270)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(360)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(360)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(-90)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(-90)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(450)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(450)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )

            assertCalculates(
                expression = "sin(pi / 6)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(pi / 6)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(pi / 4)",
                expected = sin45P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(pi / 4)",
                expected = sin45P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(pi / 3)",
                expected = sin60P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(pi / 3)",
                expected = sin60P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(5 * pi / 6)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(5 * pi / 6)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(7 * pi / 6)",
                expected = "-0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(7 * pi / 6)",
                expected = "-0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(11 * pi / 6)",
                expected = "-0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(11 * pi / 6)",
                expected = "-0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(-pi / 6)",
                expected = "-0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(-pi / 6)",
                expected = "-0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "sin(30)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(30)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(45)",
                expected = sin45P8,
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(45)",
                expected = sin45P64,
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(60)",
                expected = sin60P8,
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(60)",
                expected = sin60P64,
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(150)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(150)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(210)",
                expected = "-0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(210)",
                expected = "-0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(330)",
                expected = "-0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(330)",
                expected = "-0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(-30)",
                expected = "-0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(-30)",
                expected = "-0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )

            assertCalculates(
                expression = "sin(1)",
                expected = sin1P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(1)",
                expected = sin1P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(-1)",
                expected = "-$sin1P8",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(-1)",
                expected = "-$sin1P64",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "sin(180 / pi)",
                expected = sin1P8,
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(180 / pi)",
                expected = sin1P64,
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(-180 / pi)",
                expected = "-$sin1P8",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(-180 / pi)",
                expected = "-$sin1P64",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
        }

    @Test
    fun calculate_cos() =
        runTest {
            val cos45P8 = "0.70710678"
            val cos45P64 = "0.707106781186547524400844362104849039284835937688474036588339869"
            val cos30P8 = "0.8660254"
            val cos30P64 = "0.8660254037844386467637231707529361834714026269051903140279034897"
            val cos1P8 = "0.54030231"
            val cos1P64 = "0.5403023058681397174009366074429766037323104206179222276700972554"

            assertCalculates(
                expression = "cos(0)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(0)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(pi / 2)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(pi / 2)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(pi)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(pi)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(3 * pi / 2)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(3 * pi / 2)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(2 * pi)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(2 * pi)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(-pi / 2)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(-pi / 2)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(3 * pi)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(3 * pi)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "cos(0)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(0)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(90)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(90)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(180)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(180)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(270)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(270)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(360)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(360)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(-90)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(-90)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(540)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(540)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )

            assertCalculates(
                expression = "cos(pi / 6)",
                expected = cos30P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(pi / 6)",
                expected = cos30P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(pi / 4)",
                expected = cos45P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(pi / 4)",
                expected = cos45P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(pi / 3)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(pi / 3)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(2 * pi / 3)",
                expected = "-0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(2 * pi / 3)",
                expected = "-0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(4 * pi / 3)",
                expected = "-0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(4 * pi / 3)",
                expected = "-0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(5 * pi / 3)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(5 * pi / 3)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(-pi / 3)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(-pi / 3)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "cos(30)",
                expected = cos30P8,
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(30)",
                expected = cos30P64,
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(45)",
                expected = cos45P8,
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(45)",
                expected = cos45P64,
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(60)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(60)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(120)",
                expected = "-0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(120)",
                expected = "-0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(240)",
                expected = "-0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(240)",
                expected = "-0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(300)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(300)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(-60)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(-60)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )

            assertCalculates(
                expression = "cos(1)",
                expected = cos1P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(1)",
                expected = cos1P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(-1)",
                expected = cos1P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(-1)",
                expected = cos1P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(180 / pi)",
                expected = cos1P8,
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(180 / pi)",
                expected = cos1P64,
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
        }

    @Test
    fun calculate_tan() =
        runTest {
            val tan30P8 = "0.57735027"
            val tan30P64 = "0.5773502691896257645091487805019574556476017512701268760186023265"
            val tan60P8 = "1.7320508"
            val tan60P64 = "1.732050807568877293527446341505872366942805253810380628055806979"
            val tan1P8 = "1.5574077"
            val tan1P64 = "1.557407724654902230506974807458360173087250772381520038383946606"

            assertCalculates(
                expression = "tan(0)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(0)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(pi / 6)",
                expected = tan30P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(pi / 6)",
                expected = tan30P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(pi / 4)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(pi / 4)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(pi / 3)",
                expected = tan60P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(pi / 3)",
                expected = tan60P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(3 * pi / 4)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(3 * pi / 4)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(pi)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(pi)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(5 * pi / 4)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(5 * pi / 4)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(7 * pi / 4)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(7 * pi / 4)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(-pi / 4)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(-pi / 4)",
                expected = "-1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "tan(0)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(0)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(30)",
                expected = tan30P8,
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(30)",
                expected = tan30P64,
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(45)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(45)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(60)",
                expected = tan60P8,
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(60)",
                expected = tan60P64,
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(135)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(135)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(180)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(180)",
                expected = "0",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(225)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(225)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(315)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(315)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(405)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(405)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(-45)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(-45)",
                expected = "-1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )

            assertCalculates(
                expression = "tan(1)",
                expected = tan1P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(1)",
                expected = tan1P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(180 / pi)",
                expected = tan1P8,
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(180 / pi)",
                expected = tan1P64,
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )

            for (expr in listOf(
                "tan(pi / 2)",
                "tan(3 * pi / 2)",
                "tan(-pi / 2)",
                "tan(5 * pi / 2)",
            )) {
                assertCalculatorError(
                    expression = expr,
                    expected = CalculatorError.TanInvalidArgument,
                    angleUnit = AngleUnit.RADIANS,
                )
            }
            for (expr in listOf(
                "tan(90)",
                "tan(270)",
                "tan(-90)",
                "tan(450)",
            )) {
                assertCalculatorError(
                    expression = expr,
                    expected = CalculatorError.TanInvalidArgument,
                    angleUnit = AngleUnit.DEGREES,
                )
            }
        }

    @Test
    fun calculate_asin() =
        runTest {
            val halfPiP8 = "1.5707963"
            val halfPiP64 = "1.570796326794896619231321691639751442098584699687552910487472296"
            val piDiv6P8 = "0.52359878"
            val piDiv6P64 = "0.5235987755982988730771072305465838140328615665625176368291574321"
            val asin08P8 = "0.92729522"
            val asin08P64 = "0.9272952180016122324285124629224288040570741085722405276218661774"

            assertCalculates(
                expression = "asin(0)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(0)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "asin(1)",
                expected = halfPiP8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(1)",
                expected = halfPiP64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "asin(-1)",
                expected = "-$halfPiP8",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(-1)",
                expected = "-$halfPiP64",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "asin(0.5)",
                expected = piDiv6P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(0.5)",
                expected = piDiv6P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "asin(-0.5)",
                expected = "-$piDiv6P8",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(-0.5)",
                expected = "-$piDiv6P64",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "asin(0.8)",
                expected = asin08P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(0.8)",
                expected = asin08P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "asin(-0.8)",
                expected = "-$asin08P8",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(-0.8)",
                expected = "-$asin08P64",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "sin(asin(0.4))",
                expected = "0.4",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(asin(0.4))",
                expected = "0.4",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "asin(1)",
                expected = "90",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(1)",
                expected = "90",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "asin(-1)",
                expected = "-90",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(-1)",
                expected = "-90",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "asin(0.5)",
                expected = "30",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(0.5)",
                expected = "30",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "asin(-0.5)",
                expected = "-30",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(-0.5)",
                expected = "-30",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "asin(√2 / 2)",
                expected = "45",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(√2 / 2)",
                expected = "45",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "asin(√3 / 2)",
                expected = "60",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "asin(√3 / 2)",
                expected = "60",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )

            assertCalculates(
                expression = "sin(asin(0.4))",
                expected = "0.4",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(asin(0.4))",
                expected = "0.4",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )

            assertCalculatorError(
                expression = "asin(1.0001)",
                expected = CalculatorError.ArcsinInvalidArgument,
            )
            assertCalculatorError(
                expression = "asin(-1.0001)",
                expected = CalculatorError.ArcsinInvalidArgument,
            )
        }

    @Test
    fun calculate_acos() =
        runTest {
            val piP8 = "3.1415927"
            val piP64 = "3.141592653589793238462643383279502884197169399375105820974944592"
            val halfPiP8 = "1.5707963"
            val halfPiP64 = "1.570796326794896619231321691639751442098584699687552910487472296"
            val piDiv3P8 = "1.0471976"
            val piDiv3P64 = "1.047197551196597746154214461093167628065723133125035273658314864"
            val twoPiDiv3P8 = "2.0943951"
            val twoPiDiv3P64 = "2.094395102393195492308428922186335256131446266250070547316629728"
            val acos08P8 = "0.64350111"
            val acos08P64 = "0.6435011087932843868028092287173226380415105911153123828656061187"
            val acosNeg08P8 = "2.4980915"
            val acosNeg08P64 = "2.498091544796508851659834154562180246155658808259793438109338474"

            assertCalculates(
                expression = "acos(1)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "acos(1)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "acos(0)",
                expected = halfPiP8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "acos(0)",
                expected = halfPiP64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "acos(-1)",
                expected = piP8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "acos(-1)",
                expected = piP64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "acos(0.5)",
                expected = piDiv3P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "acos(0.5)",
                expected = piDiv3P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "acos(0.8)",
                expected = acos08P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "acos(0.8)",
                expected = acos08P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "acos(-0.5)",
                expected = twoPiDiv3P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "acos(-0.5)",
                expected = twoPiDiv3P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "acos(-0.8)",
                expected = acosNeg08P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "acos(-0.8)",
                expected = acosNeg08P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "cos(acos(0.4))",
                expected = "0.4",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(acos(0.4))",
                expected = "0.4",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "acos(0)",
                expected = "90",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "acos(0)",
                expected = "90",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "acos(-1)",
                expected = "180",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "acos(-1)",
                expected = "180",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "acos(0.5)",
                expected = "60",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "acos(0.5)",
                expected = "60",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "acos(-0.5)",
                expected = "120",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "acos(-0.5)",
                expected = "120",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )

            assertCalculates(
                expression = "cos(acos(0.4))",
                expected = "0.4",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(acos(0.4))",
                expected = "0.4",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )

            assertCalculatorError(
                expression = "acos(1.0001)",
                expected = CalculatorError.ArccosInvalidArgument,
            )
            assertCalculatorError(
                expression = "acos(-1.0001)",
                expected = CalculatorError.ArccosInvalidArgument,
            )
        }

    @Test
    fun calculate_atan() =
        runTest {
            val piDiv4P8 = "0.78539816"
            val piDiv4P64 = "0.7853981633974483096156608458198757210492923498437764552437361481"
            val halfPiP8 = "1.5707963"
            val halfPiP64 = "1.570796326794896619231321691639751442098584699687552910487472296"
            val atan05P8 = "0.46364761"
            val atan05P64 = "0.4636476090008061162142562314612144020285370542861202638109330887"
            val atan2P8 = "1.1071487"
            val atan2P64 = "1.107148717794090503017065460178537040070047645401432646676539207"

            assertCalculates(
                expression = "atan(0)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "atan(0)",
                expected = "0",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "atan(0.5)",
                expected = atan05P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "atan(0.5)",
                expected = atan05P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "atan(1)",
                expected = piDiv4P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "atan(1)",
                expected = piDiv4P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "atan(2)",
                expected = atan2P8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "atan(2)",
                expected = atan2P64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "atan(-0.5)",
                expected = "-$atan05P8",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "atan(-0.5)",
                expected = "-$atan05P64",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "atan(-1)",
                expected = "-$piDiv4P8",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "atan(-1)",
                expected = "-$piDiv4P64",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "atan(10 ^ 100)",
                expected = halfPiP8,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "atan(10 ^ 100)",
                expected = halfPiP64,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "tan(atan(0.8))",
                expected = "0.8",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(atan(0.8))",
                expected = "0.8",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "atan(1 / √3)",
                expected = "30",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "atan(1 / √3)",
                expected = "30",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "atan(1)",
                expected = "45",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "atan(1)",
                expected = "45",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "atan(√3)",
                expected = "60",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "atan(√3)",
                expected = "60",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "atan(-1)",
                expected = "-45",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "atan(-1)",
                expected = "-45",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "atan(10 ^ 100)",
                expected = "90",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "atan(10 ^ 100)",
                expected = "90",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )

            assertCalculates(
                expression = "tan(atan(0.8))",
                expected = "0.8",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(atan(0.8))",
                expected = "0.8",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
        }

    @Test
    fun calculate_power() =
        runTest {
            assertCalculates(
                expression = "2 ^ 3 ^ 2",
                expected = "512",
                precision = 8,
            )
            assertCalculates(
                expression = "2 ^ 3 ^ 2",
                expected = "512",
                precision = 64,
            )
            assertCalculates(
                expression = "-2 ^ 2",
                expected = "-4",
                precision = 8,
            )
            assertCalculates(
                expression = "-2 ^ 2",
                expected = "-4",
                precision = 64,
            )
            assertCalculates(
                expression = "(-2) ^ 2",
                expected = "4",
                precision = 8,
            )
            assertCalculates(
                expression = "(-2) ^ 2",
                expected = "4",
                precision = 64,
            )

            assertCalculates(
                expression = "0 ^ 2",
                expected = "0",
                precision = 8,
            )
            assertCalculates(
                expression = "0 ^ 2",
                expected = "0",
                precision = 64,
            )
            assertCalculates(
                expression = "0 ^ 0.5",
                expected = "0",
                precision = 8,
            )
            assertCalculates(
                expression = "0 ^ 0.5",
                expected = "0",
                precision = 64,
            )
            assertCalculates(
                expression = "2 ^ 0",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "2 ^ 0",
                expected = "1",
                precision = 64,
            )
            assertCalculates(
                expression = "(-2) ^ 0",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "(-2) ^ 0",
                expected = "1",
                precision = 64,
            )
            assertCalculates(
                expression = "0.5 ^ 0",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "0.5 ^ 0",
                expected = "1",
                precision = 64,
            )
            assertCalculates(
                expression = "pi ^ 0",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "pi ^ 0",
                expected = "1",
                precision = 64,
            )

            assertCalculatorError(
                expression = "0 ^ 0",
                expected = CalculatorError.PowInvalidArgument,
            )
            assertCalculatorError(
                expression = "0 ^ -1",
                expected = CalculatorError.PowInvalidArgument,
            )
            assertCalculatorError(
                expression = "0 ^ -0.5",
                expected = CalculatorError.PowInvalidArgument,
            )

            assertCalculates(
                expression = "2 ^ 10",
                expected = "1024",
                precision = 8,
            )
            assertCalculates(
                expression = "2 ^ 10",
                expected = "1024",
                precision = 64,
            )
            assertCalculates(
                expression = "(-2) ^ 3",
                expected = "-8",
                precision = 8,
            )
            assertCalculates(
                expression = "(-2) ^ 3",
                expected = "-8",
                precision = 64,
            )
            assertCalculates(
                expression = "2 ^ -3",
                expected = "0.125",
                precision = 8,
            )
            assertCalculates(
                expression = "2 ^ -3",
                expected = "0.125",
                precision = 64,
            )
            assertCalculates(
                expression = "(-2) ^ -3",
                expected = "-0.125",
                precision = 8,
            )
            assertCalculates(
                expression = "(-2) ^ -3",
                expected = "-0.125",
                precision = 64,
            )
            assertCalculates(
                expression = "3 ^ -1",
                expected = "0." + "3".repeat(8),
                precision = 8,
            )
            assertCalculates(
                expression = "3 ^ -1",
                expected = "0." + "3".repeat(64),
                precision = 64,
            )
            val twoPow1024 = "1797693134862315907729305190789024733617976978942306572734300811" +
                "5773267580550096313270847732240753602112011387987139335765878976" +
                "8814416622492847430639474124377767893424865485276302219601246094" +
                "1194530829520850057688381506823424628814739131105408272371633505" +
                "10684586298239947245938479716304835356329624224137216"
            assertCalculates(
                expression = "2 ^ 1024",
                expected = twoPow1024,
                precision = 8,
            )
            assertCalculates(
                expression = "2 ^ 1024",
                expected = twoPow1024,
                precision = 64,
            )
            assertCalculates(
                expression = "2 ^ 1024.0",
                expected = twoPow1024,
                precision = 8,
            )
            assertCalculates(
                expression = "2 ^ 1024.0",
                expected = twoPow1024,
                precision = 64,
            )
            assertCalculates(
                expression = "2 ^ -1024 * 2 ^ 1024",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "2 ^ -1024 * 2 ^ 1024",
                expected = "1",
                precision = 64,
            )
            assertCalculates(
                expression = "10 ^ 511",
                expected = "1" + "0".repeat(511),
                precision = 8,
            )
            assertCalculates(
                expression = "10 ^ 511",
                expected = "1" + "0".repeat(511),
                precision = 64,
            )

            assertCalculatorError(
                expression = "10 ^ 512",
                expected = CalculatorError.ResultTooLarge,
            )
            assertCalculatorError(
                expression = "2 ^ 1025",
                expected = CalculatorError.PowExponentTooLarge,
            )
            assertCalculatorError(
                expression = "2 ^ -1025",
                expected = CalculatorError.PowExponentTooLarge,
            )
            assertCalculatorError(
                expression = "(10 ^ 100) ^ 100",
                expected = CalculatorError.CalculationLimitExceeded,
            )

            assertCalculates(
                expression = "0.5 ^ 3",
                expected = "0.125",
                precision = 8,
            )
            assertCalculates(
                expression = "0.5 ^ 3",
                expected = "0.125",
                precision = 64,
            )
            assertCalculates(
                expression = "0.5 ^ -3",
                expected = "8",
                precision = 8,
            )
            assertCalculates(
                expression = "0.5 ^ -3",
                expected = "8",
                precision = 64,
            )
            assertCalculates(
                expression = "(-0.5) ^ 3",
                expected = "-0.125",
                precision = 8,
            )
            assertCalculates(
                expression = "(-0.5) ^ 3",
                expected = "-0.125",
                precision = 64,
            )
            assertCalculates(
                expression = "(-0.5) ^ -2",
                expected = "4",
                precision = 8,
            )
            assertCalculates(
                expression = "(-0.5) ^ -2",
                expected = "4",
                precision = 64,
            )
            assertCalculates(
                expression = "(1 / 3) ^ 2",
                expected = "0." + "1".repeat(8),
                precision = 8,
            )
            assertCalculates(
                expression = "(1 / 3) ^ 2",
                expected = "0." + "1".repeat(64),
                precision = 64,
            )
            assertCalculates(
                expression = "(1 / 3) ^ -2",
                expected = "9",
                precision = 8,
            )
            assertCalculates(
                expression = "(1 / 3) ^ -2",
                expected = "9",
                precision = 64,
            )
            assertCalculates(
                expression = "1." + "0".repeat(29) + "1 ^ 100",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "1." + "0".repeat(29) + "1 ^ 100",
                expected = "1." + "0".repeat(27) + "1" + "0".repeat(28) + "495",
                precision = 64,
            )

            assertCalculates(
                expression = "pi ^ 2",
                expected = "9.8696044",
                precision = 8,
            )
            assertCalculates(
                expression = "pi ^ 2",
                expected = "9.869604401089358618834490999876151135313699407240790626413349376",
                precision = 64,
            )
            assertCalculates(
                expression = "pi ^ -2",
                expected = "0.10132118",
                precision = 8,
            )
            assertCalculates(
                expression = "pi ^ -2",
                expected = "0.1013211836423377714438794632097276389043587746722465488456090319",
                precision = 64,
            )

            assertCalculates(
                expression = "4 ^ 0.5",
                expected = "2",
                precision = 8,
            )
            assertCalculates(
                expression = "4 ^ 0.5",
                expected = "2",
                precision = 64,
            )
            assertCalculates(
                expression = "4 ^ -0.5",
                expected = "0.5",
                precision = 8,
            )
            assertCalculates(
                expression = "4 ^ -0.5",
                expected = "0.5",
                precision = 64,
            )
            assertCalculates(
                expression = "2 ^ 0.5",
                expected = "1.4142136",
                precision = 8,
            )
            assertCalculates(
                expression = "2 ^ 0.5",
                expected = "1.414213562373095048801688724209698078569671875376948073176679738",
                precision = 64,
            )
            assertCalculates(
                expression = "2 ^ -0.5",
                expected = "0.70710678",
                precision = 8,
            )
            assertCalculates(
                expression = "2 ^ -0.5",
                expected = "0.707106781186547524400844362104849039284835937688474036588339869",
                precision = 64,
            )

            assertCalculates(
                expression = "(-2) ^ 3.0",
                expected = "-8",
                precision = 8,
            )
            assertCalculates(
                expression = "(-2) ^ 3.0",
                expected = "-8",
                precision = 64,
            )
            assertCalculates(
                expression = "(-2) ^ 0.0",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "(-2) ^ 0.0",
                expected = "1",
                precision = 64,
            )

            assertCalculatorError(
                expression = "(-2) ^ 0.5",
                expected = CalculatorError.PowInvalidArgument,
            )
            assertCalculatorError(
                expression = "(-2) ^ (1 / 3)",
                expected = CalculatorError.PowInvalidArgument,
            )
            assertCalculatorError(
                expression = "2 ^ 1024.5",
                expected = CalculatorError.PowExponentTooLarge,
            )
            assertCalculatorError(
                expression = "2 ^ -1024.5",
                expected = CalculatorError.PowExponentTooLarge,
            )

            assertTrue(
                calculate(
                    expression = "((2 ^ 10) / (2 ^ 10 + 1)) ^ 1000".toSymbols(),
                    angleUnit = AngleUnit.RADIANS,
                    precision = 64,
                ) is Result.Ok,
            )
            assertCalculatorError(
                expression = "(1 / (3 ^ 10)) ^ 1000",
                expected = CalculatorError.CalculationLimitExceeded,
            )
        }

    @Test
    fun calculate_trigonometricArgumentLimits() =
        runTest {
            assertCalculates(
                expression = "sin(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + ")",
                expected = "0.93163903",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + ")",
                expected = "0.9316390271097260080275166536120429704729018385275364343082838951",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + ")",
                expected = "-0.36338509",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + ")",
                expected = "-0.3633850893556905538723753525471001109242591608743450338614273002",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + ")",
                expected = "-2.5637789",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + ")",
                expected = "-2.563778906728377257898403196030834707297088596676808058286790708",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculatorError(
                expression = "sin(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "+0.1)",
                expected = CalculatorError.TrigonometricArgumentTooLarge,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculatorError(
                expression = "sin(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "+0.1)",
                expected = CalculatorError.TrigonometricArgumentTooLarge,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculatorError(
                expression = "cos(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "+0.1)",
                expected = CalculatorError.TrigonometricArgumentTooLarge,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculatorError(
                expression = "cos(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "+0.1)",
                expected = CalculatorError.TrigonometricArgumentTooLarge,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculatorError(
                expression = "tan(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "+0.1)",
                expected = CalculatorError.TrigonometricArgumentTooLarge,
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculatorError(
                expression = "tan(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "+0.1)",
                expected = CalculatorError.TrigonometricArgumentTooLarge,
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "sin((100000000 + 1 / 6) * pi)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "sin((100000000 + 1 / 6) * pi)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "cos((100000000 + 1 / 3) * pi)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "cos((100000000 + 1 / 3) * pi)",
                expected = "0.5",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )
            assertCalculates(
                expression = "tan((100000000 + 1 / 4) * pi)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 8,
            )
            assertCalculates(
                expression = "tan((100000000 + 1 / 4) * pi)",
                expected = "1",
                angleUnit = AngleUnit.RADIANS,
                precision = 64,
            )

            assertCalculates(
                expression = "sin(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "-pi)",
                expected = "-0.99284429",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "-pi)",
                expected = "-0.9928442911290816736952424219158622000969930157410906923187482982",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "-pi)",
                expected = "0.11941614",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "-pi)",
                expected = "0.1194161361474709303920938343079993822469109586859818647358364436",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "-pi)",
                expected = "-8.3141552",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "-pi)",
                expected = "-8.314155215196256799717345583720540484572434719209006659220626721",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculatorError(
                expression = "sin(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "+pi)",
                expected = CalculatorError.TrigonometricArgumentTooLarge,
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculatorError(
                expression = "sin(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "+pi)",
                expected = CalculatorError.TrigonometricArgumentTooLarge,
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculatorError(
                expression = "cos(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "+pi)",
                expected = CalculatorError.TrigonometricArgumentTooLarge,
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculatorError(
                expression = "cos(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "+pi)",
                expected = CalculatorError.TrigonometricArgumentTooLarge,
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculatorError(
                expression = "tan(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "+pi)",
                expected = CalculatorError.TrigonometricArgumentTooLarge,
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculatorError(
                expression = "tan(" + Constraints.MAX_TRIGONOMETRIC_ARGUMENT.toString() + "+pi)",
                expected = CalculatorError.TrigonometricArgumentTooLarge,
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "sin(360000000 + 30)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "sin(360000000 + 30)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "cos(360000000 + 60)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "cos(360000000 + 60)",
                expected = "0.5",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
            assertCalculates(
                expression = "tan(360000000 + 45)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 8,
            )
            assertCalculates(
                expression = "tan(360000000 + 45)",
                expected = "1",
                angleUnit = AngleUnit.DEGREES,
                precision = 64,
            )
        }

    @Test
    fun calculate_factorial() =
        runTest {
            assertCalculates(
                expression = "0!",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "0!",
                expected = "1",
                precision = 64,
            )
            assertCalculates(
                expression = "1!",
                expected = "1",
                precision = 8,
            )
            assertCalculates(
                expression = "1!",
                expected = "1",
                precision = 64,
            )
            assertCalculates(
                expression = "2.0!",
                expected = "2",
                precision = 8,
            )
            assertCalculates(
                expression = "2.0!",
                expected = "2",
                precision = 64,
            )
            assertCalculates(
                expression = "(6 / 3)!",
                expected = "2",
                precision = 8,
            )
            assertCalculates(
                expression = "(6 / 3)!",
                expected = "2",
                precision = 64,
            )
            assertCalculates(
                expression = "5!",
                expected = "120",
                precision = 8,
            )
            assertCalculates(
                expression = "5!",
                expected = "120",
                precision = 64,
            )
            assertCalculates(
                expression = "-5!",
                expected = "-120",
                precision = 8,
            )
            assertCalculates(
                expression = "-5!",
                expected = "-120",
                precision = 64,
            )

            val factorial258: String =
                "5687846541188252502401986910609581044371186148365157351041432755" +
                    "3915228320989004061260555958946091088710623453508969559004059093" +
                    "3212002384927197135631103300587140329729467307538680223169022401" +
                    "0782346375971968092816049395248181961081900737484444182469765205" +
                    "1115339179081141100212631179271854890626131975300539844183321097" +
                    "5200811023205447488150635111242957849257597776540066364794827117" +
                    "4012676495609910835763730166491840141662449164555552700258425241" +
                    "6000000000000000000000000000000000000000000000000000000000000000"
            assertCalculates(
                expression = "258!",
                expected = factorial258,
                precision = 8,
            )
            assertCalculates(
                expression = "258!",
                expected = factorial258,
                precision = 64,
            )

            assertCalculatorError(
                expression = "259!",
                expected = CalculatorError.FactorialArgumentTooLarge,
            )
            assertCalculatorError(
                expression = "(-1)!",
                expected = CalculatorError.FactorialInvalidArgument,
            )
            assertCalculatorError(
                expression = "1.5!",
                expected = CalculatorError.FactorialInvalidArgument,
            )
            assertCalculatorError(
                expression = "(1 / 2)!",
                expected = CalculatorError.FactorialInvalidArgument,
            )
            assertCalculatorError(
                expression = "pi!",
                expected = CalculatorError.FactorialInvalidArgument,
            )
        }

    private suspend fun assertCalculates(
        expression: String,
        expected: String,
        angleUnit: AngleUnit = AngleUnit.RADIANS,
        precision: Int = 16,
    ) {
        val result: Result<List<Symbol>, CalculatorError> = calculate(
            expression = expression.toSymbols(),
            angleUnit = angleUnit,
            precision = precision,
        )

        assertTrue("Expected Ok($expected) but was $result", result is Result.Ok)
        val okResult: Result.Ok<List<Symbol>> = result as Result.Ok
        assertEquals(expected, okResult.value.toPlainText())
    }

    private suspend fun assertCalculatorError(
        expression: String,
        expected: CalculatorError,
        angleUnit: AngleUnit = AngleUnit.RADIANS,
        precision: Int = 16,
    ) {
        val result: Result<List<Symbol>, CalculatorError> = calculate(
            expression = expression.toSymbols(),
            angleUnit = angleUnit,
            precision = precision,
        )

        assertEquals(Result.Err(expected), result)
    }
}
