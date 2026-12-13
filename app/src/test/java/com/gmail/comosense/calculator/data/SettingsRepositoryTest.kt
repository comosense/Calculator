package com.gmail.comosense.calculator.data

import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import com.gmail.comosense.calculator.FakeDataStore
import com.gmail.comosense.calculator.common.Result
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsRepositoryTest {
    private val precisionKey: Preferences.Key<Int> = intPreferencesKey("precision")

    @Test
    fun settings_defaultsAndFallsBackForInvalidStoredPrecision() =
        runTest {
            val emptyRepo: SettingsRepository = createRepository()
            assertEquals(
                Settings(
                    precision = SettingsConstraints.DEFAULT_PRECISION,
                ),
                emptyRepo.settings.first(),
            )

            val invalidRepo: SettingsRepository = createRepository(
                initialValue = preferencesOf(precisionKey to 999),
            )
            assertEquals(
                Settings(
                    precision = SettingsConstraints.DEFAULT_PRECISION,
                ),
                invalidRepo.settings.first(),
            )
        }

    @Test
    fun repairInvalidSettings_fixesOutOfRangePrecision() =
        runTest {
            val dataStore: FakeDataStore<Preferences> = FakeDataStore(
                initialValue = preferencesOf(precisionKey to 999),
            )
            val repository = SettingsRepository(dataStore)

            assertEquals(
                Result.Ok(Unit),
                repository.repairInvalidSettings(),
            )
            assertEquals(
                SettingsConstraints.DEFAULT_PRECISION,
                dataStore.data.first()[precisionKey],
            )
        }

    @Test
    fun updatePrecision_validatesAndPersistsPrecision() =
        runTest {
            val repository: SettingsRepository = createRepository()

            assertEquals(
                Result.Err(SettingsRepositoryError.PrecisionUpdateFailed),
                repository.updatePrecision(12),
            )

            assertEquals(
                Result.Ok(Unit),
                repository.updatePrecision(32),
            )

            assertEquals(
                Settings(precision = 32),
                repository.settings.first(),
            )
        }

    @Test
    fun repository_handlesReadAndWriteErrorsGracefully() =
        runTest {
            val readIoErrorRepo: SettingsRepository = createRepository(
                readError = IOException("read failed"),
            )
            assertEquals(
                Settings(
                    precision = SettingsConstraints.DEFAULT_PRECISION,
                ),
                readIoErrorRepo.settings.first(),
            )

            val writeErrorRepo: SettingsRepository = createRepository(
                writeError = RuntimeException("write failed"),
            )
            assertEquals(
                Result.Err(SettingsRepositoryError.RepairFailed),
                writeErrorRepo.repairInvalidSettings(),
            )
            assertEquals(
                Result.Err(SettingsRepositoryError.PrecisionUpdateFailed),
                writeErrorRepo.updatePrecision(24),
            )
        }

    private fun createRepository(
        initialValue: Preferences = emptyPreferences(),
        readError: Throwable? = null,
        writeError: Throwable? = null,
    ): SettingsRepository =
        SettingsRepository(
            FakeDataStore(
                initialValue = initialValue,
                readError = readError,
                writeError = writeError,
            ),
        )
}
