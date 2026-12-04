package com.distractionapps.checkin.domain.checkins

/**
 * Spec §1 (checkins/presets.ts): tras un sync puede haber dos filas con el
 * mismo `value` para la misma questionKey. Sobrevive la que tiene color
 * no-null; si ambas o ninguna tienen color, sobrevive la primera por orden
 * de aparición.
 */
fun <T> dedupePresetsByValue(presets: List<T>, valueOf: (T) -> String, colorOf: (T) -> String?): List<T> {
    val byValue = LinkedHashMap<String, T>()
    for (preset in presets) {
        val key = valueOf(preset)
        val kept = byValue[key]
        if (kept == null) {
            byValue[key] = preset
        } else if (colorOf(kept) == null && colorOf(preset) != null) {
            byValue[key] = preset
        }
    }
    return byValue.values.toList()
}
