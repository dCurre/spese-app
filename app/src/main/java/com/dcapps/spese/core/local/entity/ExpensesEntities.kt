package com.dcapps.spese.core.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entità Room local-first per le SPESE (liste spese + spese). Stesso schema di sync delle checklist:
 * la UI legge/scrive sempre qui; un futuro SyncEngine allineerà col backend (endpoint delta non
 * ancora disponibili → per ora i dati restano solo locali). NIENTE partecipanti: in local-first
 * (guest) le liste sono sempre personali, senza condivisione.
 *
 * Stato di sincronizzazione comune a ogni riga:
 * - [clientId]: UUID stabile per la riga, usato dal backend per dedup/idempotenza;
 * - [remoteId]: id assegnato dal backend (null finché non sincronizzata);
 * - [pendingSync]: true se la riga ha modifiche locali da inviare;
 * - [deleted]: tombstone — cancellata localmente, da propagare al backend;
 * - [updatedAt]: timestamp ultima modifica locale (per il last-write-wins).
 */
@Entity(tableName = "local_expenses_list")
data class LocalExpensesListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val paid: Boolean = false,
    // "personal" | "shared". La condivisione ha senso solo online: il server è la fonte di verità,
    // qui il valore serve a mostrarlo subito e a inviarlo nel create (il pull lo sovrascrive).
    val listType: String = "personal",
    // Id del proprietario reale della lista. Default -1 (GUEST_OWNER_ID): le righe create offline/guest
    // non hanno un owner reale finché non sincronizzano (il pull dal server scrive l'owner vero).
    // Serve a isOwner per mostrare il cambio tipo condivisa/personale solo al proprietario.
    val ownerId: Long = -1L,
    val createdAt: Long = System.currentTimeMillis(),
    val clientId: String = java.util.UUID.randomUUID().toString(),
    val remoteId: Long? = null,
    val pendingSync: Boolean = true,
    val deleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "local_expense",
    indices = [Index("listId")],
)
data class LocalExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listId: Long,
    val name: String,
    // amount come stringa decimale (es. "50.00") per evitare errori di arrotondamento binario.
    val amount: String = "0",
    // data della spesa (yyyy-MM-dd) come stringa, coerente col contratto backend.
    val expenseDate: String? = null,
    val expenseTypeId: Long? = null,
    // Chi ha pagato (null = righe create prima della v7: al sync vale l'utente corrente).
    val ownerUserId: Long? = null,
    // Quote non standard "userId:quota,userId:quota" (vedi encodeShares/decodeShares).
    val shares: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val clientId: String = java.util.UUID.randomUUID().toString(),
    val remoteId: Long? = null,
    val pendingSync: Boolean = true,
    val deleted: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

/** Quote di divisione in colonna Room: "12:0,15:2". Le quote 1 (default) non si salvano. */
fun encodeShares(shares: Map<Long, Int>): String =
    shares.filterValues { it != 1 }.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }

fun decodeShares(value: String): Map<Long, Int> =
    value.split(",").mapNotNull { part ->
        val (k, v) = part.split(":").takeIf { it.size == 2 } ?: return@mapNotNull null
        val id = k.toLongOrNull() ?: return@mapNotNull null
        val w = v.toIntOrNull() ?: return@mapNotNull null
        id to w
    }.toMap()
