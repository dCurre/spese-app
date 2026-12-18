package com.dcapps.spese.feature.expenses

import com.dcapps.spese.ui.components.SpeseTextField
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import com.dcapps.spese.ui.components.EmptyState
import com.dcapps.spese.ui.components.SearchAction
import com.dcapps.spese.ui.components.SearchBarSlot
import com.dcapps.spese.ui.components.SortAction
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import com.dcapps.spese.ui.components.SpeseFormBottomSheet
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dcapps.spese.R
import com.dcapps.spese.core.model.Expense
import com.dcapps.spese.core.model.ExpensesListParticipant
import com.dcapps.spese.core.model.ListType
import com.dcapps.spese.core.ui.SelectionUiState
import com.dcapps.spese.core.util.toEuro
import com.dcapps.spese.core.util.toShortDate
import com.dcapps.spese.ui.components.ConfirmDialog
import com.dcapps.spese.ui.components.ErrorSnackbarEffect
import com.dcapps.spese.ui.components.OverflowMenu
import com.dcapps.spese.ui.components.PendingSyncBadge
import com.dcapps.spese.ui.components.RowCard
import com.dcapps.spese.ui.components.SelectableRow
import com.dcapps.spese.ui.components.SelectionTopBar
import com.dcapps.spese.ui.components.SortOption
import com.dcapps.spese.ui.components.SpeseTopAppBar
import com.dcapps.spese.ui.theme.SpeseTheme
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesDetailScreen(
    onBack: () -> Unit,
    viewModel: ExpensesDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sel by viewModel.selection.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Expense?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var showParticipants by remember { mutableStateOf(false) }
    var showTransfer by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showMakePersonal by remember { mutableStateOf(false) }
    var showDeleteSelected by remember { mutableStateOf(false) }
    var repeating by remember { mutableStateOf(false) }
    var expenseToDelete by remember { mutableStateOf<Expense?>(null) }

    val isShared = state.list?.type == ListType.SHARED
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Messaggio mostrato quando un guest tocca un'azione di condivisione lucchettata.
    val guestLockedMsg = stringResource(R.string.guest_share_locked)
    val onGuestLocked: () -> Unit = {
        scope.launch { snackbarHostState.showSnackbar(guestLockedMsg) }
    }

    ErrorSnackbarEffect(
        state.message, snackbarHostState, viewModel::clearMessage,
    )

    // In modalità selezione, il tasto Indietro annulla la selezione invece di uscire.
    BackHandler(enabled = sel.selectionMode) { viewModel.selection.clear() }

    // Condivisione: apre il chooser di sistema quando è disponibile un link.
    state.shareLink?.let { link ->
        ShareLinkEffect(link = link, onShared = viewModel::clearShareLink)
    }

    var searching by rememberSaveable { mutableStateOf(false) }
    val searchShown = searching || state.query.isNotEmpty()
    val closeSearch = { searching = false; viewModel.onQueryChange("") }
    var balanceTab by rememberSaveable { mutableStateOf(false) }
    // La selezione multipla vive solo nella scheda Spese, come ricerca e ordinamento.
    val showBalance = isShared && balanceTab && !sel.selectionMode

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (sel.selectionMode) {
                SelectionTopBar(
                    count = sel.selectedIds.size,
                    onCancel = { viewModel.selection.clear() },
                    onDelete = { showDeleteSelected = true },
                )
            } else {
                Column {
                    SpeseTopAppBar(
                        title = state.displayName ?: stringResource(R.string.detail_list_fallback),
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                            }
                        },
                        actions = {
                            if (!showBalance) {
                                SearchAction(searchShown, onOpen = { searching = true }, onClose = closeSearch)
                                SortAction(
                                    options = listOf(
                                        SortOption(ExpenseSort.DATE, stringResource(R.string.sort_date)),
                                        SortOption(ExpenseSort.NAME, stringResource(R.string.sort_name)),
                                        SortOption(ExpenseSort.AMOUNT, stringResource(R.string.sort_amount)),
                                    ),
                                    criteria = state.sortCriteria,
                                    onToggle = viewModel::onSortToggle,
                                )
                            }
                            ExpensesListMenu(
                                onRename = { showRename = true },
                                isShared = isShared,
                                canChangeType = viewModel.isOwner,
                                isGuest = viewModel.isGuest,
                                onGuestLocked = onGuestLocked,
                                onShare = viewModel::share,
                                onParticipants = { showParticipants = true },
                                onTransfer = { showTransfer = true },
                                onMakeShared = { viewModel.setListType(true) },
                                onMakePersonal = { showMakePersonal = true },
                            )
                        },
                    )
                    SearchBarSlot(
                        searchShown && !showBalance, state.query, viewModel::onQueryChange,
                        stringResource(R.string.detail_search_expense), onClose = closeSearch,
                    )
                }
            }
        },
        floatingActionButton = {
            if (!sel.selectionMode) {
                FloatingActionButton(onClick = { editing = null; showDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.detail_new_expense))
                }
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.error != null -> Text(
                    state.error!!,
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                )
                else -> DetailContent(
                    state = state,
                    sel = sel,
                    balanceTab = balanceTab,
                    onBalanceTab = { balanceTab = it },
                    onEdit = { editing = it; repeating = false; showDialog = true },
                    currentUserId = viewModel.currentUserId,
                    onLongPress = { viewModel.selection.start(it.id) },
                    onToggleSelect = { viewModel.selection.toggle(it.id) },
                )
            }
        }
    }

    if (showDialog) {
        val isPersonal = state.list?.type == ListType.PERSONAL
        val nameSuggestions = state.expenses.map { it.name }.filter { it.isNotBlank() }
        ExpenseDialog(
            expense = editing,
            participants = state.participants,
            expenseTypes = state.expenseTypes,
            isPersonal = isPersonal,
            personalOwnerId = state.list?.userId,
            nameSuggestions = nameSuggestions,
            forceCreate = repeating,
            onDismiss = { showDialog = false },
            onDelete = if (!repeating) {
                editing?.let { current -> { showDialog = false; expenseToDelete = current } }
            } else null,
            onRepeat = { repeating = true },
            onConfirm = { name, amount, ownerId, date, typeId, shares ->
                val current = editing
                if (current == null || repeating) {
                    viewModel.addExpense(name, amount, ownerId, date, typeId, shares)
                } else {
                    viewModel.updateExpense(current.id, name, amount, ownerId, date, typeId, shares, ownerId)
                }
                showDialog = false
            },
        )
    }

    expenseToDelete?.let { exp ->
        ConfirmDialog(
            title = stringResource(R.string.detail_delete_expense_title),
            message = stringResource(R.string.detail_delete_expense_message, exp.name),
            onConfirm = { viewModel.deleteExpense(exp) },
            onDismiss = { expenseToDelete = null },
        )
    }

    // Conferma eliminazione multipla (issue #10).
    if (showDeleteSelected) {
        ConfirmDialog(
            title = stringResource(R.string.expenses_delete_selected_title),
            message = pluralStringResource(R.plurals.expenses_delete_selected_message, sel.selectedIds.size, sel.selectedIds.size),
            onConfirm = { viewModel.deleteSelected() },
            onDismiss = { showDeleteSelected = false },
        )
    }

    if (showParticipants) {
        ParticipantsDialog(
            participants = state.participants,
            currentUserId = viewModel.currentUserId,
            ownerId = state.list?.userId,
            onInvite = viewModel::share,
            onAddGuest = { viewModel.addGuest(it) },
            onRemove = { viewModel.removeParticipant(it) },
            onDismiss = { showParticipants = false },
        )
    }

    if (showTransfer) {
        TransferOwnerDialog(
            participants = state.participants,
            ownerId = state.list?.userId,
            onConfirm = { viewModel.transferOwner(it); showTransfer = false },
            onDismiss = { showTransfer = false },
        )
    }

    if (showRename) {
        RenameListDialog(
            currentName = state.list?.name ?: "",
            onDismiss = { showRename = false },
            onConfirm = { viewModel.renameList(it); showRename = false },
        )
    }

    // Conferma passaggio a personale: DISTRUTTIVO (spese all'owner + partecipanti rimossi). (#11)
    if (showMakePersonal) {
        ConfirmDialog(
            title = stringResource(R.string.list_make_personal_title),
            message = stringResource(R.string.expenses_make_personal_message),
            confirmText = stringResource(R.string.list_make_personal),
            onConfirm = { viewModel.setListType(false) },
            onDismiss = { showMakePersonal = false },
        )
    }
}

