package com.gmail.comosense.calculator.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.Picker
import androidx.wear.compose.material3.PickerState
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.rememberPickerState
import com.gmail.comosense.calculator.R
import com.gmail.comosense.calculator.data.Settings
import com.gmail.comosense.calculator.data.SettingsConstraints
import com.gmail.comosense.calculator.presentation.theme.AppTheme
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Ratios derived from the geometry of the display area and header.
// See doc/settings-screen-constants.md for the derivation.
private const val LABEL_WIDTH_RATIO: Float = 0.5f
private const val LABEL_TOP_MARGIN_RATIO: Float = 0.0669873f
private const val INSCRIBED_LENGTH_RATIO: Float = 0.70710677f

@Composable
internal fun SettingsScreen(
    settings: Settings,
    onAppAction: (AppAction) -> Unit,
    onBack: () -> Unit,
) {
    val precisionPickerState: PickerState = rememberPrecisionPickerState(
        precision = settings.precision,
        onPrecisionChange = { precision ->
            onAppAction(AppAction.SetPrecision(precision))
        },
    )

    BackHandler {
        onBack()
    }

    ScreenScaffold(timeText = {}) {
        SettingsContent(
            precisionPickerState = precisionPickerState,
            onBack = onBack,
        )
    }
}

@OptIn(FlowPreview::class)
@Composable
private fun rememberPrecisionPickerState(
    precision: Int,
    onPrecisionChange: (Int) -> Unit,
): PickerState {
    val precisionIndex: Int = SettingsConstraints.VALID_PRECISIONS
        .indexOf(precision)
        .takeIf { index -> index >= 0 }
        ?: SettingsConstraints.VALID_PRECISIONS
            .indexOf(SettingsConstraints.DEFAULT_PRECISION)
    val pickerState: PickerState = rememberPickerState(
        initialNumberOfOptions = SettingsConstraints.VALID_PRECISIONS.size,
        initiallySelectedIndex = precisionIndex,
        shouldRepeatOptions = false,
    )
    val currentOnPrecisionChange: (Int) -> Unit by rememberUpdatedState(onPrecisionChange)
    val targetPrecision: Int = SettingsConstraints.VALID_PRECISIONS[precisionIndex]
    var lastPrecision: Int by remember(pickerState) {
        mutableIntStateOf(
            SettingsConstraints.VALID_PRECISIONS[
                pickerState.selectedOptionIndex,
            ],
        )
    }

    fun dispatchPrecisionIfChanged(
        newPrecision: Int,
    ) {
        if (newPrecision != lastPrecision) {
            lastPrecision = newPrecision
            currentOnPrecisionChange(newPrecision)
        }
    }

    DisposableEffect(pickerState) {
        onDispose {
            dispatchPrecisionIfChanged(
                newPrecision = SettingsConstraints.VALID_PRECISIONS[
                    pickerState.selectedOptionIndex,
                ],
            )
        }
    }

    LaunchedEffect(precisionIndex, pickerState) {
        val currentPickerPrecision: Int =
            SettingsConstraints.VALID_PRECISIONS[pickerState.selectedOptionIndex]

        if (targetPrecision != lastPrecision &&
            !pickerState.isScrollInProgress &&
            currentPickerPrecision == lastPrecision
        ) {
            lastPrecision = targetPrecision
            pickerState.scrollToOption(precisionIndex)
        }
    }

    LaunchedEffect(pickerState) {
        snapshotFlow { pickerState.selectedOptionIndex }
            .map { index -> SettingsConstraints.VALID_PRECISIONS[index] }
            .distinctUntilChanged()
            .debounce(500.milliseconds)
            .collect { newPrecision -> dispatchPrecisionIfChanged(newPrecision) }
    }

    return pickerState
}

@Composable
private fun SettingsContent(
    precisionPickerState: PickerState,
    onBack: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.settingsScreenColors.background),
    ) {
        val diameter: Dp = minOf(maxWidth, maxHeight)
        val topMargin: Dp = diameter * LABEL_TOP_MARGIN_RATIO
        val labelWidth: Dp = diameter * LABEL_WIDTH_RATIO
        val headerItemHeight: Dp = labelWidth / 5f
        val inscribedLength: Dp = diameter * INSCRIBED_LENGTH_RATIO

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(
                    modifier = Modifier.height(topMargin),
                )

                PrecisionHeader(
                    labelWidth = labelWidth,
                    labelHeight = headerItemHeight,
                    subLabelWidth = inscribedLength,
                    subLabelHeight = headerItemHeight,
                )

                PrecisionPicker(
                    state = precisionPickerState,
                    modifier = Modifier
                        .width(inscribedLength)
                        .weight(1f),
                )
            }

            BackEdgeButton(
                onClick = onBack,
            )
        }
    }
}

@Composable
private fun PrecisionHeader(
    labelWidth: Dp,
    labelHeight: Dp,
    subLabelWidth: Dp,
    subLabelHeight: Dp,
) {
    val baseStyle: TextStyle = LocalTextStyle.current.copy(
        fontSize = TextUnit.Unspecified,
        lineHeight = TextUnit.Unspecified,
        textDirection = TextDirection.Content,
    )

    Box(
        modifier = Modifier.size(
            width = labelWidth,
            height = labelHeight,
        ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        BasicText(
            text = stringResource(R.string.settings_screen_label_precision),
            style = baseStyle.copy(
                color = AppTheme.settingsScreenColors.label,
            ),
            softWrap = false,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(
                minFontSize = AppTheme.settingsScreenDimensions.labelMinFontSize,
                maxFontSize = AppTheme.settingsScreenDimensions.labelMaxFontSize,
            ),
        )
    }

    Box(
        modifier = Modifier.size(
            width = subLabelWidth,
            height = subLabelHeight,
        ),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = stringResource(R.string.settings_screen_sub_label_precision),
            style = baseStyle.copy(
                color = AppTheme.settingsScreenColors.subLabel,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
            autoSize = TextAutoSize.StepBased(
                minFontSize = AppTheme.settingsScreenDimensions.subLabelMinFontSize,
                maxFontSize = AppTheme.settingsScreenDimensions.subLabelMaxFontSize,
            ),
        )
    }
}

@Composable
private fun PrecisionPicker(
    state: PickerState,
    modifier: Modifier = Modifier,
) {
    val coroutineScope: CoroutineScope = rememberCoroutineScope()

    Picker(
        state = state,
        contentDescription = {
            SettingsConstraints.VALID_PRECISIONS[state.selectedOptionIndex].toString()
        },
        modifier = modifier.requestFocusOnHierarchyActive(),
    ) { index ->
        val isEnabled: Boolean by remember(index, state) {
            derivedStateOf {
                index != state.selectedOptionIndex
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    enabled = isEnabled,
                    interactionSource = null,
                    indication = null,
                ) {
                    coroutineScope.launch {
                        state.animateScrollToOption(index)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = SettingsConstraints.VALID_PRECISIONS[index].toString(),
                color = AppTheme.settingsScreenColors.picker,
                fontSize = AppTheme.settingsScreenDimensions.pickerFontSize,
            )
        }
    }
}

@Composable
private fun BackEdgeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EdgeButton(
        onClick = onClick,
        modifier = modifier,
        buttonSize = EdgeButtonSize.ExtraSmall,
        colors = ButtonDefaults.buttonColors(
            containerColor = AppTheme.settingsScreenColors.backButtonContainer,
            contentColor = AppTheme.settingsScreenColors.backButtonContent,
        ),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = stringResource(R.string.content_description_back),
            tint = AppTheme.settingsScreenColors.backButtonContent,
        )
    }
}
