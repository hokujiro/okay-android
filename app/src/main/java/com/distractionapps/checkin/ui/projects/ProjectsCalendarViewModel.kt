package com.distractionapps.checkin.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.distractionapps.checkin.data.db.entity.ProjectEntity
import com.distractionapps.checkin.data.db.entity.TodoEntity
import com.distractionapps.checkin.data.repository.ProjectRepository
import com.distractionapps.checkin.domain.time.monthKeyOf
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class ProjectsCalendarUiState(
    val scheduled: List<TodoEntity> = emptyList(),
    val projectsById: Map<String, ProjectEntity> = emptyMap(),
)

/** Spec (calendario.tsx): mes con marcas de tareas con fecha límite — sin la integración de Google Calendar (fuera de alcance). */
@HiltViewModel
class ProjectsCalendarViewModel @Inject constructor(repository: ProjectRepository) : ViewModel() {
    val monthKey = MutableStateFlow(monthKeyOf())

    val uiState: StateFlow<ProjectsCalendarUiState> = combine(
        repository.observeScheduledTodos(), repository.observeProjects(),
    ) { scheduled, projects ->
        ProjectsCalendarUiState(scheduled = scheduled, projectsById = projects.associateBy { it.id })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProjectsCalendarUiState())

    fun setMonth(key: String) {
        monthKey.value = key
    }
}
