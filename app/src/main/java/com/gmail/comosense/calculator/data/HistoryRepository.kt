package com.gmail.comosense.calculator.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import com.gmail.comosense.calculator.common.Result
import com.gmail.comosense.calculator.data.proto.HistoryStore
import com.gmail.comosense.calculator.domain.Symbol
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

internal enum class HistoryRepositoryError {
    AddHistoryEntryFailed,
    DeleteHistoryEntryFailed,
    ClearHistoryFailed,
    TooLarge,
    InvalidHistoryEntry,
}

internal class HistoryRepository(
    private val dataStore: DataStore<HistoryStore>,
) {
    val historyEntries: Flow<List<HistoryEntry>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(HistoryStore.getDefaultInstance())
            } else {
                throw exception
            }
        }
        .map { store ->
            store.historyEntriesList
                .take(HistoryConstraints.MAX_HISTORY_ENTRY_COUNT)
                .mapNotNull { protoHistoryEntry -> protoHistoryEntry.toHistoryEntryOrNull() }
                .distinctBy { entry -> entry.id }
        }

    suspend fun addHistoryEntry(
        expression: List<Symbol>,
        result: List<Symbol>,
    ): Result<Unit, HistoryRepositoryError> {
        if (expression.isEmpty() || result.isEmpty()) {
            return Result.Err(HistoryRepositoryError.InvalidHistoryEntry)
        }

        if (expression.size > HistoryConstraints.MAX_EXPRESSION_SIZE ||
            result.size > HistoryConstraints.MAX_RESULT_SIZE
        ) {
            return Result.Err(HistoryRepositoryError.TooLarge)
        }

        return updateData(
            error = HistoryRepositoryError.AddHistoryEntryFailed,
            transform = { store ->
                val historyEntry = HistoryEntry(
                    id = UUID.randomUUID().toString(),
                    expression = expression,
                    result = result,
                )

                val builder: HistoryStore.Builder = store
                    .toBuilder()
                    .addHistoryEntries(0, historyEntry.toProtoHistoryEntry())
                while (builder.historyEntriesCount > HistoryConstraints.MAX_HISTORY_ENTRY_COUNT) {
                    builder.removeHistoryEntries(builder.historyEntriesCount - 1)
                }
                builder.build()
            },
        )
    }

    suspend fun deleteHistoryEntry(
        id: String,
    ): Result<Unit, HistoryRepositoryError> =
        updateData(
            error = HistoryRepositoryError.DeleteHistoryEntryFailed,
            transform = { store ->
                val index: Int = store.historyEntriesList
                    .indexOfFirst { entry -> entry.id == id }

                if (index < 0) {
                    store
                } else {
                    store.toBuilder()
                        .removeHistoryEntries(index)
                        .build()
                }
            },
        )

    suspend fun clearHistory(): Result<Unit, HistoryRepositoryError> =
        updateData(
            error = HistoryRepositoryError.ClearHistoryFailed,
            transform = { store ->
                store.toBuilder()
                    .clearHistoryEntries()
                    .build()
            },
        )

    private suspend fun updateData(
        error: HistoryRepositoryError,
        transform: suspend (HistoryStore) -> HistoryStore,
    ): Result<Unit, HistoryRepositoryError> =
        try {
            dataStore.updateData(transform)
            Result.Ok(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.Err(error)
        }
}
