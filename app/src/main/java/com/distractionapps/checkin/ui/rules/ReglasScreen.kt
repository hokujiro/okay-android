package com.distractionapps.checkin.ui.rules

import com.distractionapps.checkin.ui.common.ScreenHeader
import com.distractionapps.checkin.ui.common.floatingFabPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.distractionapps.checkin.ui.common.FabClearance
import com.distractionapps.checkin.ui.common.SpeedDial
import com.distractionapps.checkin.ui.common.SpeedDialAction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.data.db.entity.RuleItemEntity
import com.distractionapps.checkin.data.db.entity.RuleSheetEntity
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.NamePromptDialog
import com.distractionapps.checkin.ui.common.PillTabItem
import com.distractionapps.checkin.ui.common.PillTabs
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.Screen
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Spec UI §4 (reglas/[id].tsx): única pantalla real, sin lista/nueva dedicadas. */
@Composable
fun ReglasScreen(initialSheetId: String?, onBack: () -> Unit, viewModel: ReglasViewModel = hiltViewModel()) {
    val sheets by viewModel.sheets.collectAsState()
    var activeId by remember { mutableStateOf(initialSheetId) }
    var editing by remember { mutableStateOf(false) }
    var showNewSheetPrompt by remember { mutableStateOf(false) }
    var dialExpanded by remember { mutableStateOf(false) }
    // Hoja en la que se está añadiendo una regla desde el botón flotante.
    var addingRuleTo by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sheets) {
        if (activeId == null || sheets.none { it.id == activeId }) activeId = sheets.firstOrNull()?.id
    }

    val pagerState = rememberPagerState(pageCount = { sheets.size })
    LaunchedEffect(activeId, sheets) {
        val index = sheets.indexOfFirst { it.id == activeId }
        if (index >= 0 && index != pagerState.currentPage) pagerState.animateScrollToPage(index)
    }
    LaunchedEffect(pagerState.currentPage, sheets) {
        sheets.getOrNull(pagerState.currentPage)?.let { activeId = it.id }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Screen(scroll = false) {
        ScreenHeader(title = "Reglas", onBack = onBack, bottomSpacing = 0.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
                val active = sheets.find { it.id == activeId }
                if (active != null) {
                    PressableScale(onClick = { viewModel.setPinned(active, active.pinnedAt == null) }, scaleTo = 0.85f) {
                        AppIcon("bookmark", tint = if (active.pinnedAt != null) CheckinText else CheckinTextMuted)
                    }
                }
                PressableScale(onClick = { editing = !editing }, scaleTo = 0.9f) {
                    Text(if (editing) "Listo" else "Editar", style = CheckinType.body)
                }
            }
        }

        PillTabs(
            items = sheets.map { PillTabItem(it.id, it.name) },
            activeId = activeId,
            onSelect = { activeId = it },
            modifier = Modifier.padding(top = CheckinSpacing.lg).fillMaxWidth(),
        )

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).padding(top = CheckinSpacing.lg)) { page ->
            sheets.getOrNull(page)?.let { sheet ->
                RuleSheetPage(
                    sheet = sheet,
                    editing = editing,
                    viewModel = viewModel,
                    onSheetDeleted = { editing = false },
                    addingRule = addingRuleTo == sheet.id,
                    onAddingRuleDone = { addingRuleTo = null },
                )
            }
        }
    }

        SpeedDial(
            expanded = dialExpanded,
            onToggle = { dialExpanded = !dialExpanded },
            actions = buildList {
                activeId?.let { id -> add(SpeedDialAction("edit-3", "Nueva regla") { addingRuleTo = id }) }
                add(SpeedDialAction("align-justify", "Nueva hoja") { showNewSheetPrompt = true })
            },
            modifier = Modifier.align(Alignment.BottomEnd).floatingFabPadding(),
        )
    }

    if (showNewSheetPrompt) {
        NamePromptDialog(
            title = "Nueva hoja",
            onDismiss = { showNewSheetPrompt = false },
            onConfirm = { name, _, _ ->
                viewModel.createSheet(name) { id -> activeId = id }
                showNewSheetPrompt = false
            },
        )
    }
}

@Composable
private fun RuleSheetPage(
    sheet: RuleSheetEntity,
    editing: Boolean,
    viewModel: ReglasViewModel,
    onSheetDeleted: () -> Unit,
    addingRule: Boolean,
    onAddingRuleDone: () -> Unit,
) {
    val items by viewModel.observeItems(sheet.id).collectAsState(initial = emptyList())

    if (addingRule) {
        NamePromptDialog(
            title = "Nueva regla",
            placeholder = "Escribe una regla",
            onDismiss = onAddingRuleDone,
            onConfirm = { text, _, _ ->
                if (text.isNotBlank()) viewModel.addItem(sheet.id, text, items.size)
                onAddingRuleDone()
            },
        )
    }
    val editedTexts = remember(sheet.id) { mutableStateMapOf<String, String>() }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = FabClearance)) {
        item { Text(sheet.name, style = CheckinType.title) }

        items(items, key = { it.id }) { item ->
            val index = items.indexOf(item)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = CheckinSpacing.md),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = if (item.text.isNotEmpty()) "%02d".format(index + 1) else "",
                    style = CheckinType.mono.copy(fontSize = 14.sp, color = CheckinTextMuted),
                    modifier = Modifier.width(28.dp),
                )
                if (editing) {
                    CheckinTextField(
                        value = editedTexts[item.id] ?: item.text,
                        onValueChange = { text ->
                            editedTexts[item.id] = text
                            viewModel.updateItem(item, text)
                        },
                        singleLine = false,
                        modifier = Modifier.weight(1f),
                    )
                    PressableScale(onClick = { viewModel.removeItem(item) }, scaleTo = 0.85f) {
                        Text("×", style = CheckinType.heading.copy(color = CheckinDanger))
                    }
                } else {
                    Text(item.text, style = CheckinType.body, modifier = Modifier.weight(1f))
                }
            }
        }

        if (editing) {
            item {
                PressableScale(
                    onClick = {
                        viewModel.removeSheet(sheet)
                        onSheetDeleted()
                    },
                    scaleTo = 0.95f,
                    modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.xl),
                ) {
                    Text(
                        "Eliminar hoja",
                        style = CheckinType.body.copy(color = CheckinDanger, fontWeight = FontWeight.SemiBold),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
