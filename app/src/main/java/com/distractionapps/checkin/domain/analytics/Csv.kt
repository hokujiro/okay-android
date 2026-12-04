package com.distractionapps.checkin.domain.analytics

/** Una fila del CSV mensual: fecha,hora,categoria,clave,valor,nota. Spec §5. */
data class CsvRow(
    val date: String,
    val time: String = "",
    val category: String,
    val key: String = "",
    val value: String = "",
    val note: String = "",
)

private fun escapeCsvField(field: String): String {
    val needsQuoting = field.contains('"') || field.contains(',') || field.contains('\n')
    if (!needsQuoting) return field
    return "\"" + field.replace("\"", "\"\"") + "\""
}

/** buildMonthCsv: cabecera fija + una fila por respuesta/routine_log/day_comment, ordenadas por fecha. */
fun buildMonthCsv(rows: List<CsvRow>): String {
    val sorted = rows.sortedBy { it.date }
    val builder = StringBuilder("fecha,hora,categoria,clave,valor,nota\n")
    for (row in sorted) {
        builder.append(
            listOf(row.date, row.time, row.category, row.key, row.value, row.note)
                .joinToString(",") { escapeCsvField(it) },
        )
        builder.append("\n")
    }
    return builder.toString()
}

data class MonthNote(val date: String, val comment: String)

/** buildMonthNotesTxt: solo notas no vacías, más recientes primero, bloque "{fecha}\n{comentario}\n". */
fun buildMonthNotesTxt(notes: List<MonthNote>): String {
    return notes
        .filter { it.comment.isNotBlank() }
        .sortedByDescending { it.date }
        .joinToString("\n") { "${it.date}\n${it.comment}\n" }
}
