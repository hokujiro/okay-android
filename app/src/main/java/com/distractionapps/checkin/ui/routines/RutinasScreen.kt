package com.distractionapps.checkin.ui.routines

import com.distractionapps.checkin.ui.common.ScreenHeader
import com.distractionapps.checkin.ui.common.floatingFabPadding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.distractionapps.checkin.ui.common.ModalCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.distractionapps.checkin.domain.routines.parseDaysOfWeek
import com.distractionapps.checkin.ui.common.FabClearance
import com.distractionapps.checkin.ui.common.MiniFab
import com.distractionapps.checkin.ui.common.SpeedDial
import com.distractionapps.checkin.ui.common.SpeedDialAction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.data.db.entity.RoutineEntity
import com.distractionapps.checkin.data.db.entity.RoutineTaskEntity
import com.distractionapps.checkin.domain.routines.computeStreak
import com.distractionapps.checkin.domain.time.daysInMonth
import com.distractionapps.checkin.domain.time.firstWeekdayOffsetMondayFirst
import com.distractionapps.checkin.domain.time.monthKeyOf
import com.distractionapps.checkin.domain.time.previousMonthKey
import com.distractionapps.checkin.domain.time.todayDayOfMonth
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.DotCalendar
import com.distractionapps.checkin.ui.common.DotStatus
import com.distractionapps.checkin.ui.common.NamePromptDialog
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.Screen
import com.distractionapps.checkin.ui.common.SwipeToDelete
import com.distractionapps.checkin.ui.theme.CheckinComplete
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinNone
import com.distractionapps.checkin.ui.theme.CheckinPartial
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Spec UI §3 (rutinas/[id].tsx): única pantalla real, sin lista/nueva dedicadas. */
@Composable
fun RutinasScreen(
    initialRoutineId: String?,
    onBack: () -> Unit,
    onOpenAlarma: (alarmId: String?, routineId: String?) -> Unit,
    viewModel: RutinasViewModel = hiltViewModel(),
) {
    val routines by viewModel.routines.collectAsState()
    var activeId by remember { mutableStateOf(initialRoutineId) }
    var showNewRoutinePrompt by remember { mutableStateOf(false) }
    var dialExpanded by remember { mutableStateOf(false) }
    // Rutina en la que se está añadiendo una tarea desde el botón flotante.
    var addingTaskTo by remember { mutableStateOf<String?>(null) }
    var calendarOpenFor by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(routines) {
        if (activeId == null || routines.none { it.id == activeId }) activeId = routines.firstOrNull()?.id
    }

    val pagerState = rememberPagerState(pageCount = { routines.size })
    LaunchedEffect(activeId, routines) {
        val index = routines.indexOfFirst { it.id == activeId }
        if (index >= 0 && index != pagerState.currentPage) pagerState.animateScrollToPage(index)
    }
    LaunchedEffect(pagerState.currentPage, routines) {
        routines.getOrNull(pagerState.currentPage)?.let { activeId = it.id }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Screen(scroll = false) {
            ScreenHeader(title = "Rutinas", onBack = onBack, bottomSpacing = 0.dp)

            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                routines.getOrNull(page)?.let { routine ->
                    RoutinePage(
                        routine = routine,
                        viewModel = viewModel,
                        onOpenAlarma = onOpenAlarma,
                        addingTask = addingTaskTo == routine.id,
                        onAddingTaskDone = { addingTaskTo = null },
                        calendarOpen = calendarOpenFor == routine.id,
                        onCloseCalendar = { calendarOpenFor = null },
                    )
                }
            }
        }

        // El calendario de la rutina que se ve, encima del +, como la carpeta de notas en la nota del día.
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).floatingFabPadding(),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
        ) {
            if (activeId != null && !dialExpanded) {
                MiniFab(
                    icon = "calendar",
                    label = "Calendario",
                    onClick = { calendarOpenFor = activeId },
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
            SpeedDial(
                expanded = dialExpanded,
                onToggle = { dialExpanded = !dialExpanded },
                actions = buildList {
                    activeId?.let { id -> add(SpeedDialAction("check", "Nueva tarea") { addingTaskTo = id }) }
                    add(SpeedDialAction("check-square", "Nueva rutina") { showNewRoutinePrompt = true })
                },
            )
        }
    }

    if (showNewRoutinePrompt) {
        NamePromptDialog(
            title = "Nueva rutina",
            withDays = true,
            withSymbol = true,
            onDismiss = { showNewRoutinePrompt = false },
            onConfirm = { name, days, symbol ->
                viewModel.createRoutine(name, symbol, days.orEmpty()) { id -> activeId = id }
                showNewRoutinePrompt = false
            },
        )
    }
}

