package com.techheroes.de_addict_me.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.techheroes.de_addict_me.domain.model.BlockIntensity
import com.techheroes.de_addict_me.domain.model.FocusDuration
import com.techheroes.de_addict_me.domain.model.FocusSchedule
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "deaddict_prefs")

/**
 * Single source of truth for user preferences. Backed by Jetpack DataStore.
 * Intentionally minimal — Room comes in Phase 3 for session history.
 */
@Singleton
class PreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val SELECTED_PACKAGES = stringSetPreferencesKey("selected_packages")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LAST_DURATION = stringPreferencesKey("last_duration")
        val LAST_INTENSITY = stringPreferencesKey("last_intensity")
        val SCHEDULES = stringPreferencesKey("schedules")
    }

    val selectedPackages: Flow<Set<String>> =
        context.dataStore.data.map { it[Keys.SELECTED_PACKAGES].orEmpty() }

    val onboardingDone: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }

    val lastDuration: Flow<FocusDuration> =
        context.dataStore.data.map {
            it[Keys.LAST_DURATION]?.let { name -> runCatching { FocusDuration.valueOf(name) }.getOrNull() }
                ?: FocusDuration.DEFAULT
        }

    val lastIntensity: Flow<BlockIntensity> =
        context.dataStore.data.map {
            it[Keys.LAST_INTENSITY]?.let { name -> runCatching { BlockIntensity.valueOf(name) }.getOrNull() }
                ?: BlockIntensity.DEFAULT
        }

    val schedules: Flow<List<FocusSchedule>> =
        context.dataStore.data.map {
            it[Keys.SCHEDULES]?.let { json ->
                runCatching { Json.decodeFromString<List<FocusSchedule>>(json) }.getOrNull()
            } ?: emptyList()
        }

    suspend fun setSelectedPackages(packages: Set<String>) {
        context.dataStore.edit { it[Keys.SELECTED_PACKAGES] = packages }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setLastDuration(duration: FocusDuration) {
        context.dataStore.edit { it[Keys.LAST_DURATION] = duration.name }
    }

    suspend fun setLastIntensity(intensity: BlockIntensity) {
        context.dataStore.edit { it[Keys.LAST_INTENSITY] = intensity.name }
    }

    suspend fun setSchedules(schedules: List<FocusSchedule>) {
        context.dataStore.edit { it[Keys.SCHEDULES] = Json.encodeToString(schedules) }
    }
}
