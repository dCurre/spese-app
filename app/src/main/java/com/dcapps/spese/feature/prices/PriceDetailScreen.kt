package com.dcapps.spese.feature.prices

import androidx.compose.material3.Scaffold
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import java.text.DecimalFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import com.dcapps.spese.ui.components.EmptyState
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.res.pluralStringResource
import com.dcapps.spese.ui.components.RowCard
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dcapps.spese.R
import com.dcapps.spese.core.model.Purchase
import com.dcapps.spese.ui.components.ConfirmDialog
import com.dcapps.spese.ui.components.ErrorSnackbarEffect
import com.dcapps.spese.ui.components.OverflowMenu
import com.dcapps.spese.ui.components.SelectableRow
import com.dcapps.spese.ui.components.SelectionTopBar
import com.dcapps.spese.ui.components.SpeseFilterChip
import com.dcapps.spese.ui.components.SpeseTopAppBar
import com.dcapps.spese.ui.components.PendingSyncBadge
import com.dcapps.spese.ui.components.SwipeToDeleteRow
import com.dcapps.spese.ui.theme.SpeseTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PriceDetailScreen(
    onBack: () -> Unit,
    viewModel: PriceDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sel by viewModel.selection.state.collectAsStateWithLifecycle()
    // Simbolo unità mostrato OVUNQUE: l'unità di default corrente del prodotto (così cambiandola si
    // aggiornano grafico, statistiche e tutte le righe acquisto). Fallback: simbolo storico, poi "u".
    val productUnit = state.product?.defaultUnitSymbol
        ?: state.purchases.firstNotNullOfOrNull { it.unitSymbol }
        ?: "u"
    var showAddPurchase by remember { mutableStateOf(false) }
    var editingPurchase by remember { mutableStateOf<Purchase?>(null) }
    var purchaseToDelete by remember { mutableStateOf<Purchase?>(null) }
    var showEditProduct by remember { mutableStateOf(false) }
    var showDeleteProduct by remember { mutableStateOf(false) }
    var showDeleteSelected by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        state.message, snackbarHostState, viewModel::clearMessage,
    )

    // Torna indietro quando il prodotto viene eliminato.
    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    // In modalità selezione, il tasto Indietro annulla la selezione invece di uscire.
    BackHandler(enabled = sel.selectionMode) { viewModel.selection.clear() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (!state.isLoading && state.error == null && !sel.selectionMode) {
                FloatingActionButton(onClick = { showAddPurchase = true }) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.purchase_new_title))
                }
            }
        },
        topBar = {
            if (sel.selectionMode) {
                SelectionTopBar(
                    count = sel.selectedIds.size,
                    onCancel = { viewModel.selection.clear() },
                    onDelete = { showDeleteSelected = true },
                )
            } else {
                SpeseTopAppBar(
                    title = state.product?.name ?: state.placeholderName
                        ?: stringResource(R.string.product_detail_fallback),
                    onTitleEdit = { showEditProduct = true },
                    titleEditLabel = stringResource(R.string.product_edit_title),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    },
                    actions = {
                        OverflowMenu { dismiss ->
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.product_delete_title)) },
                                onClick = { dismiss(); showDeleteProduct = true },
                            )
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.error != null -> Text(state.error!!, Modifier.align(Alignment.Center).padding(32.dp))
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    // Il bottom extra serve a non far coprire l'ultima riga dal FAB.
                    contentPadding = PaddingValues(
                        start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Statistiche prodotto (calcolate dagli acquisti: prezzo unitario).
                    item {
                        BestPriceCard(state.purchases, productUnit)
                    }

                    // Andamento: solo da 3 acquisti e con almeno due periodi da confrontare.
                    if (state.purchases.size >= 3 && state.availableGranularities.isNotEmpty()) {
                        item {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(16.dp),
                            ) {
                                Text(stringResource(R.string.product_price_trend), style = MaterialTheme.typography.titleMedium)
                                Row(
                                    Modifier.padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Granularity.entries.filter { it in state.availableGranularities }.forEach { g ->
                                        SpeseFilterChip(
                                            selected = state.granularity == g,
                                            onClick = { viewModel.setGranularity(g) },
                                            label = stringResource(granularityLabelRes(g)),
                                        )
                                    }
                                    if (state.historyLoading) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    }
                                }
                                LineChart(
                                    points = state.history,
                                    unitSymbol = productUnit,
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            stringResource(R.string.product_purchases),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    if (state.purchases.isEmpty()) {
                        item {
                            EmptyState(
                                icon = Icons.Default.ShoppingCart,
                                title = stringResource(R.string.empty_purchases_title),
                                message = stringResource(R.string.product_no_purchases),
                            )
                        }
                    }

                    items(state.purchases, key = { it.id }) { p ->
                        val rowContent: @Composable () -> Unit = {
                            SelectableRow(
                                selectionMode = sel.selectionMode,
                                selected = p.id in sel.selectedIds,
                                onClick = { editingPurchase = p },
                                onLongClick = { viewModel.selection.start(p.id) },
                                onToggle = { viewModel.selection.toggle(p.id) },
                                modifier = Modifier.padding(vertical = 0.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        p.store?.takeIf { it.isNotBlank() }
                                            ?: stringResource(R.string.purchase_store_unknown),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        listOfNotNull(
                                            purchaseDate(p.purchasedAt),
                                            "${quantityFormat.format(p.quantity)} $productUnit",
                                            // Il totale si scrive solo se diverso dal prezzo unitario.
                                            "%.2f €".format(p.price).takeIf { p.quantity.toDouble() != 1.0 },
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                // Badge "in attesa di sync" se l'acquisto ha modifiche locali non inviate (punto 2).
                                PendingSyncBadge(
                                    show = state.showPendingSync && p.pendingSync,
                                    modifier = Modifier.padding(end = 8.dp),
                                )
                                Text(
                                    "%.2f €/%s".format(p.unitPrice, productUnit),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SpeseTheme.colors.credit,
                                )
                            }
                        }
                        RowCard(horizontal = 0.dp) {
                            if (sel.selectionMode) {
                                rowContent()
                            } else {
                                SwipeToDeleteRow(onRequestDelete = { purchaseToDelete = p }) { rowContent() }
                            }
                        }
                    }
                }
            }

        }
    }

    val storeSuggestions = state.purchases.mapNotNull { it.store?.takeIf { s -> s.isNotBlank() } }.distinct()

    if (showAddPurchase) {
        NewPurchaseDialog(
            productUnitId = state.product?.defaultUnitId,
            productUnitSymbol = state.product?.defaultUnitSymbol,
            storeSuggestions = storeSuggestions,
            onDismiss = { showAddPurchase = false },
            onConfirm = { price, qty, unitId, date, store, notes ->
                viewModel.addPurchase(price, qty, unitId, date, store, notes)
                showAddPurchase = false
            },
        )
    }

    editingPurchase?.let { p ->
        NewPurchaseDialog(
            productUnitId = state.product?.defaultUnitId,
            productUnitSymbol = state.product?.defaultUnitSymbol,
            purchase = p,
            storeSuggestions = storeSuggestions,
            onDismiss = { editingPurchase = null },
            onDelete = { editingPurchase = null; purchaseToDelete = p },
            onConfirm = { price, qty, unitId, date, store, notes ->
                viewModel.updatePurchase(p.id, price, qty, unitId, date, store, notes)
                editingPurchase = null
            },
        )
    }

    purchaseToDelete?.let { p ->
        ConfirmDialog(
            title = stringResource(R.string.product_delete_purchase),
            message = stringResource(R.string.product_delete_purchase_message),
            onConfirm = { viewModel.deletePurchase(p) },
            onDismiss = { purchaseToDelete = null },
        )
    }

    if (showEditProduct) {
        state.product?.let { p ->
            NewProductDialog(
                units = state.units,
                product = p,
                onDismiss = { showEditProduct = false },
                onConfirm = { name, brand, unitId ->
                    viewModel.updateProduct(name, brand, unitId)
                    showEditProduct = false
                },
            )
        }
    }

    if (showDeleteProduct) {
        ConfirmDialog(
            title = stringResource(R.string.product_delete_title),
            message = stringResource(R.string.product_delete_message, state.product?.name ?: ""),
            onConfirm = { viewModel.deleteProduct() },
            onDismiss = { showDeleteProduct = false },
        )
    }

    // Conferma eliminazione multipla acquisti (issue #10).
    if (showDeleteSelected) {
        ConfirmDialog(
            title = stringResource(R.string.purchases_delete_selected_title),
            message = pluralStringResource(R.plurals.purchases_delete_selected_message, sel.selectedIds.size, sel.selectedIds.size),
            onConfirm = { viewModel.deleteSelected() },
            onDismiss = { showDeleteSelected = false },
        )
    }
}

