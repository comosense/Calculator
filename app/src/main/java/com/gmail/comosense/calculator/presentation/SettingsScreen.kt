package com.gmail.comosense.calculator.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private const val INSCRIBED_LENGTH_RATIO: Float = 0.70710677f

@OptIn(FlowPreview::class)
@Composable
internal fun SettingsScreen(
    settings: Settings,
    onAppAction: (AppAction) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler {
        onBack()
    }

    ScreenScaffold(timeText = {}) {
        val coroutineScope: CoroutineScope = rememberCoroutineScope()
        val precisionIndex: Int = SettingsConstraints.VALID_PRECISIONS
            .indexOf(settings.precision)
            .takeIf { index -> index >= 0 }
            ?: SettingsConstraints.VALID_PRECISIONS
                .indexOf(SettingsConstraints.DEFAULT_PRECISION)
        val precisionPickerState: PickerState = rememberPickerState(
            initialNumberOfOptions = SettingsConstraints.VALID_PRECISIONS.size,
            initiallySelectedIndex = precisionIndex,
            shouldRepeatOptions = false,
        )
        val currentOnAppAction: (AppAction) -> Unit by rememberUpdatedState(onAppAction)

        var lastDispatchedPrecision: Int by remember(precisionPickerState) {
            mutableIntStateOf(
                SettingsConstraints.VALID_PRECISIONS[
                    precisionPickerState.selectedOptionIndex,
                ],
            )
        }

        fun dispatchPrecisionIfChanged(
            precision: Int,
        ) {
            if (precision != lastDispatchedPrecision) {
                lastDispatchedPrecision = precision
                currentOnAppAction(AppAction.SetPrecision(precision))
            }
        }

        DisposableEffect(precisionPickerState) {
            onDispose {
                dispatchPrecisionIfChanged(
                    precision = SettingsConstraints.VALID_PRECISIONS[
                        precisionPickerState.selectedOptionIndex,
                    ],
                )
            }
        }

        LaunchedEffect(precisionPickerState) {
            snapshotFlow { precisionPickerState.selectedOptionIndex }
                .map { index -> SettingsConstraints.VALID_PRECISIONS[index] }
                .distinctUntilChanged()
                .debounce(500.milliseconds)
                .collect { precision -> dispatchPrecisionIfChanged(precision) }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(AppTheme.settingsScreenColors.background),
        ) {
            val displayWidth: Dp = maxWidth
            val displayHeight: Dp = maxHeight

            val inscribedLength: Dp =
                minOf(displayWidth, displayHeight) * INSCRIBED_LENGTH_RATIO
            val verticalMargin: Dp =
                (displayHeight - inscribedLength) / 2f

            val labelHeight: Dp = verticalMargin
            val subLabelHeight: Dp = labelHeight
            val buttonHeight: Dp = verticalMargin * 1.5f
            val pickerHeight: Dp =
                (displayHeight - (labelHeight + subLabelHeight + buttonHeight))
                    .coerceAtLeast(0.dp)
            val baseStyle: TextStyle = LocalTextStyle.current.copy(
                fontSize = TextUnit.Unspecified,
                textAlign = TextAlign.Center,
                lineHeight = TextUnit.Unspecified,
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.size(
                        width = inscribedLength,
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
                        width = inscribedLength,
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

                Picker(
                    state = precisionPickerState,
                    contentDescription = {
                        SettingsConstraints.VALID_PRECISIONS[
                            precisionPickerState.selectedOptionIndex,
                        ].toString()
                    },
                    modifier = Modifier
                        .requestFocusOnHierarchyActive()
                        .size(
                            width = inscribedLength,
                            height = pickerHeight,
                        ),
                ) { index ->
                    val isEnabled: Boolean by remember(index, precisionPickerState) {
                        derivedStateOf {
                            index != precisionPickerState.selectedOptionIndex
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
                                    precisionPickerState.animateScrollToOption(index)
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

                EdgeButton(
                    onClick = onBack,
                    modifier = Modifier.size(
                        width = displayWidth,
                        height = buttonHeight,
                    ),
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
        }
    }
}
