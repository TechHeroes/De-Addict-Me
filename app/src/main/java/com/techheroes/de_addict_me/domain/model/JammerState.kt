package com.techheroes.de_addict_me.domain.model

import java.time.Instant

/**
 * Process-wide state of the jammer. Owned by SessionController.
 * The UI observes this; the VPN service writes to it.
 */
sealed interface JammerState {
    data object Idle : JammerState

    data class Active(
        val sessionId: String,
        val startedAt: Instant,
        val endsAt: Instant,
        val intensity: BlockIntensity,
        val blockedPackages: Set<String>,
        /** True while the tunnel is up and target apps are losing traffic. */
        val tunnelUp: Boolean,
    ) : JammerState
}
