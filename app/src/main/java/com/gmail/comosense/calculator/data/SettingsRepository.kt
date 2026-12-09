package com.gmail.comosense.calculator.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import com.gmail.comosense.calculator.common.Result
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

internal enum class SettingsRepositoryError {
    RepairFailed,
    PrecisionUpdateFailed,
}

internal class SettingsRepository(
    private val dataStore: DataStore<Preferences>,
) {
    private object SettingsKeys {
        val PRECISION: Preferences.Key<Int> = intPreferencesKey("precision")
    }

    val settings: Flow<Settings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val precision: Int = preferences[SettingsKeys.PRECISION]
                ?.takeIf(::isValidPrecision)
                ?: SettingsConstraints.DEFAULT_PRECISION

            Settings(
                precision = precision,
            )
        }

    suspend fun repairInvalidSettings(): Result<Unit, SettingsRepositoryError> =
        edit(
            error = SettingsRepositoryError.RepairFailed,
            transform = { preferences ->
                preferences[SettingsKeys.PRECISION]?.let { precision ->
                    if (!isValidPrecision(precision)) {
                        preferences[SettingsKeys.PRECISION] =
                            SettingsConstraints.DEFAULT_PRECISION
                    }
                }
            },
        )

    suspend fun updatePrecision(
        precision: Int,
    ): Result<Unit, SettingsRepositoryError> {
        if (!isValidPrecision(precision)) {
            return Result.Err(SettingsRepositoryError.PrecisionUpdateFailed)
        }

        return edit(
            error = SettingsRepositoryError.PrecisionUpdateFailed,
            transform = { preferences ->
                preferences[SettingsKeys.PRECISION] = precision
            },
        )
    }

    private fun isValidPrecision(
        precision: Int,
    ): Boolean =
        precision in SettingsConstraints.VALID_PRECISIONS

    private suspend fun edit(
        error: SettingsRepositoryError,
        transform: suspend (MutablePreferences) -> Unit,
    ): Result<Unit, SettingsRepositoryError> =
        try {
            dataStore.edit(transform)
            Result.Ok(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.Err(error)
        }
}
