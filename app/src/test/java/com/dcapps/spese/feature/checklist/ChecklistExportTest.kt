package com.dcapps.spese.feature.checklist

import com.dcapps.spese.core.model.ShoppingCategory
import com.dcapps.spese.core.model.ShoppingItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChecklistExportTest {

    private fun item(name: String, checked: Boolean, order: Int, qty: Int? = null) =
        ShoppingItem(id = order.toLong(), shoppingListId = 1, name = name, checked = checked, sortOrder = order, quantity = qty)

    private val frutta = ShoppingCategory(
        id = 1, shoppingListId = 1, name = "Frutta", sortOrder = 0,
        items = listOf(item("Banane", true, 0), item("Mele", false, 1, qty = 3), item("Pere", true, 2)),
    )
    private val casa = ShoppingCategory(
        id = 2, shoppingListId = 1, name = "Casa", sortOrder = 1,
        items = listOf(item("Detersivo", false, 0)),
    )
    private val bagno = ShoppingCategory(
        id = 3, shoppingListId = 1, name = "Bagno", sortOrder = 2,
        items = listOf(item("Sapone", true, 0)),
    )
    private val cats = listOf(frutta, casa, bagno)

    @Test
    fun `tutto - dentro ogni categoria prima i da spuntare poi gli spuntati`() {
        val text = ChecklistExport.build("Spesa", emptyList(), cats, ExportFilter.ALL)
        assertEquals(
            """
            Spesa
            Frutta:
              ○ Mele x3
              ✓ Banane
              ✓ Pere
            Casa:
              ○ Detersivo
            Bagno:
              ✓ Sapone
            """.trimIndent(),
            text,
        )
    }

    @Test
    fun `solo spuntati - categorie senza spuntati non compaiono`() {
        val text = ChecklistExport.build("Spesa", emptyList(), cats, ExportFilter.CHECKED)
        assertEquals("Spesa\nFrutta:\n  ✓ Banane\n  ✓ Pere\nBagno:\n  ✓ Sapone", text)
    }

    @Test
    fun `solo da spuntare - include articoli senza categoria`() {
        val text = ChecklistExport.build("Spesa", listOf(item("Pane", false, 0), item("Latte", true, 1)), cats, ExportFilter.UNCHECKED)
        assertEquals("Spesa\n○ Pane\nFrutta:\n  ○ Mele x3\nCasa:\n  ○ Detersivo", text)
    }

    @Test
    fun `il testo esportato si reimporta con lo stato di spunta`() {
        val text = ChecklistExport.build("Spesa", emptyList(), listOf(frutta), ExportFilter.ALL)
        val parsed = ChecklistImport.parse(text.lines().drop(1).joinToString("\n"))!!
        val byName = parsed.itemsCreate.associateBy { it.name }
        assertTrue(byName.getValue("Banane").checked)
        assertTrue(!byName.getValue("Mele").checked)
        assertEquals(3, byName.getValue("Mele").quantity)
    }
}
