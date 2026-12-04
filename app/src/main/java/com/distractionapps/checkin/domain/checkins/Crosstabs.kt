package com.distractionapps.checkin.domain.checkins

/**
 * Cruces entre preguntas de check-in. IMPORTANTE (spec §4, decisión ya
 * tomada con el usuario): estos `questionKey` y valores NO son genéricos
 * del dominio, son los que este usuario concreto configuró en su app
 * original (`analytics/crosstabs.ts`). Se portan tal cual, documentados
 * como específicos — si algún día se quiere una pantalla de cruces
 * genérica sobre cualquier pregunta, esto habría que reescribirlo.
 */
object CrosstabQuestionKeys {
    const val VYVANSE = "vyvanse"
    const val PRODUCTIVIDAD = "productividad"
    const val REGLA = "regla"
    const val ANSIEDAD = "ansiedad"
    const val SOCIAL = "social"
}

private val productiveHigh = setOf("Bastante", "Mucho")
private val anxiousHigh = setOf("Media", "Alta")

/** Una fila de respuestas de un mismo día, una por questionKey (última del día si hay varias). */
data class DayAnswers(val dateKey: String, val byQuestionKey: Map<String, String>)

data class CrosstabResult(val label: String, val productivePercent: Double?, val sampleSize: Int)

object Crosstabs {
    /** % productiva ("Bastante"/"Mucho") con vyvanse en "Pleno". */
    fun productiveWithVyvansePleno(days: List<DayAnswers>): CrosstabResult {
        val matching = days.filter { it.byQuestionKey[CrosstabQuestionKeys.VYVANSE] == "Pleno" }
        return crosstabAgainstProductivity(matching, "Vyvanse: Pleno")
    }

    /** % productiva estando ansiosa (media o alta) vs. con regla seguida ("regla" != "No"). */
    fun productiveWhileAnxious(days: List<DayAnswers>): CrosstabResult {
        val matching = days.filter { it.byQuestionKey[CrosstabQuestionKeys.ANSIEDAD] in anxiousHigh }
        return crosstabAgainstProductivity(matching, "Ansiedad media/alta")
    }

    fun productiveWithRuleFollowed(days: List<DayAnswers>): CrosstabResult {
        val matching = days.filter {
            val value = it.byQuestionKey[CrosstabQuestionKeys.REGLA]
            value != null && value != "No"
        }
        return crosstabAgainstProductivity(matching, "Regla seguida")
    }

    /** % productiva estando sola vs. con gente (questionKey 'social'). */
    fun productiveAloneVsAccompanied(days: List<DayAnswers>): Pair<CrosstabResult, CrosstabResult> {
        val alone = days.filter { it.byQuestionKey[CrosstabQuestionKeys.SOCIAL] == "Sola" }
        val accompanied = days.filter { it.byQuestionKey[CrosstabQuestionKeys.SOCIAL] == "Con gente" }
        return crosstabAgainstProductivity(alone, "Sola") to crosstabAgainstProductivity(accompanied, "Con gente")
    }

    private fun crosstabAgainstProductivity(days: List<DayAnswers>, label: String): CrosstabResult {
        if (days.isEmpty()) return CrosstabResult(label, null, 0)
        val productive = days.count { it.byQuestionKey[CrosstabQuestionKeys.PRODUCTIVIDAD] in productiveHigh }
        return CrosstabResult(label, productive.toDouble() / days.size * 100.0, days.size)
    }
}
