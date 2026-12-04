package com.distractionapps.checkin.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.entity.HomeSectionEntity
import com.distractionapps.checkin.data.db.entity.HomeSectionIds
import com.distractionapps.checkin.data.db.entity.RoutineEntity
import com.distractionapps.checkin.data.db.entity.RuleSheetEntity
import com.distractionapps.checkin.data.db.entity.TimerEntity
import com.distractionapps.checkin.data.db.entity.TimerRunEntity
import com.distractionapps.checkin.data.repository.AlarmRepository
import com.distractionapps.checkin.data.repository.CheckinRepository
import com.distractionapps.checkin.data.repository.HomeSectionsRepository
import com.distractionapps.checkin.data.repository.RoutineRepository
import com.distractionapps.checkin.data.repository.RuleRepository
import com.distractionapps.checkin.data.repository.TimerRepository
import com.distractionapps.checkin.domain.time.dateKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

/** Un elemento de la rejilla arrastrable de Hoy (spec UI §2/§3: rutinas + hojas + secciones mezcladas por sortOrder). */
sealed interface HomeGridItem {
    val id: String
    val sortOrder: Int

    data class RoutineItem(val routine: RoutineEntity, val checkedToday: Int, val totalToday: Int) : HomeGridItem {
        override val id get() = routine.id
        override val sortOrder get() = routine.sortOrder
    }

    data class RuleSheetItem(val sheet: RuleSheetEntity, val itemCount: Int) : HomeGridItem {
        override val id get() = sheet.id
        override val sortOrder get() = sheet.sortOrder
    }

    data class SectionItem(val section: HomeSectionEntity) : HomeGridItem {
        override val id get() = section.id
        override val sortOrder get() = section.sortOrder
    }
}