@Composable
private fun RenameListDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf(currentName) }
    SpeseFormBottomSheet(
        icon = Icons.Default.DriveFileRenameOutline,
        title = stringResource(R.string.detail_rename_list),
        onDismiss = onDismiss,
        content = {
            SpeseTextField(autoFocus = true, 
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmText = stringResource(R.string.action_save),
        onConfirm = { onConfirm(name) },
        confirmEnabled = name.isNotBlank(),
    )
}

@Composable
private fun ShareLinkEffect(link: String, onShared: () -> Unit) {
    val context = LocalContext.current
    val shareText = stringResource(R.string.detail_share_text, link)
    val chooserTitle = stringResource(R.string.detail_share_chooser)
    LaunchedEffect(link) {
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(android.content.Intent.createChooser(intent, chooserTitle))
        onShared()
    }
}

@Composable
private fun ExpensesListMenu(
    onRename: () -> Unit,
    isShared: Boolean,
    canChangeType: Boolean,
    isGuest: Boolean,
    onGuestLocked: () -> Unit,
    onShare: () -> Unit,
    onParticipants: () -> Unit,
    onTransfer: () -> Unit,
    onMakeShared: () -> Unit,
    onMakePersonal: () -> Unit,
) {
    OverflowMenu { dismiss ->
        DropdownMenuItem(
            text = { Text(stringResource(R.string.detail_rename_list)) },
            onClick = { dismiss(); onRename() },
        )
        if (isShared) {
            LockableMenuItem(
                label = stringResource(R.string.detail_share),
                locked = isGuest,
                onClick = onShare,
                onLocked = onGuestLocked,
                dismiss = dismiss,
            )
            LockableMenuItem(
                label = stringResource(R.string.detail_participants),
                locked = isGuest,
                onClick = onParticipants,
                onLocked = onGuestLocked,
                dismiss = dismiss,
            )
            LockableMenuItem(
                label = stringResource(R.string.detail_transfer_owner),
                locked = isGuest,
                onClick = onTransfer,
                onLocked = onGuestLocked,
                dismiss = dismiss,
            )
        }
        // Cambio tipo condivisa↔personale, solo per l'owner (issue #11). In guest è lucchettato.
        if (canChangeType) {
            LockableMenuItem(
                label = stringResource(
                    if (isShared) R.string.list_make_personal else R.string.list_make_shared,
                ),
                locked = isGuest,
                onClick = { if (isShared) onMakePersonal() else onMakeShared() },
                onLocked = onGuestLocked,
                dismiss = dismiss,
            )
        }
    }
}

/**
 * Voce di menu che può essere "lucchettata" per il guest: resta visibile ma oscurata, con un'icona
 * a lucchetto; il tap NON esegue l'azione reale ma invoca [onLocked] (es. invito ad accedere).
 */
@Composable
private fun LockableMenuItem(
    label: String,
    locked: Boolean,
    onClick: () -> Unit,
    onLocked: () -> Unit,
    dismiss: () -> Unit,
) {
    if (locked) {
        val lockedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        DropdownMenuItem(
            text = { Text(label, color = lockedColor) },
            trailingIcon = {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = stringResource(R.string.cd_locked),
                    tint = lockedColor,
                )
            },
            onClick = { dismiss(); onLocked() },
        )
    } else {
        DropdownMenuItem(
            text = { Text(label) },
            onClick = { dismiss(); onClick() },
        )
    }
}