private val quantityFormat get() = DecimalFormat("#.###")

/** "yyyy-MM-dd" -> "gg/mm/aaaa"; se non è una data, resta com'è. */
private fun purchaseDate(value: String): String =
    runCatching { LocalDate.parse(value.take(10)).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) }
        .getOrDefault(value)

/** Il miglior prezzo in evidenza, con dove e quando; sotto, come sta l'ultimo rispetto a quello. */
@Composable
private fun BestPriceCard(
    purchases: List<Purchase>,
    unitSymbol: String,
) {
    // Logica pura estratta in productStats() per essere testabile a unità.
    val stats = productStats(purchases) ?: return

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(16.dp),
    ) {
        Text(
            stringResource(R.string.product_best_price),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "%.2f €/%s".format(stats.minUnitPrice, unitSymbol),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            listOfNotNull(stats.minStore, purchaseDate(stats.minDate)).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            if (stats.isAtMinimum) {
                stringResource(R.string.product_stats_at_minimum)
            } else {
                stringResource(R.string.product_last_vs_best, "%.2f €".format(stats.lastUnitPrice), "+%.0f%%".format(stats.variationPct))
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@StringRes
private fun granularityLabelRes(g: Granularity): Int = when (g) {
    Granularity.DAY -> R.string.granularity_day
    Granularity.MONTH -> R.string.granularity_month
    Granularity.YEAR -> R.string.granularity_year
}
