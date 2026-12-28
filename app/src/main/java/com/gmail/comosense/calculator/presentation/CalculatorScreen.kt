package com.gmail.comosense.calculator.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.ScreenScaffold
import com.gmail.comosense.calculator.R
import com.gmail.comosense.calculator.domain.Symbol
import com.gmail.comosense.calculator.presentation.theme.AppTheme
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance

// Ratios derived from the geometry of the display area and panels.
// See doc/calculator-screen-constants.md for the derivation.
private const val INSCRIBED_LENGTH_RATIO: Float = 0.70710677f
private const val PANEL_WIDTH_RATIO: Float = 0.9055385f
private const val KEY_SWITCHER_LENGTH_RATIO: Float = 0.14142136f

internal enum class CalculatorKeypad {
    Standard,
    Function,
}

internal data class CalculatorKeypadState(
    val keypad: CalculatorKeypad = CalculatorKeypad.Standard,
    val isInverse: Boolean = false,
)

internal enum class UiAction {
    ToggleKeypad,
    ToggleFunctionMode,
}

internal sealed interface CalculatorAction {
    data class App(
        val action: AppAction,
    ) : CalculatorAction

    data class Navigate(
        val screen: AppScreen,
    ) : CalculatorAction

    data class Ui(
        val action: UiAction,
    ) : CalculatorAction
}

internal sealed interface CalculatorEvent {
    data object HistoryEntryAdded : CalculatorEvent
}

private data class KeyAppearance(
    val containerColor: Color,
    val contentColor: Color,
    val minFontSize: TextUnit,
    val maxFontSize: TextUnit,
    val iconSize: Dp,
)

@Composable
internal fun CalculatorScreen(
    appState: AppState,
    calculatorKeypadState: CalculatorKeypadState,
    calculatorEvents: Flow<CalculatorEvent>,
    onAppAction: (AppAction) -> Unit,
    onCalculatorKeypadStateChange: ((CalculatorKeypadState) -> CalculatorKeypadState) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    symbolFormatter: SymbolFormatter,
) {
    val onCalculatorAction: (CalculatorAction) -> Unit = { calculatorAction ->
        when (calculatorAction) {
            is CalculatorAction.App -> {
                onAppAction(calculatorAction.action)
            }

            is CalculatorAction.Navigate -> {
                onNavigate(calculatorAction.screen)
            }

            is CalculatorAction.Ui -> {
                onCalculatorKeypadStateChange { state ->
                    when (calculatorAction.action) {
                        UiAction.ToggleKeypad -> {
                            state.copy(
                                keypad = when (state.keypad) {
                                    CalculatorKeypad.Standard -> CalculatorKeypad.Function
                                    CalculatorKeypad.Function -> CalculatorKeypad.Standard
                                },
                            )
                        }

                        UiAction.ToggleFunctionMode -> {
                            if (state.keypad != CalculatorKeypad.Function) {
                                return@onCalculatorKeypadStateChange state
                            }

                            state.copy(
                                isInverse = !state.isInverse,
                            )
                        }
                    }
                }
            }
        }
    }

    ScreenScaffold {
        MainPanel(
            modifier = Modifier.fillMaxSize(),
            onCalculatorAction = onCalculatorAction,
            appState = appState,
            calculatorKeypadState = calculatorKeypadState,
            calculatorEvents = calculatorEvents,
            symbolFormatter = symbolFormatter,
        )
    }
}

