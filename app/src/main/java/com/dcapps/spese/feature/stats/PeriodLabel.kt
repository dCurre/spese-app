package com.dcapps.spese.feature.stats

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Etichetta leggibile di un periodo del backend: "2026-09" -> "set", "2026-W51" -> "S51",
 * "2026-09-12" -> "12/09". Ciò che non si riconosce resta com'è.
 */
internal fun periodLabel(period: String, weekPrefix: String, locale: Locale): String = runCatching {
    when {
        "-W" in period -> weekPrefix + period.substringAfter("-W")
        period.length == 10 -> LocalDate.parse(period).format(DateTimeFormatter.ofPattern("dd/MM", locale))
        period.length == 7 -> YearMonth.parse(period).format(DateTimeFormatter.ofPattern("MMM", locale))
        else -> period
    }
}.getOrDefault(period)
