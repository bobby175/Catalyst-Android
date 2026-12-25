package com.catalyst.ai.data

import com.catalyst.ai.network.WebhookClient
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.Flow

class CreditCardRepository(
    private val dao: CreditCardDao,
    private val webhook: WebhookClient,
    private val settings: SettingsRepository,
    private val txRepo: TransactionRepository
) {
    fun observeCards(): Flow<List<CreditCardEntity>> = dao.observeCards()
    fun observeInstallments(): Flow<List<CreditInstallmentEntity>> = dao.observeInstallments()

    suspend fun getAllCards(): List<CreditCardEntity> = dao.getAllCards()
    suspend fun getAllInstallments(): List<CreditInstallmentEntity> = dao.getAllInstallments()

    suspend fun saveCard(card: CreditCardEntity): CreditCardEntity {
        val now = System.currentTimeMillis()
        val clean = card.copy(
            name = card.name.trim().take(60),
            issuer = card.issuer.trim().take(40),
            lastFour = card.lastFour.filter(Char::isDigit).takeLast(4),
            creditLimit = card.creditLimit.coerceAtLeast(0.0),
            billingDay = card.billingDay.coerceIn(1, 28),
            dueDay = card.dueDay.coerceIn(1, 28),
            linkedAccount = card.linkedAccount.trim().ifBlank { card.name.trim().ifBlank { "Kartu Kredit" } },
            updatedAt = now
        )
        dao.upsertCard(clean)
        // Daftarkan akun kartu kredit di daftar dompet pilihan agar langsung muncul saat catat transaksi
        settings.addAccount(clean.effectiveAccount, com.catalyst.ai.ui.AccountGroup.OTHER)
        if (webhook.isConfigured) {
            runCatching { webhook.syncCreditCard(clean.toDto()) }
        }
        return clean
    }

    suspend fun deleteCard(id: String) {
        val insts = dao.getInstallmentsByCard(id)
        dao.deleteCard(id)
        dao.deleteInstallmentsForCard(id)
        if (webhook.isConfigured) {
            runCatching { webhook.deleteCreditCard(id) }
            insts.forEach { inst -> runCatching { webhook.deleteCreditInstallment(inst.id) } }
        }
    }

    suspend fun saveInstallment(item: CreditInstallmentEntity): CreditInstallmentEntity {
        val now = System.currentTimeMillis()
        val safeTenor = item.tenorMonths.coerceIn(1, 120)
        val safePaid = item.paidMonths.coerceIn(0, safeTenor)
        val safeMonthly = if (item.monthlyAmount > 0.0) item.monthlyAmount else (item.totalAmount / safeTenor)
        val clean = item.copy(
            title = item.title.trim().take(80),
            totalAmount = item.totalAmount.coerceAtLeast(0.0),
            tenorMonths = safeTenor,
            paidMonths = safePaid,
            monthlyAmount = safeMonthly,
            startDate = item.startDate.ifBlank { todayIso() },
            catatan = item.catatan.trim().take(160),
            active = item.active && safePaid < safeTenor,
            updatedAt = now
        )
        dao.upsertInstallment(clean)
        if (webhook.isConfigured) {
            runCatching { webhook.syncCreditInstallment(clean.toDto()) }
        }
        return clean
    }

    suspend fun advanceInstallmentMonth(id: String): CreditInstallmentEntity? {
        val existing = dao.getInstallmentById(id) ?: return null
        val nextPaid = (existing.safePaid + 1).coerceAtMost(existing.safeTenor)
        return saveInstallment(
            existing.copy(
                paidMonths = nextPaid,
                active = nextPaid < existing.safeTenor
            )
        )
    }

    suspend fun deleteInstallment(id: String) {
        dao.deleteInstallment(id)
        if (webhook.isConfigured) {
            runCatching { webhook.deleteCreditInstallment(id) }
        }
    }

    /**
     * Bayar tagihan kartu kredit / PayLater 1-klik:
     * Transfer dari [sourceAccount] (mis. BCA / Krom Bank) → `card.effectiveAccount`,
     * serta opsional menaikkan +1 bulan pada cicilan aktif kartu tersebut.
     */
    suspend fun payBill(
        card: CreditCardEntity,
        sourceAccount: String,
        amount: Double,
        note: String = "",
        advanceActiveInstallments: Boolean = false
    ): Result<Unit> {
        val targetAccount = card.effectiveAccount
        val desc = note.trim().ifBlank { "Bayar tagihan ${card.name}" }
        val res = txRepo.transfer(
            fromAkun = sourceAccount,
            toAkun = targetAccount,
            jumlah = amount,
            tanggal = todayIso(),
            deskripsi = desc,
            notify = true
        )
        if (res.isSuccess && advanceActiveInstallments) {
            dao.getInstallmentsByCard(card.id)
                .filter { it.active && !it.isCompleted }
                .forEach { advanceInstallmentMonth(it.id) }
        }
        return res
    }

    suspend fun applyRemote(
        cards: List<CreditCardDto>?,
        installments: List<CreditInstallmentDto>?,
        apiVersion: Int
    ) {
        if (apiVersion < 14 && cards == null && installments == null) return
        if (cards != null) {
            val entities = cards.filter { it.id.isNotBlank() && it.name.isNotBlank() }.map { it.toEntity() }
            if (entities.isNotEmpty() || apiVersion >= 14) {
                dao.clearCards()
                if (entities.isNotEmpty()) dao.upsertAllCards(entities)
            }
        }
        if (installments != null) {
            val entities = installments.filter { it.id.isNotBlank() && it.cardId.isNotBlank() }.map { it.toEntity() }
            if (entities.isNotEmpty() || apiVersion >= 14) {
                dao.clearInstallments()
                if (entities.isNotEmpty()) dao.upsertAllInstallments(entities)
            }
        }
    }

    suspend fun clearLocal() {
        dao.clearInstallments()
        dao.clearCards()
    }
}
