package com.dcapps.spese.feature.expenses

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dcapps.spese.R
import com.dcapps.spese.core.model.Expense
import com.dcapps.spese.core.model.ExpenseType
import com.dcapps.spese.core.model.ExpensesListParticipant
import com.dcapps.spese.core.util.toEuro
import com.dcapps.spese.core.util.toShortDate
import com.dcapps.spese.ui.components.AutocompleteField
import com.dcapps.spese.ui.components.DateField
import com.dcapps.spese.ui.components.ReadOnlyPickerField
import com.dcapps.spese.ui.components.SpeseFilterChip
import com.dcapps.spese.ui.theme.SpeseTheme
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Foglio a tutta altezza di creazione/modifica spesa: importo grande in testa, nome, tipologia a
 * chip, chi ha pagato e data affiancati, divisione tra i partecipanti, "Salva" fisso in basso.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDialog(
    expense: Expense?,
    participants: List<ExpensesListParticipant>,
    expenseTypes: List<ExpenseType>,
    // In una lista personale non si chiede "chi ha pagato": è sempre il proprietario.
    isPersonal: Boolean = false,
    personalOwnerId: Long? = null,
    // Nomi di spese già presenti, per l'autocomplete del campo nome.
    nameSuggestions: List<String> = emptyList(),
    // Se true, il foglio è in modalità "crea" anche se [expense] è valorizzato (usato da "Ripeti").
    forceCreate: Boolean = false,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onRepeat: (() -> Unit)? = null,
    onConfirm: (name: String, amount: BigDecimal, ownerId: Long, date: Instant, typeId: Long?, shares: Map<Long, Int>) -> Unit,
) {
    val isEdit = expense != null && !forceCreate
    var name by remember { mutableStateOf(expense?.name ?: "") }
    var amountText by remember {
        mutableStateOf(expense?.amount?.takeIf { it.signum() != 0 }?.toPlainString() ?: "")
    }
    var selectedOwnerId by remember {
        mutableStateOf(
            expense?.owner?.id
                ?: personalOwnerId.takeIf { isPersonal }
                ?: participants.firstOrNull()?.userId,
        )
    }
    // I partecipanti possono arrivare a foglio già aperto: il default si ricalcola finché non si sceglie.
    val ownerId = selectedOwnerId ?: participants.firstOrNull()?.userId
    var selectedTypeId by remember {
        mutableStateOf(expense?.expenseTypeId ?: expenseTypes.firstOrNull()?.id)
    }
    var selectedDate by remember {
        mutableStateOf(expense?.expenseDate ?: Instant.now())
    }
    // Quote per partecipante: assente = 1, 0 = escluso (es. chi riceve il regalo), 2 = doppia.
    var shares by remember { mutableStateOf(expense?.shares ?: emptyMap()) }
    val showShares = !isPersonal && participants.isNotEmpty()
    fun shareOf(userId: Long) = shares[userId] ?: 1

    val amount = amountText.replace(",", ".").toBigDecimalOrNull()
    val valid = name.isNotBlank() &&
        amount != null && amount.signum() > 0 &&
        ownerId != null &&
        (!showShares || participants.any { shareOf(it.userId) > 0 })

    // Spesa nuova: la tastiera numerica si apre subito sull'importo.
    val amountFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (expense == null) amountFocus.requestFocus() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxHeight()
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(if (isEdit) R.string.expense_edit_title else R.string.detail_new_expense),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                )
                if (isEdit && onRepeat != null) {
                    IconButton(onClick = onRepeat) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.detail_repeat_expense))
                    }
                }
                if (isEdit && onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = SpeseTheme.colors.danger,
                        )
                    }
                }
            }

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                AmountInput(
                    value = amountText,
                    onValueChange = { amountText = it },
                    isError = amountText.isNotBlank() && (amount == null || amount.signum() <= 0),
                    modifier = Modifier.focusRequester(amountFocus),
                )
                // Nome con autocomplete dai nomi di spese già presenti.
                AutocompleteField(
                    value = name,
                    onValueChange = { name = it },
                    suggestions = nameSuggestions,
                    label = stringResource(R.string.name),
                )

                if (expenseTypes.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        expenseTypes.forEach { type ->
                            SpeseFilterChip(
                                selected = type.id == selectedTypeId,
                                onClick = { selectedTypeId = type.id },
                                label = type.name,
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // "Chi ha pagato" solo per le liste condivise: in quelle personali è sempre
                    // il proprietario, quindi il campo sarebbe superfluo.
                    if (!isPersonal) {
                        ReadOnlyPickerField(
                            label = stringResource(R.string.expense_who_paid),
                            options = participants.map { it.userId to participantLabel(it) },
                            selectedId = ownerId,
                            onSelect = { selectedOwnerId = it },
                            // Più largo della data: i nomi sono lunghi, "Oggi" no.
                            modifier = Modifier.weight(1.5f).padding(top = 8.dp),
                        )
                    }
                    DateField(
                        label = stringResource(R.string.expense_date),
                        displayText = compactDate(selectedDate),
                        selectedUtcMillis = selectedDate.toEpochMilli(),
                        onDateSelected = { selectedDate = Instant.ofEpochMilli(it) },
                        modifier = Modifier.weight(1f).padding(top = 8.dp),
                    )
                }

                if (showShares) {
                    SharesSection(
                        participants = participants,
                        amount = amount?.takeIf { it.signum() > 0 },
                        shareOf = ::shareOf,
                        onShareChange = { userId, share -> shares = shares + (userId to share) },
                    )
                }
            }

            Button(
                onClick = {
                    // Senza partecipanti caricati (offline) le quote non sono modificabili: restano quelle salvate.
                    val finalShares = if (showShares) {
                        participants.associate { it.userId to shareOf(it.userId) }.filterValues { it != 1 }
                    } else expense?.shares ?: emptyMap()
                    onConfirm(name, amount!!, ownerId!!, selectedDate, selectedTypeId, finalShares)
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 52.dp),
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}

/** "Oggi", "Ieri" o gg/mm/aa. */
@Composable
private fun compactDate(date: Instant): String {
    val day = date.atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    return when (day) {
        today -> stringResource(R.string.date_today)
        today.minusDays(1) -> stringResource(R.string.date_yesterday)
        else -> day.format(DateTimeFormatter.ofPattern("dd/MM/yy"))
    }
}

/** Importo grande e centrato, con tastiera numerica. */
@Composable
private fun AmountInput(
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.expense_amount)
    val color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val style = MaterialTheme.typography.displayMedium.copy(
        color = color,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = label },
            textStyle = style,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.Center) {
                    if (value.isEmpty() && !focused) {
                        Text("0,00", style = style.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)))
                    }
                    field()
                }
            },
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private const val MAX_SHARE = 99

