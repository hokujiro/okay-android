package com.distractionapps.checkin.ui.timers

import com.distractionapps.checkin.ui.common.ScreenHeader
import com.distractionapps.checkin.ui.common.floatingFabPadding
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import com.distractionapps.checkin.ui.common.dashedBorder
import com.distractionapps.checkin.ui.common.AddFab
import com.distractionapps.checkin.ui.common.FabClearance
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.data.db.entity.TimerEntity
import com.distractionapps.checkin.data.repository.SYSTEM_TIMER_SOUND
import com.distractionapps.checkin.domain.alarms.parseDaysOfWeek
import com.distractionapps.checkin.domain.timers.formatDuration
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.Chip
import com.distractionapps.checkin.ui.common.EditBadge
import com.distractionapps.checkin.ui.common.Jiggle
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.Screen
import com.distractionapps.checkin.ui.common.SegmentedTab
import com.distractionapps.checkin.ui.common.SegmentedTabs
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

private val DAY_LETTERS = listOf("D", "L", "M", "X", "J", "V", "S")

val TIMER_SOUND_OPTIONS = listOf(
    SYSTEM_TIMER_SOUND to "Del sistema",
    // Sonidos propios, sintetizados (sustituyeron a los del sistema de macOS). Los ids no
    // cambian: las alarmas guardadas y la web apuntan a ellos.
    "alarm_glass" to "Cristal",
    "alarm_hero" to "Fanfarria",
    "alarm_ping" to "Ping",
    "alarm_sosumi" to "Campanilla",
    "alarm_purr" to "Ronroneo",
)

val ALARM_SOUND_OPTIONS = TIMER_SOUND_OPTIONS.drop(1)

