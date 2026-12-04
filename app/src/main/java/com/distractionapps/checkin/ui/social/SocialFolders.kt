package com.distractionapps.checkin.ui.social

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.distractionapps.checkin.data.db.entity.SocialContactEntity
import com.distractionapps.checkin.ui.common.AppButton
import com.distractionapps.checkin.ui.common.AppIcon
import com.distractionapps.checkin.ui.common.ButtonVariant
import com.distractionapps.checkin.ui.common.CheckinTextField
import com.distractionapps.checkin.ui.common.Chip
import com.distractionapps.checkin.ui.common.ModalCard
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.theme.CheckinDanger
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/** Las carpetas que existen (las que lleva alguien), por orden alfabético. */
internal fun socialFolders(contacts: List<SocialContactEntity>): List<String> =
    contacts.mapNotNull { it.folder?.trim()?.ifEmpty { null } }.distinct().sortedBy { it.lowercase() }

/**
 * Spec (web/social.tsx, SocialFolderList): la gente agrupada en sus carpetas,
 * por orden alfabético, y la que no tiene ninguna al final en "Sin carpeta".
 * Tocar una carpeta la pliega; mantenerla pulsada abre su menú. Tocar a
 * alguien elige su carpeta; mantenerlo pulsado abre su ficha.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SocialFolderList(
    contacts: List<SocialContactEntity>,
    collapsed: Set<String>,
    onToggle: (String) -> Unit,
    onFolderMenu: (String) -> Unit,
    onPickFolder: (SocialContactEntity) -> Unit,
    onOpenContact: (String) -> Unit,
) {
    val folders = socialFolders(contacts)
    val unfiled = contacts.filter { it.folder?.trim().isNullOrEmpty() }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (folders.isEmpty()) {
            Text(
                "Aún no hay carpetas. Crea una con el botón de abajo, o toca a alguien para meterlo en una.",
                style = CheckinType.caption.copy(color = CheckinTextMuted),
                modifier = Modifier.padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.sm),
            )
        }
        val groups = folders.map { f -> f to contacts.filter { it.folder?.trim() == f } } +
            if (unfiled.isNotEmpty() && folders.isNotEmpty()) listOf(UNFILED to unfiled) else emptyList()
        groups.forEach { (folder, people) ->
            val open = folder !in collapsed
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (open) CheckinSurfaceElevated else Color.Transparent, RoundedCornerShape(CheckinRadius.sm))
                    .combinedClickable(
                        onClick = { onToggle(folder) },
                        onLongClick = if (folder != UNFILED) ({ onFolderMenu(folder) }) else null,
                    )
                    .padding(vertical = CheckinSpacing.sm, horizontal = CheckinSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
            ) {
                AppIcon(if (open) "chevron-down" else "folder", size = 14.dp, tint = CheckinTextMuted)
                Text(
                    folder,
                    style = CheckinType.caption.copy(fontSize = 13.sp, color = CheckinText, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Text(people.size.toString(), style = CheckinType.mono.copy(fontSize = 12.sp, color = CheckinTextMuted))
            }
            if (open) people.forEach { person -> PersonRow(person, { onPickFolder(person) }, { onOpenContact(person.id) }) }
        }
        // Sin ninguna carpeta todavía: la lista plana, sin un "Sin carpeta" que no diría nada.
        if (folders.isEmpty()) unfiled.forEach { person -> PersonRow(person, { onPickFolder(person) }, { onOpenContact(person.id) }) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PersonRow(person: SocialContactEntity, onClick: () -> Unit, onLongClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = CheckinSpacing.xl, end = CheckinSpacing.md, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
    ) {
        ContactAvatar(person.symbol, size = 26.dp)
        Text(person.name, style = CheckinType.body.copy(fontSize = 14.sp, color = CheckinText), maxLines = 1, modifier = Modifier.weight(1f))
    }
}

/** A qué carpeta va una persona: las que hay, ninguna, o una nueva escrita aquí. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PickFolderModal(
    person: SocialContactEntity,
    folders: List<String>,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    val current = person.folder?.trim()?.ifEmpty { null }
    ModalCard(onDismiss = onDismiss) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = CheckinSpacing.md)) {
                ContactAvatar(person.symbol, size = 28.dp)
                Spacer(Modifier.width(CheckinSpacing.sm))
                Text(person.name, style = CheckinType.label.copy(fontWeight = FontWeight.Bold), maxLines = 1)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), verticalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                folders.forEach { f -> Chip(label = f, selected = current == f, icon = "folder", onClick = { onPick(f) }) }
                Chip(label = UNFILED, selected = current == null, onClick = { onPick(null) })
            }
            Text("Nueva carpeta", style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm))
            CheckinTextField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = "Ej. Familia",
                onSubmit = { if (newName.isNotBlank()) onPick(newName.trim()) },
                modifier = Modifier.fillMaxWidth(),
            )
            if (newName.isNotBlank()) {
                AppButton(label = "Mover a “${newName.trim()}”", onClick = { onPick(newName.trim()) }, modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.md))
            }
        }
    }
}

/**
 * Spec (web/social.tsx, FolderForm): nombrar una carpeta y elegir quién va en
 * ella, de una vez. Con `editing`, la carpeta ya existe: cambiar el nombre la
 * renombra y quien se desmarca sale de ella.
 */
