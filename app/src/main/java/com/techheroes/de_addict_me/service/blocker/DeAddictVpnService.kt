package com.techheroes.de_addict_me.service.blocker

import android.app.Service
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import com.techheroes.de_addict_me.domain.model.BlockIntensity
import com.techheroes.de_addict_me.domain.model.JammerState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The DeAddictMe VPN jammer.
 *
 * What this does:
 *  - Establishes a local VPN tunnel (TUN) that disallows the user-selected
 *    target app packages from bypassing the tunnel.
 *  - Does NOT forward those apps' packets — from their perspective, no internet.
 *  - Brings the tunnel UP for a randomized window, then DOWN for a randomized
 *    window. While DOWN, all apps (including the target apps) get full normal
 *    connectivity. Repeat until the session timer expires.
 *
 * Why "tunnel toggle" rather than per-packet drop:
 *  - Simpler, battery-friendlier, easier to reason about for an MVP.
 *  - Per-packet drop (option B in DESIGN.md) is the Phase 2 upgrade.
 *
 * IMPORTANT: This service relies on the foreground-service notification staying
 * alive. We use foregroundServiceType=specialUse (declared in the manifest).
 */
@AndroidEntryPoint
class DeAddictVpnService : VpnService() {

    @Inject lateinit var sessionController: SessionController

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var jammerJob: Job? = null
    private var tunnel: ParcelFileDescriptor? = null

    private var isStopping = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        Log.d(TAG, "onStartCommand action=$action")

