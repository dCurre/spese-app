package com.dcapps.spese.feature.expenses

import com.dcapps.spese.core.model.BalanceEntry
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class NetBalanceTest {
    private val entries = listOf(
        BalanceEntry(buyer = "Luca", receiver = "Davide Rossi", toPay = 26.10),
        BalanceEntry(buyer = "Marta", receiver = "Davide Rossi", toPay = 7.80),
    )

    @Test
    fun creditore() = assertEquals(BigDecimal("33.90"), netBalance(entries, "Davide Rossi "))

    @Test
    fun debitore() = assertEquals(BigDecimal("-26.10"), netBalance(entries, "Luca"))

    @Test
    fun estraneo() = assertEquals(0, netBalance(entries, "Anna").signum())
}