@Composable
private fun RoutinePage(
    routine: RoutineEntity,
    viewModel: RutinasViewModel,
    onOpenAlarma: (String?, String?) -> Unit,
    addingTask: Boolean,
    onAddingTaskDone: () -> Unit,
    calendarOpen: Boolean,
    onCloseCalendar: () -> Unit,
) {
    val tasks by viewModel.observeTasks(routine.id).collectAsState(initial = emptyList())
    val todayTaskLogs by viewModel.observeTodayTaskLogs(routine.id).collectAsState(initial = emptyList())
    val checkedIds = remember(todayTaskLogs) { todayTaskLogs.filter { it.checked }.map { it.taskId }.toSet() }
    val linkedAlarms by viewModel.observeAlarmsForRoutine(routine.id).collectAsState(initial = emptyList())
    val allAlarms by viewModel.observeAllAlarms().collectAsState(initial = emptyList())
    var linkingAlarm by remember { mutableStateOf(false) }

    val currentMonth = remember { monthKeyOf() }
    val previousMonth = remember { previousMonthKey(currentMonth) }
    val currentMonthLogs by viewModel.observeLogsInRange(routine.id, "$currentMonth-01", "$currentMonth-31")
        .collectAsState(initial = emptyList())
    val previousMonthLogs by viewModel.observeLogsInRange(routine.id, "$previousMonth-01", "$previousMonth-31")
        .collectAsState(initial = emptyList())
    val streak = remember(currentMonthLogs, previousMonthLogs) {
        val completeDays = (currentMonthLogs + previousMonthLogs).filter { it.status == "complete" }.map { it.date }.toSet()
        computeStreak(completeDays)
    }

    var renamePromptOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<RoutineTaskEntity?>(null) }
    // Paso nuevo desde la fila de debajo del título (el botón flotante llega por addingTask).
    var addingStep by remember { mutableStateOf(false) }

    val savedTimers by viewModel.savedTimers.collectAsState()

    if (addingTask || addingStep) {
        val done = { addingStep = false; onAddingTaskDone() }
        TaskEditorDialog(
            title = "Nuevo paso",
            savedTimers = savedTimers,
            onCancel = done,
            onSubmit = { title, symbol, timerId ->
                viewModel.addTask(routine.id, title, tasks.size, symbol, timerId)
                done()
            },
            onCreateTimer = viewModel::createTimer,
        )
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = FabClearance)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(symbol = routine.icon.ifBlank { "check-square" }, size = 20.dp, tint = CheckinText)
                    Text(
                        routine.name,
                        style = CheckinType.heading.copy(fontSize = 19.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    Text(
                        "${checkedIds.size}/${tasks.size}",
                        style = CheckinType.mono.copy(color = CheckinTextMuted),
                    )
                    PressableScale(onClick = { menuOpen = true }, scaleTo = 0.85f) {
                        AppIcon("more-vertical", size = 20.dp, tint = CheckinTextMuted)
                    }
                }
            }
        }

        item {
            val linked = linkedAlarms.firstOrNull()
            PressableScale(onClick = { linkingAlarm = true }, scaleTo = 0.97f, modifier = Modifier.padding(top = CheckinSpacing.md)) {
                if (linked != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                        AppIcon("bell", size = 14.dp, tint = CheckinTextMuted)
                        Text("${linked.time} vinculada", style = CheckinType.body.copy(color = CheckinTextMuted))
                    }
                } else {
                    Text("+ Vincular una alarma", style = CheckinType.body.copy(color = CheckinTextMuted))
                }
            }
        }

        item {
            AddStepRow(onClick = { addingStep = true }, modifier = Modifier.padding(top = CheckinSpacing.md))
        }

        items(tasks, key = { it.id }) { task ->
            SwipeToDelete(
                onDelete = { viewModel.removeTask(task) },
                modifier = Modifier.padding(vertical = 2.dp),
            ) {
                TaskRow(
                    task = task,
                    checked = checkedIds.contains(task.id),
                    onToggle = { viewModel.toggleTask(routine.id, task.id) },
                    onLongPress = { editingTask = task },
                    onPlayTimer = { timerId -> viewModel.startTimerForTask(timerId, task.title) },
                )
            }
        }

    }

    // El calendario y la racha ya no ocupan la página: se abren con el botón flotante.
    if (calendarOpen) {
        ModalCard(onDismiss = onCloseCalendar) {
            Column {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = CheckinSpacing.lg),
                ) {
                    AppIcon(symbol = routine.icon.ifBlank { "check-square" }, size = 18.dp, tint = CheckinText)
                    Text(routine.name, style = CheckinType.heading, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val monthLabel = remember(currentMonth) {
                        SimpleDateFormat("MMMM", Locale("es", "ES")).format(Date()).replaceFirstChar { it.uppercase() }
                    }
                    Text(monthLabel, style = CheckinType.label.copy(color = CheckinTextMuted))
                    Text("racha $streak días", style = CheckinType.mono.copy(fontSize = 13.sp))
                }

                val daysCount = remember(currentMonth) { daysInMonth(currentMonth) }
                val offset = remember(currentMonth) { firstWeekdayOffsetMondayFirst(currentMonth) }
                val today = remember { todayDayOfMonth() }
                DotCalendar(
                    daysInMonth = daysCount,
                    firstWeekdayOffset = offset,
                    todayDayOfMonth = today,
                    symbol = routine.icon.ifBlank { null },
                    statusForDay = { day ->
                        val dateKey = "$currentMonth-${day.toString().padStart(2, '0')}"
                        when (currentMonthLogs.find { it.date == dateKey }?.status) {
                            "complete" -> DotStatus.COMPLETE
                            "partial" -> DotStatus.PARTIAL
                            else -> null
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.md),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.lg), modifier = Modifier.padding(top = CheckinSpacing.lg)) {
                    Legend(color = CheckinComplete, label = "Completa")
                    Legend(color = CheckinPartial, label = "Parcial")
                    Legend(color = CheckinNone, label = "No")
                }
            }
        }
    }

    if (menuOpen) {
        ModalCard(onDismiss = { menuOpen = false }) {
            Column {
                RoutineMenuOption("edit-2", "Editar rutina") { menuOpen = false; renamePromptOpen = true }
                RoutineMenuOption("archive", "Archivar rutina") { menuOpen = false; viewModel.setArchived(routine.id, true) }
                RoutineMenuOption("trash-2", "Borrar rutina", destructive = true) { menuOpen = false; confirmingDelete = true }
            }
        }
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text("¿Borrar \"${routine.name}\"?") },
            text = { Text("Se borran la rutina, sus pasos y su historial. Si solo quieres quitarla de en medio, archívala.") },
            confirmButton = {
                TextButton(onClick = { confirmingDelete = false; viewModel.deleteRoutine(routine.id) }) {
                    Text("Borrar", color = CheckinDanger)
                }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text("Cancelar") } },
        )
    }

    if (renamePromptOpen) {
        NamePromptDialog(
            title = "Editar rutina",
            initialName = routine.name,
            withDays = true,
            initialDays = remember(routine.daysOfWeek) { parseDaysOfWeek(routine.daysOfWeek).toSet() },
            withSymbol = true,
            initialSymbol = routine.icon,
            onDismiss = { renamePromptOpen = false },
            onConfirm = { name, days, symbol ->
                viewModel.updateRoutine(routine.id, name, symbol, days.orEmpty())
                renamePromptOpen = false
            },
        )
    }

    editingTask?.let { task ->
        TaskEditorDialog(
            title = "Editar tarea",
            savedTimers = savedTimers,
            initialTitle = task.title,
            initialSymbol = task.symbol,
            initialTimerId = task.timerId,
            onCancel = { editingTask = null },
            onSubmit = { title, symbol, timerId ->
                viewModel.updateTask(task, title, symbol, timerId)
                editingTask = null
            },
            onCreateTimer = viewModel::createTimer,
            onDelete = { viewModel.removeTask(task); editingTask = null },
        )
    }

    if (linkingAlarm) {
        com.distractionapps.checkin.ui.timers.LinkAlarmModal(
            alarms = allAlarms,
            currentRoutineId = routine.id,
            onCancel = { linkingAlarm = false },
            onSelect = { alarmId -> viewModel.linkAlarm(alarmId, routine.id); linkingAlarm = false },
            onCreateNew = { linkingAlarm = false; onOpenAlarma(null, routine.id) },
        )
    }
}