data class HomeUiState(
    val routines: List<RoutineEntity> = emptyList(),
    val ruleSheets: List<RuleSheetEntity> = emptyList(),
    val sections: List<HomeSectionEntity> = emptyList(),
    val gridItems: List<HomeGridItem> = emptyList(),
    val todayNote: String = "",
    val savedTimers: List<TimerEntity> = emptyList(),
    val runningRuns: List<TimerRunEntity> = emptyList(),
    val nextAlarmCaption: String = "—",
    /** Lo quitado de Inicio que se puede volver a poner: secciones fijas y rutinas archivadas. */
    val archivedSections: List<String> = emptyList(),
    val archivedRoutines: List<RoutineEntity> = emptyList(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val homeSectionsRepository: HomeSectionsRepository,
    private val checkinRepository: CheckinRepository,
    private val routineRepository: RoutineRepository,
    private val ruleRepository: RuleRepository,
    private val timerRepository: TimerRepository,
    private val alarmRepository: AlarmRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            homeSectionsRepository.ensureSeeded()
            val today = dateKey()
            checkinRepository.observeDayComments(today, today).onEach { comments ->
                _uiState.value = _uiState.value.copy(todayNote = comments.firstOrNull()?.comment ?: "")
            }.launchIn(viewModelScope)
        }

        combine(
            routineRepository.observeActiveRoutines(),
            ruleRepository.observeSheets(),
            homeSectionsRepository.observeSections(),
            homeSectionsRepository.archived,
        ) { routines, sheets, sections, archived -> listOf(routines, sheets, sections, archived) }
            .onEach { (routinesAny, sheetsAny, sectionsAny, archivedAny) ->
                @Suppress("UNCHECKED_CAST") val routines = routinesAny as List<RoutineEntity>
                @Suppress("UNCHECKED_CAST") val sheets = sheetsAny as List<RuleSheetEntity>
                @Suppress("UNCHECKED_CAST") val allSections = sectionsAny as List<HomeSectionEntity>
                @Suppress("UNCHECKED_CAST") val archived = archivedAny as Set<String>
                val sections = allSections.filter { it.id !in archived }
                _uiState.value = _uiState.value.copy(
                    routines = routines,
                    ruleSheets = sheets,
                    sections = sections,
                    archivedSections = HomeSectionIds.ALL.filter { it in archived },
                )
                rebuildGrid(routines, sheets, sections)
            }.launchIn(viewModelScope)
        routineRepository.observeArchivedRoutines()
            .onEach { _uiState.value = _uiState.value.copy(archivedRoutines = it) }
            .launchIn(viewModelScope)

        timerRepository.observeSavedTimers().onEach { _uiState.value = _uiState.value.copy(savedTimers = it) }.launchIn(viewModelScope)
        timerRepository.observeRunningRuns().onEach { _uiState.value = _uiState.value.copy(runningRuns = it) }.launchIn(viewModelScope)
        alarmRepository.observeAlarms().onEach { refreshNextAlarm() }.launchIn(viewModelScope)
    }

    private fun refreshNextAlarm() {
        viewModelScope.launch {
            val next = alarmRepository.nextAlarmOccurrence()
            _uiState.value = _uiState.value.copy(
                nextAlarmCaption = next?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(it.second) } ?: "—",
            )
        }
    }

    fun startTimer(id: String) = viewModelScope.launch { timerRepository.startTimer(id) }
    fun pauseRun(runId: String) = viewModelScope.launch { timerRepository.pauseTimerRun(runId) }
    fun resumeRun(runId: String) = viewModelScope.launch { timerRepository.resumeTimerRun(runId) }
    fun cancelRun(runId: String) = viewModelScope.launch { timerRepository.cancelTimerRun(runId) }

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

    private fun rebuildGrid(routines: List<RoutineEntity>, sheets: List<RuleSheetEntity>, sections: List<HomeSectionEntity>) {
        viewModelScope.launch {
            val routineItems = routines.map { routine ->
                val (checked, total) = routineRepository.todayCounts(routine.id)
                HomeGridItem.RoutineItem(routine, checked, total)
            }
            val sheetItems = sheets.map { sheet ->
                HomeGridItem.RuleSheetItem(sheet, ruleRepository.countLiveItems(sheet.id))
            }
            val sectionItems = sections.map { HomeGridItem.SectionItem(it) }
            val merged = (routineItems + sheetItems + sectionItems).sortedBy { it.sortOrder }
            _uiState.value = _uiState.value.copy(gridItems = merged)
        }
    }

    /** Persiste el nuevo orden 0..n-1 en la tabla correspondiente a cada id. */
    fun reorderGrid(orderedIds: List<String>) {
        viewModelScope.launch {
            val routineIds = _uiState.value.routines.map { it.id }.toSet()
            val sheetsById = _uiState.value.ruleSheets.associateBy { it.id }
            orderedIds.forEachIndexed { index, id ->
                when {
                    routineIds.contains(id) -> routineRepository.setSortOrder(id, index)
                    sheetsById.containsKey(id) -> ruleRepository.setSortOrder(sheetsById.getValue(id), index)
                    else -> homeSectionsRepository.setSortOrder(id, index)
                }
            }
        }
    }

    fun createRoutine(name: String, icon: String, days: Set<Int>?, onCreated: (String) -> Unit) {
        viewModelScope.launch { onCreated(routineRepository.createRoutine(name = name, icon = icon, daysOfWeek = days?.toList()?.ifEmpty { null })) }
    }

    fun deleteRoutine(id: String) {
        viewModelScope.launch { routineRepository.deleteRoutine(id) }
    }

    fun restoreRoutine(id: String) {
        viewModelScope.launch { routineRepository.setArchived(id, false) }
    }

    fun archiveSection(id: String) = homeSectionsRepository.setArchived(id, true)

    fun restoreSection(id: String) = homeSectionsRepository.setArchived(id, false)

    fun removeRuleSheet(sheet: com.distractionapps.checkin.data.db.entity.RuleSheetEntity) {
        viewModelScope.launch { ruleRepository.removeSheet(sheet) }
    }

    fun createRuleSheet(name: String, onCreated: (String) -> Unit) {
        viewModelScope.launch { onCreated(ruleRepository.createSheet(name)) }
    }

    fun saveTodayNote(text: String) {
        _uiState.value = _uiState.value.copy(todayNote = text)
        viewModelScope.launch { checkinRepository.upsertDayComment(dateKey(), text) }
    }
}
