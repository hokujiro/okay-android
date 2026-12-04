package com.distractionapps.checkin.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.theme.CheckinText
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.distractionapps.checkin.ui.common.FabClearance
import com.distractionapps.checkin.ui.common.SpeedDial
import com.distractionapps.checkin.ui.common.SpeedDialAction
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.data.db.entity.HomeSectionIds
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.DayHeader
import com.distractionapps.checkin.ui.common.EditBadge
import com.distractionapps.checkin.ui.common.Jiggle
import com.distractionapps.checkin.ui.common.NamePromptDialog
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.ReorderableEntry
import com.distractionapps.checkin.ui.common.ReorderableGrid
import com.distractionapps.checkin.ui.common.Tile
import com.distractionapps.checkin.ui.common.topSafeArea
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import com.distractionapps.checkin.ui.timers.NewTimerModal
import com.distractionapps.checkin.ui.timers.RunningTimerHero
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.distractionapps.checkin.ui.common.ModalCard
import com.distractionapps.checkin.ui.theme.CheckinDanger

/** Spec UI §2 (HoyPane.tsx). */
@Composable
fun HoyPane(
    onOpenRoutine: (String) -> Unit,
    onOpenRuleSheet: (String) -> Unit,
    onOpenCheckin: () -> Unit,
    onOpenAnalisis: () -> Unit,
    onOpenNota: () -> Unit,
    onOpenTemporizadores: (String?) -> Unit,
    onOpenSocial: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    var editing by remember { mutableStateOf(false) }
    var dialExpanded by remember { mutableStateOf(false) }
    var newRoutinePrompt by remember { mutableStateOf(false) }
    var newSheetPrompt by remember { mutableStateOf(false) }
    var creatingTimer by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var archivedOpen by remember { mutableStateOf(false) }
    // Rutina u hoja pendiente de confirmar su borrado.
    var confirmingDelete by remember { mutableStateOf<HomeGridItem?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize().topSafeArea()) {
        Column(modifier = Modifier.padding(start = CheckinSpacing.lg, end = CheckinSpacing.lg, top = CheckinSpacing.lg)) {
            DayHeader(
                bottomPadding = 0.dp,
                trailing = {
                    PressableScale(onClick = { menuOpen = true }, scaleTo = 0.85f) {
                        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            AppIcon("more-vertical", size = 20.dp, tint = CheckinTextMuted)
                        }
                    }
                },
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CheckinSpacing.lg)
                .padding(bottom = FabClearance),
        ) {
            if (editing) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Arrastra para reordenar · − borra · gris archiva", style = CheckinType.caption, modifier = Modifier.weight(1f))
                    PressableScale(onClick = { editing = false }, scaleTo = 0.9f) {
                        Text("Listo", style = CheckinType.body)
                    }
                }
            }

            val runningRun = state.runningRuns.firstOrNull()
            if (runningRun != null) {
                RunningTimerHero(
                    run = runningRun,
                    onPause = { viewModel.pauseRun(runningRun.id) },
                    onResume = { viewModel.resumeRun(runningRun.id) },
                    onCancel = { viewModel.cancelRun(runningRun.id) },
                    modifier = Modifier.padding(top = CheckinSpacing.md),
                )
            }

            Row(
                // Pegado a la fecha; solo se separa si encima va el temporizador en marcha.
                modifier = Modifier.fillMaxWidth().padding(top = if (runningRun != null) CheckinSpacing.lg else 0.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Temporizadores rápidos", style = CheckinType.label)
                PressableScale(onClick = { onOpenTemporizadores(null) }, scaleTo = 0.9f) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.CenterEnd) {
                        AppIcon("arrow-right", size = 26.dp, tint = CheckinText)
                    }
                }
            }
            if (state.savedTimers.isEmpty()) {
                Text(
                    text = "Aún no hay temporizadores guardados",
                    style = CheckinType.caption,
                    modifier = Modifier.padding(top = CheckinSpacing.xs, bottom = CheckinSpacing.md),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.sm, bottom = CheckinSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
            ) {
                state.savedTimers.forEach { timer ->
                    com.distractionapps.checkin.ui.common.Chip(label = timer.label, onClick = { viewModel.startTimer(timer.id) })
                }
            }

            ReorderableGrid(
                items = state.gridItems.map { ReorderableEntry(it.id, it) },
                editing = editing,
                onReorder = viewModel::reorderGrid,
                modifier = Modifier.fillMaxWidth(),
            ) { gridItem, _ ->
                Jiggle(active = editing) {
                    Box {
                        GridTile(
                            item = gridItem,
                            todayNote = state.todayNote,
                            nextAlarmCaption = state.nextAlarmCaption,
                            onOpenNote = onOpenNota,
                            onOpenRoutine = onOpenRoutine,
                            onOpenRuleSheet = onOpenRuleSheet,
                            onOpenCheckin = onOpenCheckin,
                            onOpenAnalisis = onOpenAnalisis,
                            onOpenAlarmas = { onOpenTemporizadores("alarmas") },
                            onOpenSocial = onOpenSocial,
                            onLongPress = { editing = true },
                        )
                        // Rutinas y hojas de reglas se borran (tras confirmar); las secciones fijas
                        // (Check-in, Nota…) se archivan y vuelven desde el menú ⋮.
                        if (editing) {
                            EditBadge(
                                onClick = {
                                    when (gridItem) {
                                        is HomeGridItem.SectionItem -> viewModel.archiveSection(gridItem.section.id)
                                        else -> confirmingDelete = gridItem
                                    }
                                },
                                archive = gridItem is HomeGridItem.SectionItem,
                                modifier = Modifier.align(Alignment.TopStart),
                            )
                        }
                    }
                }
            }
        }
    }

        // Todo lo que se puede crear desde Inicio, en un único botón flotante.
        SpeedDial(
            expanded = dialExpanded,
            onToggle = { dialExpanded = !dialExpanded },
            actions = listOf(
                SpeedDialAction("check-square", "Rutina") { newRoutinePrompt = true },
                SpeedDialAction("align-justify", "Hoja de reglas") { newSheetPrompt = true },
                SpeedDialAction("clock", "Temporizador") { creatingTimer = true },
            ),
            modifier = Modifier.align(Alignment.BottomEnd).padding(CheckinSpacing.lg),
        )
    }

    if (menuOpen) {
        ModalCard(onDismiss = { menuOpen = false }) {
            Column {
                HomeMenuOption("move", if (editing) "Terminar de editar" else "Editar Inicio") { menuOpen = false; editing = !editing }
                val archivedCount = state.archivedSections.size + state.archivedRoutines.size
                HomeMenuOption("archive", "Archivadas" + if (archivedCount > 0) " ($archivedCount)" else "") { menuOpen = false; archivedOpen = true }
            }
        }
    }

    if (archivedOpen) {
        ModalCard(onDismiss = { archivedOpen = false }) {
            Column {
                Text("Archivadas", style = CheckinType.heading, modifier = Modifier.padding(bottom = CheckinSpacing.md))
                if (state.archivedSections.isEmpty() && state.archivedRoutines.isEmpty()) {
                    Text("No hay nada archivado.", style = CheckinType.body.copy(color = CheckinTextMuted))
                }
                state.archivedSections.forEach { id ->
                    val (icon, label) = sectionIconAndLabel(id)
                    ArchivedRow(icon, label) { viewModel.restoreSection(id) }
                }
                state.archivedRoutines.forEach { routine ->
                    ArchivedRow(routine.icon.ifBlank { "check-square" }, routine.name) { viewModel.restoreRoutine(routine.id) }
                }
            }
        }
    }

    confirmingDelete?.let { item ->
        val name = when (item) {
            is HomeGridItem.RoutineItem -> item.routine.name
            is HomeGridItem.RuleSheetItem -> item.sheet.name
            else -> ""
        }
        AlertDialog(
            onDismissRequest = { confirmingDelete = null },
            title = { Text("¿Borrar “$name”?") },
            text = {
                Text(
                    if (item is HomeGridItem.RoutineItem) "Se borran la rutina, sus pasos y su historial. Si solo quieres quitarla de Inicio, archívala desde su página."
                    else "Se borran la hoja y sus reglas.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    when (item) {
                        is HomeGridItem.RoutineItem -> viewModel.deleteRoutine(item.routine.id)
                        is HomeGridItem.RuleSheetItem -> viewModel.removeRuleSheet(item.sheet)
                        else -> Unit
                    }
                    confirmingDelete = null
                }) { Text("Borrar", color = CheckinDanger) }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = null }) { Text("Cancelar") } },
        )
    }

    if (newRoutinePrompt) {
        NamePromptDialog(
            title = "Nueva rutina",
            withDays = true,
            withSymbol = true,
            onDismiss = { newRoutinePrompt = false },
            onConfirm = { name, days, symbol ->
                viewModel.createRoutine(name, symbol, days) { id -> onOpenRoutine(id) }
                newRoutinePrompt = false
            },
        )
    }
    if (newSheetPrompt) {
        NamePromptDialog(
            title = "Nueva hoja de reglas",
            onDismiss = { newSheetPrompt = false },
            onConfirm = { name, _, _ ->
                viewModel.createRuleSheet(name) { id -> onOpenRuleSheet(id) }
                newSheetPrompt = false
            },
        )
    }

    if (creatingTimer) {
        NewTimerModal(
            onCancel = { creatingTimer = false },
            onStart = { seconds, save, saveToWidget, label ->
                viewModel.createAndStartTimer(seconds, save, saveToWidget, label)
                creatingTimer = false
            },
            onSave = { seconds, saveToWidget, label ->
                viewModel.createTimerPreset(seconds, saveToWidget, label)
                creatingTimer = false
            },
        )
    }
}

