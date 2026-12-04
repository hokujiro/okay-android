package com.distractionapps.checkin.ui.navigation

/**
 * Spec UI §0: no existen pantallas de "lista"/"nueva" dedicadas para
 * rutinas ni reglas en el original — una única pantalla pager por
 * dominio, con un id inicial opcional (se navega directo a un tile de
 * Hoy, o sin id para caer en la primera/fijada).
 */
object Routes {
    const val HOME = "home"

    const val RUTINAS = "rutinas?routineId={routineId}"
    fun rutinas(routineId: String? = null) = if (routineId != null) "rutinas?routineId=$routineId" else "rutinas"

    const val REGLAS = "reglas?sheetId={sheetId}"
    fun reglas(sheetId: String? = null) = if (sheetId != null) "reglas?sheetId=$sheetId" else "reglas"

    const val CHECKIN_QUICK = "checkin"

    const val ANALISIS = "analisis"

    const val NOTA_HOY = "nota-hoy"

    const val PROYECTO = "proyecto?projectId={projectId}"
    fun proyecto(projectId: String? = null) = if (projectId != null) "proyecto?projectId=$projectId" else "proyecto"

    const val CALENDARIO = "calendario"

    const val SOCIAL = "social"
    const val SOCIAL_CONTACTO = "social-contacto/{id}"
    fun socialContacto(id: String) = "social-contacto/$id"

    const val TEMPORIZADORES = "temporizadores?tab={tab}"
    fun temporizadores(tab: String? = null) = if (tab != null) "temporizadores?tab=$tab" else "temporizadores"

    const val NUEVA_ALARMA = "nueva-alarma?id={id}&routineId={routineId}"
    fun nuevaAlarma(id: String? = null, routineId: String? = null): String {
        val params = buildList {
            if (id != null) add("id=$id")
            if (routineId != null) add("routineId=$routineId")
        }
        return if (params.isEmpty()) "nueva-alarma" else "nueva-alarma?${params.joinToString("&")}"
    }
}
