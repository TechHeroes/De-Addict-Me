package com.techheroes.de_addict_me.ui.screens.schedules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techheroes.de_addict_me.data.preferences.PreferencesRepository
import com.techheroes.de_addict_me.domain.model.FocusSchedule
import com.techheroes.de_addict_me.service.blocker.ScheduleManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class SchedulesViewModel @Inject constructor(
    private val prefs: PreferencesRepository,
    private val scheduleManager: ScheduleManager,
) : ViewModel() {

    val schedules: StateFlow<List<FocusSchedule>> = prefs.schedules.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    fun addSchedule(label: String, start: LocalTime, end: LocalTime, days: Set<DayOfWeek>) {
        viewModelScope.launch {
            val current = schedules.value.toMutableList()
            val new = FocusSchedule(label = label, startTime = start, endTime = end, daysOfWeek = days)
            current.add(new)
            prefs.setSchedules(current)
            scheduleManager.scheduleAlarms(current)
        }
    }

    fun toggleSchedule(scheduleId: String, enabled: Boolean) {
        viewModelScope.launch {
            val current = schedules.value.map {
                if (it.id == scheduleId) it.copy(isEnabled = enabled) else it
            }
            prefs.setSchedules(current)
            scheduleManager.scheduleAlarms(current)
        }
    }

    fun deleteSchedule(scheduleId: String) {
        viewModelScope.launch {
            val scheduleToDelete = schedules.value.find { it.id == scheduleId } ?: return@launch
            val current = schedules.value.filter { it.id != scheduleId }
            prefs.setSchedules(current)
            scheduleManager.cancelAlarms(scheduleToDelete)
        }
    }
}
