package com.techheroes.de_addict_me.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techheroes.de_addict_me.data.preferences.PreferencesRepository
import com.techheroes.de_addict_me.domain.model.BlockIntensity
import com.techheroes.de_addict_me.domain.model.FocusDuration
import com.techheroes.de_addict_me.domain.model.JammerState
import com.techheroes.de_addict_me.service.blocker.SessionController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val selectedPackages: Set<String> = emptySet(),
    val duration: FocusDuration = FocusDuration.DEFAULT,
    val intensity: BlockIntensity = BlockIntensity.DEFAULT,
    val jammer: JammerState = JammerState.Idle,
) {
    val canStart: Boolean get() = selectedPackages.isNotEmpty() && jammer is JammerState.Idle
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val prefs: PreferencesRepository,
    sessionController: SessionController,
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        prefs.selectedPackages,
        prefs.lastDuration,
        prefs.lastIntensity,
        sessionController.state,
    ) { pkgs, duration, intensity, jammer ->
        HomeUiState(pkgs, duration, intensity, jammer)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun setDuration(d: FocusDuration) {
        viewModelScope.launch { prefs.setLastDuration(d) }
    }

    fun setIntensity(i: BlockIntensity) {
        viewModelScope.launch { prefs.setLastIntensity(i) }
    }
}
