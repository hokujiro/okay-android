package com.distractionapps.checkin.ui.notes

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.data.db.entity.DayCommentEntity
import com.distractionapps.checkin.data.db.entity.NoteFolderEntity
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.ModalCard
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Cuánto entra cada nivel de carpeta dentro de la columna. */
private val FOLDER_INDENT = 14.dp

/**
 * Spec (noteFolderTree.ts): las carpetas apuntan a su padre, o a nada en el
 * primer nivel. Un padre que ya no está (borrado en otro dispositivo) deja a
 * sus hijas arriba en vez de en ninguna parte.
 */
class NoteFolderTree(folders: List<NoteFolderEntity>) {
    private val byId = folders.associateBy { it.id }
    val childrenOf: Map<String?, List<NoteFolderEntity>> =
        folders.groupBy { f -> f.parentId?.takeIf { it in byId } }

    /** La carpeta y todo lo que cuelga de ella. */
    fun subtreeIds(id: String): Set<String> {
        val out = linkedSetOf<String>()
        val stack = ArrayDeque(listOf(id))
        while (stack.isNotEmpty()) {
            val next = stack.removeLast()
            if (!out.add(next)) continue
            childrenOf[next].orEmpty().forEach { stack.addLast(it.id) }
        }
        return out
    }
}

/** El título con el que una nota aparece en una lista: el suyo, su primera línea, o su posición. */
internal fun noteListLabel(note: DayCommentEntity, index: Int): String =
    note.title?.trim()?.takeIf { it.isNotEmpty() }
        ?: note.comment.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
        ?: dayNoteDefaultTitle(index + 1)

/**
 * El título de una nota sin título propio: su número dentro del día, en el orden en que se
 * crearon ("Nota del día #01", la siguiente página "#02"…). Se enseña, no se guarda: escribir
 * un título lo sustituye, y borrar una nota no deja huecos en la cuenta.
 */
internal fun dayNoteDefaultTitle(number: Int): String = "Nota del día #%02d".format(number)

/**
 * La columna de notas ordenada por carpetas (la de la web, NoteFoldersPanel):
 * un árbol que se despliega tocando cada carpeta, con sus notas debajo. Lo que
 * se hace con una carpeta (guardar la nota abierta, subcarpeta, renombrar,
 * borrar) va en su menú, con una pulsación larga.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteFoldersList(
    folders: List<NoteFolderEntity>,
    notesByFolder: Map<String, List<DayCommentEntity>>,
    expanded: Set<String>,
    openNoteId: String?,
    onToggle: (NoteFolderEntity) -> Unit,
    onFolderMenu: (NoteFolderEntity) -> Unit,
    onOpenNote: (DayCommentEntity) -> Unit,
    onNoteMenu: (DayCommentEntity, NoteFolderEntity) -> Unit,
) {
    val tree = NoteFolderTree(folders)

    @Composable
    fun Branch(parent: String?, depth: Int) {
        tree.childrenOf[parent].orEmpty().forEach { folder ->
            val open = folder.id in expanded
            val notes = notesByFolder[folder.id].orEmpty()
            val count = tree.subtreeIds(folder.id).flatMap { id -> notesByFolder[id].orEmpty().map { it.id } }.toSet().size
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = FOLDER_INDENT * depth)
                    .background(if (open) CheckinSurfaceElevated else Color.Transparent, RoundedCornerShape(CheckinRadius.sm))
                    .combinedClickable(onClick = { onToggle(folder) }, onLongClick = { onFolderMenu(folder) })
                    .padding(vertical = CheckinSpacing.sm, horizontal = CheckinSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
            ) {
                AppIcon(if (open) "chevron-down" else "folder", size = 14.dp, tint = CheckinTextMuted)
                Text(
                    folder.name,
                    style = CheckinType.caption.copy(fontSize = 13.sp, color = CheckinText, fontWeight = if (open) FontWeight.SemiBold else FontWeight.Medium),
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Text(count.toString(), style = CheckinType.mono.copy(fontSize = 12.sp, color = CheckinTextMuted))
            }
            Spacer(Modifier.height(2.dp))
            if (open) {
                notes.forEachIndexed { i, note ->
                    val active = note.id == openNoteId
                    Text(
                        noteListLabel(note, i),
                        style = CheckinType.caption.copy(fontSize = 13.sp, color = CheckinText, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal),
                        maxLines = 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = FOLDER_INDENT * (depth + 1))
                            .background(if (active) CheckinSurfaceElevated else CheckinSurface, RoundedCornerShape(CheckinRadius.sm))
                            .combinedClickable(onClick = { onOpenNote(note) }, onLongClick = { onNoteMenu(note, folder) })
                            .padding(vertical = CheckinSpacing.sm, horizontal = CheckinSpacing.md),
                    )
                    Spacer(Modifier.height(2.dp))
                }
                if (notes.isEmpty() && tree.childrenOf[folder.id].isNullOrEmpty()) {
                    Text(
                        "Vacía. Mantén pulsada la carpeta para guardar aquí la nota abierta.",
                        style = CheckinType.caption.copy(color = CheckinTextMuted),
                        modifier = Modifier.padding(start = FOLDER_INDENT * (depth + 1) + CheckinSpacing.md, top = 2.dp, bottom = CheckinSpacing.sm),
                    )
                }
                Branch(folder.id, depth + 1)
            }
        }
    }

    Column {
        if (folders.isEmpty()) {
            Text(
                "Aún no hay carpetas. Crea una con el botón de abajo.",
                style = CheckinType.caption.copy(color = CheckinTextMuted),
                modifier = Modifier.padding(horizontal = CheckinSpacing.md),
            )
        }
        Branch(null, 0)
    }
}

/** Una opción de los menús de carpeta y nota: icono y texto, en rojo si borra. */
@Composable
private fun MenuOption(icon: String, label: String, onClick: () -> Unit, destructive: Boolean = false) {
    val color = if (destructive) Color(0xFFE5484D) else CheckinText
    PressableScale(onClick = onClick, scaleTo = 0.97f) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = CheckinSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(icon, size = 18.dp, tint = color)
            Spacer(Modifier.width(CheckinSpacing.md))
            Text(label, style = CheckinType.body.copy(color = color))
        }
    }
}

@Composable
fun NoteFolderMenu(
    folder: NoteFolderEntity,
    openNoteInFolder: Boolean?,
    onToggleOpenNote: () -> Unit,
    onNewNote: () -> Unit,
    onNewSubfolder: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalCard(onDismiss = onDismiss) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = CheckinSpacing.sm)) {
                AppIcon("folder", size = 16.dp, tint = CheckinTextMuted)
                Spacer(Modifier.width(CheckinSpacing.sm))
                Text(folder.name, style = CheckinType.label.copy(fontWeight = FontWeight.Bold), maxLines = 1)
            }
            // Null: no hay nota abierta que guardar.
            if (openNoteInFolder != null) {
                MenuOption(
                    if (openNoteInFolder) "folder-minus" else "folder-plus",
                    if (openNoteInFolder) "Quitar de aquí la nota abierta" else "Guardar aquí la nota abierta",
                    onToggleOpenNote,
                )
            }
            MenuOption("file-plus", "Nueva nota aquí", onNewNote)
            MenuOption("mci:sitemap-outline", "Nueva subcarpeta", onNewSubfolder)
            MenuOption("edit-2", "Renombrar", onRename)
            MenuOption("trash-2", "Eliminar carpeta", onDelete, destructive = true)
        }
    }
}
