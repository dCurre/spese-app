package com.dcapps.spese.feature.checklist

import com.dcapps.spese.core.model.ShoppingCategory
import com.dcapps.spese.core.model.ShoppingItem

/** Cosa esportare di una checklist (issue #24). */
enum class ExportFilter { ALL, CHECKED, UNCHECKED }

/**
 * Testo esportabile di una checklist (puro, testabile a unità): nome lista, categorie come
 * intestazioni "Nome:", articoli come "○ nome" (da spuntare) / "✓ nome" (spuntato), quantità " x3".
 * Sono gli stessi marcatori che [ChecklistImport] riconosce. Con [ExportFilter.ALL] dentro ogni
 * categoria vengono prima i da spuntare, poi gli spuntati; con un filtro le categorie senza
 * articoli corrispondenti (nemmeno nelle sottocategorie) non compaiono.
 */
object ChecklistExport {

    fun build(
        listName: String,
        items: List<ShoppingItem>,
        categories: List<ShoppingCategory>,
        filter: ExportFilter,
    ): String {
        val sb = StringBuilder()
        sb.appendLine(listName)
        appendItems(sb, items, filter, 0)
        walk(sb, categories, filter, 0)
        return sb.toString().trimEnd()
    }

    private fun matches(i: ShoppingItem, filter: ExportFilter) = when (filter) {
        ExportFilter.ALL -> true
        ExportFilter.CHECKED -> i.checked
        ExportFilter.UNCHECKED -> !i.checked
    }

    private fun hasMatch(c: ShoppingCategory, filter: ExportFilter): Boolean =
        c.items.any { matches(it, filter) } || c.children.any { hasMatch(it, filter) }

    private fun appendItems(sb: StringBuilder, items: List<ShoppingItem>, filter: ExportFilter, depth: Int) {
        items.filter { matches(it, filter) }
            .sortedWith(compareBy<ShoppingItem>({ it.checked }, { it.sortOrder }))
            .forEach { i ->
                val qty = if ((i.quantity ?: 1) > 1) " x${i.quantity}" else ""
                sb.appendLine("${"  ".repeat(depth)}${if (i.checked) "✓" else "○"} ${i.name}$qty")
            }
    }

    private fun walk(sb: StringBuilder, cats: List<ShoppingCategory>, filter: ExportFilter, depth: Int) {
        cats.sortedBy { it.sortOrder }.forEach { c ->
            if (filter != ExportFilter.ALL && !hasMatch(c, filter)) return@forEach
            sb.appendLine("${"  ".repeat(depth)}${c.name}:")
            appendItems(sb, c.items, filter, depth + 1)
            walk(sb, c.children, filter, depth + 1)
        }
    }
}