/** Spec (temporizadores/index.tsx): un único grafo con pestañas Temporizadores/Alarmas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TemporizadoresScreen(initialTab: String?, onBack: () -> Unit, onOpenAlarma: (String?) -> Unit, viewModel: TemporizadoresViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = if (initialTab == "alarmas") 0 else 1, pageCount = { 2 })
    val tab = if (pagerState.currentPage == 0) "alarmas" else "temporizadores"
    val scope = rememberCoroutineScope()
    var creatingTimer by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var deleteAlarmId by remember { mutableStateOf<String?>(null) }
    val routineNameById = remember(state.routines) { state.routines.associate { it.id to it.name } }

    LaunchedEffect(Unit) {
        viewModel.errors.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Screen(scroll = false) {
        ScreenHeader(title = if (tab == "alarmas") "Alarmas" else "Temporizadores", onBack = onBack)

        SegmentedTabs(
            tabs = listOf(SegmentedTab("alarmas", "Alarmas"), SegmentedTab("temporizadores", "Temporizadores")),
            activeKey = tab,
            onChange = { key -> scope.launch { pagerState.animateScrollToPage(if (key == "alarmas") 0 else 1) } },
            modifier = Modifier.padding(bottom = CheckinSpacing.xl),
        )

        // Alarmas y temporizadores son dos páginas: se cambia deslizando o con las pestañas.
        HorizontalPager(state = pagerState, userScrollEnabled = !editing, modifier = Modifier.fillMaxWidth().weight(1f)) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // Editando guardados no hay scroll: ese modo arrastra las fichas.
                    .then(if (page == 1 && editing) Modifier else Modifier.verticalScroll(rememberScrollState())),
            ) {
                if (page == 1) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Guardados", style = CheckinType.label.copy(color = CheckinTextMuted))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md)) {
                            Text("● en widget", style = CheckinType.caption.copy(color = CheckinTextMuted))
                            if (editing) {
                                PressableScale(onClick = { editing = false }, scaleTo = 0.9f) {
                                    Text("Listo", style = CheckinType.label.copy(color = CheckinText, fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }

                    FlowRow(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.sm, bottom = CheckinSpacing.xl), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                        state.savedTimers.forEach { timer ->
                            SavedTimerChip(
                                timer = timer,
                                editing = editing,
                                onEnterEditMode = { editing = true },
                                onStart = { viewModel.startTimer(timer.id) },
                                onToggleWidget = { viewModel.toggleShowInWidget(timer.id, !timer.showInWidget) },
                                onRemove = { viewModel.removeTimerPreset(timer.id) },
                                modifier = Modifier.width(150.dp),
                            )
                        }
                    }

                    Text("Sonido al terminar", style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.padding(bottom = CheckinSpacing.sm))
                    val soundPreview = rememberSoundPreview()
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), modifier = Modifier.padding(bottom = CheckinSpacing.xl)) {
                        TIMER_SOUND_OPTIONS.forEach { (id, label) ->
                            Chip(label = label, selected = state.timerSound == id, onClick = { viewModel.setTimerSound(id); soundPreview.play(id) })
                        }
                    }
                } else {
                    state.alarms.forEach { alarm ->
                        val days = remember(alarm.daysOfWeek) { parseDaysOfWeek(alarm.daysOfWeek) }
                        PressableScale(
                            onClick = { onOpenAlarma(alarm.id) },
                            onLongClick = { deleteAlarmId = alarm.id },
                            scaleTo = 0.98f,
                            modifier = Modifier.fillMaxWidth().padding(bottom = CheckinSpacing.sm),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CheckinSurface, androidx.compose.foundation.shape.RoundedCornerShape(com.distractionapps.checkin.ui.theme.CheckinRadius.md))
                                    .padding(CheckinSpacing.lg)
                                    .alpha(if (alarm.enabled) 1f else 0.5f),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                androidx.compose.foundation.layout.Column {
                                    Text(alarm.time, style = CheckinType.mono.copy(fontSize = 20.sp, color = CheckinText))
                                    Text(
                                        alarm.label + (if (days.isNotEmpty()) " · ${days.joinToString("–") { DAY_LETTERS[it] }}" else "") +
                                            (alarm.routineId?.let { routineNameById[it]?.let { name -> " · $name" } } ?: ""),
                                        style = CheckinType.caption.copy(color = CheckinTextMuted),
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                                Switch(checked = alarm.enabled, onCheckedChange = { viewModel.toggleAlarmEnabled(alarm.id) })
                            }
                        }
                    }
                    // Siempre al final de la lista, además del botón flotante: el hueco de la siguiente alarma.
                    PressableScale(onClick = { onOpenAlarma(null) }, scaleTo = 0.98f, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .dashedBorder(CheckinTextMuted.copy(alpha = 0.3f), com.distractionapps.checkin.ui.theme.CheckinRadius.md)
                                .padding(vertical = CheckinSpacing.xl),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon("plus", size = 16.dp, tint = CheckinTextMuted.copy(alpha = 0.7f))
                            Text(
                                "Añadir alarma",
                                style = CheckinType.label.copy(color = CheckinTextMuted.copy(alpha = 0.7f)),
                                modifier = Modifier.padding(start = CheckinSpacing.sm),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(FabClearance))
            }
        }
    }

        // Un único "+" que crea lo que toca según la pestaña.
        AddFab(
            onClick = { if (tab == "alarmas") onOpenAlarma(null) else creatingTimer = true },
            modifier = Modifier.align(Alignment.BottomEnd).floatingFabPadding(),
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

    deleteAlarmId?.let { id ->
        val alarm = state.alarms.find { it.id == id }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deleteAlarmId = null },
            title = { Text("¿Eliminar la alarma de las ${alarm?.time}?") },
            text = alarm?.label?.let { { Text(it) } },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { viewModel.removeAlarm(id); deleteAlarmId = null }) {
                    Text("Eliminar", color = com.distractionapps.checkin.ui.theme.CheckinDanger)
                }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { deleteAlarmId = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun SavedTimerChip(
    timer: TimerEntity,
    editing: Boolean,
    onEnterEditMode: () -> Unit,
    onStart: () -> Unit,
    onToggleWidget: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        Jiggle(active = editing) {
            PressableScale(
                onClick = { if (editing) onToggleWidget() else onStart() },
                onLongClick = onEnterEditMode,
                scaleTo = 0.95f,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CheckinSurface, androidx.compose.foundation.shape.RoundedCornerShape(com.distractionapps.checkin.ui.theme.CheckinRadius.md))
                        .padding(CheckinSpacing.md),
                ) {
                    androidx.compose.foundation.layout.Column {
                        Text(
                            timer.label + if (timer.showInWidget) " ●" else "",
                            style = CheckinType.caption.copy(color = CheckinTextMuted),
                        )
                        Text(
                            formatDuration(timer.durationSeconds),
                            style = CheckinType.mono.copy(color = CheckinText, fontSize = 16.sp),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
        if (editing) EditBadge(onClick = onRemove, modifier = Modifier.align(Alignment.TopEnd))
    }
}
