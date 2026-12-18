package com.dcapps.spese.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Card arrotondata attorno a una riga di lista ([SelectableRow], con o senza [SwipeToDeleteRow]):
 * ritaglia anche lo sfondo rosso dello swipe. [horizontal] = 0 se la lista ha già il suo margine.
 */
@Composable
fun RowCard(horizontal: Dp = 16.dp, content: @Composable () -> Unit) {
    Box(
        Modifier
            .padding(horizontal = horizontal, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp)),
    ) {
        content()
    }
}
