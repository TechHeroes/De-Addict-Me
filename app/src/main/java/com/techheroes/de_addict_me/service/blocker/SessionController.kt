package com.techheroes.de_addict_me.service.blocker

import com.techheroes.de_addict_me.domain.model.JammerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Process-singleton holder for the jammer's state.
 * Hilt-provided so both the VPN service and the UI ViewModels see the same instance.
 *
 * The VPN service writes to it; the UI reads.
 */
@Singleton
class SessionController @Inject constructor() {

    private val _state = MutableStateFlow<JammerState>(JammerState.Idle)
    val state: StateFlow<JammerState> = _state.asStateFlow()

    fun setActive(active: JammerState.Active) {
        _state.value = active
    }

    fun setIdle() {
        _state.value = JammerState.Idle
    }

    fun updateTunnel(up: Boolean) {
        _state.update { current ->
            if (current is JammerState.Active) current.copy(tunnelUp = up) else current
        }
    }
}
