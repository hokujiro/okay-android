package com.distractionapps.checkin.ui.social

import com.distractionapps.checkin.ui.common.ScreenHeader
import com.distractionapps.checkin.ui.common.floatingFabPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import com.distractionapps.checkin.data.db.entity.SocialContactEntity
import com.distractionapps.checkin.data.db.entity.SocialLogEntity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.common.SymbolField
import com.distractionapps.checkin.ui.common.CheckinTextField
import androidx.compose.foundation.layout.size
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.shape.CircleShape
import com.distractionapps.checkin.domain.time.todayDayOfMonth
import com.distractionapps.checkin.domain.time.monthKeyOf
import com.distractionapps.checkin.domain.time.firstWeekdayOffsetMondayFirst
import com.distractionapps.checkin.domain.time.daysInMonth
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.common.dashedBorder
import com.distractionapps.checkin.ui.common.HeatmapCalendar
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.Column
import com.distractionapps.checkin.ui.common.AddFab
import com.distractionapps.checkin.ui.common.MiniFab
import com.distractionapps.checkin.ui.common.SideDrawer
import com.distractionapps.checkin.ui.common.FabClearance
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.NamePromptDialog
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.Screen
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Spec (social/index.tsx): lista de contactos, toggle "visto hoy", carpetas simplificadas a etiqueta inline. */
@Composable
fun SocialListScreen(onBack: () -> Unit, onOpenContact: (String) -> Unit, viewModel: SocialListViewModel = hiltViewModel()) {
    val contacts by viewModel.contacts.collectAsState()
    val metToday by viewModel.metToday.collectAsState()
    val monthKey by viewModel.monthKey.collectAsState()
    val monthLogs by viewModel.monthLogs.collectAsState()
    var creating by remember { mutableStateOf(false) }
    val meetCounts by viewModel.meetCounts.collectAsState()
    // Carpetas desplegadas en la cuadrícula (las demás, una sola fila).
    var expandedFolders by remember { mutableStateOf(emptySet<String>()) }
    var selectedDay by remember(monthKey) { mutableStateOf<Int?>(null) }
    var foldersOpen by rememberSaveable { mutableStateOf(false) }
    var collapsedFolders by remember { mutableStateOf(emptySet<String>()) }
    var pickingFolderFor by remember { mutableStateOf<SocialContactEntity?>(null) }
    var folderMenu by remember { mutableStateOf<String?>(null) }
    // null = cerrado; "" = carpeta nueva; otro = editando esa carpeta.
    var folderForm by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
    Screen {
        ScreenHeader(title = "Social", onBack = onBack)

        if (contacts.isEmpty()) {
            SocialEmptyState(onAdd = { creating = true })
        }

        // Por carpetas, como la columna: alfabéticas y "Sin carpeta" al final. Dentro de cada
        // una, primero con quien más has quedado. Una fila por carpeta; el "+N" la despliega.
        val folders = remember(contacts) { socialFolders(contacts) }
        val groups = remember(contacts, folders, meetCounts) {
            val byCount = compareByDescending<SocialContactEntity> { meetCounts[it.id] ?: 0 }.thenBy { it.sortOrder }
            (folders.map { f -> f to contacts.filter { it.folder?.trim() == f } } +
                listOf(UNFILED to contacts.filter { it.folder?.trim().isNullOrEmpty() }))
                .filter { (_, people) -> people.isNotEmpty() }
                .map { (f, people) -> f to people.sortedWith(byCount) }
        }
        groups.forEach { (folder, people) ->
            if (folders.isNotEmpty()) {
                Text(
                    folder.uppercase(),
                    style = CheckinType.caption.copy(fontSize = 11.sp, letterSpacing = 0.8.sp, color = CheckinTextMuted),
                    modifier = Modifier.padding(top = CheckinSpacing.sm, bottom = CheckinSpacing.sm),
                )
            }
            val open = folder in expandedFolders
            val cells: List<GridCell> = when {
                people.size <= GRID_COLUMNS -> people.map { GridCell.Person(it) }
                open -> people.map { GridCell.Person(it) } + GridCell.Less
                else -> people.take(GRID_COLUMNS - 1).map { GridCell.Person(it) } + GridCell.More(people.size - (GRID_COLUMNS - 1))
            }
            val toggle = { expandedFolders = if (open) expandedFolders - folder else expandedFolders + folder }
            cells.chunked(GRID_COLUMNS).forEach { rowCells ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = CheckinSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                ) {
                    rowCells.forEach { cell ->
                        when (cell) {
                            is GridCell.Person -> ContactSquare(
                                contact = cell.contact,
                                metToday = cell.contact.id in metToday,
                                onOpen = { onOpenContact(cell.contact.id) },
                                onToggleToday = { viewModel.toggleTodayMet(cell.contact.id) },
                                modifier = Modifier.weight(1f),
                            )
                            is GridCell.More -> MoreSquare("+${cell.count}", toggle, Modifier.weight(1f))
                            GridCell.Less -> MoreSquare("−", toggle, Modifier.weight(1f))
                        }
                    }
                    // Huecos para que la última fila no estire sus tarjetas.
                    repeat(GRID_COLUMNS - rowCells.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        if (contacts.isNotEmpty()) {
            SocialMonthCalendar(
                monthKey = monthKey,
                logs = monthLogs,
                contacts = contacts,
                selectedDay = selectedDay,
                onSelectDay = { day -> selectedDay = if (selectedDay == day) null else day },
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth,
                onOpenContact = onOpenContact,
                modifier = Modifier.padding(top = CheckinSpacing.xl),
            )
        }
        Spacer(Modifier.height(FabClearance))
    }

        if (!foldersOpen) {
            Column(
                modifier = Modifier.align(Alignment.BottomEnd).floatingFabPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
            ) {
                if (contacts.isNotEmpty()) MiniFab(icon = "folder", label = "Carpetas", onClick = { foldersOpen = true })
                AddFab(onClick = { creating = true })
            }
        }
    }

    SideDrawer(
        visible = foldersOpen,
        title = "Carpetas",
        icon = "folder",
        count = contacts.size,
        onClose = { foldersOpen = false },
        floating = {
            AddFab(onClick = { folderForm = "" }, icon = "folder-plus", modifier = Modifier.floatingFabPadding())
        },
    ) {
        SocialFolderList(
            contacts = contacts,
            collapsed = collapsedFolders,
            onToggle = { f -> collapsedFolders = if (f in collapsedFolders) collapsedFolders - f else collapsedFolders + f },
            onFolderMenu = { folderMenu = it },
            onPickFolder = { pickingFolderFor = it },
            onOpenContact = { id -> foldersOpen = false; onOpenContact(id) },
        )
    }

    pickingFolderFor?.let { person ->
        PickFolderModal(
            person = person,
            folders = socialFolders(contacts),
            onPick = { folder -> viewModel.setFolder(person, folder); pickingFolderFor = null },
            onDismiss = { pickingFolderFor = null },
        )
    }

    folderMenu?.let { folder ->
        SocialFolderMenu(
            folder = folder,
            onEdit = { folderMenu = null; folderForm = folder },
            onDelete = { viewModel.removeFolder(folder); folderMenu = null },
            onDismiss = { folderMenu = null },
        )
    }

    folderForm?.let { editing ->
        SocialFolderForm(
            contacts = contacts,
            editing = editing.ifEmpty { null },
            onCancel = { folderForm = null },
            onSubmit = { name, members -> viewModel.saveFolder(editing.ifEmpty { null }, name, members); folderForm = null },
        )
    }

    if (creating) {
        NewContactDialog(
            onDismiss = { creating = false },
            onConfirm = { name, symbol ->
                viewModel.createContact(name, symbol) { id -> onOpenContact(id) }
                creating = false
            },
        )
    }
}

private const val GRID_COLUMNS = 5

private sealed interface GridCell {
    data class Person(val contact: SocialContactEntity) : GridCell
    data class More(val count: Int) : GridCell
    data object Less : GridCell
}

/** La casilla que despliega ("+N") o recoge ("−") una carpeta, del tamaño de una tarjeta. */
@Composable
private fun MoreSquare(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PressableScale(onClick = onClick, scaleTo = 0.95f, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .dashedBorder(CheckinTextMuted.copy(alpha = 0.4f), CheckinRadius.md),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, style = CheckinType.body.copy(color = CheckinTextMuted, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
        }
    }
}

/**
 * Tarjeta cuadrada de una persona: icono y nombre. Tocarla abre su ficha; el
 * círculo de la esquina marca que la has visto hoy.
 */
@Composable
private fun ContactSquare(
    contact: SocialContactEntity,
    metToday: Boolean,
    onOpen: () -> Unit,
    onToggleToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(CheckinRadius.md)
    PressableScale(onClick = onOpen, scaleTo = 0.95f, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(CheckinSurface, shape)
                .then(if (metToday) Modifier.border(androidx.compose.foundation.BorderStroke(1.5.dp, CheckinAccent), shape) else Modifier),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = CheckinSpacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AppIcon(contact.symbol.ifBlank { "user" }, size = 20.dp, tint = if (contact.symbol.isNotBlank()) CheckinText else CheckinTextMuted)
                Text(
                    contact.name,
                    style = CheckinType.caption.copy(fontSize = 11.sp, color = CheckinText),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            PressableScale(onClick = onToggleToday, scaleTo = 0.85f, modifier = Modifier.align(Alignment.TopEnd)) {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .then(
                                if (metToday) Modifier.background(CheckinAccent, CircleShape)
                                else Modifier.border(androidx.compose.foundation.BorderStroke(1.dp, CheckinTextMuted), CircleShape),
                            ),
                    )
                }
            }
        }
    }
}