@Composable
private fun DetailContent(
    state: ExpensesDetailUiState,
    sel: SelectionUiState,
    currentUserId: Long?,
    balanceTab: Boolean,
    onBalanceTab: (Boolean) -> Unit,
    onEdit: (Expense) -> Unit,
    onLongPress: (Expense) -> Unit,
    onToggleSelect: (Expense) -> Unit,
) {
    val isShared = state.list?.type == ListType.SHARED
    val showBalance = isShared && balanceTab && !sel.selectionMode
    // Le intestazioni per giorno hanno senso solo se l'ordine principale è la data.
    val byDay = state.sortCriteria.firstOrNull()?.key.let { it == null || it == ExpenseSort.DATE }
    val today = LocalDate.now()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 88.dp),
    ) {
        item { SummaryCard(state, currentUserId.takeIf { isShared }) }

        if (isShared && !sel.selectionMode) {
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    SegmentedButton(
                        selected = !balanceTab,
                        onClick = { onBalanceTab(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) { Text(stringResource(R.string.detail_tab_expenses)) }
                    SegmentedButton(
                        selected = balanceTab,
                        onClick = { onBalanceTab(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) { Text(stringResource(R.string.detail_tab_balance)) }
                }
            }
        }

        if (showBalance) {
            item {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    BalanceSection(
                        totals = state.balanceTotals,
                        balance = state.balanceEntries,
                        byPurchase = state.balanceByPurchase,
                        expenses = state.expenses,
                    )
                }
            }
            return@LazyColumn
        }

        if (state.visibleExpenses.isEmpty()) {
            item {
                if (state.query.isNotBlank()) {
                    EmptyState(Icons.Default.Search, stringResource(R.string.no_results))
                } else {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = stringResource(R.string.empty_expenses_title),
                        message = stringResource(R.string.detail_empty),
                        )
                }
            }
        }

        var previousDay: LocalDate? = null
        state.visibleExpenses.forEach { expense ->
            val day = (expense.expenseDate ?: expense.createdAt)?.atZone(ZoneId.systemDefault())?.toLocalDate()
            if (byDay && day != null && day != previousDay) {
                previousDay = day
                item(key = "day-$day") {
                    Text(
                        when (day) {
                            today -> stringResource(R.string.date_today)
                            today.minusDays(1) -> stringResource(R.string.date_yesterday)
                            else -> (expense.expenseDate ?: expense.createdAt).toShortDate()
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 2.dp),
                    )
                }
            }
            item(key = expense.id) {
                RowCard {
                    ExpenseRow(expense, sel, currentUserId, !byDay, onEdit, onLongPress, onToggleSelect, state.showPendingSync, state.participants)
                }
            }
        }
    }
}

