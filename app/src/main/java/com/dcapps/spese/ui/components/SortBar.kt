package com.dcapps.spese.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dcapps.spese.R
import com.dcapps.spese.core.prefs.SortCriterion

/** Un criterio di ordinamento: una chiave stabile + l'etichetta mostrata all'utente. */
data class SortOption<K>(val key: K, val label: String)

/**
 * Icona "ordina" per la barra in alto: apre il menu dei criteri (vedi [SortMenuItems]). Il pallino
 * segnala che c'è un ordinamento scelto dall'utente.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <K> SortAction(
    options: List<SortOption<K>>,
    criteria: List<SortCriterion<K>>,
    onToggle: (K) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            BadgedBox(
                badge = {
                    if (criteria.isNotEmpty()) Badge(containerColor = MaterialTheme.colorScheme.primary)
                },
            ) {
                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(R.string.action_sort))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SortMenuItems(options, criteria, onToggle)
        }
    }
}

/**
 * Voci di ordinamento MULTI-CAMPO a cascata: l'utente tocca i criteri nell'ordine di priorità che
 * vuole; ogni voce attiva mostra il numero di priorità (1-based) e la freccia della direzione. Il
 * tap è un ciclo a 3 stati (asc → desc → rimuovi), la cui logica sta in [SortCriterion.toggled].
 * Il menu resta aperto, così si può comporre la cascata.
 */
@Composable
fun <K> SortMenuItems(
    options: List<SortOption<K>>,
    criteria: List<SortCriterion<K>>,
    onToggle: (K) -> Unit,
) {
    options.forEach { option ->
        val index = criteria.indexOfFirst { it.key == option.key }
        DropdownMenuItem(
            text = { Text(option.label) },
            onClick = { onToggle(option.key) },
            leadingIcon = {
                if (index >= 0) {
                    val ascending = criteria[index].ascending
                    Icon(
                        imageVector = if (ascending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                        contentDescription = stringResource(
                            if (ascending) R.string.sort_ascending else R.string.sort_descending,
                        ),
                    )
                } else {
                    Spacer(Modifier.size(24.dp))
                }
            },
            trailingIcon = if (index >= 0) {
                { Text("${index + 1}", color = MaterialTheme.colorScheme.primary) }
            } else null,
        )
    }
}
