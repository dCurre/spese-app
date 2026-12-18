package com.dcapps.spese.ui.components

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import com.dcapps.spese.R
import com.dcapps.spese.ui.theme.SpeseTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Bottom sheet dell'app: pannello che sale dal basso. La chiusura con tap fuori, tasto Indietro e
 * swipe verso il basso è gestita nativamente da [ModalBottomSheet]. Punto unico per il look dei
 * bottom sheet (coerenza + futuro restyling).
 *
 * @param onDismiss invocato alla richiesta di chiusura (tap-fuori/back/swipe-giù o azione interna).
 * @param title titolo opzionale mostrato in cima.
 * @param sheetState stato dello sheet; di default parte espanso.
 * @param content corpo libero del pannello.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeseBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    sheetState: SheetState = rememberModalBottomSheetState(),
    content: @Composable () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            if (title != null) SheetHeader(title, icon)
            content()
        }
    }
}

/**
 * Bottom sheet "a form", il contenitore di tutti i form: titolo (con l'eventuale "Elimina"),
 * contenuto scorrevole e un bottone largo in basso. Si annulla con swipe giù, Indietro o tap fuori.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeseFormBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
    onDelete: (() -> Unit)? = null,
    deleteText: String = stringResource(R.string.action_delete),
    icon: ImageVector? = null,
    content: @Composable () -> Unit,
) {
    SpeseBottomSheet(
        onDismiss = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.imePadding().verticalScroll(rememberScrollState())) {
            SheetHeader(title, icon) {
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = SpeseTheme.colors.danger),
                    ) { Text(deleteText) }
                }
            }
            content()
            Button(
                onClick = onConfirm,
                enabled = confirmEnabled,
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(containerColor = SpeseTheme.colors.danger)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp).heightIn(min = 52.dp),
            ) { Text(confirmText) }
        }
    }
}
