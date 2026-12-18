package com.dcapps.spese.feature.expenses

import com.dcapps.spese.ui.components.SpeseTextField
import com.dcapps.spese.ui.components.InitialAvatar
import androidx.compose.material.icons.filled.Group
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dcapps.spese.R
import com.dcapps.spese.core.model.ExpensesListParticipant
import com.dcapps.spese.ui.components.SpeseBottomSheet

/**
 * Gestione partecipanti come bottom sheet: elenco attuale (con rimozione), invito di una persona
 * tramite link e creazione di un ospite senza account. Si chiude con swipe-giù / tap-fuori / back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParticipantsDialog(
    participants: List<ExpensesListParticipant>,
    ownerId: Long?,
    currentUserId: Long?,
    onInvite: () -> Unit,
    onAddGuest: (String) -> Unit,
    onRemove: (ExpensesListParticipant) -> Unit,
    onDismiss: () -> Unit,
) {
    var guestName by remember { mutableStateOf("") }

    SpeseBottomSheet(
        title = stringResource(R.string.detail_participants),
        icon = Icons.Default.Group,
        onDismiss = onDismiss,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).heightIn(max = 480.dp)) {
                // Elenco partecipanti attuali.
                participants.forEach { p ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val guestSuffix = stringResource(R.string.participants_guest_suffix)
                        val ownerSuffix = stringResource(R.string.participants_owner_suffix)
                        val label = buildString {
                            append(participantLabel(p))
                            if (p.isGuest) append(" $guestSuffix")
                            if (p.userId == ownerId) append(" · $ownerSuffix")
                        }
                        InitialAvatar(participantLabel(p))
                        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        // Il proprietario non si può rimuovere; gli altri account li rimuove solo lui
                        // (o la persona stessa). Gli ospiti li gestisce chiunque sia nella lista.
                        val canRemove = p.userId != ownerId &&
                            (p.isGuest || currentUserId == ownerId || currentUserId == p.userId)
                        if (canRemove) {
                            IconButton(onClick = { onRemove(p) }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.participants_remove))
                            }
                        }
                    }
                }

                HorizontalDivider(Modifier.padding(vertical = 8.dp))

                // Invita una persona con un account: entra aprendo il link.
                TextButton(onClick = onInvite) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Text(
                        stringResource(R.string.participants_invite),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))

                // Aggiungi ospite.
                Text(stringResource(R.string.participants_add_guest), style = MaterialTheme.typography.labelLarge)
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SpeseTextField(
                        value = guestName,
                        onValueChange = { guestName = it },
                        placeholder = { Text(stringResource(R.string.participants_guest_name)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        enabled = guestName.isNotBlank(),
                        onClick = { onAddGuest(guestName); guestName = "" },
                    ) { Text(stringResource(R.string.action_create)) }
                }
            }
        }
    }
