package com.dcapps.spese.feature.checklist

import com.dcapps.spese.core.model.ShoppingCategory
import com.dcapps.spese.core.model.ShoppingItem
import com.dcapps.spese.core.model.ShoppingList
import org.junit.Assert.assertEquals
import org.junit.Test

class ChecklistRowsTest {

    private fun item(id: Long, name: String, checked: Boolean = false) =
        ShoppingItem(id = id, shoppingListId = 1, name = name, checked = checked)

    private val list = ShoppingList(
        id = 1,
        ownerId = 1,
        items = listOf(item(1, "pane", checked = true), item(2, "sale")),
        categories = listOf(
            ShoppingCategory(
                id = 9, shoppingListId = 1, name = "Frigo",
                items = listOf(item(3, "latte"), item(4, "uova", checked = true)),
            ),
        ),
    )

    private fun rows(query: String = "", collapsed: Set<Long> = emptySet()) =
        checklistRows(list, query, collapsed, compareBy { it.name }).map {
            when (it) {
                is ChecklistRow.CategoryHeader -> "${it.category.name} ${it.checkedItems}/${it.totalItems}"
                is ChecklistRow.Item -> it.item.name
                is ChecklistRow.CartHeader -> "carrello ${it.count}"
            }
        }

    @Test
    fun spuntatiRaccoltiInFondo() {
        assertEquals(listOf("sale", "Frigo 1/2", "latte", "carrello 2", "pane", "uova"), rows())
    }

    @Test
    fun categoriaCollassataNonNascondeIlCarrello() {
        assertEquals(listOf("sale", "Frigo 1/2", "carrello 2", "pane", "uova"), rows(collapsed = setOf(9L)))
    }

    @Test
    fun ricercaSoloNelCarrelloNonMostraCategorieVuote() {
        assertEquals(listOf("carrello 1", "uova"), rows(query = "uov"))
    }
}
