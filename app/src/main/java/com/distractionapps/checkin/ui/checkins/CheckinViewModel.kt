package com.distractionapps.checkin.ui.checkins

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.entity.CheckinAnswerEntity
import com.distractionapps.checkin.data.db.entity.CheckinCategoryEntity
import com.distractionapps.checkin.data.db.entity.CheckinPresetEntity
import com.distractionapps.checkin.data.db.entity.CheckinQuestionEntity
import com.distractionapps.checkin.data.repository.CheckinRepository
import com.distractionapps.checkin.data.repository.DraftAnswer
import com.distractionapps.checkin.data.repository.QuestionPayload
import com.distractionapps.checkin.domain.time.dateKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

const val UncategorizedPageId = "__none__"

data class CheckinPage(val categoryId: String?, val name: String, val icon: String, val questions: List<CheckinQuestionEntity>)

data class CheckinUiState(
    val categories: List<CheckinCategoryEntity> = emptyList(),
    val pages: List<CheckinPage> = emptyList(),
    val presetsByQuestion: Map<String, List<CheckinPresetEntity>> = emptyMap(),
    val todaySessionsCount: Int = 0,
    /** Lo último respondido hoy a cada pregunta: se queda marcado hasta que acaba el día. */
    val stickyTodayValues: Map<String, DraftAnswer> = emptyMap(),
    val stickyDate: String = "",
    val lastAnswers: Map<String, CheckinAnswerEntity> = emptyMap(),
    val draft: Map<String, DraftAnswer> = emptyMap(),
    val editing: Boolean = false,
)

