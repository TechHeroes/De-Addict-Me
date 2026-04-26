package com.techheroes.de_addict_me.service.blocker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.techheroes.de_addict_me.data.preferences.PreferencesRepository
import com.techheroes.de_addict_me.domain.model.FocusSchedule
import com.techheroes.de_addict_me.domain.model.JammerState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

@AndroidEntryPoint
class ScheduleReceiver : BroadcastReceiver() {

    @Inject lateinit var prefs: PreferencesRepository
    @Inject lateinit var sessionController: SessionController
    @Inject lateinit var scheduleManager: ScheduleManager

    override fun onReceive(context: Context, intent: Intent) {
        Log.d("ScheduleReceiver", "Alarm received: ${intent.action}")

        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            CoroutineScope(Dispatchers.IO).launch {
                val schedules = prefs.schedules.first()
                scheduleManager.scheduleAlarms(schedules)
            }
            return
        }

        val scheduleId = intent.getStringExtra(EXTRA_SCHEDULE_ID) ?: return
        val type = intent.getStringExtra(EXTRA_TYPE) ?: return

        CoroutineScope(Dispatchers.IO).launch {
            val schedules = prefs.schedules.first()
            val schedule = schedules.find { it.id == scheduleId } ?: return@launch

            if (type == TYPE_START) {
                startScheduledSession(context, schedule)
            } else {
                stopScheduledSession(context)
            }

            // Reschedule for next week
            scheduleManager.scheduleAlarms(listOf(schedule))
        }
    }

    private suspend fun startScheduledSession(context: Context, schedule: FocusSchedule) {
        if (sessionController.state.value is JammerState.Active) {
            Log.d("ScheduleReceiver", "Session already active; skipping schedule start")
            return
        }

        val packages = prefs.selectedPackages.first()
        if (packages.isEmpty()) return

        val intensity = prefs.lastIntensity.first()

        // Calculate duration until endTime
        val now = LocalDateTime.now()
        var endDateTime = LocalDateTime.of(now.toLocalDate(), schedule.endTime)
        if (endDateTime.isBefore(now)) {
            endDateTime = endDateTime.plusDays(1)
        }
        val durationMs = Duration.between(now, endDateTime).toMillis()

        val startIntent = Intent(context, DeAddictVpnService::class.java).apply {
            action = DeAddictVpnService.ACTION_START
            putExtra(DeAddictVpnService.EXTRA_PACKAGES, packages.toTypedArray())
            putExtra(DeAddictVpnService.EXTRA_DURATION_MS, durationMs)
            putExtra(DeAddictVpnService.EXTRA_INTENSITY, intensity.name)
        }
        context.startForegroundService(startIntent)
    }

    private fun stopScheduledSession(context: Context) {
        val stopIntent = Intent(context, DeAddictVpnService::class.java).apply {
            action = DeAddictVpnService.ACTION_STOP
        }
        context.startService(stopIntent)
    }

    companion object {
        const val EXTRA_SCHEDULE_ID = "schedule_id"
        const val EXTRA_TYPE = "type"
        const val TYPE_START = "start"
        const val TYPE_STOP = "stop"
    }
}
