package com.dcapps.spese.feature.checklist

import com.dcapps.spese.core.model.ShoppingCategory
import com.dcapps.spese.core.model.ShoppingItem
import com.dcapps.spese.core.model.ShoppingList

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
    ) : ChecklistRow
    data class Item(
        val item: ShoppingItem,
        val depth: Int,
        val isLastChild: Boolean = false,
    ) : ChecklistRow

    /** Testata del gruppo in fondo con gli articoli spuntati. */
    data class CartHeader(val count: Int) : ChecklistRow
}

/**
 * Appiattisce l'albero in righe applicando ricerca e ordinamento:
 *  - gli articoli da prendere restano nell'albero, ordinati dentro ciascuna categoria;
 *  - quelli spuntati finiscono tutti in fondo, sotto [ChecklistRow.CartHeader];
 *  - con una query attiva si mostrano solo gli articoli corrispondenti, e nell'albero solo le
 *    categorie che (anche nei discendenti) ne hanno da prendere.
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
    fun visible(cat: ShoppingCategory) = q.isEmpty() || all(cat).any { !it.checked && matches(it) }
    fun open(items: List<ShoppingItem>) = items.filter { !it.checked && matches(it) }.sortedWith(cmp)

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
        // In ricerca ignoriamo il collasso (si vogliono vedere i risultati).
        if (isCollapsed && q.isEmpty()) return
        // Prima gli articoli, poi le sottocategorie: l'ultimo in assoluto chiude il connettore.
        val childItems = open(cat.items)
        val childCats = cat.children.sortedBy { it.sortOrder }.filter { visible(it) }
        childItems.forEachIndexed { i, item ->
            val last = childCats.isEmpty() && i == childItems.lastIndex
            rows += ChecklistRow.Item(item, depth + 1, isLastChild = last)
        }
        childCats.forEachIndexed { i, child -> append(child, depth + 1, i == childCats.lastIndex) }
    }

    // Articoli senza categoria in cima, poi le categorie.
    open(list.items).forEach { rows += ChecklistRow.Item(it, 0) }
    val topCats = list.categories.sortedBy { it.sortOrder }.filter { visible(it) }
    topCats.forEachIndexed { i, cat -> append(cat, 0, i == topCats.lastIndex) }

    val cart = (list.items + list.categories.flatMap { all(it) })
        .filter { it.checked && matches(it) }
        .sortedWith(cmp)
    if (cart.isNotEmpty()) {
        rows += ChecklistRow.CartHeader(cart.size)
        cart.forEach { rows += ChecklistRow.Item(it, 0) }
    }
    return rows
}
