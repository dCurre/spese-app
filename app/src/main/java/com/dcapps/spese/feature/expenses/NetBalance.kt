package com.dcapps.spese.feature.expenses

import com.dcapps.spese.core.model.BalanceEntry
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Quanto [myName] deve ricevere (positivo) o dare (negativo), dalle righe "chi deve a chi".
 * shortcut: il backend identifica le persone per nome, quindi due omonimi si sommano; servirebbe
 * l'id nelle righe di /balance.
 */
fun netBalance(entries: List<BalanceEntry>, myName: String): BigDecimal {
    val me = myName.trim()
    return entries.sumOf {
        when (me) {
            it.receiver -> it.toPay
            it.buyer -> -it.toPay
            else -> 0.0
        }
    }.toBigDecimal().setScale(2, RoundingMode.HALF_UP)
}
