package com.distractionapps.checkin.ui.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.entity.RoutineEntity
import com.distractionapps.checkin.data.db.entity.RoutineLogEntity
import com.distractionapps.checkin.data.db.entity.RoutineTaskEntity
import com.distractionapps.checkin.data.db.entity.RoutineTaskLogEntity
import com.distractionapps.checkin.data.repository.AlarmRepository
import com.distractionapps.checkin.data.repository.RoutineRepository
import com.distractionapps.checkin.data.repository.TimerRepository
import com.distractionapps.checkin.data.db.entity.TimerEntity
import com.distractionapps.checkin.domain.timers.formatDuration
import com.distractionapps.checkin.domain.time.nowIso
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Spec UI §0/§3: rutinas no tiene lista propia — un único grafo pager(rutinas). */
@HiltViewModel
class RutinasViewModel @Inject constructor(
    private val repository: RoutineRepository,
    private val alarmRepository: AlarmRepository,
    private val timerRepository: TimerRepository,
) : ViewModel() {
    val routines: StateFlow<List<RoutineEntity>> = repository.observeActiveRoutines()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observeAlarmsForRoutine(routineId: String) = alarmRepository.observeAlarmsForRoutine(routineId)
    fun observeAllAlarms() = alarmRepository.observeAlarms()

    fun linkAlarm(alarmId: String, routineId: String) {
        viewModelScope.launch { alarmRepository.linkAlarmToRoutine(alarmId, routineId) }
    }

    fun startTimerForTask(timerId: String, taskTitle: String) {
        viewModelScope.launch { timerRepository.startTimerForTask(timerId, taskTitle) }
    }

    fun observeTasks(routineId: String): Flow<List<RoutineTaskEntity>> = repository.observeTasks(routineId)

    fun observeTodayTaskLogs(routineId: String): Flow<List<RoutineTaskLogEntity>> = repository.observeTodayTaskLogs(routineId)

    fun observeLogsInRange(routineId: String, fromDate: String, toDate: String): Flow<List<RoutineLogEntity>> =
        repository.observeLogsInRange(routineId, fromDate, toDate)

    fun createRoutine(name: String, icon: String, days: Set<Int>, onCreated: (String) -> Unit) {
        viewModelScope.launch { onCreated(repository.createRoutine(name = name, icon = icon, daysOfWeek = days.toList().ifEmpty { null })) }
    }

    fun updateRoutine(id: String, name: String, icon: String, days: Set<Int>) {
        viewModelScope.launch { repository.updateRoutine(id, name, icon, days.toList().ifEmpty { null }) }
    }

    fun renameRoutine(id: String, name: String) {
        viewModelScope.launch { repository.renameRoutine(id, name) }
    }

    fun setArchived(id: String, archived: Boolean) {
        viewModelScope.launch { repository.setArchived(id, archived) }
    }

    fun deleteRoutine(id: String) {
        viewModelScope.launch { repository.deleteRoutine(id) }
    }

    fun setPinned(id: String, pinned: Boolean) {
        viewModelScope.launch { repository.setPinned(id, pinned) }
    }

    val savedTimers: StateFlow<List<TimerEntity>> = timerRepository.observeSavedTimers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addTask(routineId: String, title: String, sortOrder: Int, symbol: String = "", timerId: String? = null) {
        viewModelScope.launch { repository.addTask(routineId, title, sortOrder, symbol, timerId) }
    }

    fun updateTask(task: RoutineTaskEntity, title: String, symbol: String, timerId: String?) {
        viewModelScope.launch { repository.updateTask(task, title, symbol, timerId) }
    }

    /** Temporizador guardado nuevo desde el editor de tarea; devuelve la fila para enlazarla ya. */
    suspend fun createTimer(seconds: Int): TimerEntity {
        val label = formatDuration(seconds)
        val id = timerRepository.createTimerPreset(label, seconds)
        return TimerEntity(id = id, label = label, durationSeconds = seconds, updatedAt = nowIso())
    }

    fun removeTask(task: RoutineTaskEntity) {
        viewModelScope.launch { repository.removeTask(task) }
    }

    fun toggleTask(routineId: String, taskId: String) {
        viewModelScope.launch { repository.toggleTodayTask(routineId, taskId) }
    }
}
