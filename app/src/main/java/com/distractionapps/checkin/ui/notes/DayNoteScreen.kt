package com.distractionapps.checkin.ui.notes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.saveable.rememberSaveable
import com.distractionapps.checkin.data.db.entity.NoteFolderEntity
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import com.distractionapps.checkin.ui.theme.CheckinDanger
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.distractionapps.checkin.data.db.entity.DayCommentEntity
import com.distractionapps.checkin.domain.checkins.completeTag
import com.distractionapps.checkin.domain.checkins.suggestTags
import com.distractionapps.checkin.domain.checkins.tagQueryAt
import com.distractionapps.checkin.domain.notes.continueListOnNewline
import com.distractionapps.checkin.domain.notes.indentLines
import com.distractionapps.checkin.domain.notes.toggleInline
import com.distractionapps.checkin.domain.notes.toggleLinePrefix
import com.distractionapps.checkin.domain.notes.Selection as NoteSelection
import com.distractionapps.checkin.domain.time.dateKey
import com.distractionapps.checkin.ui.common.ScreenHeader
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.AddFab
import com.distractionapps.checkin.ui.common.MiniFab
import com.distractionapps.checkin.ui.common.SpeedDial
import com.distractionapps.checkin.ui.common.SpeedDialAction
import com.distractionapps.checkin.ui.common.floatingFabPadding
import com.distractionapps.checkin.ui.common.Screen
import com.distractionapps.checkin.ui.common.SideDrawer
import com.distractionapps.checkin.ui.theme.CheckinAccent
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Spec UI (DayNotePane.tsx): el diario del día. Un día guarda tantas notas
 * como se escriban; cada una puede llevar título. Se guarda al perder foco
 * y al salir de la pantalla — nunca en cada pulsación, para no escribir
 * basura de sync en cada letra (ver guardado en `save()` más abajo).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DayNoteScreen(
    initialDate: String,
    screenTitle: String? = null,
    onBack: () -> Unit,
    viewModel: DayNoteViewModel = hiltViewModel(),
) {
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var date by remember { mutableStateOf(initialDate) }
    val today = remember { dateKey() }

    val notes by viewModel.observeDayNotes(date).collectAsState(initial = emptyList())
    val liveNotes = remember(notes) { notes.filter { !it.deleted } }
    var openId by remember(date) { mutableStateOf<String?>(null) }
    val stored = remember(liveNotes, openId) {
        liveNotes.find { it.id == openId } ?: liveNotes.maxByOrNull { it.updatedAt }
    }

    val tags by viewModel.observeTags().collectAsState(initial = emptyList())
    val liveTags = remember(tags) { tags.filter { !it.deleted } }
    val monthKey = remember(date) { date.take(7) }
    val monthNotesRaw by viewModel.observeMonthNotes("$monthKey-01", "$monthKey-31").collectAsState(initial = emptyList())
    val monthNotes = remember(monthNotesRaw) { monthNotesRaw.filter { !it.deleted } }
    val monthByDay = remember(monthNotes) {
        monthNotes.groupBy { it.date }.toList().sortedByDescending { it.first }
    }

    var fontId by remember { mutableStateOf(viewModel.getFont()) }

    var bodyField by remember(stored?.id, date) { mutableStateOf(TextFieldValue(stored?.comment ?: "")) }
    var title by remember(stored?.id, date) { mutableStateOf(stored?.title ?: "") }
    // El número de esta nota dentro del día, para el título por defecto. Una nota recién
    // abierta que aún no existe es la primera.
    val noteNumber = remember(liveNotes, stored?.id) {
        liveNotes.sortedBy { it.sortOrder }.indexOfFirst { it.id == stored?.id }.let { if (it < 0) liveNotes.size + 1 else it + 1 }
    }
    var photos by remember(stored?.id, date) { mutableStateOf(parseNotePhotos(stored?.photoUris)) }

    var writing by remember { mutableStateOf(false) }
    val bodyFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var pickingDate by remember { mutableStateOf(false) }
    var tagsOpen by remember { mutableStateOf(false) }
    var libraryOpen by remember { mutableStateOf(false) }
    var creatingTag by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmRemovePhoto by remember { mutableStateOf<String?>(null) }

    // Carpetas: la columna puede ordenar las notas por día (lo de siempre) o por carpeta.
    var byFolders by rememberSaveable { mutableStateOf(false) }
    // Notas marcadas en la lista por fecha para borrarlas juntas. Una pulsación larga empieza la
    // selección; con ella abierta, tocar marca o desmarca en vez de abrir. Se vacía al cerrar la
    // columna o cambiar a carpetas.
    var selectedNotes by remember(libraryOpen, byFolders) { mutableStateOf(setOf<String>()) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }
    var drawerDialOpen by remember(libraryOpen) { mutableStateOf(false) }
    val folders by viewModel.observeFolders().collectAsState(initial = emptyList())
    val folderItems by viewModel.observeFolderItems().collectAsState(initial = emptyList())
    val filedNotes by viewModel.observeFiledNotes().collectAsState(initial = emptyList())
    val notesByFolder = remember(folderItems, filedNotes) {
        val byId = filedNotes.associateBy { it.id }
        folderItems.groupBy { it.folderId }.mapValues { (_, links) ->
            links.mapNotNull { byId[it.noteId] }.distinctBy { it.id }.sortedWith(compareByDescending<DayCommentEntity> { it.date }.thenBy { it.sortOrder })
        }
    }
    var expandedFolders by rememberSaveable { mutableStateOf(setOf<String>()) }
    var folderMenu by remember { mutableStateOf<NoteFolderEntity?>(null) }
    // Pedir nombre: carpeta nueva (con su padre, o null arriba) o renombrar una que ya está.
    var newFolderParent by remember { mutableStateOf<String?>(null) }
    var creatingFolder by remember { mutableStateOf(false) }
    var renamingFolder by remember { mutableStateOf<NoteFolderEntity?>(null) }
    var deletingFolder by remember { mutableStateOf<NoteFolderEntity?>(null) }
    var unfiling by remember { mutableStateOf<Pair<DayCommentEntity, NoteFolderEntity>?>(null) }

    fun changed(): Boolean =
        bodyField.text != (stored?.comment ?: "") || title != (stored?.title ?: "") || photos != parseNotePhotos(stored?.photoUris)

    fun save() {
        if (!changed()) return
        viewModel.saveDayNote(stored?.id, date, title, bodyField.text, photos)
    }

    // Guardar al salir de la pantalla: la lambda se actualiza cada recomposición
    // (igual intención que el ref del original) para que el dispose use el
    // estado más reciente, no el de la primera composición.
    val latestSave by rememberUpdatedState(newValue = { save() })
    DisposableEffect(Unit) { onDispose { latestSave() } }

    fun switchTo(nextDate: String, nextOpenId: String?) {
        save()
        date = nextDate
        openId = nextOpenId
    }

    fun addNote(folderId: String? = null) {
        save()
        viewModel.saveDayNote(null, date, "", "", emptyList()) { id ->
            if (folderId != null) viewModel.setNoteInFolder(id, folderId, true)
            openId = id
            bodyField = TextFieldValue("")
            title = ""
            photos = emptyList()
        }
    }

    fun deleteNote() {
        val doomed = stored ?: return
        viewModel.removeDayNote(doomed)
        openId = null
    }


    val revealLine = remember(bodyField) {
        if (bodyField.selection.collapsed) bodyField.text.substring(0, bodyField.selection.start).count { it == '\n' } else -1
    }
    val caret = if (bodyField.selection.collapsed) bodyField.selection.start else -1
    val tagQuery = remember(bodyField.text, caret) { if (caret >= 0) tagQueryAt(bodyField.text, caret) else null }
    val tagSuggestions = remember(tagQuery, liveTags, monthNotes) {
        tagQuery?.let { suggestTags(liveTags.map { t -> t.name }, monthNotes.map { it.comment }, it.query) } ?: emptyList()
    }

    fun onBodyChange(next: TextFieldValue) {
        val continuation = continueListOnNewline(bodyField.text, next.text)
        if (continuation != null) {
            bodyField = TextFieldValue(continuation.text, androidx.compose.ui.text.TextRange(continuation.selection.start, continuation.selection.end))
        } else {
            bodyField = next
        }
    }

    fun applyFormat(action: FormatAction) {
        val sel = NoteSelection(bodyField.selection.start, bodyField.selection.end)
        val result = when (action) {
            is FormatAction.Inline -> toggleInline(bodyField.text, sel, action.mark)
            is FormatAction.Line -> toggleLinePrefix(bodyField.text, sel, action.prefix)
            is FormatAction.Indent -> indentLines(bodyField.text, sel, action.direction)
        }
        bodyField = TextFieldValue(result.text, androidx.compose.ui.text.TextRange(result.selection.start, result.selection.end))
    }

    val dayLabel = remember(date) {
        val locale = Locale("es", "ES")
        if (date == today) {
            "Hoy · ${SimpleDateFormat("d MMM", locale).format(parseDateKeyToDate(date))}"
        } else {
            "${SimpleDateFormat("EEEE", locale).format(parseDateKeyToDate(date)).replaceFirstChar { it.uppercase() }} ${SimpleDateFormat("d MMM", locale).format(parseDateKeyToDate(date))}"
        }
    }

    Box(Modifier.fillMaxSize()) {
    Screen(scroll = false) {
        ScreenHeader(
            title = screenTitle ?: "Nota del día",
            onBack = onBack,
            right = if (screenTitle != null && stored != null) {
                { PressableScale(onClick = { confirmDelete = true }, scaleTo = 0.9f) { AppIcon("trash-2", size = 19.dp, tint = CheckinTextMuted) } }
            } else null,
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(dayLabel, style = CheckinType.label.copy(fontWeight = FontWeight.Bold))
            Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                if (writing) {
                    PressableScale(onClick = { save(); focusManager.clearFocus() }, scaleTo = 0.9f) {
                        Text("Listo", style = CheckinType.label.copy(color = CheckinAccent, fontWeight = FontWeight.Bold))
                    }
                }
                PressableScale(onClick = { tagsOpen = true }, scaleTo = 0.9f) { AppIcon("tag", size = 18.dp, tint = CheckinTextMuted) }
                PressableScale(onClick = { pickingDate = true }, scaleTo = 0.9f) { AppIcon("calendar", size = 18.dp, tint = CheckinTextMuted) }
            }
        }

        // Toda la zona de la nota es "escribir": tocar en cualquier hueco (debajo del texto, en
        // los márgenes) pone el cursor al final del cuerpo, no solo acertar en la línea.
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    bodyField = bodyField.copy(selection = androidx.compose.ui.text.TextRange(bodyField.text.length))
                    bodyFocus.requestFocus()
                    keyboard?.show()
                }
                .verticalScroll(rememberScrollState())
                .padding(top = CheckinSpacing.md),
        ) {
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                textStyle = TextStyle(color = CheckinText, fontSize = 22.sp, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(CheckinAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (!it.isFocused) save() },
                decorationBox = { inner ->
                    if (title.isEmpty()) Text(dayNoteDefaultTitle(noteNumber), style = CheckinType.body.copy(color = CheckinTextMuted, fontSize = 22.sp, fontWeight = FontWeight.Bold))
                    inner()
                },
            )

            BasicTextField(
                value = bodyField,
                onValueChange = ::onBodyChange,
                textStyle = CheckinType.body.copy(color = CheckinText, lineHeight = (17 * fontId.lineHeightMultiplier).sp, fontFamily = fontId.family),
                cursorBrush = SolidColor(CheckinAccent),
                visualTransformation = NoteVisualTransformation(revealLine),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = CheckinSpacing.xs)
                    .focusRequester(bodyFocus)
                    .onFocusChanged { writing = it.isFocused; if (!it.isFocused) save() },
                decorationBox = { inner ->
                    if (bodyField.text.isEmpty()) {
                        Text(
                            if (date == today) "¿Qué tal el día?" else "¿Algo que anotar sobre este día?",
                            style = CheckinType.body.copy(color = CheckinTextMuted),
                        )
                    }
                    inner()
                },
            )

            if (photos.isNotEmpty()) {
                Row(modifier = Modifier.padding(top = CheckinSpacing.md), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    photos.forEach { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = null,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(CheckinRadius.sm))
                                .combinedClickable(onClick = {}, onLongClick = { confirmRemovePhoto = uri }),
                        )
                    }
                }
                Text(
                    "Mantén pulsada una foto para quitarla.",
                    style = CheckinType.caption.copy(color = CheckinTextMuted),
                    modifier = Modifier.padding(top = CheckinSpacing.sm),
                )
            }
        }

        if (writing) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(com.distractionapps.checkin.ui.theme.CheckinBg)
                    .imePadding()
                    .padding(vertical = CheckinSpacing.xs),
            ) {
                if (tagQuery != null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), modifier = Modifier.padding(bottom = CheckinSpacing.xs)) {
                        if (tagSuggestions.isEmpty()) {
                            item {
                                Text(
                                    if (tagQuery.query.isNotEmpty()) "#${tagQuery.query} se guardará como etiqueta nueva" else "Escribe la etiqueta: se guarda sola",
                                    style = CheckinType.caption.copy(fontSize = 13.sp, color = CheckinTextMuted),
                                )
                            }
                        } else {
                            items(tagSuggestions) { name ->
                                Box(
                                    modifier = Modifier
                                        .background(CheckinSurface, RoundedCornerShape(999.dp))
                                        .combinedClickable(onClick = {
                                            val completed = completeTag(bodyField.text, tagQuery, name)
                                            bodyField = TextFieldValue(completed.text, androidx.compose.ui.text.TextRange(completed.caret))
                                        })
                                        .padding(horizontal = CheckinSpacing.md, vertical = 6.dp),
                                ) {
                                    Text("#$name", style = CheckinType.caption.copy(fontSize = 13.sp, color = CheckinText))
                                }
                            }
                        }
                    }
                }
                NoteFormatBar(onFormat = ::applyFormat, fontId = fontId, onChangeFont = { fontId = it; viewModel.setFont(it) })
            }
        }
    }

        // Mientras se escribe manda la barra de formato (y el teclado): los botones estorbarían.
        if (screenTitle != null && !writing && !libraryOpen) {
            Column(
                modifier = Modifier.align(Alignment.BottomEnd).floatingFabPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
            ) {
                MiniFab(icon = "folder", label = "Notas", badge = monthNotes.size, onClick = { libraryOpen = true })
                AddFab(onClick = { addNote() }, icon = "file-plus")
            }
        }
    }

    TagDrawer(
        visible = tagsOpen,
        tags = liveTags,
        onClose = { tagsOpen = false },
        onPick = { tag ->
            tagsOpen = false
            val insertion = "#${tag.name} "
            val start = bodyField.selection.start
            val newText = bodyField.text.substring(0, start) + insertion + bodyField.text.substring(bodyField.selection.end)
            bodyField = TextFieldValue(newText, androidx.compose.ui.text.TextRange(start + insertion.length))
        },
        onRemove = { tag -> viewModel.removeNoteTag(tag.id) },
        onCreate = { tagsOpen = false; creatingTag = true },
    )

    if (creatingTag) {
        com.distractionapps.checkin.ui.common.NamePromptDialog(
            title = "Nueva etiqueta",
            onDismiss = { creatingTag = false },
            onConfirm = { name, _, _ ->
                creatingTag = false
                val clean = name.trim().removePrefix("#")
                if (clean.isNotEmpty()) {
                    viewModel.createNoteTag(clean) {
                        val insertion = "#$clean "
                        val start = bodyField.selection.start
                        val newText = bodyField.text.substring(0, start) + insertion + bodyField.text.substring(bodyField.selection.end)
                        bodyField = TextFieldValue(newText, androidx.compose.ui.text.TextRange(start + insertion.length))
                    }
                }
            },
            confirmLabel = "Añadir",
        )
    }

    if (pickingDate) {
        NoteCalendarSheet(
            selected = date,
            today = today,
            monthNotesProvider = { key ->
                val from = "$key-01"
                val to = "$key-31"
                val flow = remember(key) { viewModel.observeMonthNotes(from, to) }
                val list by flow.collectAsState(initial = emptyList())
                list
            },
            tags = liveTags,
            onSelect = { next ->
                pickingDate = false
                switchTo(next, null)
            },
            onClose = { pickingDate = false },
        )
    }

    if (screenTitle != null) {
        SideDrawer(
            visible = libraryOpen,
            title = if (byFolders) "Carpetas" else "${SimpleDateFormat("MMMM", Locale("es", "ES")).format(parseDateKeyToDate("$monthKey-01")).replaceFirstChar { it.uppercase() }} ${monthKey.take(4)}",
            icon = if (byFolders) "folder" else "calendar",
            count = if (byFolders) null else monthNotes.size,
            onClose = { libraryOpen = false },
            floating = {
                // Los mismos dos botones de la pantalla, ahora para la columna: el pequeño cambia entre
                // fecha y carpetas (organigrama ↔ calendario) y el + despliega nota o carpeta nuevas.
                Column(
                    modifier = Modifier.floatingFabPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                ) {
                    AnimatedContent(
                        targetState = byFolders,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.6f)) togetherWith
                                (fadeOut(tween(120)) + scaleOut(tween(160), targetScale = 0.6f))
                        },
                        label = "folderModeToggle",
                    ) { folderMode ->
                        MiniFab(
                            icon = if (folderMode) "calendar" else "mci:sitemap-outline",
                            label = if (folderMode) "Por fecha" else "Por carpetas",
                            onClick = { byFolders = !byFolders },
                        )
                    }
                    SpeedDial(
                        expanded = drawerDialOpen,
                        onToggle = { drawerDialOpen = !drawerDialOpen },
                        actions = listOf(
                            SpeedDialAction("file-plus", "Nueva nota") { libraryOpen = false; addNote() },
                            SpeedDialAction("folder-plus", "Nueva carpeta") { newFolderParent = null; creatingFolder = true },
                        ),
                    )
                }
            },
        ) {
            if (byFolders) {
                NoteFoldersList(
                    folders = folders,
                    notesByFolder = notesByFolder,
                    expanded = expandedFolders,
                    openNoteId = stored?.id,
                    onToggle = { f -> expandedFolders = if (f.id in expandedFolders) expandedFolders - f.id else expandedFolders + f.id },
                    onFolderMenu = { folderMenu = it },
                    onOpenNote = { note -> libraryOpen = false; switchTo(note.date, note.id) },
                    onNoteMenu = { note, folder -> unfiling = note to folder },
                )
            } else Column {
                if (selectedNotes.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = CheckinSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
                    ) {
                        Text(
                            if (selectedNotes.size == 1) "1 seleccionada" else "${selectedNotes.size} seleccionadas",
                            style = CheckinType.label.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                        )
                        PressableScale(onClick = { selectedNotes = emptySet() }, scaleTo = 0.9f) {
                            Text("Cancelar", style = CheckinType.label.copy(color = CheckinTextMuted))
                        }
                        PressableScale(onClick = { confirmDeleteSelected = true }, scaleTo = 0.9f) {
                            Row(
                                modifier = Modifier
                                    .background(CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.pill))
                                    .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.xs + 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs),
                            ) {
                                AppIcon("trash-2", size = 14.dp, tint = CheckinDanger)
                                Text("Eliminar", style = CheckinType.label.copy(color = CheckinDanger))
                            }
                        }
                    }
                }
                if (monthNotes.isEmpty()) {
                    Text("Nada escrito este mes.", style = CheckinType.caption.copy(color = CheckinTextMuted))
                }
                monthByDay.forEach { (day, dayNotes) ->
                    val label = if (day == today) "Hoy" else SimpleDateFormat("EEEE d MMM", Locale("es", "ES")).format(parseDateKeyToDate(day))
                    Text(label, style = CheckinType.caption.copy(fontSize = 11.sp, color = CheckinTextMuted), modifier = Modifier.padding(bottom = 4.dp))
                    dayNotes.forEachIndexed { i, note ->
                        val active = note.id == stored?.id && note.date == date
                        val selecting = selectedNotes.isNotEmpty()
                        val selected = note.id in selectedNotes
                        val toggle = { selectedNotes = if (selected) selectedNotes - note.id else selectedNotes + note.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (selected || (active && !selecting)) CheckinSurfaceElevated else CheckinSurface,
                                    RoundedCornerShape(CheckinRadius.sm),
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (selecting) toggle()
                                        else {
                                            libraryOpen = false
                                            switchTo(note.date, note.id)
                                        }
                                    },
                                    onLongClick = toggle,
                                )
                                .padding(vertical = CheckinSpacing.sm, horizontal = CheckinSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                        ) {
                            if (selecting) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .then(
                                            if (selected) Modifier.background(CheckinText, CircleShape)
                                            else Modifier.border(1.5.dp, CheckinTextMuted, CircleShape),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) AppIcon("check", size = 11.dp, tint = CheckinSurface)
                                }
                            }
                            Text(
                                noteListLabel(note, i),
                                style = CheckinType.caption.copy(fontSize = 13.sp, color = CheckinText, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal),
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                    Spacer(Modifier.height(CheckinSpacing.sm))
                }
            }
        }
    }

    folderMenu?.let { folder ->
        val note = stored
        NoteFolderMenu(
            folder = folder,
            openNoteInFolder = note?.let { n -> notesByFolder[folder.id].orEmpty().any { it.id == n.id } },
            onToggleOpenNote = {
                folderMenu = null
                if (note != null) {
                    save()
                    viewModel.setNoteInFolder(note.id, folder.id, notesByFolder[folder.id].orEmpty().none { it.id == note.id })
                    expandedFolders = expandedFolders + folder.id
                }
            },
            onNewNote = { folderMenu = null; libraryOpen = false; addNote(folder.id) },
            onNewSubfolder = { folderMenu = null; newFolderParent = folder.id; creatingFolder = true },
            onRename = { folderMenu = null; renamingFolder = folder },
            onDelete = { folderMenu = null; deletingFolder = folder },
            onDismiss = { folderMenu = null },
        )
    }

    if (creatingFolder) {
        com.distractionapps.checkin.ui.common.NamePromptDialog(
            title = if (newFolderParent != null) "Nueva subcarpeta" else "Nueva carpeta",
            onDismiss = { creatingFolder = false },
            onConfirm = { name, _, _ ->
                creatingFolder = false
                if (name.isNotBlank()) {
                    byFolders = true
                    viewModel.createFolder(name.trim(), newFolderParent)
                    newFolderParent?.let { expandedFolders = expandedFolders + it }
                }
            },
            confirmLabel = "Crear",
        )
    }

    renamingFolder?.let { folder ->
        com.distractionapps.checkin.ui.common.NamePromptDialog(
            title = "Renombrar carpeta",
            initialName = folder.name,
            onDismiss = { renamingFolder = null },
            onConfirm = { name, _, _ ->
                renamingFolder = null
                if (name.isNotBlank()) viewModel.renameFolder(folder.id, name.trim())
            },
        )
    }

    deletingFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { deletingFolder = null },
            title = { Text("Eliminar carpeta") },
            text = { Text("Se borran «${folder.name}» y las carpetas que tenga dentro. Las notas no se borran: siguen en su día.") },
            confirmButton = {
                PressableScale(onClick = { deletingFolder = null; viewModel.removeFolder(folder.id) }, scaleTo = 0.95f) {
                    Text("Eliminar", color = androidx.compose.ui.graphics.Color.Red)
                }
            },
            dismissButton = { PressableScale(onClick = { deletingFolder = null }, scaleTo = 0.95f) { Text("Cancelar") } },
        )
    }

    unfiling?.let { (note, folder) ->
        AlertDialog(
            onDismissRequest = { unfiling = null },
            title = { Text("Quitar de la carpeta") },
            text = { Text("¿Sacar esta nota de «${folder.name}»? La nota sigue en su día.") },
            confirmButton = {
                PressableScale(onClick = { unfiling = null; viewModel.setNoteInFolder(note.id, folder.id, false) }, scaleTo = 0.95f) {
                    Text("Quitar", color = androidx.compose.ui.graphics.Color.Red)
                }
            },
            dismissButton = { PressableScale(onClick = { unfiling = null }, scaleTo = 0.95f) { Text("Cancelar") } },
        )
    }

    if (confirmDeleteSelected) {
        val count = selectedNotes.size
        AlertDialog(
            onDismissRequest = { confirmDeleteSelected = false },
            title = { Text(if (count == 1) "Eliminar nota" else "Eliminar $count notas") },
            text = { Text(if (count == 1) "¿Eliminar esta nota? No se puede deshacer." else "¿Eliminar estas $count notas? No se puede deshacer.") },
            confirmButton = {
                PressableScale(onClick = {
                    confirmDeleteSelected = false
                    val doomed = monthNotes.filter { it.id in selectedNotes }
                    // Si la nota abierta es una de ellas, no se guarda al salir: se iría a borrar.
                    if (doomed.any { it.id == stored?.id }) openId = null
                    doomed.forEach { viewModel.removeDayNote(it) }
                    selectedNotes = emptySet()
                }, scaleTo = 0.95f) {
                    Text("Eliminar", color = androidx.compose.ui.graphics.Color.Red)
                }
            },
            dismissButton = { PressableScale(onClick = { confirmDeleteSelected = false }, scaleTo = 0.95f) { Text("Cancelar") } },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Eliminar nota") },
            text = { Text("¿Eliminar esta nota? No se puede deshacer.") },
            confirmButton = {
                PressableScale(onClick = { confirmDelete = false; deleteNote() }, scaleTo = 0.95f) {
                    Text("Eliminar", color = androidx.compose.ui.graphics.Color.Red)
                }
            },
            dismissButton = { PressableScale(onClick = { confirmDelete = false }, scaleTo = 0.95f) { Text("Cancelar") } },
        )
    }

    confirmRemovePhoto?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmRemovePhoto = null },
            title = { Text("Quitar foto") },
            text = { Text("¿Quitarla de la nota?") },
            confirmButton = {
                PressableScale(
                    onClick = {
                        confirmRemovePhoto = null
                        val next = photos.filter { it != uri }
                        photos = next
                        viewModel.saveDayNote(stored?.id, date, title, bodyField.text, next)
                        viewModel.deletePhoto(uri)
                    },
                    scaleTo = 0.95f,
                ) { Text("Quitar", color = androidx.compose.ui.graphics.Color.Red) }
            },
            dismissButton = { PressableScale(onClick = { confirmRemovePhoto = null }, scaleTo = 0.95f) { Text("Cancelar") } },
        )
    }

}

private fun parseDateKeyToDate(key: String): java.util.Date {
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return format.parse(key) ?: java.util.Date()
}
