package com.dcapps.spese.feature.checklist

import com.dcapps.spese.core.model.ShoppingCategory
import com.dcapps.spese.core.model.ShoppingItem
import com.dcapps.spese.core.model.ShoppingList

/** Id del gruppo sintetico "Senza categoria" (mai usato da una categoria reale). */
internal const val UNCATEGORIZED_ID = Long.MIN_VALUE

/** Riga appiattita dell'albero checklist, per il rendering in una lista lineare. */
sealed interface ChecklistRow {
    data class CategoryHeader(
        val category: ShoppingCategory,
        val depth: Int,
        val collapsed: Boolean = false,
        // Numero di sottoelementi diretti (sottocategorie + articoli diretti): badge conteggio.
        val directCount: Int = 0,
        // Articoli spuntati / articoli totali (ricorsivi) per il badge "2/3" (issue #21).
        val checkedItems: Int = 0,
        val totalItems: Int = 0,
        // true se la categoria ha articoli e sono TUTTI spuntati (ricorsivo): nome barrato.
        val completed: Boolean = false,
        // true se è l'ultimo figlio del suo gruppo: connettore albero "└─" invece di "├─".
        val isLastChild: Boolean = false,
    ) : ChecklistRow {
        /** Gruppo sintetico degli articoli senza categoria: niente rinomina/elimina. */
        val isUncategorized: Boolean get() = category.id == UNCATEGORIZED_ID
    }
    data class Item(
        val item: ShoppingItem,
        val depth: Int,
        val isLastChild: Boolean = false,
    ) : ChecklistRow
}

/**
 * Appiattisce l'albero in righe applicando ricerca e ordinamento:
 *  - gli articoli (spuntati e no) restano nella loro categoria, ordinati con [cmp] (issue #25);
 *  - se la lista ha categorie, gli articoli senza categoria stanno in cima nel gruppo
 *    collassabile "Senza categoria" ([UNCATEGORIZED_ID]); senza categorie restano piatti;
 *  - con una query attiva si mostrano solo gli articoli corrispondenti e le categorie che
 *    (anche nei discendenti) ne contengono almeno uno; il collasso viene ignorato.
 */
internal fun checklistRows(
    list: ShoppingList,
    query: String,
    collapsed: Set<Long>,
    cmp: Comparator<ShoppingItem>,
): List<ChecklistRow> {
    val q = query.trim()
    fun matches(item: ShoppingItem) = q.isEmpty() || item.name.contains(q, ignoreCase = true)
    fun all(cat: ShoppingCategory): List<ShoppingItem> = cat.items + cat.children.flatMap { all(it) }
    fun visible(cat: ShoppingCategory) = all(cat).any { matches(it) } || (q.isEmpty() && cat.id != UNCATEGORIZED_ID)

    val rows = mutableListOf<ChecklistRow>()

    fun append(cat: ShoppingCategory, depth: Int, isLast: Boolean) {
        val items = all(cat)
        val isCollapsed = cat.id in collapsed
        rows += ChecklistRow.CategoryHeader(
            cat, depth, collapsed = isCollapsed,
            directCount = cat.items.size + cat.children.size,
            checkedItems = items.count { it.checked },
            totalItems = items.size,
            completed = items.isNotEmpty() && items.all { it.checked },
            isLastChild = isLast,
        )
        if (isCollapsed && q.isEmpty()) return
        // Prima gli articoli, poi le sottocategorie: l'ultimo in assoluto chiude il connettore.
        val childItems = cat.items.filter { matches(it) }.sortedWith(cmp)
        val childCats = cat.children.sortedBy { it.sortOrder }.filter { visible(it) }
        childItems.forEachIndexed { i, item ->
            val last = childCats.isEmpty() && i == childItems.lastIndex
            rows += ChecklistRow.Item(item, depth + 1, isLastChild = last)
        }
        childCats.forEachIndexed { i, child -> append(child, depth + 1, i == childCats.lastIndex) }
    }

    if (list.categories.isEmpty()) {
        list.items.filter { matches(it) }.sortedWith(cmp).forEach { rows += ChecklistRow.Item(it, 0) }
        return rows
    }
    val uncategorized = ShoppingCategory(id = UNCATEGORIZED_ID, shoppingListId = list.id, items = list.items)
    val topCats = (listOf(uncategorized) + list.categories.sortedBy { it.sortOrder }).filter { visible(it) }
    topCats.forEachIndexed { i, cat -> append(cat, 0, i == topCats.lastIndex) }
    return rows
}
