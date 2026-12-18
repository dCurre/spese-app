package com.dcapps.spese.feature.expenses

import com.dcapps.spese.ui.components.SpeseTextField
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dcapps.spese.R
import com.dcapps.spese.ui.components.SpeseFormBottomSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateListDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, shared: Boolean) -> Unit,
    // L'opzione "condivisa" è lucchettata quando la condivisione non è disponibile: in guest
    // (serve un account) oppure offline (serve la rete). Il chiamante decide il motivo via
    // [onSharedLocked], che mostra il messaggio giusto.
    sharedLocked: Boolean = false,
    onSharedLocked: () -> Unit = {},
    @StringRes titleRes: Int = R.string.lists_new,
) {
    var name by remember { mutableStateOf("") }
    // Default sempre PERSONALE: la condivisione è una scelta esplicita dell'utente, non il default
    // (altrimenti online ogni lista nascerebbe condivisa senza volerlo).
    var shared by remember { mutableStateOf(false) }

    // Pannello dal basso (bottom sheet) invece del dialog centrale: aperto dal "+" della navbar.
    SpeseFormBottomSheet(
        title = stringResource(titleRes),
        icon = if (titleRes == R.string.checklist_new) Icons.Default.Checklist
            else Icons.AutoMirrored.Filled.ReceiptLong,
        onDismiss = onDismiss,
        content = {
            SpeseTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.name)) },
                singleLine = true,
                autoFocus = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp).height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val card = Modifier.weight(1f).fillMaxHeight()
                TypeCard(
                    icon = Icons.Default.Person,
                    label = stringResource(R.string.lists_type_personal),
                    hint = stringResource(R.string.lists_type_personal_hint),
                    selected = !shared,
                    locked = false,
                    onSelect = { shared = false },
                    modifier = card,
                )
                TypeCard(
                    icon = Icons.Default.Group,
                    label = stringResource(R.string.lists_type_shared),
                    hint = stringResource(R.string.lists_type_shared_hint),
                    selected = shared,
                    locked = sharedLocked,
                    onSelect = { if (sharedLocked) onSharedLocked() else shared = true },
                    modifier = card,
                )
            }
        },
        confirmText = stringResource(R.string.action_create),
        // Se lucchettata forziamo personale a prescindere dallo stato (difesa extra).
        onConfirm = { onCreate(name, if (sharedLocked) false else shared) },
        confirmEnabled = name.isNotBlank(),
    )
}

/** Scelta del tipo come riquadro: icona, nome e cosa significa. */
@Composable
private fun TypeCard(
    icon: ImageVector,
    label: String,
    hint: String,
    selected: Boolean,
    locked: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
            )
            .border(2.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .alpha(if (locked) 0.5f else 1f)
            .padding(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (locked) {
                Icon(Icons.Default.Lock, contentDescription = stringResource(R.string.cd_locked), modifier = Modifier.size(18.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
