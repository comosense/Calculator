package com.gmail.comosense.calculator

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class FakeDataStore<T>(
    initialValue: T,
    private val readError: Throwable? = null,
    private val writeError: Throwable? = null,
) : DataStore<T> {
    private val mutex: Mutex = Mutex()
    private val state: MutableStateFlow<T> = MutableStateFlow(initialValue)

    override val data: Flow<T> = flow {
        readError?.let { throw it }
        emitAll(state)
    }

    override suspend fun updateData(
        transform: suspend (t: T) -> T,
    ): T =
        mutex.withLock {
            writeError?.let { throw it }
            val updated: T = transform(state.value)
            state.value = updated
            updated
        }
}