/** Testata della lista: il tuo saldo se è condivisa e calcolabile, altrimenti il totale. */
@Composable
private fun SummaryCard(state: ExpensesDetailUiState, currentUserId: Long?) {
    val me = state.participants.firstOrNull { it.userId == currentUserId }
    val net = if (me != null && state.balanceTotals.isNotEmpty()) {
        netBalance(state.balanceEntries, listOfNotNull(me.name, me.surname).joinToString(" "))
    } else null
    val total = state.total.toEuro()

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(16.dp),
    ) {
        Text(
            stringResource(
                when {
                    net == null -> R.string.detail_total
                    net.signum() > 0 -> R.string.balance_you_are_owed
                    net.signum() < 0 -> R.string.balance_you_owe
                    else -> R.string.balance_you_are_even
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            net?.abs()?.toEuro() ?: total,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = when {
                net == null || net.signum() == 0 -> MaterialTheme.colorScheme.onSurface
                net.signum() > 0 -> SpeseTheme.colors.credit
                else -> SpeseTheme.colors.debit
            },
        )
        if (net != null) {
            Text(
                stringResource(R.string.balance_list_total, total),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Icona della tipologia; i tipi sono liberi (li crea l'admin), quindi si va per parole chiave. */
private fun expenseIcon(type: String?): ImageVector {
    val t = type.orEmpty().lowercase()
    fun any(vararg words: String) = words.any { it in t }
    return when {
        any("cena", "pranzo", "ristor", "cibo", "food", "bar") -> Icons.Default.Restaurant
        any("bollett", "utenz", "luce", "gas", "acqua") -> Icons.Default.Bolt
        any("trasport", "benzina", "carburante", "viagg", "auto", "treno") -> Icons.Default.DirectionsCar
        any("casa", "affitto", "mutuo") -> Icons.Default.Home
        any("regal") -> Icons.Default.CardGiftcard
        any("spesa", "alimentar", "supermerc") -> Icons.Default.ShoppingCart
        else -> Icons.Outlined.Receipt
    }
}

/** Riga spesa: icona della tipologia, nome + sottotitolo, importo a destra. */
@Composable
private fun ExpenseRow(
    expense: Expense,
    sel: SelectionUiState,
    currentUserId: Long?,
    showDate: Boolean,
    onEdit: (Expense) -> Unit,
    onLongPress: (Expense) -> Unit,
    onToggleSelect: (Expense) -> Unit,
    showPendingSync: Boolean,
    participants: List<ExpensesListParticipant>,
) {
    SelectableRow(
        selectionMode = sel.selectionMode,
        selected = expense.id in sel.selectedIds,
        onClick = { onEdit(expense) },
        onLongClick = { onLongPress(expense) },
        onToggle = { onToggleSelect(expense) },
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                expenseIcon(expense.expenseType),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(expense.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            // In locale owner ha solo l'id: il nome arriva dai partecipanti caricati online.
            val owner = participants.firstOrNull { it.userId == expense.owner?.id }?.let { participantLabel(it) }
                ?: expense.owner?.let {
                    listOfNotNull(it.name, it.surname).joinToString(" ").ifBlank { it.email ?: "" }
                } ?: ""
            val paidBy = when {
                // Lista personale o da ospite: chi paga è ovvio.
                participants.size < 2 || owner.isBlank() -> null
                expense.owner?.id == currentUserId -> stringResource(R.string.expense_paid_by_you)
                else -> stringResource(R.string.expense_paid_by, owner)
            }
            val subtitle = listOfNotNull(
                paidBy,
                expense.expenseType,
                expense.expenseDate?.takeIf { showDate }?.toShortDate(),
            ).joinToString(" · ")
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            sharesSummary(expense.shares, participants)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        // Badge "in attesa di sync" se la spesa ha modifiche locali non inviate (punto 2).
        PendingSyncBadge(
            show = showPendingSync && expense.pendingSync,
            modifier = Modifier.padding(end = 8.dp),
        )
        // Neutro: rosso e verde sono riservati al saldo.
        Text(
            expense.amount.toEuro(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}
