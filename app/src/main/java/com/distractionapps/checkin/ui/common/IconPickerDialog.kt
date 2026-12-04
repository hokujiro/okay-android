package com.distractionapps.checkin.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.unit.dp
import com.distractionapps.checkin.ui.theme.CheckinBorder
import com.distractionapps.checkin.ui.theme.CheckinInvert
import com.distractionapps.checkin.ui.theme.CheckinInvertText
import com.distractionapps.checkin.ui.theme.CheckinRadius
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinSurface
import com.distractionapps.checkin.ui.theme.CheckinSurfaceElevated
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType

/**
 * Spec (SymbolPicker.tsx/SymbolField.tsx): elegir un icono en un diálogo
 * aparte en vez de abrir una pared de símbolos dentro del propio
 * formulario, con pestañas por categoría + búsqueda — igual que el
 * original, aunque con otro juego de categorías (ver ICON_CATEGORIES en
 * AppIcon.kt). Diálogo centrado (AlertDialog), no una hoja que sube desde
 * abajo, para que combine con el resto de diálogos de la app.
 */
@Composable
fun IconPickerDialog(selected: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var categoryId by remember {
        mutableStateOf(ICON_CATEGORIES.find { selected in it.icons }?.id ?: ICON_CATEGORIES.first().id)
    }
    val searching = query.isNotBlank()
    val shown = remember(query, categoryId) {
        if (searching) {
            searchSymbols(query)
        } else {
            ICON_CATEGORIES.find { it.id == categoryId }?.icons ?: emptyList()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Elige un icono") },
        text = {
            Column {
                // Una sola pastilla con lupa, en vez del campo con borde dentro de otra caja.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.pill))
                        .padding(horizontal = CheckinSpacing.md, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
                ) {
                    AppIcon("search", size = 16.dp, tint = CheckinTextMuted)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = CheckinType.body.copy(color = CheckinText, fontSize = 15.sp),
                        cursorBrush = SolidColor(CheckinText),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (query.isEmpty()) Text("Buscar: perro, café, coche…", style = CheckinType.body.copy(color = CheckinTextMuted, fontSize = 15.sp))
                            inner()
                        },
                    )
                    if (query.isNotEmpty()) {
                        Box(modifier = Modifier.clickable { query = "" }) { AppIcon("x", size = 14.dp, tint = CheckinTextMuted) }
                    }
                }

                if (!searching) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs),
                    ) {
                        items(ICON_CATEGORIES, key = { it.id }) { category ->
                            val selectedTab = category.id == categoryId
                            Box(
                                modifier = Modifier
                                    .background(if (selectedTab) CheckinInvert else CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.pill))
                                    .clickable { categoryId = category.id }
                                    .padding(horizontal = CheckinSpacing.md, vertical = 6.dp),
                            ) {
                                Text(
                                    category.label,
                                    style = CheckinType.caption.copy(color = if (selectedTab) CheckinInvertText else CheckinTextMuted),
                                )
                            }
                        }
                    }
                }

                if (shown.isEmpty()) {
                    Text(
                        "Ningún icono para «${query.trim()}».",
                        style = CheckinType.caption.copy(color = CheckinTextMuted),
                        modifier = Modifier.padding(vertical = CheckinSpacing.lg),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(40.dp),
                        modifier = Modifier.fillMaxWidth().height(260.dp).padding(top = CheckinSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(CheckinSpacing.xs),
                    ) {
                        items(shown, key = { it }) { name ->
                            val isSelected = name == selected
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(if (isSelected) CheckinInvert else CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.sm))
                                    .clickable { onPick(name); onDismiss() },
                                contentAlignment = Alignment.Center,
                            ) {
                                AppIcon(name, size = 16.dp, tint = if (isSelected) CheckinInvertText else CheckinTextMuted)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}

/** Spec (SymbolField.tsx): fila "icono elegido + toca para cambiarlo/quitarlo" que abre el picker. */
@Composable
fun SymbolField(value: String, onChange: (String) -> Unit, label: String = "Icono", fallback: String = "folder") {
    var open by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CheckinSurface, RoundedCornerShape(CheckinRadius.md))
            .border(1.dp, CheckinBorder, RoundedCornerShape(CheckinRadius.md))
            .clickable { open = true }
            .padding(horizontal = CheckinSpacing.md, vertical = CheckinSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.md),
    ) {
        Box(
            modifier = Modifier.size(36.dp).background(CheckinSurfaceElevated, RoundedCornerShape(CheckinRadius.sm)),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(value.ifBlank { fallback }, size = 18.dp, tint = if (value.isNotBlank()) CheckinText else CheckinTextMuted)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = CheckinType.label.copy(color = CheckinText))
            Text(
                if (value.isNotBlank()) "Toca para cambiarlo" else "Opcional · toca para elegir",
                style = CheckinType.caption.copy(color = CheckinTextMuted),
            )
        }
        if (value.isNotBlank()) {
            Box(modifier = Modifier.clickable { onChange("") }) {
                Text("Quitar", style = CheckinType.caption.copy(color = CheckinTextMuted))
            }
        }
    }

    if (open) {
        IconPickerDialog(selected = value, onDismiss = { open = false }, onPick = onChange)
    }
}

private fun normalize(text: String): String =
    java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

/** Como searchSymbols de la web: por nombre (sin "mci:") y por palabras en español, sin acentos. */
private fun searchSymbols(query: String, limit: Int = 48): List<String> {
    val q = normalize(query.trim())
    if (q.isEmpty()) return emptyList()
    return SYMBOL_CATEGORIES.flatMap { it.icons }.distinct().filter { symbol ->
        symbol.removePrefix("mci:").contains(q) || normalize(SYMBOL_KEYWORDS[symbol].orEmpty()).contains(q)
    }.take(limit)
}