@Composable
private fun TaskRow(task: RoutineTaskEntity, checked: Boolean, onToggle: () -> Unit, onLongPress: () -> Unit, onPlayTimer: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = CheckinSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PressableScale(onClick = onToggle, onLongClick = onLongPress, scaleTo = 0.95f, modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox24(checked = checked)
                if (task.symbol.isNotBlank()) {
                    Spacer(Modifier.size(CheckinSpacing.sm))
                    AppIcon(symbol = task.symbol, size = 14.dp, tint = CheckinTextMuted)
                }
                Spacer(Modifier.size(CheckinSpacing.md))
                Text(
                    task.title,
                    style = CheckinType.body.copy(color = if (checked) CheckinTextMuted else CheckinText),
                )
            }
        }
        val timerId = task.timerId
        if (timerId != null) {
            PressableScale(onClick = { onPlayTimer(timerId) }, scaleTo = 0.9f) {
                Box(
                    modifier = Modifier.size(32.dp).background(CheckinInvert, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon("play", size = 14.dp, tint = CheckinInvertText)
                }
            }
        }
    }
}

/** Opción del menú de rutina: icono y texto, en rojo si borra. */
@Composable
private fun RoutineMenuOption(icon: String, label: String, destructive: Boolean = false, onClick: () -> Unit) {
    val color = if (destructive) CheckinDanger else CheckinText
    PressableScale(onClick = onClick, scaleTo = 0.97f) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = CheckinSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(icon, size = 18.dp, tint = color)
            Spacer(Modifier.size(CheckinSpacing.md))
            Text(label, style = CheckinType.body.copy(color = color))
        }
    }
}

/** Fila con la forma de un paso, para añadir uno nuevo a la rutina. */
@Composable
private fun AddStepRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    PressableScale(onClick = onClick, scaleTo = 0.97f, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = CheckinSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(24.dp).border(BorderStroke(2.dp, CheckinTextMuted), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon("plus", size = 14.dp, tint = CheckinTextMuted)
            }
            Spacer(Modifier.size(CheckinSpacing.md))
            Text("Añadir paso", style = CheckinType.body.copy(color = CheckinTextMuted))
        }
    }
}

@Composable
private fun Checkbox24(checked: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .then(
                if (checked) {
                    Modifier.background(CheckinInvert, RoundedCornerShape(8.dp))
                } else {
                    Modifier.border(BorderStroke(2.dp, CheckinTextMuted), RoundedCornerShape(8.dp))
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Text("✓", style = CheckinType.label.copy(color = CheckinInvertText, fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Text(label, style = CheckinType.caption)
    }
}
