package com.dcapps.spese.core.model

import com.dcapps.spese.core.local.entity.decodeShares
import com.dcapps.spese.core.local.entity.encodeShares
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Quote di divisione: colonna Room e contratto JSON col backend ({"12": 0}). */
class SharesTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        isLenient = true
    }

    @Test
    fun `round trip colonna Room, le quote 1 non si salvano`() {
        val encoded = encodeShares(mapOf(15L to 2, 12L to 0, 3L to 1))
        assertEquals("12:0,15:2", encoded)
        assertEquals(mapOf(12L to 0, 15L to 2), decodeShares(encoded))
        assertEquals(emptyMap<Long, Int>(), decodeShares(""))
    }

    @Test
    fun `update invia shares vuoto per azzerare le quote`() {
        val out = json.encodeToString(SyncExpenseUpdate(id = 1, shares = emptyMap()))
        assertTrue(out, out.contains("\"shares\":{}"))
    }

    @Test
    fun `quote dal backend con chiavi stringa`() {
        val e = json.decodeFromString<Expense>(
            """{"id":1,"expense_list_id":2,"expense_owner_user_id":7,"shares":{"12":0,"15":2}}""",
        )
        assertEquals(mapOf(12L to 0, 15L to 2), e.shares)
        assertEquals(7L, e.expenseOwnerUserId)
    }
}
