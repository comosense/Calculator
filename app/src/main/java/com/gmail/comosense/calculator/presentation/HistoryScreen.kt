package com.gmail.comosense.calculator.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonColors
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.gmail.comosense.calculator.R
import com.gmail.comosense.calculator.data.HistoryEntry
import com.gmail.comosense.calculator.presentation.theme.AppTheme

private sealed interface HistoryAction {
    data object Back : HistoryAction

    data object ToggleDeleteMode : HistoryAction

    data class SelectHistoryEntry(
        val id: String,
    ) : HistoryAction

    data object ClearHistory : HistoryAction
}

private data class HistoryItemAppearance(
    val containerColor: Color,
    val contentColor: Color,
    val expressionColor: Color,
    val resultColor: Color,
    val icon: Painter? = null,
    val iconDescription: String? = null,
    val iconColor: Color = contentColor,
)

@Composable
internal fun HistoryScreen(
    historyEntries: List<HistoryEntry>,
    isDeleteMode: Boolean,
    onAppAction: (AppAction) -> Unit,
    onDeleteModeChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    symbolFormatter: SymbolFormatter,
) {
    var showClearDialog: Boolean by remember { mutableStateOf(false) }

    val onHistoryAction: (HistoryAction) -> Unit = { action ->
        when (action) {
            is HistoryAction.Back -> {
                if (isDeleteMode && historyEntries.isNotEmpty()) {
                    onDeleteModeChange(false)
                } else {
                    onBack()
                }
            }

            is HistoryAction.ToggleDeleteMode -> {
                onDeleteModeChange(!isDeleteMode)
            }

            is HistoryAction.SelectHistoryEntry -> {
                if (isDeleteMode) {
                    onAppAction(AppAction.DeleteHistoryEntry(action.id))
                } else {
                    onAppAction(AppAction.ApplyHistoryEntry(action.id))
                    onBack()
                }
            }

            is HistoryAction.ClearHistory -> {
                showClearDialog = true
            }
        }
    }

    BackHandler {
        onHistoryAction(HistoryAction.Back)
    }

    if (historyEntries.isEmpty()) {
        EmptyHistoryScreen(
            onHistoryAction = onHistoryAction,
        )
    } else {
        PopulatedHistoryScreen(
            deleteMode = isDeleteMode,
            onHistoryAction = onHistoryAction,
            historyEntries = historyEntries,
            symbolFormatter = symbolFormatter,
        )
    }

    ClearDialog(
        visible = showClearDialog,
        onConfirm = {
            onDeleteModeChange(false)
            onAppAction(AppAction.ClearHistory)
            showClearDialog = false
        },
        onDismiss = {
            showClearDialog = false
        },
    )
}

@Composable
private fun EmptyHistoryScreen(
    onHistoryAction: (HistoryAction) -> Unit,
) {
    ScreenScaffold { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppTheme.historyScreenColors.background),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(contentPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.history_screen_no_history),
                    color = AppTheme.historyScreenColors.emptyState,
                    fontSize = AppTheme.historyScreenDimensions.textFontSize,
                    textAlign = TextAlign.Center,
                    style = LocalTextStyle.current.copy(
                        textDirection = TextDirection.Content,
                    ),
                )
            }

            BackEdgeButton(
                onHistoryAction = onHistoryAction,
            )
        }
    }
}

