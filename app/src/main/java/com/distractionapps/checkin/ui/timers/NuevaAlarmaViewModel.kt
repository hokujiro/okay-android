package com.distractionapps.checkin.ui.timers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.entity.RoutineEntity
import com.distractionapps.checkin.data.repository.AlarmPermissionError
import com.distractionapps.checkin.data.repository.AlarmRepository
import com.distractionapps.checkin.data.repository.RoutineRepository
import com.distractionapps.checkin.domain.alarms.parseDaysOfWeek
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NuevaAlarmaUiState(
    val loaded: Boolean = false,
    val label: String = "",
    val hour: Int = 8,
    val minute: Int = 0,
    val days: Set<Int> = setOf(1, 2, 3, 4, 5),
    val routineId: String? = null,
    val sound: String = ALARM_SOUND_OPTIONS.first().first,
    val routines: List<RoutineEntity> = emptyList(),
    val deleted: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class NuevaAlarmaViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
    private val routineRepository: RoutineRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NuevaAlarmaUiState())
    val uiState: StateFlow<NuevaAlarmaUiState> = _uiState.asStateFlow()

    fun load(alarmId: String?, presetRoutineId: String?) {
        viewModelScope.launch {
            val routines = routineRepository.observeActiveRoutines().first()
            if (alarmId == null) {
                _uiState.value = _uiState.value.copy(loaded = true, routines = routines, routineId = presetRoutineId)
                return@launch
            }
            val alarm = alarmRepository.getAlarm(alarmId)
            if (alarm == null || alarm.deleted) {
                _uiState.value = _uiState.value.copy(loaded = true, deleted = true)
                return@launch
            }
            val parts = alarm.time.split(":").map { it.toIntOrNull() ?: 0 }
            _uiState.value = _uiState.value.copy(
                loaded = true,
                label = alarm.label,
                hour = parts.getOrElse(0) { 8 },
                minute = parts.getOrElse(1) { 0 },
                days = parseDaysOfWeek(alarm.daysOfWeek).toSet(),
                routineId = alarm.routineId,
                sound = alarm.sound ?: ALARM_SOUND_OPTIONS.first().first,
                routines = routines,
            )
        }
    }

    fun setLabel(value: String) { _uiState.value = _uiState.value.copy(label = value) }
    fun setTime(hour: Int, minute: Int) { _uiState.value = _uiState.value.copy(hour = hour, minute = minute) }
    fun setSound(id: String) { _uiState.value = _uiState.value.copy(sound = id) }
    fun setRoutineId(id: String?) { _uiState.value = _uiState.value.copy(routineId = id) }
    fun toggleDay(day: Int) {
        val days = _uiState.value.days
        _uiState.value = _uiState.value.copy(days = if (day in days) days - day else days + day)
    }
    fun clearError() { _uiState.value = _uiState.value.copy(errorMessage = null) }

    fun save(alarmId: String?, onSaved: () -> Unit) {
        val state = _uiState.value
        if (state.days.isEmpty()) return
        val time = "${state.hour.toString().padStart(2, '0')}:${state.minute.toString().padStart(2, '0')}"
        val label = state.label.trim().ifBlank { "Alarma" }
        viewModelScope.launch {
            try {
                if (alarmId != null) {
                    alarmRepository.updateAlarm(alarmId, label, time, state.days.toList(), state.sound, state.routineId)
                } else {
                    alarmRepository.createAlarm(label, time, state.days.toList(), state.routineId, state.sound)
                }
                onSaved()
            } catch (error: AlarmPermissionError) {
                _uiState.value = _uiState.value.copy(errorMessage = error.message)
            }
        }
    }

    fun delete(alarmId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            alarmRepository.removeAlarm(alarmId)
            onDeleted()
        }
    }
}
