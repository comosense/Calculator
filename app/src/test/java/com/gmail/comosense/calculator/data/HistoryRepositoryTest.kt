package com.gmail.comosense.calculator.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.IOException
import com.gmail.comosense.calculator.FakeDataStore
import com.gmail.comosense.calculator.common.Result
import com.gmail.comosense.calculator.data.proto.HistoryStore
import com.gmail.comosense.calculator.domain.Symbol
import com.gmail.comosense.calculator.toSymbols
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryRepositoryTest {
    @Test
    fun addDeleteAndClear_manageHistoryEntriesWithLimit() =
        runTest {
            val repository: HistoryRepository = createRepository()
            val extra = 5

            for (i in 1..(HistoryConstraints.MAX_HISTORY_ENTRY_COUNT + extra)) {
                val addResult = repository.addHistoryEntry(
                    expression = i.toString().toSymbols(),
                    result = (-i).toString().toSymbols(),
                )
                assertEquals(
                    Result.Ok(Unit),
                    addResult,
                )
            }

            val entries: List<HistoryEntry> = repository.historyEntries.first()
            assertEquals(
                HistoryConstraints.MAX_HISTORY_ENTRY_COUNT,
                entries.size,
            )
            assertEquals(
                (HistoryConstraints.MAX_HISTORY_ENTRY_COUNT + extra).toString().toSymbols(),
                entries.first().expression,
            )
            assertEquals(
                (-(HistoryConstraints.MAX_HISTORY_ENTRY_COUNT + extra)).toString().toSymbols(),
                entries.first().result,
            )
            assertEquals(
                (extra + 1).toString().toSymbols(),
                entries.last().expression,
            )
            assertEquals(
                (-(extra + 1)).toString().toSymbols(),
                entries.last().result,
            )

            assertEquals(
                Result.Ok(Unit),
                repository.deleteHistoryEntry(entries.first().id),
            )
            assertEquals(
                HistoryConstraints.MAX_HISTORY_ENTRY_COUNT - 1,
                repository.historyEntries.first().size,
            )

            assertEquals(
                Result.Ok(Unit),
                repository.clearHistory(),
            )
            assertTrue(
                repository.historyEntries.first().isEmpty(),
            )
        }

    @Test
    fun addHistoryEntry_validatesSizeAndEmptyInputs() =
        runTest {
            val repository: HistoryRepository = createRepository()

            assertEquals(
                Result.Err(HistoryRepositoryError.InvalidHistoryEntry),
                repository.addHistoryEntry(
                    expression = emptyList(),
                    result = "1".toSymbols(),
                ),
            )
            assertEquals(
                Result.Err(HistoryRepositoryError.InvalidHistoryEntry),
                repository.addHistoryEntry(
                    expression = "1".toSymbols(),
                    result = emptyList(),
                ),
            )
            assertEquals(
                Result.Err(HistoryRepositoryError.TooLarge),
                repository.addHistoryEntry(
                    expression = List(HistoryConstraints.MAX_EXPRESSION_SIZE + 1) {
                        Symbol.Numeric.Digit(1)
                    },
                    result = "1".toSymbols(),
                ),
            )
            assertEquals(
                Result.Err(HistoryRepositoryError.TooLarge),
                repository.addHistoryEntry(
                    expression = "1".toSymbols(),
                    result = List(HistoryConstraints.MAX_RESULT_SIZE + 1) {
                        Symbol.Numeric.Digit(1)
                    },
                ),
            )
        }

    @Test
    fun repository_handlesReadAndWriteErrorGracefully() =
        runTest {
            val readIoErrorRepo: HistoryRepository = createRepository(
                readError = IOException("read failed"),
            )
            assertTrue(readIoErrorRepo.historyEntries.first().isEmpty())

            val writeErrorRepo: HistoryRepository = createRepository(
                writeError = RuntimeException("write failed"),
            )
            assertEquals(
                Result.Err(HistoryRepositoryError.AddHistoryEntryFailed),
                writeErrorRepo.addHistoryEntry(
                    expression = "1".toSymbols(),
                    result = "1".toSymbols(),
                ),
            )
            assertEquals(
                Result.Err(HistoryRepositoryError.DeleteHistoryEntryFailed),
                writeErrorRepo.deleteHistoryEntry("id"),
            )
            assertEquals(
                Result.Err(HistoryRepositoryError.ClearHistoryFailed),
                writeErrorRepo.clearHistory(),
            )
        }

    @Test
    fun serializer_roundTripsAndThrowsCorruptionExceptionOnMalformedData() =
        runTest {
            val entry = HistoryEntry(
                id = "id-1",
                expression = "1 + 2".toSymbols(),
                result = "3".toSymbols(),
            )
            val store: HistoryStore = HistoryStore.newBuilder()
                .addHistoryEntries(entry.toProtoHistoryEntry())
                .build()

            val output = ByteArrayOutputStream()
            HistorySerializer.writeTo(store, output)
            val restored: HistoryStore = HistorySerializer.readFrom(
                ByteArrayInputStream(output.toByteArray()),
            )
            assertEquals(
                store,
                restored,
            )

            var threwCorruption = false
            try {
                HistorySerializer.readFrom(
                    ByteArrayInputStream(byteArrayOf(0xFF.toByte())),
                )
            } catch (_: CorruptionException) {
                threwCorruption = true
            }
            assertTrue(threwCorruption)
        }

    private fun createRepository(
        initialValue: HistoryStore = HistoryStore.getDefaultInstance(),
        readError: Throwable? = null,
        writeError: Throwable? = null,
    ): HistoryRepository =
        HistoryRepository(
            FakeDataStore(
                initialValue = initialValue,
                readError = readError,
                writeError = writeError,
            ),
        )
}
