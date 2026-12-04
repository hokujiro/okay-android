package com.distractionapps.checkin.ui.timers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.entity.AlarmEntity
import com.distractionapps.checkin.data.db.entity.RoutineEntity
import com.distractionapps.checkin.data.db.entity.TimerEntity
import com.distractionapps.checkin.data.db.entity.TimerRunEntity
import com.distractionapps.checkin.data.repository.AlarmPermissionError
import com.distractionapps.checkin.data.repository.AlarmRepository
import com.distractionapps.checkin.data.repository.RoutineRepository
import com.distractionapps.checkin.data.repository.SYSTEM_TIMER_SOUND
import com.distractionapps.checkin.data.repository.TimerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TemporizadoresUiState(
    val savedTimers: List<TimerEntity> = emptyList(),
    val runningRuns: List<TimerRunEntity> = emptyList(),
    val alarms: List<AlarmEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList(),
    val timerSound: String = SYSTEM_TIMER_SOUND,
)

@HiltViewModel
class TemporizadoresViewModel @Inject constructor(
    private val timerRepository: TimerRepository,
    private val alarmRepository: AlarmRepository,
    private val routineRepository: RoutineRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TemporizadoresUiState(timerSound = timerRepository.getTimerSound()))
    val uiState: StateFlow<TemporizadoresUiState> = _uiState.asStateFlow()

    private val _errors = MutableSharedFlow<String>()
    val errors: SharedFlow<String> = _errors

    init {
        combine(
            timerRepository.observeSavedTimers(),
            timerRepository.observeRunningRuns(),
            alarmRepository.observeAlarms(),
            routineRepository.observeActiveRoutines(),
        ) { timers, runs, alarms, routines ->
            _uiState.value.copy(savedTimers = timers, runningRuns = runs, alarms = alarms, routines = routines)
        }.onEach { _uiState.value = it }.launchIn(viewModelScope)

        viewModelScope.launch { timerRepository.sweepExpiredRuns() }
    }

    fun createAndStartTimer(seconds: Int, save: Boolean, saveToWidget: Boolean, label: String) {
        viewModelScope.launch {
            if (save) {
                val id = timerRepository.createTimerPreset(label, seconds, saveToWidget)
                timerRepository.startTimer(id)
            } else {
                timerRepository.startAdHocTimer(seconds, label)
            }
        }
    }

    fun createTimerPreset(seconds: Int, saveToWidget: Boolean, label: String) {
        viewModelScope.launch { timerRepository.createTimerPreset(label, seconds, saveToWidget) }
    }

    fun startTimer(id: String) = viewModelScope.launch { timerRepository.startTimer(id) }
    fun removeTimerPreset(id: String) = viewModelScope.launch { timerRepository.removeTimerPreset(id) }
    fun toggleShowInWidget(id: String, flag: Boolean) = viewModelScope.launch { timerRepository.toggleShowInWidget(id, flag) }
    fun pauseRun(runId: String) = viewModelScope.launch { timerRepository.pauseTimerRun(runId) }
    fun resumeRun(runId: String) = viewModelScope.launch { timerRepository.resumeTimerRun(runId) }
    fun cancelRun(runId: String) = viewModelScope.launch { timerRepository.cancelTimerRun(runId) }

    fun setTimerSound(id: String) {
        timerRepository.setTimerSound(id)
        _uiState.value = _uiState.value.copy(timerSound = id)
    }

    fun removeAlarm(id: String) = viewModelScope.launch { alarmRepository.removeAlarm(id) }

    fun toggleAlarmEnabled(id: String) {
        viewModelScope.launch {
            try {
                alarmRepository.toggleAlarmEnabled(id)
            } catch (error: AlarmPermissionError) {
                _errors.emit(error.message ?: "No se pudo activar la alarma")
            }
        }
    }
}
