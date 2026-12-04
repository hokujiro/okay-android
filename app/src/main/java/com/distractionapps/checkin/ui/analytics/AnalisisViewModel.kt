package com.distractionapps.checkin.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.entity.CheckinAnswerEntity
import com.distractionapps.checkin.data.db.entity.CheckinPresetEntity
import com.distractionapps.checkin.data.db.entity.CheckinQuestionEntity
import com.distractionapps.checkin.data.db.entity.ProductivityEntryEntity
import com.distractionapps.checkin.data.db.entity.ProductivityMetricEntity
import com.distractionapps.checkin.data.repository.CheckinRepository
import com.distractionapps.checkin.data.repository.DraftAnswer
import com.distractionapps.checkin.data.repository.ProductivityRepository
import com.distractionapps.checkin.data.repository.RoutineRepository
import com.distractionapps.checkin.data.repository.parsePresetLabels
import com.distractionapps.checkin.domain.time.monthKeyOf
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import com.distractionapps.checkin.data.db.dao.ProjectsDao
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

const val ProductivityPageKey = "__productividad__"

data class AnalisisUiState(
    val monthKey: String = monthKeyOf(),
    val questions: List<CheckinQuestionEntity> = emptyList(),
    val presetsByQuestion: Map<String, List<CheckinPresetEntity>> = emptyMap(),
    val monthAnswersByQuestion: Map<String, List<StatsAnswer>> = emptyMap(),
    val allAnswersByQuestion: Map<String, List<StatsAnswer>> = emptyMap(),
    val pageIndex: Int = 0,
    val availableMonthKeys: Set<String> = emptySet(),
    val openDay: String? = null,
    val openDayAnswers: List<CheckinAnswerEntity> = emptyList(),
    val metrics: List<ProductivityMetricEntity> = emptyList(),
    val metricEntries: Map<String, List<ProductivityEntryEntity>> = emptyMap(),
    val routineLogs: List<RoutineRepository.MonthRoutineLog> = emptyList(),
    val productivityTodos: List<ProductivityTodo> = emptyList(),
    val questionsInitialized: Boolean = false,
    val metricsInitialized: Boolean = false,
) {
    val initialized: Boolean get() = questionsInitialized && metricsInitialized
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalisisViewModel @Inject constructor(
    private val checkinRepository: CheckinRepository,
    private val productivityRepository: ProductivityRepository,
    private val routineRepository: RoutineRepository,
    private val projectsDao: ProjectsDao,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalisisUiState())
    val uiState: StateFlow<AnalisisUiState> = _uiState.asStateFlow()

    init {
        checkinRepository.observeQuestions().onEach { questions ->
            _uiState.value = _uiState.value.copy(questions = questions, questionsInitialized = true)
            loadPresets(questions)
            loadMonthData()
        }.launchIn(viewModelScope)

        productivityRepository.observeMetrics().onEach { metrics ->
            _uiState.value = _uiState.value.copy(metrics = metrics, metricsInitialized = true)
        }.launchIn(viewModelScope)

        // Medidas y tareas en vivo: cambiar una en otra pantalla se ve al volver sin recargar.
        val month = _uiState.map { it.monthKey }.distinctUntilChanged()
        combine(month, productivityRepository.observeMetrics()) { m, metrics -> m to metrics }
            .flatMapLatest { (m, metrics) ->
                if (metrics.isEmpty()) {
                    flowOf(emptyMap())
                } else {
                    combine(metrics.map { metric -> productivityRepository.observeEntriesInRange(metric.id, "$m-01", "$m-31").map { metric.id to it } }) { it.toMap() }
                }
            }
            .onEach { _uiState.value = _uiState.value.copy(metricEntries = it) }
            .launchIn(viewModelScope)

        month.flatMapLatest { m ->
            val (year, monthNumber) = m.split("-").map { it.toInt() }
            val next = if (monthNumber == 12) "${year + 1}-01-01" else "$year-${(monthNumber + 1).toString().padStart(2, '0')}-01"
            combine(projectsDao.observeTodosForMonth("$m-01", "$m-31", next), projectsDao.observeProjects()) { todos, projects ->
                val byId = projects.associateBy { it.id }
                todos.mapNotNull { todo ->
                    val project = todo.projectId?.let(byId::get) ?: return@mapNotNull null
                    ProductivityTodo(todo.title, todo.completedAt, todo.dueDate, project.id, project.name, project.icon)
                }
            }
        }
            .onEach { _uiState.value = _uiState.value.copy(productivityTodos = it) }
            .launchIn(viewModelScope)

        loadAvailableMonths()
        loadRoutineLogs()
    }

    private fun loadPresets(questions: List<CheckinQuestionEntity>) {
        viewModelScope.launch {
            val map = questions.filter { it.scaleType != "numeric" }
                .map { q -> async { q.questionKey to checkinRepository.observePresets(q.questionKey).first() } }
                .awaitAll()
                .toMap()
            _uiState.value = _uiState.value.copy(presetsByQuestion = map)
        }
    }

    private fun loadMonthData() {
        viewModelScope.launch {
            val monthKey = _uiState.value.monthKey
            val fromIso = "$monthKey-01T00:00:00.000"
            val toIso = "$monthKey-31T23:59:59.999"
            val sessions = checkinRepository.getSessionsWithAnswersInRange(fromIso, toIso)
            val monthMap = mutableMapOf<String, MutableList<StatsAnswer>>()
            for (session in sessions) {
                for (answer in session.answers) {
                    monthMap.getOrPut(answer.questionKey) { mutableListOf() }.add(StatsAnswer(session.session.answeredAt, answer.value))
                }
            }
            _uiState.value = _uiState.value.copy(monthAnswersByQuestion = monthMap)

            val allMap = _uiState.value.questions
                .map { q ->
                    async {
                        val answers = checkinRepository.getAnswersForQuestionInRange(q.questionKey, "0000-01-01T00:00:00.000", "9999-12-31T23:59:59.999")
                        q.questionKey to answers.map { StatsAnswer(it.createdAt, it.value) }
                    }
                }
                .awaitAll()
                .toMap()
            _uiState.value = _uiState.value.copy(allAnswersByQuestion = allMap)
        }
        loadRoutineLogs()
    }

    private fun loadRoutineLogs() {
        viewModelScope.launch {
            val monthKey = _uiState.value.monthKey
            val logs = routineRepository.getMonthLogsWithCounts("$monthKey-01", "$monthKey-31")
            _uiState.value = _uiState.value.copy(routineLogs = logs)
        }
    }

    private fun loadAvailableMonths() {
        viewModelScope.launch {
            val all = checkinRepository.getSessionsWithAnswersInRange("0000-01-01T00:00:00.000", "9999-12-31T23:59:59.999")
            _uiState.value = _uiState.value.copy(availableMonthKeys = all.map { it.session.answeredAt.take(7) }.toSet())
        }
    }

    fun setPageIndex(index: Int) {
        _uiState.value = _uiState.value.copy(pageIndex = index)
    }

    fun setMonth(monthKey: String) {
        _uiState.value = _uiState.value.copy(monthKey = monthKey)
        loadMonthData()
    }

    fun openDay(date: String) {
        viewModelScope.launch {
            val answers = checkinRepository.getSessionsWithAnswersInRange("${date}T00:00:00.000", "${date}T23:59:59.999")
                .flatMap { it.answers }
            _uiState.value = _uiState.value.copy(openDay = date, openDayAnswers = answers)
        }
    }

    fun closeDayModal() {
        _uiState.value = _uiState.value.copy(openDay = null, openDayAnswers = emptyList())
    }

    fun removeDayAnswer(id: String) {
        viewModelScope.launch {
            checkinRepository.removeAnswer(id)
            _uiState.value.openDay?.let { openDay(it) }
            loadMonthData()
        }
    }

    fun saveDayAnswers(date: String, answered: List<Pair<CheckinQuestionEntity, CheckinDraftAnswer>>) {
        viewModelScope.launch {
            val today = com.distractionapps.checkin.domain.time.dateKey()
            val answeredAt = if (date == today) null else "${date}T12:00:00.000"
            val drafts = answered.map { (q, d) -> DraftAnswer(q.questionKey, d.value, isPreset = !d.custom, customText = if (d.custom) d.value else null) }
            checkinRepository.saveCheckinSession(drafts, answeredAt)
            closeDayModal()
            loadMonthData()
        }
    }
}

fun parseMetricPresets(raw: String?): List<String> = parsePresetLabels(raw)
