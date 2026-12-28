package com.dcapps.spese.feature.update

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Test

class ChangelogTextTest {

    @Test
    fun grassettoSenzaAsterischi() {
        val s = changelogLine("Nelle liste **Spese** e **Saldi** separate")
        assertEquals("Nelle liste Spese e Saldi separate", s.text)
        val bold = s.spanStyles.filter { it.item.fontWeight == FontWeight.Bold }
            .map { s.text.substring(it.start, it.end) }
        assertEquals(listOf("Spese", "Saldi"), bold)
    }

    @Test
    fun asteriscoSpaiatoRestaTesto() {
        assertEquals("prezzo 2*3 **ok", changelogLine("prezzo 2*3 **ok").text)
    }
}
