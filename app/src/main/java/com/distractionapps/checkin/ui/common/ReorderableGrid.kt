package com.distractionapps.checkin.ui.common

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import kotlin.math.roundToInt

data class ReorderableEntry<T>(val id: String, val data: T)

private const val Columns = 2
private val RowHeight = 96.dp

/**
 * Spec UI §1 (ReorderableGrid.tsx): grid de 2 columnas con drag-and-drop.
 *
 * El arrastre se lee en el pase Initial, antes que la tarjeta: si no, la
 * pulsación larga de la tarjeta (la que entra en edición) se quedaba con el
 * gesto y el arrastre nunca empezaba. Un toque sin mover sigue llegando a la
 * tarjeta y a su botón de quitar. Funciona también en la misma pulsación con
 * la que se entra en edición: en cuanto `editing` es true y el dedo se mueve.
 *
 * La tarjeta arrastrada va donde está el dedo (desde su hueco de partida);
 * las demás se recolocan con un muelle.
 */
@Composable
fun <T> ReorderableGrid(
    items: List<ReorderableEntry<T>>,
    editing: Boolean,
    onReorder: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T, isDragging: Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val rowHeightPx = with(density) { RowHeight.toPx() }
    val gapPx = with(density) { CheckinSpacing.sm.toPx() }

    var orderedIds by remember(items.map { it.id }) { mutableStateOf(items.map { it.id }) }
    val dataById = remember(items) { items.associateBy { it.id } }
    var draggingId by remember { mutableStateOf<String?>(null) }
    // Esquina de la tarjeta arrastrada, en coordenadas del grid.
    var dragPosition by remember { mutableStateOf(Offset.Zero) }
    var containerWidthPx by remember { mutableFloatStateOf(1f) }

    val currentEditing by rememberUpdatedState(editing)
    val currentOrder by rememberUpdatedState(orderedIds)
    val currentOnReorder by rememberUpdatedState(onReorder)

    val rows = (orderedIds.size + Columns - 1) / Columns
    val totalHeightDp = with(density) { (rows * rowHeightPx + (rows - 1).coerceAtLeast(0) * gapPx).toDp() }
    val columnWidthPx = containerWidthPx / Columns

    fun slotOf(index: Int) = Offset((index % Columns) * columnWidthPx, (index / Columns) * (rowHeightPx + gapPx))

    fun indexAt(position: Offset): Int {
        val col = ((position.x + columnWidthPx / 2) / columnWidthPx).toInt().coerceIn(0, Columns - 1)
        val row = ((position.y + rowHeightPx / 2) / (rowHeightPx + gapPx)).toInt().coerceIn(0, rows - 1)
        return (row * Columns + col).coerceIn(0, orderedIds.size - 1)
    }

    Box(
        modifier = modifier
            .height(totalHeightDp)
            .onGloballyPositioned { containerWidthPx = it.size.width.toFloat().coerceAtLeast(1f) },
    ) {
        orderedIds.forEachIndexed { index, id ->
            // key: cada tarjeta conserva su composición (y su gesto en marcha) al cambiar de hueco.
            // Sin él, al primer intercambio el gesto de la arrastrada se cancelaba y se quedaba flotando.
            key(id) {
                val isDragging = draggingId == id
                val slot = slotOf(index)
                val settled by animateIntOffsetAsState(
                    targetValue = IntOffset(slot.x.roundToInt(), slot.y.roundToInt()),
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                    label = "gridSlot",
                )

                Box(
                    modifier = Modifier
                        .zIndex(if (isDragging) 1f else 0f)
                        .offset { if (isDragging) IntOffset(dragPosition.x.roundToInt(), dragPosition.y.roundToInt()) else settled }
                        .width(with(density) { (columnWidthPx - gapPx).toDp() })
                        .height(RowHeight)
                        .graphicsLayer {
                            val s = if (isDragging) 1.05f else 1f
                            scaleX = s
                            scaleY = s
                            shadowElevation = if (isDragging) 12f else 0f
                        }
                        .pointerInput(id) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                var moved = Offset.Zero
                                var dragging = false
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        val delta = change.positionChange()
                                        if (!dragging) {
                                            moved += delta
                                            if (currentEditing && moved.getDistance() > touchSlop) {
                                                dragging = true
                                                draggingId = id
                                                dragPosition = slotOf(currentOrder.indexOf(id)) + moved
                                            }
                                        } else {
                                            dragPosition += delta
                                        }
                                        if (dragging) {
                                            // Ni la tarjeta ni el scroll de la pantalla ven este gesto.
                                            change.consume()
                                            val from = currentOrder.indexOf(id)
                                            val to = indexAt(dragPosition)
                                            if (from >= 0 && to != from) {
                                                orderedIds = currentOrder.toMutableList().apply { add(to, removeAt(from)) }
                                            }
                                        }
                                    }
                                } finally {
                                    // También si el gesto se cancela: nunca dejar una tarjeta flotando.
                                    if (dragging) {
                                        draggingId = null
                                        currentOnReorder(currentOrder)
                                    }
                                }
                            }
                        },
                ) {
                    dataById[id]?.let { entry -> content(entry.data, isDragging) }
                }
            }
        }
    }
}