private fun sectionIconAndLabel(id: String): Pair<String, String> = when (id) {
    HomeSectionIds.CHECKIN -> "activity" to "Check-in"
    HomeSectionIds.ANALISIS -> "bar-chart-2" to "Análisis"
    HomeSectionIds.SOCIAL -> "users" to "Social"
    HomeSectionIds.ALARMAS -> "clock" to "Alarmas"
    HomeSectionIds.NOTA -> "edit-3" to "Nota"
    else -> "square" to id
}

@Composable
private fun HomeMenuOption(icon: String, label: String, onClick: () -> Unit) {
    PressableScale(onClick = onClick, scaleTo = 0.97f) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = CheckinSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(icon, size = 18.dp, tint = CheckinText)
            Spacer(Modifier.width(CheckinSpacing.md))
            Text(label, style = CheckinType.body.copy(color = CheckinText))
        }
    }
}

/** Una tarjeta archivada con su botón para volver a ponerla en Inicio. */
@Composable
private fun ArchivedRow(icon: String, label: String, onRestore: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = CheckinSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
    ) {
        AppIcon(icon, size = 18.dp, tint = CheckinTextMuted)
        Text(label, style = CheckinType.body.copy(color = CheckinText), maxLines = 1, modifier = Modifier.weight(1f))
        PressableScale(onClick = onRestore, scaleTo = 0.92f) {
            Row(
                modifier = Modifier
                    .background(CheckinSurface, RoundedCornerShape(CheckinRadius.pill))
                    .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs),
            ) {
                AppIcon("rotate-ccw", size = 13.dp, tint = CheckinText)
                Text("Volver a Inicio", style = CheckinType.label.copy(color = CheckinText))
            }
        }
    }
}