/**
 * El mes de quedadas: más claro cuanta más gente viste ese día, con sus
 * iconos dentro. Tocar un día dice con quién estuviste.
 */
@Composable
private fun SocialMonthCalendar(
    monthKey: String,
    logs: List<SocialLogEntity>,
    contacts: List<SocialContactEntity>,
    selectedDay: Int?,
    onSelectDay: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenContact: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val byId = remember(contacts) { contacts.associateBy { it.id } }
    val byDay = remember(logs, byId) {
        logs.filter { it.contactId in byId }.groupBy { it.date.takeLast(2).toInt() }
            .mapValues { (_, dayLogs) -> dayLogs.mapNotNull { byId[it.contactId] }.distinctBy { it.id } }
    }
    val isCurrentMonth = monthKey == monthKeyOf()
    val title = remember(monthKey) {
        java.time.YearMonth.parse(monthKey)
            .format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", java.util.Locale.forLanguageTag("es")))
            .replaceFirstChar { it.uppercase() }
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = CheckinSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.weight(1f))
            PressableScale(onClick = onPrevious, scaleTo = 0.85f) {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { AppIcon("chevron-left", size = 18.dp, tint = CheckinTextMuted) }
            }
            PressableScale(onClick = onNext, scaleTo = 0.85f) {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { AppIcon("chevron-right", size = 18.dp, tint = CheckinTextMuted) }
            }
        }
        HeatmapCalendar(
            daysInMonth = daysInMonth(monthKey),
            firstWeekdayOffset = firstWeekdayOffsetMondayFirst(monthKey),
            levelForDay = { day -> byDay[day]?.size?.coerceIn(1, 3) },
            symbolsForDay = { day -> byDay[day].orEmpty().map { it.symbol.ifBlank { "user" } }.take(3) },
            todayDayOfMonth = if (isCurrentMonth) todayDayOfMonth() else null,
            selectedDay = selectedDay,
            onDayClick = onSelectDay,
            modifier = Modifier.fillMaxWidth(),
        )
        selectedDay?.let { day ->
            val people = byDay[day].orEmpty()
            Text(
                if (people.isEmpty()) "Día $day: no quedaste con nadie" else "Día $day",
                style = CheckinType.label.copy(color = CheckinTextMuted),
                modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm),
            )
            people.forEach { person ->
                PressableScale(onClick = { onOpenContact(person.id) }, scaleTo = 0.98f) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = CheckinSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                    ) {
                        ContactAvatar(person.symbol, size = 28.dp)
                        Text(person.name, style = CheckinType.body.copy(color = CheckinText))
                    }
                }
            }
        }
    }
}