@Composable
private fun MainPanel(
    modifier: Modifier,
    onCalculatorAction: (CalculatorAction) -> Unit,
    appState: AppState,
    calculatorKeypadState: CalculatorKeypadState,
    calculatorEvents: Flow<CalculatorEvent>,
    symbolFormatter: SymbolFormatter,
) {
    BoxWithConstraints(
        modifier = modifier.background(AppTheme.calculatorScreenColors.background),
        contentAlignment = Alignment.Center,
    ) {
        val diameter: Dp = minOf(maxWidth, maxHeight)
        val inscribedLength: Dp = diameter * INSCRIBED_LENGTH_RATIO
        val expressionBoxHeight: Dp = inscribedLength / 5f
        val panelWidth: Dp = diameter * PANEL_WIDTH_RATIO
        val panelHeight: Dp = inscribedLength * (4f / 5f)
        val keySwitcherLength: Dp = diameter * KEY_SWITCHER_LENGTH_RATIO

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(
                modifier = Modifier.size(keySwitcherLength),
            )

            ExpressionBox(
                modifier = Modifier.size(
                    width = inscribedLength,
                    height = expressionBoxHeight,
                ),
                onCalculatorAction = onCalculatorAction,
                appState = appState,
                calculatorEvents = calculatorEvents,
                symbolFormatter = symbolFormatter,
            )

            AnimatedContent(
                targetState = calculatorKeypadState.keypad,
                modifier = Modifier
                    .size(
                        width = panelWidth,
                        height = panelHeight,
                    ),
                transitionSpec = {
                    slideInVertically(
                        animationSpec = tween(250),
                        initialOffsetY = { height -> height },
                    ) togetherWith slideOutVertically(
                        animationSpec = tween(250),
                        targetOffsetY = { height -> height },
                    )
                },
            ) { keypad ->
                Keypad(
                    keypad = if (keypad == CalculatorKeypad.Function) {
                        functionKeypad(
                            isInverse = calculatorKeypadState.isInverse,
                            appState = appState,
                        )
                    } else {
                        standardKeypad(
                            appState = appState,
                        )
                    },
                    itemSpacing = AppTheme.calculatorScreenDimensions.keySpacing,
                    modifier = Modifier.fillMaxSize(),
                    onCalculatorAction = onCalculatorAction,
                    symbolFormatter = symbolFormatter,
                )
            }

            IconButton(
                onClick = {
                    onCalculatorAction(CalculatorAction.Ui(UiAction.ToggleKeypad))
                },
                modifier = Modifier.size(keySwitcherLength),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_key_switcher),
                    contentDescription = stringResource(R.string.content_description_key_switcher),
                    modifier = Modifier.fillMaxSize(),
                    tint = AppTheme.calculatorScreenColors.keySwitcher,
                )
            }
        }
    }
}

@Composable
private fun ExpressionBox(
    modifier: Modifier,
    onCalculatorAction: (CalculatorAction) -> Unit,
    appState: AppState,
    calculatorEvents: Flow<CalculatorEvent>,
    symbolFormatter: SymbolFormatter,
) {
    val scrollState: ScrollState = rememberScrollState()
    val textMeasurer: TextMeasurer = rememberTextMeasurer()
    val blinkProgress: Animatable<Float, AnimationVector1D> = remember { Animatable(0f) }
    val blinkColor: Color = AppTheme.calculatorScreenColors.expressionBlinkBackground

    var isCalculatingDelayElapsed: Boolean by remember(appState.isCalculating) {
        mutableStateOf(false)
    }

    LaunchedEffect(appState.isCalculating) {
        if (appState.isCalculating) {
            delay(150.milliseconds)
            isCalculatingDelayElapsed = true
        }
    }

    LaunchedEffect(calculatorEvents) {
        calculatorEvents
            .filterIsInstance<CalculatorEvent.HistoryEntryAdded>()
            .collectLatest {
                blinkProgress.snapTo(0f)
                repeat(2) {
                    blinkProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(180),
                    )
                    blinkProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(350),
                    )
                }
            }
    }

    BoxWithConstraints(
        modifier = modifier
            .combinedClickable(
                enabled = !appState.isCalculating,
                onClickLabel = stringResource(R.string.calculator_screen_open_history),
                onClick = {
                    onCalculatorAction(CalculatorAction.Navigate(AppScreen.History))
                },
                onLongClickLabel = stringResource(R.string.calculator_screen_open_settings),
                onLongClick = {
                    onCalculatorAction(CalculatorAction.Navigate(AppScreen.Settings))
                },
            )
            .drawBehind {
                if (blinkProgress.value > 0f) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                blinkColor.copy(alpha = 0.375f * blinkProgress.value),
                                blinkColor.copy(alpha = 0.25f * blinkProgress.value),
                                blinkColor.copy(alpha = 0.125f * blinkProgress.value),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = size.maxDimension * 0.5f,
                        ),
                        cornerRadius = CornerRadius(
                            x = size.minDimension * 0.5f,
                            y = size.minDimension * 0.5f,
                        ),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val showCalculatingIndicator: Boolean = appState.isCalculating && isCalculatingDelayElapsed
        val expressionColor: Color = if (showCalculatingIndicator) {
            AppTheme.calculatorScreenColors.expressionInCalculating
        } else {
            AppTheme.calculatorScreenColors.expression
        }
        val expression: AnnotatedString = buildAnnotatedString {
            withStyle(style = SpanStyle(color = expressionColor)) {
                append(symbolFormatter.format(appState.baseExpression))
            }
            withStyle(style = SpanStyle(color = expressionColor.copy(alpha = 0.375f))) {
                append(symbolFormatter.format(appState.completionExpression))
            }
        }.ifEmpty {
            buildAnnotatedString {
                withStyle(style = SpanStyle(color = expressionColor)) {
                    append("0")
                }
            }
        }
        val minFontSize: TextUnit = AppTheme.calculatorScreenDimensions.expressionMinFontSize
        val maxFontSize: TextUnit = AppTheme.calculatorScreenDimensions.expressionMaxFontSize
        val density: Density = LocalDensity.current
        val baseStyle: TextStyle = LocalTextStyle.current.copy(
            fontWeight = FontWeight.Bold,
            lineHeight = TextUnit.Unspecified,
        )
        val measureStyle: TextStyle = baseStyle.copy(
            fontSize = minFontSize,
        )
        val measured: TextLayoutResult = remember(
            textMeasurer,
            expression,
            measureStyle,
            density,
        ) {
            textMeasurer.measure(
                text = expression,
                style = measureStyle,
            )
        }
        val shouldScroll: Boolean = with(density) {
            measured.size.width > maxWidth.toPx()
        }

        LaunchedEffect(
            expression,
            shouldScroll,
            scrollState.maxValue,
            appState.hasInput,
        ) {
            if (shouldScroll) {
                scrollState.scrollTo(
                    if (appState.hasInput) {
                        scrollState.maxValue
                    } else {
                        0
                    },
                )
            }
        }

        if (shouldScroll) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(scrollState),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = expression,
                    style = measureStyle.copy(
                        color = expressionColor,
                    ),
                    softWrap = false,
                    maxLines = 1,
                )
            }
        } else {
            BasicText(
                text = expression,
                style = baseStyle.copy(
                    color = expressionColor,
                    fontSize = TextUnit.Unspecified,
                ),
                softWrap = false,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = minFontSize,
                    maxFontSize = maxFontSize,
                ),
            )
        }

        if (showCalculatingIndicator) {
            val size: Dp = maxHeight * 0.75f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        role = Role.Button,
                        onClick = {
                            onCalculatorAction(CalculatorAction.App(AppAction.CancelCalculation))
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_cancel),
                    contentDescription = stringResource(R.string.content_description_cancel),
                    modifier = Modifier.size(size),
                    tint = AppTheme.calculatorScreenColors.cancelButton,
                )
            }
            CircularProgressIndicator(
                modifier = Modifier.size(size),
            )
        }
    }
}