@Composable
internal fun SocialFolderForm(
    contacts: List<SocialContactEntity>,
    editing: String?,
    onCancel: () -> Unit,
    onSubmit: (name: String, members: Set<String>) -> Unit,
) {
    var name by remember { mutableStateOf(editing ?: "") }
    var members by remember { mutableStateOf(contacts.filter { editing != null && it.folder?.trim() == editing }.map { it.id }.toSet()) }
    val canSave = name.isNotBlank() && (members.isNotEmpty() || editing != null)
    ModalCard(onDismiss = onCancel, topFraction = 0.12f, maxHeightFraction = 0.78f) {
        Column {
            Text(if (editing != null) "Editar carpeta" else "Nueva carpeta", style = CheckinType.heading, modifier = Modifier.padding(bottom = CheckinSpacing.lg))
            CheckinTextField(value = name, onValueChange = { name = it }, placeholder = "Ej. Familia", modifier = Modifier.fillMaxWidth())
            Text("Quién va en ella", style = CheckinType.label.copy(color = CheckinTextMuted), modifier = Modifier.padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm))
            LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                items(contacts, key = { it.id }) { person ->
                    val selected = person.id in members
                    PressableScale(onClick = { members = if (selected) members - person.id else members + person.id }, scaleTo = 0.98f) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .then(
                                        if (selected) Modifier.background(CheckinInvert, RoundedCornerShape(6.dp))
                                        else Modifier.border(BorderStroke(1.5.dp, CheckinTextMuted), RoundedCornerShape(6.dp)),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) { if (selected) AppIcon("check", size = 13.dp, tint = CheckinInvertText) }
                            ContactAvatar(person.symbol, size = 26.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(person.name, style = CheckinType.body.copy(fontSize = 14.sp), maxLines = 1)
                                val other = person.folder?.trim()?.ifEmpty { null }?.takeIf { it != editing }
                                if (other != null) Text(other, style = CheckinType.caption.copy(color = CheckinTextMuted))
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm), modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg)) {
                AppButton(label = "Cancelar", onClick = onCancel, variant = ButtonVariant.SECONDARY, modifier = Modifier.weight(1f))
                AppButton(
                    label = if (editing != null) "Guardar" else "Crear",
                    enabled = canSave,
                    onClick = { if (canSave) onSubmit(name.trim(), members) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Menú de una carpeta (pulsación larga): editarla o deshacerla. */
@Composable
internal fun SocialFolderMenu(folder: String, onEdit: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    ModalCard(onDismiss = onDismiss) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = CheckinSpacing.sm)) {
                AppIcon("folder", size = 16.dp, tint = CheckinTextMuted)
                Spacer(Modifier.width(CheckinSpacing.sm))
                Text(folder, style = CheckinType.label.copy(fontWeight = FontWeight.Bold), maxLines = 1)
            }
            FolderMenuOption("edit-2", "Editar carpeta", CheckinText, onEdit)
            FolderMenuOption("trash-2", "Eliminar carpeta", CheckinDanger, onDelete)
            Text(
                "Eliminarla no borra a nadie: quien estaba dentro pasa a Sin carpeta.",
                style = CheckinType.caption.copy(color = CheckinTextMuted),
                modifier = Modifier.padding(top = CheckinSpacing.xs),
            )
        }
    }
}

@Composable
private fun FolderMenuOption(icon: String, label: String, color: Color, onClick: () -> Unit) {
    PressableScale(onClick = onClick, scaleTo = 0.97f) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = CheckinSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(icon, size = 18.dp, tint = color)
            Spacer(Modifier.width(CheckinSpacing.md))
            Text(label, style = CheckinType.body.copy(color = color))
        }
    }
}

internal const val UNFILED = "Sin carpeta"