@Composable
private fun PopulatedHistoryScreen(
    deleteMode: Boolean,
    onHistoryAction: (HistoryAction) -> Unit,
    historyEntries: List<HistoryEntry>,
    symbolFormatter: SymbolFormatter,
) {
    val listState: TransformingLazyColumnState = rememberTransformingLazyColumnState()
    val edgeButton: @Composable (BoxScope.() -> Unit) = {
        val edgeButtonModifier: Modifier = Modifier.scrollable(
            state = listState,
            orientation = Orientation.Vertical,
            reverseDirection = true,
            overscrollEffect = rememberOverscrollEffect(),
        )

        if (deleteMode) {
            CancelEdgeButton(
                onHistoryAction = onHistoryAction,
                modifier = edgeButtonModifier,
            )
        } else {
            BackEdgeButton(
                onHistoryAction = onHistoryAction,
                modifier = edgeButtonModifier,
            )
        }
    }
    val historyItemAppearance: HistoryItemAppearance = if (deleteMode) {
        HistoryItemAppearance(
            containerColor = AppTheme.historyScreenColors.deleteEntryContainer,
            contentColor = AppTheme.historyScreenColors.deleteEntryContent,
            expressionColor = AppTheme.historyScreenColors.deleteEntryExpression,
            resultColor = AppTheme.historyScreenColors.deleteEntryResult,
            icon = painterResource(R.drawable.ic_delete),
            iconColor = AppTheme.historyScreenColors.deleteEntryIcon,
        )
    } else {
        HistoryItemAppearance(
            containerColor = AppTheme.historyScreenColors.entryContainer,
            contentColor = AppTheme.historyScreenColors.entryContent,
            expressionColor = AppTheme.historyScreenColors.entryExpression,
            resultColor = AppTheme.historyScreenColors.entryResult,
        )
    }

    ScreenScaffold(
        scrollState = listState,
        edgeButton = edgeButton,
    ) { contentPadding ->
        val transformationSpec: TransformationSpec = rememberTransformationSpec()

        TransformingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(AppTheme.historyScreenColors.background),
            state = listState,
            contentPadding = contentPadding,
        ) {
            if (deleteMode) {
                item(
                    key = "clear_history",
                ) {
                    ClearButton(
                        onHistoryAction = onHistoryAction,
                        transformationSpec = transformationSpec,
                    )
                }
            }

            items(
                count = historyEntries.size,
                key = { index -> historyEntries[index].id },
            ) { index ->
                HistoryItem(
                    historyEntry = historyEntries[index],
                    transformationSpec = transformationSpec,
                    historyItemAppearance = historyItemAppearance,
                    onHistoryAction = onHistoryAction,
                    symbolFormatter = symbolFormatter,
                )
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.ClearButton(
    onHistoryAction: (HistoryAction) -> Unit,
    transformationSpec: TransformationSpec,
) {
    HistoryItemButton(
        onClick = { onHistoryAction(HistoryAction.ClearHistory) },
        onLongClick = { onHistoryAction(HistoryAction.ToggleDeleteMode) },
        colors = ButtonDefaults.buttonColors(
            containerColor = AppTheme.historyScreenColors.clearButtonContainer,
            contentColor = AppTheme.historyScreenColors.clearButtonContent,
        ),
        transformationSpec = transformationSpec,
    ) {
        BasicText(
            text = stringResource(R.string.history_screen_clear),
            modifier = Modifier.fillMaxWidth(),
            style = LocalTextStyle.current.copy(
                color = AppTheme.historyScreenColors.clearButtonContent,
                fontSize = TextUnit.Unspecified,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                textDirection = TextDirection.Content,
                lineHeight = TextUnit.Unspecified,
            ),
            softWrap = false,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(
                minFontSize = AppTheme.historyScreenDimensions.buttonMinFontSize,
                maxFontSize = AppTheme.historyScreenDimensions.buttonMaxFontSize,
            ),
        )
    }
}

@Composable
private fun TransformingLazyColumnItemScope.HistoryItem(
    historyEntry: HistoryEntry,
    transformationSpec: TransformationSpec,
    historyItemAppearance: HistoryItemAppearance,
    onHistoryAction: (HistoryAction) -> Unit,
    symbolFormatter: SymbolFormatter,
) {
    val expressionScrollState: ScrollState = rememberScrollState()
    val resultScrollState: ScrollState = rememberScrollState()

    HistoryItemButton(
        onClick = { onHistoryAction(HistoryAction.SelectHistoryEntry(historyEntry.id)) },
        onLongClick = { onHistoryAction(HistoryAction.ToggleDeleteMode) },
        colors = ButtonDefaults.buttonColors(
            containerColor = historyItemAppearance.containerColor,
            contentColor = historyItemAppearance.contentColor,
        ),
        transformationSpec = transformationSpec,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
        ) {
            historyItemAppearance.icon?.let { painter ->
                Icon(
                    painter = painter,
                    contentDescription = historyItemAppearance.iconDescription,
                    modifier = Modifier.align(Alignment.Center),
                    tint = historyItemAppearance.iconColor,
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = symbolFormatter.format(historyEntry.expression),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(expressionScrollState),
                    color = historyItemAppearance.expressionColor,
                    fontSize = AppTheme.historyScreenDimensions.expressionFontSize,
                    softWrap = false,
                    maxLines = 1,
                )

                Text(
                    text = symbolFormatter.format(historyEntry.result),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(resultScrollState),
                    color = historyItemAppearance.resultColor,
                    fontSize = AppTheme.historyScreenDimensions.resultFontSize,
                    textAlign = TextAlign.End,
                    softWrap = false,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.HistoryItemButton(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    colors: ButtonColors,
    transformationSpec: TransformationSpec,
    content: @Composable RowScope.() -> Unit,
) {
    val transformation: SurfaceTransformation = remember(transformationSpec) {
        SurfaceTransformation(transformationSpec)
    }

    Button(
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, transformationSpec)
            .minimumVerticalContentPadding(
                ButtonDefaults.minimumVerticalListContentPadding,
            ),
        onClick = onClick,
        onLongClick = onLongClick,
        colors = colors,
        transformation = transformation,
        content = content,
    )
}

@Composable
private fun BackEdgeButton(
    onHistoryAction: (HistoryAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    EdgeButton(
        onClick = { onHistoryAction(HistoryAction.Back) },
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = AppTheme.historyScreenColors.backButtonContainer,
            contentColor = AppTheme.historyScreenColors.backButtonContent,
        ),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = stringResource(R.string.content_description_back),
            tint = AppTheme.historyScreenColors.backButtonContent,
        )
    }
}

@Composable
private fun CancelEdgeButton(
    onHistoryAction: (HistoryAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    EdgeButton(
        onClick = { onHistoryAction(HistoryAction.Back) },
        modifier = modifier,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = AppTheme.historyScreenColors.cancelButtonContent,
        ),
        border = ButtonDefaults.outlinedButtonBorder(
            enabled = true,
            borderColor = AppTheme.historyScreenColors.cancelButtonContainer,
        ),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_cancel),
            contentDescription = stringResource(R.string.content_description_cancel),
            tint = AppTheme.historyScreenColors.cancelButtonContent,
        )
    }
}

@Composable
private fun ClearDialog(
    visible: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(
                onClick = onConfirm,
            )
        },
        title = {
            Text(
                text = stringResource(R.string.history_screen_clear_dialog_title),
                style = LocalTextStyle.current.copy(
                    textDirection = TextDirection.Content,
                ),
            )
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(
                onClick = onDismiss,
            )
        },
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_delete_alert),
                contentDescription = null,
                tint = AppTheme.historyScreenColors.clearDialogIcon,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.history_screen_clear_dialog_text),
                style = LocalTextStyle.current.copy(
                    textDirection = TextDirection.Content,
                ),
            )
        },
    )
}
