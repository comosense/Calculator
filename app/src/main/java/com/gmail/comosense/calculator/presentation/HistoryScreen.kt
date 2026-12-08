package com.gmail.comosense.calculator.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.Icon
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
    val iconDescription: String = "",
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
                )
            }

            BackEdgeButton(
                onClick = { onHistoryAction(HistoryAction.Back) },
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

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            val edgeButtonModifier: Modifier = Modifier.scrollable(
                state = listState,
                orientation = Orientation.Vertical,
                reverseDirection = true,
                overscrollEffect = rememberOverscrollEffect(),
            )

            if (deleteMode) {
                EdgeButton(
                    onClick = { onHistoryAction(HistoryAction.ClearHistory) },
                    modifier = edgeButtonModifier,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppTheme.historyScreenColors.clearButtonContainer,
                        contentColor = AppTheme.historyScreenColors.clearButtonContent,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.history_screen_clear),
                        fontSize = AppTheme.historyScreenDimensions.buttonFontSize,
                    )
                }
            } else {
                BackEdgeButton(
                    onClick = { onHistoryAction(HistoryAction.Back) },
                    modifier = edgeButtonModifier,
                )
            }
        },
    ) { contentPadding ->
        HistoryList(
            listState = listState,
            transformationSpec = rememberTransformationSpec(),
            contentPadding = contentPadding,
            historyItemAppearance = if (deleteMode) {
                HistoryItemAppearance(
                    containerColor = AppTheme.historyScreenColors.deleteEntryContainer,
                    contentColor = AppTheme.historyScreenColors.deleteEntryContent,
                    expressionColor = AppTheme.historyScreenColors.deleteEntryExpression,
                    resultColor = AppTheme.historyScreenColors.deleteEntryResult,
                    icon = painterResource(R.drawable.ic_delete),
                    iconDescription = stringResource(R.string.content_description_delete),
                    iconColor = AppTheme.historyScreenColors.deleteEntryIcon,
                )
            } else {
                HistoryItemAppearance(
                    containerColor = AppTheme.historyScreenColors.entryContainer,
                    contentColor = AppTheme.historyScreenColors.entryContent,
                    expressionColor = AppTheme.historyScreenColors.entryExpression,
                    resultColor = AppTheme.historyScreenColors.entryResult,
                )
            },
            onHistoryAction = onHistoryAction,
            historyEntries = historyEntries,
            symbolFormatter = symbolFormatter,
        )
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
private fun HistoryList(
    listState: TransformingLazyColumnState,
    transformationSpec: TransformationSpec,
    contentPadding: PaddingValues,
    historyItemAppearance: HistoryItemAppearance,
    onHistoryAction: (HistoryAction) -> Unit,
    historyEntries: List<HistoryEntry>,
    symbolFormatter: SymbolFormatter,
) {
    TransformingLazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.historyScreenColors.background),
        state = listState,
        contentPadding = contentPadding,
    ) {
        items(
            count = historyEntries.size,
            key = { index -> historyEntries[index].id },
        ) { index ->
            HistoryItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .transformedHeight(this, transformationSpec)
                    .minimumVerticalContentPadding(
                        ButtonDefaults.minimumVerticalListContentPadding,
                    ),
                transformation = SurfaceTransformation(transformationSpec),
                historyEntry = historyEntries[index],
                historyItemAppearance = historyItemAppearance,
                onHistoryAction = onHistoryAction,
                symbolFormatter = symbolFormatter,
            )
        }
    }
}

@Composable
private fun HistoryItem(
    modifier: Modifier,
    transformation: SurfaceTransformation,
    historyEntry: HistoryEntry,
    historyItemAppearance: HistoryItemAppearance,
    onHistoryAction: (HistoryAction) -> Unit,
    symbolFormatter: SymbolFormatter,
) {
    val expressionScrollState: ScrollState = rememberScrollState()
    val resultScrollState: ScrollState = rememberScrollState()

    Button(
        onClick = {
            onHistoryAction(HistoryAction.SelectHistoryEntry(historyEntry.id))
        },
        onLongClick = {
            onHistoryAction(HistoryAction.ToggleDeleteMode)
        },
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = historyItemAppearance.containerColor,
            contentColor = historyItemAppearance.contentColor,
        ),
        transformation = transformation,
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
            )
        },
    )
}
