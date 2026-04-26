package com.techheroes.de_addict_me.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Defines how aggressively the jammer disrupts traffic.
 * In MVP we only ship STRICT, but the type is here from day one
 * so we don't need to break callers in Phase 2.
 */
enum class BlockIntensity(
    val downRange: ClosedRange<Duration>,   // tunnel up = target apps blocked
    val upRange: ClosedRange<Duration>,     // tunnel down = full normal connectivity
) {
    GENTLE(downRange = 10.seconds..20.seconds, upRange = 120.seconds..180.seconds),
    STRICT(downRange = 60.seconds..90.seconds, upRange = 30.seconds..60.seconds),
    CHAOS(downRange = 90.seconds..150.seconds, upRange = 10.seconds..20.seconds);

    companion object {
        val DEFAULT: BlockIntensity = STRICT
    }
}
