package com.techheroes.de_addict_me.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * Pomodoro-friendly fixed durations for the MVP. Custom durations come in Phase 2.
 */
enum class FocusDuration(val duration: Duration, val label: String) {
    SHORT(25.minutes, "25 mins"),
    MEDIUM(50.minutes, "50 mins"),
    LONG(90.minutes, "90 mins");

    companion object {
        val DEFAULT: FocusDuration = SHORT
    }
}
