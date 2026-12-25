package com.gmail.comosense.calculator.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.gmail.comosense.calculator.data.proto.HistoryStore
import com.google.protobuf.InvalidProtocolBufferException
import java.io.InputStream
import java.io.OutputStream
import kotlin.coroutines.cancellation.CancellationException

internal object HistorySerializer : Serializer<HistoryStore> {
    override val defaultValue: HistoryStore =
        HistoryStore.getDefaultInstance()

    override suspend fun readFrom(
        input: InputStream,
    ): HistoryStore =
        try {
            HistoryStore.parseFrom(input)
        } catch (e: CancellationException) {
            throw e
        } catch (e: InvalidProtocolBufferException) {
            throw CorruptionException("Cannot read history.", e)
        }

    override suspend fun writeTo(
        t: HistoryStore,
        output: OutputStream,
    ) {
        t.writeTo(output)
    }
}