/**
 * "Divisa tra": una riga per partecipante con spunta incluso/escluso e quanto paga.
 * Toccando l'importo si apre il controllo della quota (x2 = paga due quote).
 */
@Composable
private fun SharesSection(
    participants: List<ExpensesListParticipant>,
    amount: BigDecimal?,
    shareOf: (Long) -> Int,
    onShareChange: (userId: Long, share: Int) -> Unit,
) {
    var expandedId by remember { mutableStateOf<Long?>(null) }
    val included = participants.filter { shareOf(it.userId) > 0 }
    val totalQuotes = included.sumOf { shareOf(it.userId) }
    val multi = totalQuotes != included.size

    Text(
        stringResource(R.string.expense_split_between),
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(top = 12.dp),
    )
    val summary = buildString {
        append(
            if (included.size == 1) stringResource(R.string.expense_split_people_one)
            else stringResource(R.string.expense_split_people, included.size),
        )
        if (multi) append(", ").append(stringResource(R.string.expense_split_quotes, totalQuotes))
        if (amount != null && totalQuotes > 0) {
            val each = amount.divide(BigDecimal(totalQuotes), 2, RoundingMode.HALF_UP).toEuro()
            append(" · ").append(stringResource(if (multi) R.string.expense_split_per_quote else R.string.expense_split_each, each))
        }
    }
    Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)

    participants.forEach { p ->
        val share = shareOf(p.userId)
        val on = share > 0
        val dim = if (on) 1f else 0.5f
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = on,
                onCheckedChange = { checked ->
                    onShareChange(p.userId, if (checked) 1 else 0)
                    if (!checked && expandedId == p.userId) expandedId = null
                },
                modifier = Modifier.semantics { contentDescription = participantLabel(p) },
            )
            Text(
                participantLabel(p),
                Modifier.weight(1f).padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = dim),
            )
            if (on) {
                // Tocco sull'importo: apre/chiude il controllo della quota.
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expandedId = if (expandedId == p.userId) null else p.userId }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        amount?.let {
                            it.multiply(BigDecimal(share)).divide(BigDecimal(totalQuotes), 2, RoundingMode.HALF_UP).toEuro()
                        } ?: "×$share",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (share > 1 && amount != null) {
                        Spacer(Modifier.width(4.dp))
                        Text("×$share", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else {
                Text(
                    stringResource(R.string.expense_share_excluded),
                    Modifier.padding(horizontal = 6.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (on && expandedId == p.userId) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 40.dp, bottom = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.expense_share_of, participantLabel(p)),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                )
                IconButton(onClick = { onShareChange(p.userId, share - 1) }, enabled = share > 1) {
                    Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.expense_share_decrease))
                }
                Text("×$share", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { onShareChange(p.userId, share + 1) }, enabled = share < MAX_SHARE) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.expense_share_increase))
                }
            }
        }
    }
    if (included.isEmpty()) {
        Text(
            stringResource(R.string.expense_split_none),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/** Riga di riepilogo quote non standard ("Esclusi: Marco · Anna ×2"), null se divisa tra tutti. */
@Composable
internal fun sharesSummary(shares: Map<Long, Int>, participants: List<ExpensesListParticipant>): String? {
    if (shares.isEmpty() || participants.isEmpty()) return null
    val byId = participants.associateBy { it.userId }
    val excluded = shares.filterValues { it == 0 }.keys.mapNotNull { byId[it]?.let(::participantLabel) }
    val multiple = shares.filterValues { it > 1 }.mapNotNull { (id, w) -> byId[id]?.let { "${participantLabel(it)} ×$w" } }
    return listOfNotNull(
        excluded.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.expense_shares_excluded, it.joinToString(", ")) },
        multiple.takeIf { it.isNotEmpty() }?.joinToString(", "),
    ).joinToString(" · ").ifBlank { null }
}

internal fun participantLabel(p: ExpensesListParticipant): String =
    listOfNotNull(p.name, p.surname).joinToString(" ").ifBlank { p.email ?: "Utente ${p.userId}" }