        when (action) {
            ACTION_START -> {
                val packages = intent.getStringArrayExtra(EXTRA_PACKAGES)?.toSet().orEmpty()
                val durationMs = intent.getLongExtra(EXTRA_DURATION_MS, 0L)
                val intensityName = intent.getStringExtra(EXTRA_INTENSITY) ?: BlockIntensity.DEFAULT.name
                val intensity = runCatching { BlockIntensity.valueOf(intensityName) }
                    .getOrDefault(BlockIntensity.DEFAULT)

                if (packages.isEmpty() || durationMs <= 0) {
                    Log.w(TAG, "Refusing to start: empty packages or non-positive duration")
                    stopSelf()
                    return START_NOT_STICKY
                }
                startSession(packages, durationMs, intensity)
            }
            ACTION_STOP -> stopSession()
            else -> {
                // Unknown action; do nothing.
            }
        }
        return START_NOT_STICKY
    }

    private fun startSession(
        blockedPackages: Set<String>,
        durationMs: Long,
        intensity: BlockIntensity,
    ) {
        synchronized(this) { isStopping = false }
        val now = Instant.now()
        val endsAt = now.plusMillis(durationMs)
        val active = JammerState.Active(
            sessionId = UUID.randomUUID().toString(),
            startedAt = now,
            endsAt = endsAt,
            intensity = intensity,
            blockedPackages = blockedPackages,
            tunnelUp = false,
        )
        sessionController.setActive(active)

        startInForeground(endsAt)

        jammerJob?.cancel()
        jammerJob = scope.launch { runJammerLoop(active) }
    }

    private suspend fun runJammerLoop(active: JammerState.Active) {
        try {
            while (scope.isActive && Instant.now().isBefore(active.endsAt)) {
                // ----- DOWN phase: tunnel up, target apps blocked -----
                bringTunnelUp(active.blockedPackages)
                sessionController.updateTunnel(up = true)
                val downSpan = randomBetween(active.intensity.downRange)
                val capped = capToRemaining(downSpan, active.endsAt)
                if (capped <= Duration.ZERO) break
                delay(capped.inWholeMilliseconds)

                if (Instant.now().isAfter(active.endsAt)) break

                // ----- UP phase: tunnel down, everyone has full connectivity -----
                bringTunnelDown()
                sessionController.updateTunnel(up = false)
                val upSpan = randomBetween(active.intensity.upRange)
                val capped2 = capToRemaining(upSpan, active.endsAt)
                if (capped2 <= Duration.ZERO) break
                delay(capped2.inWholeMilliseconds)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            // Expected on stop; don't log as error.
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Jammer loop error", t)
        } finally {
            withContext(Dispatchers.Main) {
                stopSession()
            }
        }
    }

    /**
     * Build the TUN with the user's target packages disallowed from bypassing.
     * Anything we don't forward is effectively dropped; we forward nothing,
     * so target apps see no traffic while the tunnel is up.
     */
    private fun bringTunnelUp(blockedPackages: Set<String>) {
        if (tunnel != null) return
        val builder = Builder()
            .setSession("DeAddictMe")
            .addAddress("10.42.42.1", 32)
            .addRoute("0.0.0.0", 0)
            // Force IPv6 traffic into the tunnel too, otherwise some apps slip out.
            .addAddress("fd42:4242:4242::1", 128)
            .addRoute("::", 0)
            .setBlocking(false)

        // Only the selected packages should be forced through (and thus dropped).
        // Everything else bypasses the VPN entirely and gets normal connectivity.
        // NOTE: addAllowedApplication and addDisallowedApplication are mutually
        // exclusive — calling both throws. Since our own package isn't in the
        // allow list, our traffic already bypasses the tunnel.
        var anyAllowed = false
        for (pkg in blockedPackages) {
            try {
                builder.addAllowedApplication(pkg)
                anyAllowed = true
            } catch (e: android.content.pm.PackageManager.NameNotFoundException) {
                Log.d(TAG, "Skipping uninstalled package: $pkg")
            }
        }
        if (!anyAllowed) {
            Log.w(TAG, "No installed packages from selection — nothing to block this cycle")
            return
        }

        try {
            tunnel = builder.establish()
            Log.d(TAG, "Tunnel UP")
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to establish tunnel", t)
        }
    }

    private fun bringTunnelDown() {
        try {
            tunnel?.close()
        } catch (_: Throwable) { /* best-effort */ }
        tunnel = null
        Log.d(TAG, "Tunnel DOWN")
    }

    private fun stopSession() {
        if (Thread.currentThread() != android.os.Looper.getMainLooper().thread) {
            scope.launch(Dispatchers.Main) { stopSession() }
            return
        }

        synchronized(this) {
            if (isStopping) return
            isStopping = true
        }

        Log.d(TAG, "stopSession")
        jammerJob?.cancel()
        jammerJob = null
        bringTunnelDown()
        sessionController.setIdle()
        stopForegroundCompat()
        stopSelf()
    }

    override fun onRevoke() {
        // Called when the user revokes VPN consent (e.g. starts a different VPN).
        Log.d(TAG, "onRevoke")
        stopSession()
        super.onRevoke()
    }

    override fun onDestroy() {
        scope.cancel()
        bringTunnelDown()
        super.onDestroy()
    }

    private fun startInForeground(endsAt: Instant) {
        val notification = BlockerNotifications.build(this, endsAt)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                BlockerNotifications.NOTIFICATION_ID,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(BlockerNotifications.NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun randomBetween(range: ClosedRange<Duration>): Duration {
        val lo = range.start.inWholeMilliseconds
        val hi = range.endInclusive.inWholeMilliseconds.coerceAtLeast(lo + 1)
        return Random.nextLong(lo, hi).milliseconds
    }

    private fun capToRemaining(d: Duration, endsAt: Instant): Duration {
        val remainingMs = java.time.Duration.between(Instant.now(), endsAt).toMillis()
        if (remainingMs <= 0) return Duration.ZERO
        return minOf(d.inWholeMilliseconds, remainingMs).milliseconds
    }

    companion object {
        private const val TAG = "DeAddictVpn"

        const val ACTION_START = "com.techheroes.de_addict_me.action.START"
        const val ACTION_STOP = "com.techheroes.de_addict_me.action.STOP"

        const val EXTRA_PACKAGES = "packages"
        const val EXTRA_DURATION_MS = "duration_ms"
        const val EXTRA_INTENSITY = "intensity"
    }
}
