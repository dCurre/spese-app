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
                is ChecklistRow.CategoryHeader ->
                    "${if (it.isUncategorized) "Senza" else it.category.name} ${it.checkedItems}/${it.totalItems}"
                is ChecklistRow.Item -> it.item.name
            }
        }

    @Test
    fun spuntatiRestanoNelLoroGruppo() {
        assertEquals(listOf("Senza 1/2", "pane", "sale", "Frigo 1/2", "latte", "uova"), rows())
    }

    @Test
    fun categoriaCollassataNascondeTuttiISuoiArticoli() {
        assertEquals(listOf("Senza 1/2", "pane", "sale", "Frigo 1/2"), rows(collapsed = setOf(9L)))
        assertEquals(listOf("Senza 1/2", "Frigo 1/2", "latte", "uova"), rows(collapsed = setOf(UNCATEGORIZED_ID)))
    }

    @Test
    fun ricercaMostraSoloICorrispondentiAncheSpuntati() {
        assertEquals(listOf("Frigo 1/2", "uova"), rows(query = "uov"))
    }

    @Test
    fun senzaCategorieNessunGruppo() {
        val flat = list.copy(categories = emptyList())
        val names = checklistRows(flat, "", emptySet(), compareBy { it.name }).map { (it as ChecklistRow.Item).item.name }
        assertEquals(listOf("pane", "sale"), names)
    }
}