@HiltViewModel
class CheckinViewModel @Inject constructor(
    private val repository: CheckinRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CheckinUiState())
    val uiState: StateFlow<CheckinUiState> = _uiState.asStateFlow()

    init {
        combine(repository.observeCategories(), repository.observeQuestions()) { categories, questions -> categories to questions }
            .onEach { (categories, questions) ->
                val pages = buildPages(categories, questions)
                _uiState.value = _uiState.value.copy(categories = categories, pages = pages)
                loadPresets(questions)
                loadTodayContext(questions)
            }.launchIn(viewModelScope)
    }

    /** Al volver a la pantalla: recoge lo guardado desde otro sitio y suelta lo de ayer si cambió el día. */
    fun refreshToday() {
        loadTodayContext(_uiState.value.pages.flatMap { it.questions })
    }

    private fun buildPages(categories: List<CheckinCategoryEntity>, questions: List<CheckinQuestionEntity>): List<CheckinPage> {
        val known = categories.map { it.id }.toSet()
        val list = categories.map { c -> CheckinPage(c.id, c.name, c.icon.ifBlank { "activity" }, questions.filter { it.categoryId == c.id }) }
            .toMutableList()
        val loose = questions.filter { it.categoryId == null || it.categoryId !in known }
        if (loose.isNotEmpty() || list.isEmpty()) {
            list.add(CheckinPage(null, if (list.isEmpty()) "Check-in" else "Otras", UncategorizedIcon, loose))
        }
        return list
    }

    private fun loadPresets(questions: List<CheckinQuestionEntity>) {
        viewModelScope.launch {
            val map = mutableMapOf<String, List<CheckinPresetEntity>>()
            for (q in questions) {
                if (q.scaleType != "numeric") map[q.questionKey] = repository.observePresets(q.questionKey).first()
            }
            _uiState.value = _uiState.value.copy(presetsByQuestion = map)
        }
    }

    private fun loadTodayContext(questions: List<CheckinQuestionEntity>) {
        viewModelScope.launch {
            val today = dateKey()
            val sessions = repository.getSessionsWithAnswersForDate(today)
            val sticky = mutableMapOf<String, DraftAnswer>()
            // Las sesiones vienen de la más antigua a la más nueva: gana la última respuesta del día.
            for (q in questions) {
                for (session in sessions.asReversed()) {
                    val answer = session.answers.find { it.questionKey == q.questionKey } ?: continue
                    sticky[q.questionKey] = if (answer.customText != null) {
                        DraftAnswer(q.questionKey, answer.customText, isPreset = false, customText = answer.customText)
                    } else {
                        DraftAnswer(q.questionKey, answer.value, isPreset = true)
                    }
                    break
                }
            }
            val lastAnswers = repository.getLastAnswers(questions.map { it.questionKey })
            _uiState.value = _uiState.value.copy(todaySessionsCount = sessions.size, stickyTodayValues = sticky, stickyDate = today, lastAnswers = lastAnswers)
        }
    }

    fun toggleEditing() {
        _uiState.value = _uiState.value.copy(editing = !_uiState.value.editing)
    }

    /** Toca la pregunta con un valor preset; vacío = borra el toque (queda "tocada" para no caer a sticky). */
    fun pick(questionKey: String, value: String) {
        _uiState.value = _uiState.value.copy(
            draft = _uiState.value.draft + (questionKey to DraftAnswer(questionKey, value, isPreset = true, photoUri = _uiState.value.draft[questionKey]?.photoUri)),
        )
    }

    fun custom(questionKey: String, text: String) {
        _uiState.value = _uiState.value.copy(
            draft = _uiState.value.draft + (questionKey to DraftAnswer(questionKey, text, isPreset = false, customText = text, photoUri = _uiState.value.draft[questionKey]?.photoUri)),
        )
    }

    fun effectiveDraft(questionKey: String): DraftAnswer? {
        val state = _uiState.value
        val touched = state.draft.containsKey(questionKey)
        if (touched) {
            val d = state.draft.getValue(questionKey)
            return if (d.value.isNotBlank()) d else null
        }
        if (state.stickyDate != dateKey()) return null
        return state.stickyTodayValues[questionKey]
    }

    /** Guarda lo respondido y deja la pantalla lista para el siguiente check-in. */
    fun save(onSaved: () -> Unit) {
        viewModelScope.launch {
            val answers = _uiState.value.draft.values.filter { it.value.isNotBlank() }
            repository.saveCheckinSession(answers)
            // Lo recién guardado pasa a ser lo marcado del día (antes de vaciar el borrador, sin parpadeo).
            val today = dateKey()
            val kept = if (_uiState.value.stickyDate == today) _uiState.value.stickyTodayValues else emptyMap()
            _uiState.value = _uiState.value.copy(
                stickyTodayValues = kept + answers.associateBy { it.questionKey },
                stickyDate = today,
                draft = emptyMap(),
            )
            onSaved()
        }
    }

    fun createQuestion(label: String, payload: QuestionPayload, categoryId: String?) {
        viewModelScope.launch { repository.createQuestion(label, payload, _uiState.value.pages.sumOf { it.questions.size }, categoryId) }
    }

    fun updateQuestion(question: CheckinQuestionEntity, label: String, payload: QuestionPayload) {
        viewModelScope.launch { repository.updateQuestion(question, label, payload) }
    }

    fun removeQuestion(question: CheckinQuestionEntity) {
        viewModelScope.launch { repository.removeQuestion(question) }
    }

    fun setQuestionCategory(question: CheckinQuestionEntity, categoryId: String?) {
        viewModelScope.launch { repository.setQuestionCategory(question, categoryId) }
    }

    fun createCategory(name: String, icon: String, onCreated: (String) -> Unit) {
        viewModelScope.launch { onCreated(repository.createCategory(name, icon, _uiState.value.categories.size)) }
    }

    fun renameCategory(category: CheckinCategoryEntity, name: String, icon: String) {
        viewModelScope.launch { repository.renameCategory(category, name, icon) }
    }

    fun removeCategory(category: CheckinCategoryEntity) {
        viewModelScope.launch { repository.removeCategory(category) }
    }
}
