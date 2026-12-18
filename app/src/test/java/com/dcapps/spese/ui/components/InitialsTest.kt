package com.dcapps.spese.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class InitialsTest {
    @Test
    fun primeDueParoleSenzaSimboli() {
        assertEquals("CA", initials("casa al mare"))
        assertEquals("V", initials("  Vacanze "))
        assertEquals("S2", initials("Spesa (2026)"))
        assertEquals("", initials("—"))
    }
}
