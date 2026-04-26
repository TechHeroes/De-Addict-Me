package com.techheroes.de_addict_me.service.blocker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.techheroes.de_addict_me.domain.model.FocusSchedule
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScheduleManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleAlarms(schedules: List<FocusSchedule>) {
        schedules.forEach { schedule ->
            cancelAlarms(schedule)
            if (schedule.isEnabled) {
                scheduleNextOccurrences(schedule)
            }
        }
    }

    private fun scheduleNextOccurrences(schedule: FocusSchedule) {
        val now = LocalDateTime.now()

        schedule.daysOfWeek.forEach { day ->
            // Schedule START
            val startDateTime = getNextOccurrence(day, schedule.startTime, now)
            setAlarm(schedule.id, ScheduleReceiver.TYPE_START, startDateTime)

            // Schedule STOP
            val endDateTime = getNextOccurrence(day, schedule.endTime, now)
            setAlarm(schedule.id, ScheduleReceiver.TYPE_STOP, endDateTime)
        }
    }

    private fun getNextOccurrence(day: DayOfWeek, time: LocalTime, now: LocalDateTime): LocalDateTime {
        var occurrence = LocalDateTime.of(now.toLocalDate(), time)
        if (occurrence.dayOfWeek != day || occurrence.isBefore(now)) {
            occurrence = occurrence.with(TemporalAdjusters.nextOrSame(day))
            if (occurrence.isBefore(now)) {
                occurrence = occurrence.with(TemporalAdjusters.next(day))
            }
        }
        return occurrence
    }

    private fun setAlarm(scheduleId: String, type: String, dateTime: LocalDateTime) {
        val intent = Intent(context, ScheduleReceiver::class.java).apply {
            putExtra(ScheduleReceiver.EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(ScheduleReceiver.EXTRA_TYPE, type)
        }

        val requestCode = (scheduleId.hashCode() + type.hashCode())
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAt = dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                } else {
                    // Fallback to inexact or ask user for permission. For MVP, we use setAndAllowWhileIdle
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } catch (e: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancelAlarms(schedule: FocusSchedule) {
        val intent = Intent(context, ScheduleReceiver::class.java)
        listOf(ScheduleReceiver.TYPE_START, ScheduleReceiver.TYPE_STOP).forEach { type ->
            val requestCode = (schedule.id.hashCode() + type.hashCode())
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
            }
        }
    }
}