@Composable
private fun GridTile(
    item: HomeGridItem,
    todayNote: String,
    nextAlarmCaption: String,
    onOpenNote: () -> Unit,
    onOpenRoutine: (String) -> Unit,
    onOpenRuleSheet: (String) -> Unit,
    onOpenCheckin: () -> Unit,
    onOpenAnalisis: () -> Unit,
    onOpenAlarmas: () -> Unit,
    onOpenSocial: () -> Unit,
    onLongPress: () -> Unit,
) {
    when (item) {
        is HomeGridItem.RoutineItem -> Tile(
            icon = if (item.checkedToday >= item.totalToday && item.totalToday > 0) "check-square" else "square",
            label = item.routine.name,
            meta = "${item.checkedToday}/${item.totalToday}",
            metaMono = true,
            metaEmphasis = item.checkedToday >= item.totalToday && item.totalToday > 0,
            onClick = { onOpenRoutine(item.routine.id) },
            onLongClick = onLongPress,
        )
        is HomeGridItem.RuleSheetItem -> Tile(
            icon = "align-justify",
            label = item.sheet.name,
            meta = item.itemCount.toString(),
            metaMono = true,
            onClick = { onOpenRuleSheet(item.sheet.id) },
            onLongClick = onLongPress,
        )
        is HomeGridItem.SectionItem -> when (item.section.id) {
            HomeSectionIds.CHECKIN -> Tile(icon = "activity", label = "Check-in", onClick = onOpenCheckin, onLongClick = onLongPress)
            HomeSectionIds.ANALISIS -> Tile(icon = "bar-chart-2", label = "Análisis", onClick = onOpenAnalisis, onLongClick = onLongPress)
            HomeSectionIds.SOCIAL -> Tile(icon = "users", label = "Social", onClick = onOpenSocial, onLongClick = onLongPress)
            HomeSectionIds.ALARMAS -> Tile(icon = "clock", label = "Alarmas", meta = nextAlarmCaption, metaMono = true, onClick = onOpenAlarmas, onLongClick = onLongPress)
            HomeSectionIds.NOTA -> Tile(
                icon = "edit-3",
                label = "Nota",
                meta = if (todayNote.isNotBlank()) "✓" else "—",
                onClick = onOpenNote,
                onLongClick = onLongPress,
            )
            else -> Unit
        }
    }
}