@Composable
private fun Keypad(
    keypad: List<List<Key?>>,
    itemSpacing: Dp,
    modifier: Modifier,
    onCalculatorAction: (CalculatorAction) -> Unit,
    symbolFormatter: SymbolFormatter,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(itemSpacing),
    ) {
        keypad.forEach { keys ->
            KeysRow(
                keys = keys,
                itemSpacing = itemSpacing,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                onCalculatorAction = onCalculatorAction,
                symbolFormatter = symbolFormatter,
            )
        }
    }
}

@Composable
private fun KeysRow(
    keys: List<Key?>,
    itemSpacing: Dp,
    modifier: Modifier,
    onCalculatorAction: (CalculatorAction) -> Unit,
    symbolFormatter: SymbolFormatter,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(itemSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        keys.forEach { key ->
            if (key != null) {
                KeyButton(
                    key = key,
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f),
                    onCalculatorAction = onCalculatorAction,
                    symbolFormatter = symbolFormatter,
                )
            } else {
                Spacer(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f),
                )
            }
        }
    }
}

@Composable
private fun KeyButton(
    key: Key,
    modifier: Modifier,
    onCalculatorAction: (CalculatorAction) -> Unit,
    symbolFormatter: SymbolFormatter,
) {
    val keyAppearance: KeyAppearance = key.toAppearance()

    Button(
        onClick = { onCalculatorAction(key.calculatorAction) },
        onLongClick = key.alternateKeyOrNull?.let { alternateKey ->
            { onCalculatorAction(alternateKey.calculatorAction) }
        },
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = keyAppearance.containerColor,
            contentColor = keyAppearance.contentColor,
        ),
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            when (val display: KeyDisplay = key.toKeyDisplay(symbolFormatter)) {
                is KeyDisplay.Text -> {
                    BasicText(
                        text = display.text,
                        style = LocalTextStyle.current.copy(
                            color = keyAppearance.contentColor,
                            fontSize = TextUnit.Unspecified,
                            textAlign = TextAlign.Center,
                            lineHeight = TextUnit.Unspecified,
                        ),
                        softWrap = false,
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = keyAppearance.minFontSize,
                            maxFontSize = keyAppearance.maxFontSize,
                        ),
                    )
                }

                is KeyDisplay.Icon -> {
                    Icon(
                        painter = painterResource(display.iconResId),
                        contentDescription = stringResource(display.contentDescriptionResId),
                        modifier = Modifier.size(keyAppearance.iconSize),
                        tint = keyAppearance.contentColor,
                    )
                }
            }
        }
    }
}

