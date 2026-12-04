package com.distractionapps.checkin.domain.routines

enum class RoutineLogStatus { COMPLETE, PARTIAL }

/**
 * Spec §2 (recomputeLogStatus): dado el set de ids de tareas vivas de la
 * rutina y el set de ids de tareas marcadas (ya filtrado a task_logs vivos
 * que referencian una tarea viva), decide el nuevo status del log del día.
 * null significa "borrar el log (y sus task_logs)": checkedCount == 0.
 */
fun recomputeLogStatus(liveTaskIds: Set<String>, checkedTaskIds: Set<String>): RoutineLogStatus? {
    val checkedCount = checkedTaskIds.count { liveTaskIds.contains(it) }
    val total = liveTaskIds.size
    if (checkedCount == 0) return null
    return if (checkedCount >= total && total > 0) RoutineLogStatus.COMPLETE else RoutineLogStatus.PARTIAL
}
