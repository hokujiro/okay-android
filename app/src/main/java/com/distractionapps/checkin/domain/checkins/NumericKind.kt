package com.distractionapps.checkin.domain.checkins

import com.distractionapps.checkin.data.db.entity.CheckinQuestionEntity

/**
 * Qué se apunta en una pregunta numérica: un número, una hora ("07:30") o un
 * día ("2026-11-26"). Supabase solo admite scale_type scale/labels/numeric, así
 * que el formato viaja en scale_min_label, que las numéricas no usan: la web
 * las sigue viendo como numéricas y no hace falta migración.
 */
enum class NumericKind(val stored: String?, val label: String) {
    NUMBER(null, "Número"),
    TIME("time", "Hora"),
    DATE("date", "Día"),
    ;

    companion object {
        fun of(question: CheckinQuestionEntity): NumericKind =
            if (question.scaleType != "numeric") NUMBER else fromStored(question.scaleMinLabel)

        fun fromStored(stored: String?): NumericKind = entries.firstOrNull { it.stored != null && it.stored == stored } ?: NUMBER
    }
}