private fun standardKeypad(
    appState: AppState,
): List<List<Key?>> {
    val deleteKey: Key =
        if (appState.hasInput) {
            Key.Backspace
        } else {
            Key.Clear
        }
    val plusKey: Key =
        if (appState.canAppend(Symbol.Operator.Add)) {
            Key.Add
        } else {
            Key.Positive
        }
    val minusKey: Key =
        if (appState.canAppend(Symbol.Operator.Subtract)) {
            Key.Subtract
        } else {
            Key.Negative
        }
    val parenthesisKey: Key =
        if (appState.canAppend(Symbol.GroupEnd.ClosingParenthesis)) {
            Key.ClosingParenthesis
        } else {
            Key.OpeningParenthesis
        }

    return listOf(
        listOf(
            Key.Digit(7),
            Key.Digit(8),
            Key.Digit(9),
            deleteKey,
            Key.Equal,
        ),
        listOf(
            Key.Digit(4),
            Key.Digit(5),
            Key.Digit(6),
            Key.Multiply,
            Key.Divide,
        ),
        listOf(
            Key.Digit(1),
            Key.Digit(2),
            Key.Digit(3),
            plusKey,
            minusKey,
        ),
        listOf(
            null,
            Key.Digit(0),
            Key.Point,
            parenthesisKey,
            null,
        ),
    )
}

private fun functionKeypad(
    isInverse: Boolean,
    appState: AppState,
): List<List<Key?>> =
    if (!isInverse) {
        listOf(
            listOf(
                Key.Sqrt,
                Key.Power,
                Key.Factorial,
            ),
            listOf(
                Key.Log,
                Key.Ln,
                Key.Euler,
            ),
            listOf(
                Key.Sin,
                Key.Cos,
                Key.Tan,
            ),
            listOf(
                null,
                Key.AngleMode(appState.isRadians),
                Key.Pi,
                Key.FunctionMode(false),
                null,
            ),
        )
    } else {
        listOf(
            listOf(
                Key.Square,
                Key.Power,
                Key.Factorial,
            ),
            listOf(
                Key.PowerOfTen,
                Key.Exp,
                Key.Euler,
            ),
            listOf(
                Key.Arcsin,
                Key.Arccos,
                Key.Arctan,
            ),
            listOf(
                null,
                Key.AngleMode(appState.isRadians),
                Key.Pi,
                Key.FunctionMode(true),
                null,
            ),
        )
    }

@Composable
private fun Key.toAppearance(): KeyAppearance =
    when (style) {
        KeyStyle.Digit -> {
            KeyAppearance(
                containerColor = AppTheme.calculatorScreenColors.digitKeyContainer,
                contentColor = AppTheme.calculatorScreenColors.digitKeyContent,
                minFontSize = AppTheme.calculatorScreenDimensions.keyMinFontSize,
                maxFontSize = AppTheme.calculatorScreenDimensions.keyMaxFontSize,
                iconSize = AppTheme.calculatorScreenDimensions.keyIconSize,
            )
        }

        KeyStyle.Operator -> {
            KeyAppearance(
                containerColor = AppTheme.calculatorScreenColors.operatorKeyContainer,
                contentColor = AppTheme.calculatorScreenColors.operatorKeyContent,
                minFontSize = AppTheme.calculatorScreenDimensions.keyMinFontSize,
                maxFontSize = AppTheme.calculatorScreenDimensions.keyMaxFontSize,
                iconSize = AppTheme.calculatorScreenDimensions.keyIconSize,
            )
        }

        KeyStyle.Command -> {
            KeyAppearance(
                containerColor = AppTheme.calculatorScreenColors.commandKeyContainer,
                contentColor = AppTheme.calculatorScreenColors.commandKeyContent,
                minFontSize = AppTheme.calculatorScreenDimensions.keyMinFontSize,
                maxFontSize = AppTheme.calculatorScreenDimensions.keyMaxFontSize,
                iconSize = AppTheme.calculatorScreenDimensions.keyIconSize,
            )
        }

        KeyStyle.Mode -> {
            KeyAppearance(
                containerColor = AppTheme.calculatorScreenColors.modeKeyContainer,
                contentColor = AppTheme.calculatorScreenColors.modeKeyContent,
                minFontSize = AppTheme.calculatorScreenDimensions.keyMinFontSize,
                maxFontSize = AppTheme.calculatorScreenDimensions.keyMaxFontSize,
                iconSize = AppTheme.calculatorScreenDimensions.keyIconSizeLarge,
            )
        }
    }