/**
 * Sin contactos todavía: un mes vacío, atenuado, como adelanto de lo que se
 * verá (los días en que quedas con alguien) y una frase que explica el para
 * qué en tono de diario, no de vigilancia.
 */
@Composable
private fun SocialEmptyState(onAdd: () -> Unit) {
    val month = remember { monthKeyOf() }
    Column(modifier = Modifier.fillMaxWidth()) {
        HeatmapCalendar(
            daysInMonth = daysInMonth(month),
            firstWeekdayOffset = firstWeekdayOffsetMondayFirst(month),
            levelForDay = { null },
            todayDayOfMonth = todayDayOfMonth(),
            modifier = Modifier.fillMaxWidth().alpha(0.45f),
        )
        Text(
            "Tus planes con la gente que quieres",
            style = CheckinType.heading.copy(fontSize = 18.sp),
            modifier = Modifier.padding(top = CheckinSpacing.xl),
        )
        Text(
            "Añade a amigos y familia y marca los días que quedáis. Así verás de un vistazo cuánto hace que no ves a alguien.",
            style = CheckinType.body.copy(color = CheckinTextMuted, fontSize = 15.sp, lineHeight = 21.sp),
            modifier = Modifier.padding(top = CheckinSpacing.sm),
        )
        PressableScale(onClick = onAdd, scaleTo = 0.98f, modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.xl)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .dashedBorder(CheckinTextMuted.copy(alpha = 0.3f), CheckinRadius.md)
                    .padding(vertical = CheckinSpacing.xl),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon("plus", size = 16.dp, tint = CheckinTextMuted.copy(alpha = 0.7f))
                Text(
                    "Añadir a alguien",
                    style = CheckinType.label.copy(color = CheckinTextMuted.copy(alpha = 0.7f)),
                    modifier = Modifier.padding(start = CheckinSpacing.sm),
                )
            }
        }
    }
}

/** Icono de la persona en un círculo; sin icono elegido, la silueta genérica. */
@Composable
internal fun ContactAvatar(symbol: String, size: androidx.compose.ui.unit.Dp = 36.dp) {
    Box(modifier = Modifier.size(size).background(CheckinSurfaceElevated, CircleShape), contentAlignment = Alignment.Center) {
        AppIcon(symbol.ifBlank { "user" }, size = size * 0.5f, tint = if (symbol.isNotBlank()) CheckinText else CheckinTextMuted)
    }
}

@Composable
private fun NewContactDialog(onDismiss: () -> Unit, onConfirm: (name: String, symbol: String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var symbol by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva persona") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CheckinSpacing.md)) {
                CheckinTextField(value = name, onValueChange = { name = it }, placeholder = "Nombre", modifier = Modifier.fillMaxWidth())
                SymbolField(value = symbol, onChange = { symbol = it }, fallback = "user")
            }
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onConfirm(name.trim(), symbol) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
