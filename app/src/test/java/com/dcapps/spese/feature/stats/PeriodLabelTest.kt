package com.dcapps.spese.feature.stats

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class PeriodLabelTest {
    private fun label(period: String) = periodLabel(period, "S", Locale.ENGLISH)

    @Test
    fun formatiDelBackend() {
        assertEquals("Sep", label("2026-09"))
        assertEquals("S51", label("2026-W51"))
        assertEquals("12/09", label("2026-09-12"))
        assertEquals("2026", label("2026"))
        assertEquals("boh-xx", label("boh-xx"))
    }
}
