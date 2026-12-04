package com.distractionapps.checkin.ui.projects

import com.distractionapps.checkin.ui.common.ScreenHeader
import com.distractionapps.checkin.ui.common.floatingFabPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.domain.time.dateKey
import com.distractionapps.checkin.domain.time.daysInMonth
import com.distractionapps.checkin.domain.time.firstWeekdayOffsetMondayFirst
import com.distractionapps.checkin.domain.time.monthKeyOf
import com.distractionapps.checkin.domain.time.nextMonthKey
import com.distractionapps.checkin.domain.time.previousMonthKey
import com.distractionapps.checkin.domain.time.todayDayOfMonth
import com.distractionapps.checkin.ui.common.AddFab
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.HeatmapCalendar
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.Screen
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Spec (calendario.tsx): mes con una marca por tarea que tiene fecha límite,
 * coloreada/iconada con el símbolo del proyecto al que pertenece; al tocar
 * un día se ve la lista debajo. DESVIACIÓN DOCUMENTADA: no incluye la
 * integración con Google Calendar del original (fuera de alcance de esta
 * app nativa) ni el selector de mes/año en modal aparte — aquí son flechas
 * prev/next simples. Se navega como pantalla normal (push/pop), no como
 * hoja modal deslizada desde abajo.
 */
@Composable
fun ProjectsCalendarScreen(
    onBack: () -> Unit,
    onOpenProject: (String?) -> Unit,
    viewModel: ProjectsCalendarViewModel = hiltViewModel(),
    // Crear tareas (proyectos, etiquetas y altas) es lo mismo que en el panel de Proyectos.
    paneViewModel: ProjectsPaneViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val paneState by paneViewModel.uiState.collectAsState()
    var pickingProject by remember { mutableStateOf(false) }
    var creatingInProject by remember { mutableStateOf<String?>(null) }
    val monthKey by viewModel.monthKey.collectAsState()
    val today = remember { dateKey() }
    var selectedDate by remember { mutableStateOf(today) }

    val byDate = remember(state.scheduled) {
        state.scheduled.filter { it.dueDate != null }.groupBy { it.dueDate!! }
    }
    val daysCount = remember(monthKey) { daysInMonth(monthKey) }
    val offset = remember(monthKey) { firstWeekdayOffsetMondayFirst(monthKey) }
    val todayDom = if (monthKey == monthKeyOf()) todayDayOfMonth() else null
    val selectedDom = if (selectedDate.take(7) == monthKey) selectedDate.takeLast(2).toIntOrNull() else null

    val monthLabel = remember(monthKey) {
        val (y, m) = monthKey.split("-").map { it.toInt() }
        val cal = Calendar.getInstance().apply { set(y, m - 1, 1) }
        SimpleDateFormat("MMMM yyyy", Locale("es", "ES")).format(cal.time).replaceFirstChar { it.uppercase() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Screen(scroll = true) {
            ScreenHeader(title = "Calendario", onBack = onBack, bottomSpacing = 0.dp) {
                Text(state.scheduled.size.toString(), style = CheckinType.mono.copy(color = CheckinTextMuted))
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PressableScale(onClick = { viewModel.setMonth(previousMonthKey(monthKey)) }, scaleTo = 0.9f) {
                    AppIcon("chevron-left", size = 18.dp, tint = CheckinTextMuted)
                }
                Text(monthLabel, style = CheckinType.label.copy(color = CheckinText))
                PressableScale(onClick = { viewModel.setMonth(nextMonthKey(monthKey)) }, scaleTo = 0.9f) {
                    AppIcon("chevron-right", size = 18.dp, tint = CheckinTextMuted)
                }
            }

            HeatmapCalendar(
                daysInMonth = daysCount,
                firstWeekdayOffset = offset,
                levelForDay = { null },
                symbolsForDay = { day ->
                    val key = "$monthKey-${day.toString().padStart(2, '0')}"
                    (byDate[key] ?: emptyList()).mapNotNull { state.projectsById[it.projectId]?.icon?.ifBlank { "folder" } ?: "folder" }
                },
                todayDayOfMonth = todayDom,
                selectedDay = selectedDom,
                onDayClick = { day -> selectedDate = "$monthKey-${day.toString().padStart(2, '0')}" },
                modifier = Modifier.fillMaxWidth(),
            )

            val selectedLabel = if (selectedDate == today) "Hoy" else selectedDate
            Text(
                selectedLabel,
                style = CheckinType.label.copy(color = CheckinTextMuted),
                modifier = Modifier.padding(top = CheckinSpacing.xl, bottom = CheckinSpacing.sm),
            )

            val selectedTasks = byDate[selectedDate] ?: emptyList()
            if (selectedTasks.isEmpty()) {
                Text("Ningún día asignado aquí.", style = CheckinType.body.copy(color = CheckinTextMuted))
            } else {
                selectedTasks.forEach { todo ->
                    val project = state.projectsById[todo.projectId]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .background(CheckinSurface, RoundedCornerShape(CheckinRadius.sm))
                            .clickable { onOpenProject(todo.projectId) }
                            .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                    ) {
                        AppIcon(project?.icon?.ifBlank { "folder" } ?: "folder", size = 13.dp, tint = CheckinTextMuted)
                        Text(
                            todo.title,
                            style = CheckinType.caption.copy(
                                color = CheckinText,
                                textDecoration = if (todo.completedAt != null) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                            ),
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                        )
                        if (project != null) Text(project.name, style = CheckinType.caption.copy(color = CheckinTextMuted))
                    }
                }
            }
        }

        if (paneState.projects.isNotEmpty()) {
            AddFab(
                onClick = {
                    if (paneState.projects.size == 1) creatingInProject = paneState.projects.first().id else pickingProject = true
                },
                modifier = Modifier.align(Alignment.BottomEnd).floatingFabPadding(),
            )
        }
    }

    if (pickingProject) {
        ProjectPickerDialog(
            projects = paneState.projects,
            onDismiss = { pickingProject = false },
            onPick = { project -> pickingProject = false; creatingInProject = project.id },
        )
    }

    creatingInProject?.let { projectId ->
        TodoCreateDialog(
            title = "Nueva tarea",
            labels = paneState.allLabels.filter { it.projectId == projectId },
            onDismiss = { creatingInProject = null },
            onCreateLabel = { name, color -> paneViewModel.createLabelAndGetId(projectId, name, color) },
            onConfirm = { title, labelIds, dueDate ->
                paneViewModel.addScheduledTask(projectId, title, labelIds, dueDate)
                creatingInProject = null
            },
            // El día tocado en el calendario.
            initialDueDate = selectedDate,
        )
    }
}
