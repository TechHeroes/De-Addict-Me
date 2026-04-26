package com.techheroes.de_addict_me.ui.screens.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techheroes.de_addict_me.data.InstalledAppsRepository
import com.techheroes.de_addict_me.data.preferences.PreferencesRepository
import com.techheroes.de_addict_me.domain.model.BlockedApp
import com.techheroes.de_addict_me.domain.model.DefaultBlockSuggestions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppPickerUiState(
    val loading: Boolean = true,
    val query: String = "",
    val apps: List<BlockedApp> = emptyList(),
) {
    val visibleApps: List<BlockedApp>
        get() = if (query.isBlank()) apps
        else apps.filter { it.label.contains(query, ignoreCase = true) }

    val selectedCount: Int get() = apps.count { it.isSelected }
}

@HiltViewModel
class AppPickerViewModel @Inject constructor(
    private val installedApps: InstalledAppsRepository,
    private val prefs: PreferencesRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AppPickerUiState())
    val state: StateFlow<AppPickerUiState> = _state.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val saved = prefs.selectedPackages.first()
            // First-time experience: pre-check the curated suggestions.
            val effectiveSelection =
                if (saved.isEmpty() && !prefs.onboardingDone.first()) {
                    DefaultBlockSuggestions.packageNames
                } else saved

            val apps = installedApps.loadUserVisibleApps(effectiveSelection)
            _state.update { it.copy(loading = false, apps = apps) }
        }
    }

    fun setQuery(q: String) {
        _state.update { it.copy(query = q) }
    }

    fun toggle(packageName: String) {
        _state.update { current ->
            current.copy(apps = current.apps.map {
                if (it.packageName == packageName) it.copy(isSelected = !it.isSelected) else it
            })
        }
    }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            val selected = _state.value.apps.filter { it.isSelected }.map { it.packageName }.toSet()
            prefs.setSelectedPackages(selected)
            onDone()
        }
    }
}
