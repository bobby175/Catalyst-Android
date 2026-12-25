package com.catalyst.ai.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

enum class TransactionType(val display: String) {
    PEMASUKAN("Pemasukan"),
    PENGELUARAN("Pengeluaran");

    companion object {
        fun fromDisplay(s: String?): TransactionType =
            values().firstOrNull { it.display.equals(s, true) } ?: PENGELUARAN
    }
}

@Entity(tableName = "transactions")
@Serializable
data class TransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val tanggal: String,
    val jam: String = "",
    val tipe: String,
    val kategori: String,
    val merchant: String,
    val deskripsi: String,
    val jumlah: Double,
    val sumber: String,
    val akun: String = "Tunai",
    val synced: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val receiptLocalPath: String = "",
    val receiptCloudId: String = ""
)

@Serializable
data class TransactionDto(
    val id: String = "",
    val tanggal: String = "",
    val jam: String = "",
    val tipe: String = "",
    val kategori: String = "",
    val merchant: String = "",
    val deskripsi: String = "",
    val jumlah: Double = 0.0,
    val sumber: String = "",
    val akun: String = "Tunai",
    val receiptCloudId: String = ""
)

fun TransactionEntity.toDto() = TransactionDto(
    id = id,
    tanggal = tanggal,
    jam = jam,
    tipe = tipe,
    kategori = kategori,
    merchant = merchant,
    deskripsi = deskripsi,
    jumlah = jumlah,
    sumber = sumber,
    akun = akun,
    receiptCloudId = receiptCloudId
)

fun TransactionDto.toEntity(synced: Boolean = false, localReceiptPath: String = "") = TransactionEntity(
    id = id,
    tanggal = com.catalyst.ai.util.sanitizeIsoDate(tanggal, com.catalyst.ai.util.todayIso()),
    jam = jam,
    tipe = tipe,
    kategori = kategori,
    merchant = merchant,
    deskripsi = deskripsi,
    jumlah = jumlah,
    sumber = sumber,
    akun = akun.ifBlank { "Tunai" },
    synced = synced,
    receiptLocalPath = localReceiptPath,
    receiptCloudId = receiptCloudId.trim()
)

@Serializable
data class TelegramCreds(
    val token: String,
    val chatId: String
)

/** Snapshot saldo dari aplikasi (sumber kebenaran), supaya notif Telegram konsisten dgn app. */
@Serializable
data class BalanceSnapshot(
    val total: Double,
    val byAccount: Map<String, Double> = emptyMap()
)

@Serializable
data class WebhookRequest(
    val secret: String,
    val transaction: TransactionDto,
    val telegram: TelegramCreds? = null,
    val notify: Boolean = true,
    val balances: BalanceSnapshot? = null
)

@Serializable
data class WebhookListRequest(
    val secret: String,
    val action: String = "list"
)

@Serializable
data class WebhookListResponse(
    val ok: Boolean,
    val transactions: List<TransactionDto> = emptyList(),
    val error: String? = null
)

@Serializable
data class UpdateRequest(
    val secret: String,
    val action: String = "update",
    val transaction: TransactionDto
)

@Serializable
data class DeleteRequest(
    val secret: String,
    val action: String = "delete",
    val id: String
)

@Serializable
data class SetSecretRequest(
    val action: String = "setSecret",
    val oldSecret: String = "",
    val newSecret: String
)

@Serializable
data class SetSecretResponse(
    val ok: Boolean,
    val message: String? = null,
    val error: String? = null
)

@Serializable
data class SetupTelegramBotRequest(
    val secret: String,
    val action: String = "setupTelegramBot",
    val token: String,
    val chatId: String,
    val webAppUrl: String
)

@Serializable
data class TransferRequest(
    val secret: String,
    val action: String = "transfer",
    val transfer: TransferPayload,
    val telegram: TelegramCreds? = null,
    val notify: Boolean = true,
    val balances: BalanceSnapshot? = null
)

@Serializable
data class TransferPayload(
    val fromAkun: String,
    val toAkun: String,
    val jumlah: Double,
    val tanggal: String,
    val jam: String = "",
    val deskripsi: String = "",
    val outId: String,
    val inId: String
)

@Serializable
data class TransferResponse(
    val ok: Boolean,
    val outId: String? = null,
    val inId: String? = null,
    val error: String? = null
)

@Serializable
data class WebhookResponse(
    val ok: Boolean,
    val id: String? = null,
    val error: String? = null
)

@Serializable
data class ReceiptParseResult(
    val merchant: String = "",
    val tanggal: String = "",
    val total: Double = 0.0,
    val kategori: String = "",
    val deskripsi: String = "",
    /** "Pemasukan" | "Pengeluaran" | "" (kosong = default pengeluaran). */
    val tipe: String = "",
    /** Nama akun sumber dana (mis. BCA, DANA) bila terdeteksi dari bukti transfer. */
    val akun: String = ""
)

// ---------- Budget & Goal cloud sync ----------

@Serializable
data class BudgetDto(
    val id: String = "",
    val kategori: String = "",
    val bulan: String = "",
    val limitAmount: Double = 0.0,
    val enabled: Boolean = true
)

fun BudgetEntity.toDto() = BudgetDto(
    id = id,
    kategori = kategori,
    bulan = bulan,
    limitAmount = limitAmount,
    enabled = enabled
)

@Serializable
data class GoalDto(
    val id: String = "",
    val name: String = "",
    val targetAmount: Double = 0.0,
    val deadline: String = "",
    val monthlyAllocation: Double = 0.0,
    val autoDebit: Boolean = false,
    val currentAmount: Double = 0.0,
    val sourceAkun: String = "Tunai",
    val goalAkun: String = "",
    val enabled: Boolean = true
)

fun GoalEntity.toDto() = GoalDto(
    id = id,
    name = name,
    targetAmount = targetAmount,
    deadline = deadline,
    monthlyAllocation = monthlyAllocation,
    autoDebit = autoDebit,
    currentAmount = currentAmount,
    sourceAkun = sourceAkun,
    goalAkun = goalAkun,
    enabled = enabled
)

fun BudgetDto.toEntity() = BudgetEntity(
    id = id.trim(),
    kategori = kategori,
    bulan = com.catalyst.ai.util.normalizeYearMonth(bulan),
    limitAmount = limitAmount,
    enabled = enabled
)

fun GoalDto.toEntity() = GoalEntity(
    id = id.trim(),
    name = name,
    targetAmount = targetAmount,
    deadline = com.catalyst.ai.util.normalizeIsoDate(deadline),
    monthlyAllocation = monthlyAllocation,
    autoDebit = autoDebit,
    currentAmount = currentAmount,
    sourceAkun = sourceAkun,
    goalAkun = goalAkun,
    enabled = enabled
)

@Serializable
data class BudgetSyncRequest(
    val secret: String,
    val action: String = "budgetUpsert",
    val budget: BudgetDto
)

@Serializable
data class BudgetDeleteRequest(
    val secret: String,
    val action: String = "budgetDelete",
    val id: String
)

@Serializable
data class GoalSyncRequest(
    val secret: String,
    val action: String = "goalUpsert",
    val goal: GoalDto
)

@Serializable
data class GoalDeleteRequest(
    val secret: String,
    val action: String = "goalDelete",
    val id: String
)

@Serializable
data class BudgetListRequest(
    val secret: String,
    val action: String = "budgetList"
)

@Serializable
data class BudgetListResponse(
    val ok: Boolean,
    val budgets: List<BudgetDto> = emptyList(),
    val error: String? = null
)

@Serializable
data class GoalListRequest(
    val secret: String,
    val action: String = "goalList"
)

@Serializable
data class GoalListResponse(
    val ok: Boolean,
    val goals: List<GoalDto> = emptyList(),
    val error: String? = null
)

// ---------- Recurring cloud sync ----------

@Serializable
data class RecurringDto(
    val id: String = "",
    val tipe: String = "",
    val kategori: String = "",
    val merchant: String = "",
    val deskripsi: String = "",
    val jumlah: Double = 0.0,
    val akun: String = "Tunai",
    val frequency: String = "",
    val dayOfMonth: Double = 1.0,
    val dayOfWeek: Double = 1.0,
    val monthOfYear: Double = 1.0,
    val startDate: String = "",
    val endDate: String? = null,
    val enabled: Boolean = true,
    val nextRunDate: String = ""
)

private fun clampRecurringInt(value: Double, min: Int, max: Int, fallback: Int): Int {
    if (!value.isFinite()) return fallback
    val n = value.toLong()
    return if (n in min..max) n.toInt() else fallback
}

fun RecurringRuleEntity.toDto() = RecurringDto(
    id = id,
    tipe = tipe,
    kategori = kategori,
    merchant = merchant,
    deskripsi = deskripsi,
    jumlah = jumlah,
    akun = akun,
    frequency = frequency,
    dayOfMonth = dayOfMonth.toDouble(),
    dayOfWeek = dayOfWeek.toDouble(),
    monthOfYear = monthOfYear.toDouble(),
    startDate = startDate,
    endDate = endDate,
    enabled = enabled,
    nextRunDate = nextRunDate
)

fun RecurringDto.toEntity(): RecurringRuleEntity {
    val isoRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")
    val normStart = com.catalyst.ai.util.normalizeIsoDate(startDate).takeIf { isoRegex.matches(it) }
    val normEnd = endDate?.takeIf { it.isNotBlank() }
        ?.let { com.catalyst.ai.util.normalizeIsoDate(it) }
        ?.takeIf { isoRegex.matches(it) }
    val normNext = com.catalyst.ai.util.normalizeIsoDate(nextRunDate).takeIf { isoRegex.matches(it) }
    val finalStart = normStart ?: normNext ?: com.catalyst.ai.util.todayIso()
    val finalNext = normNext ?: finalStart
    return RecurringRuleEntity(
        id = id.trim(),
        tipe = tipe,
        kategori = kategori,
        merchant = merchant,
        deskripsi = deskripsi,
        jumlah = jumlah,
        akun = akun.ifBlank { "Tunai" },
        frequency = frequency,
        dayOfMonth = clampRecurringInt(dayOfMonth, 1, 31, 1),
        dayOfWeek = clampRecurringInt(dayOfWeek, 1, 7, 1),
        monthOfYear = clampRecurringInt(monthOfYear, 1, 12, 1),
        startDate = finalStart,
        endDate = normEnd,
        enabled = enabled,
        nextRunDate = finalNext
    )
}

@Serializable
data class RecurringSyncRequest(
    val secret: String,
    val action: String = "recurringUpsert",
    val recurring: RecurringDto
)

@Serializable
data class RecurringDeleteRequest(
    val secret: String,
    val action: String = "recurringDelete",
    val id: String
)

@Serializable
data class RecurringListRequest(
    val secret: String,
    val action: String = "recurringList"
)

@Serializable
data class RecurringListResponse(
    val ok: Boolean,
    val recurring: List<RecurringDto> = emptyList(),
    val error: String? = null
)

// ---------- Debt & Receivable (Hutang & Piutang) cloud sync ----------

@Serializable
data class DebtDto(
    val id: String = "",
    val tipe: String = "HUTANG",
    val personName: String = "",
    val amount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val tanggal: String = "",
    val dueDate: String = "",
    val akun: String = "Tunai",
    val catatan: String = "",
    val settled: Boolean = false
)

fun DebtEntity.toDto() = DebtDto(
    id = id,
    tipe = DebtType.fromCode(tipe).code,
    personName = personName,
    amount = amount,
    paidAmount = paidAmount,
    tanggal = tanggal,
    dueDate = dueDate,
    akun = akun,
    catatan = catatan,
    settled = settled
)

fun DebtDto.toEntity() = DebtEntity(
    id = id.trim(),
    tipe = DebtType.fromCode(tipe).code,
    personName = personName.trim(),
    amount = amount,
    paidAmount = paidAmount,
    tanggal = com.catalyst.ai.util.normalizeIsoDate(tanggal),
    dueDate = com.catalyst.ai.util.normalizeIsoDate(dueDate),
    akun = akun.ifBlank { "Tunai" },
    catatan = catatan,
    settled = settled || (amount > 0 && paidAmount >= amount)
)

@Serializable
data class DebtSyncRequest(
    val secret: String,
    val action: String = "debtUpsert",
    val debt: DebtDto
)

@Serializable
data class DebtDeleteRequest(
    val secret: String,
    val action: String = "debtDelete",
    val id: String
)

@Serializable
data class DebtListRequest(
    val secret: String,
    val action: String = "debtList"
)

@Serializable
data class DebtListResponse(
    val ok: Boolean,
    val apiVersion: Int = 0,
    val debts: List<DebtDto> = emptyList(),
    val error: String? = null
)
@Serializable
data class DebtPaymentDto(
    val id: String = "",
    val debtId: String = "",
    val tipe: String = "HUTANG",
    val personName: String = "",
    val amount: Double = 0.0,
    val tanggal: String = "",
    val jam: String = "",
    val akun: String = "Tunai",
    val catatan: String = "",
    val linkedTxId: String? = null
)

fun DebtPaymentEntity.toDto(debt: DebtEntity? = null) = DebtPaymentDto(
    id = id,
    debtId = debtId,
    tipe = debt?.debtType?.code ?: DebtType.HUTANG.code,
    personName = debt?.personName.orEmpty(),
    amount = amount,
    tanggal = tanggal,
    jam = jam,
    akun = akun,
    catatan = catatan,
    linkedTxId = linkedTxId
)

fun DebtPaymentDto.toEntity() = DebtPaymentEntity(
    id = id.trim(),
    debtId = debtId.trim(),
    amount = amount,
    tanggal = com.catalyst.ai.util.normalizeIsoDate(tanggal),
    jam = jam,
    akun = akun.ifBlank { "Tunai" },
    catatan = catatan,
    linkedTxId = linkedTxId?.takeIf { it.isNotBlank() }
)

@Serializable
data class DebtPaymentSyncRequest(
    val secret: String,
    val action: String = "debtPaymentUpsert",
    val payment: DebtPaymentDto
)

@Serializable
data class DebtPaymentDeleteRequest(
    val secret: String,
    val action: String = "debtPaymentDelete",
    val id: String
)

@Serializable
data class DebtPaymentListRequest(
    val secret: String,
    val action: String = "debtPaymentList"
)

@Serializable
data class DebtPaymentListResponse(
    val ok: Boolean,
    val payments: List<DebtPaymentDto> = emptyList(),
    val error: String? = null
)

// ---------- Amplop Resepsi & Kasih Kado cloud sync ----------

@Serializable
data class EnvelopeDto(
    val id: String = "",
    val personName: String = "",
    val address: String = "",
    val amount: Double = 0.0,
    val tanggal: String = "",
    val jam: String = "",
    val catatan: String = "",
    val replied: Boolean = false,
    val repliedAt: String = "",
    val linkedGiftId: String = ""
)

fun ReceptionEnvelopeEntity.toDto() = EnvelopeDto(
    id = id,
    personName = personName,
    address = address,
    amount = amount,
    tanggal = tanggal,
    jam = jam,
    catatan = catatan,
    replied = isReplied,
    repliedAt = repliedAt,
    linkedGiftId = linkedGiftId
)

fun EnvelopeDto.toEntity() = ReceptionEnvelopeEntity(
    id = id.trim(),
    personName = personName.trim(),
    address = address.trim(),
    amount = amount,
    tanggal = com.catalyst.ai.util.normalizeIsoDate(tanggal).ifBlank { com.catalyst.ai.util.todayIso() },
    jam = jam,
    catatan = catatan,
    isReplied = replied,
    repliedAt = if (replied && repliedAt.isNotBlank()) com.catalyst.ai.util.normalizeIsoDate(repliedAt) else "",
    linkedGiftId = linkedGiftId.trim()
)

@Serializable
data class EnvelopeSyncRequest(
    val secret: String,
    val action: String = "envelopeUpsert",
    val envelope: EnvelopeDto
)

@Serializable
data class EnvelopeBatchSyncRequest(
    val secret: String,
    val action: String = "envelopeBatchUpsert",
    val envelopes: List<EnvelopeDto>
)

@Serializable
data class EnvelopeDeleteRequest(
    val secret: String,
    val action: String = "envelopeDelete",
    val id: String
)

@Serializable
data class EnvelopeListRequest(
    val secret: String,
    val action: String = "envelopeList"
)

@Serializable
data class EnvelopeListResponse(
    val ok: Boolean,
    val envelopes: List<EnvelopeDto> = emptyList(),
    val error: String? = null
)

@Serializable
data class GiftDto(
    val id: String = "",
    val recipientName: String = "",
    val address: String = "",
    val eventName: String = "Pernikahan",
    val giftType: String = GiftType.MONEY,
    val amount: Double = 0.0,
    val giftDetail: String = "",
    val tanggal: String = "",
    val jam: String = "",
    val catatan: String = "",
    val isReply: Boolean = false,
    val linkedEnvelopeId: String = ""
)

fun ReceptionGiftEntity.toDto() = GiftDto(
    id = id,
    recipientName = recipientName,
    address = address,
    eventName = eventName,
    giftType = giftType,
    amount = amount,
    giftDetail = giftDetail,
    tanggal = tanggal,
    jam = jam,
    catatan = catatan,
    isReply = isReply,
    linkedEnvelopeId = linkedEnvelopeId
)

fun GiftDto.toEntity() = ReceptionGiftEntity(
    id = id.trim(),
    recipientName = recipientName.trim(),
    address = address.trim(),
    eventName = eventName.trim().ifBlank { "Pernikahan" },
    giftType = giftType.trim().ifBlank { GiftType.MONEY },
    amount = amount,
    giftDetail = giftDetail,
    tanggal = com.catalyst.ai.util.normalizeIsoDate(tanggal).ifBlank { com.catalyst.ai.util.todayIso() },
    jam = jam,
    catatan = catatan,
    isReply = isReply,
    linkedEnvelopeId = linkedEnvelopeId.trim()
)

@Serializable
data class GiftSyncRequest(
    val secret: String,
    val action: String = "giftUpsert",
    val gift: GiftDto
)

@Serializable
data class GiftBatchSyncRequest(
    val secret: String,
    val action: String = "giftBatchUpsert",
    val gifts: List<GiftDto>
)

@Serializable
data class GiftDeleteRequest(
    val secret: String,
    val action: String = "giftDelete",
    val id: String
)

@Serializable
data class GiftListRequest(
    val secret: String,
    val action: String = "giftList"
)

@Serializable
data class GiftListResponse(
    val ok: Boolean,
    val gifts: List<GiftDto> = emptyList(),
    val error: String? = null
)

@Serializable
data class DashboardDataRequest(
    val secret: String,
    val action: String = "dashboardData"
)

@Serializable
data class DashboardDataResponse(
    val ok: Boolean,
    val apiVersion: Int = 0,
    val transactions: List<TransactionDto>? = null,
    val budgets: List<BudgetDto>? = null,
    val goals: List<GoalDto>? = null,
    val recurring: List<RecurringDto>? = null,
    val debts: List<DebtDto>? = null,
    val debtPayments: List<DebtPaymentDto>? = null,
    val envelopes: List<EnvelopeDto>? = null,
    val gifts: List<GiftDto>? = null,
    val crypto: List<CryptoAssetDto>? = null,
    val bankPockets: List<BankPocketDto>? = null,
    val bankDeposits: List<BankDepositDto>? = null,
    val businessTransactions: List<BusinessTransactionDto>? = null,
    val creditCards: List<CreditCardDto>? = null,
    val creditInstallments: List<CreditInstallmentDto>? = null,
    val noSpendCheckIns: List<String>? = null,
    val accountPrefs: AccountPrefsDto? = null,
    val error: String? = null
)

// ---------- Crypto Portfolio & Watchlist cloud sync ----------

@Serializable
data class CryptoAssetDto(
    val id: String = "",
    val coinId: String = "",
    val symbol: String = "",
    val name: String = "",
    val quantity: Double = 0.0,
    val avgBuyPriceIdr: Double = 0.0,
    val catatan: String = "",
    val alertHighIdr: Double = 0.0,
    val alertLowIdr: Double = 0.0,
    val alertEnabled: Boolean = false
)

fun CryptoAssetEntity.toDto() = CryptoAssetDto(
    id = id,
    coinId = coinId,
    symbol = symbol,
    name = name,
    quantity = quantity,
    avgBuyPriceIdr = avgBuyPriceIdr,
    catatan = catatan,
    alertHighIdr = alertHighIdr,
    alertLowIdr = alertLowIdr,
    alertEnabled = alertEnabled
)

fun CryptoAssetDto.toEntity() = CryptoAssetEntity(
    id = id.trim(),
    coinId = coinId.trim().lowercase(),
    symbol = symbol.trim().uppercase(),
    name = name.trim(),
    quantity = quantity.coerceAtLeast(0.0),
    avgBuyPriceIdr = avgBuyPriceIdr.coerceAtLeast(0.0),
    catatan = catatan,
    alertHighIdr = alertHighIdr.coerceAtLeast(0.0),
    alertLowIdr = alertLowIdr.coerceAtLeast(0.0),
    alertEnabled = alertEnabled
)

@Serializable
data class CryptoSyncRequest(
    val secret: String,
    val action: String = "cryptoUpsert",
    val crypto: CryptoAssetDto
)

@Serializable
data class CryptoDeleteRequest(
    val secret: String,
    val action: String = "cryptoDelete",
    val id: String
)

@Serializable
data class CryptoListRequest(
    val secret: String,
    val action: String = "cryptoList"
)

@Serializable
data class CryptoListResponse(
    val ok: Boolean,
    val crypto: List<CryptoAssetDto> = emptyList(),
    val error: String? = null
)

// ---------- Bank Pockets & Deposits (Kantong Bank & Deposito) cloud sync ----------

@Serializable
data class BankPocketDto(
    val id: String = "",
    val bankName: String = "",
    val name: String = "",
    val pocketType: String = BankPocketEntity.TYPE_CUSTOM,
    val icon: String = "💰",
    val interestRatePa: Double = 6.25,
    val taxRate: Double = 20.0,
    val payoutDay: Int = 28,
    val autoPostInterest: Boolean = true,
    val lastInterestMonth: String = "",
    val autoTransferEnabled: Boolean = false,
    val autoTransferAmount: Double = 0.0,
    val autoTransferDay: Int = 1,
    val autoTransferSourceAccount: String = "",
    val lastAutoTransferMonth: String = "",
    val targetAmount: Double = 0.0,
    val autoRouteCashback: Boolean = false,
    val active: Boolean = true
)

fun BankPocketEntity.toDto() = BankPocketDto(
    id = id,
    bankName = bankName,
    name = name,
    pocketType = pocketType,
    icon = icon,
    interestRatePa = interestRatePa,
    taxRate = taxRate,
    payoutDay = payoutDay,
    autoPostInterest = autoPostInterest,
    lastInterestMonth = lastInterestMonth,
    autoTransferEnabled = autoTransferEnabled,
    autoTransferAmount = autoTransferAmount,
    autoTransferDay = autoTransferDay,
    autoTransferSourceAccount = autoTransferSourceAccount,
    lastAutoTransferMonth = lastAutoTransferMonth,
    targetAmount = targetAmount,
    autoRouteCashback = autoRouteCashback,
    active = active
)

fun BankPocketDto.toEntity() = BankPocketEntity(
    id = id.trim(),
    bankName = bankName.trim(),
    name = name.trim(),
    pocketType = pocketType.trim().uppercase().ifBlank { BankPocketEntity.TYPE_CUSTOM },
    icon = icon.ifBlank { "💰" },
    interestRatePa = interestRatePa.coerceAtLeast(0.0),
    taxRate = taxRate.coerceIn(0.0, 100.0),
    payoutDay = payoutDay.coerceIn(1, 28),
    autoPostInterest = autoPostInterest,
    lastInterestMonth = com.catalyst.ai.util.normalizeYearMonth(lastInterestMonth),
    autoTransferEnabled = autoTransferEnabled,
    autoTransferAmount = autoTransferAmount.coerceAtLeast(0.0),
    autoTransferDay = autoTransferDay.coerceIn(1, 28),
    autoTransferSourceAccount = autoTransferSourceAccount.trim().ifBlank { bankName.trim() },
    lastAutoTransferMonth = com.catalyst.ai.util.normalizeYearMonth(lastAutoTransferMonth),
    targetAmount = targetAmount.coerceAtLeast(0.0),
    autoRouteCashback = autoRouteCashback,
    active = active
)

@Serializable
data class BankPocketSyncRequest(
    val secret: String,
    val action: String = "pocketUpsert",
    val pocket: BankPocketDto
)

@Serializable
data class BankPocketDeleteRequest(
    val secret: String,
    val action: String = "pocketDelete",
    val id: String
)

@Serializable
data class BankPocketListRequest(
    val secret: String,
    val action: String = "pocketList"
)

@Serializable
data class BankPocketListResponse(
    val ok: Boolean,
    val bankPockets: List<BankPocketDto> = emptyList(),
    val error: String? = null
)

@Serializable
data class BankDepositDto(
    val id: String = "",
    val bankName: String = "",
    val title: String = "",
    val sourceAccount: String = "",
    val principal: Double = 0.0,
    val interestRatePa: Double = 8.25,
    val taxRate: Double = 20.0,
    val tenorDays: Int = 90,
    val tenorLabel: String = "3 Bulan",
    val startDate: String = "",
    val maturityDate: String = "",
    val rolloverMode: String = BankDepositEntity.MODE_LIQUIDATE,
    val status: String = BankDepositEntity.STATUS_ACTIVE,
    val earnedInterestNet: Double = 0.0
)

fun BankDepositEntity.toDto() = BankDepositDto(
    id = id,
    bankName = bankName,
    title = title,
    sourceAccount = sourceAccount,
    principal = principal,
    interestRatePa = interestRatePa,
    taxRate = taxRate,
    tenorDays = tenorDays,
    tenorLabel = tenorLabel,
    startDate = startDate,
    maturityDate = maturityDate,
    rolloverMode = rolloverMode,
    status = status,
    earnedInterestNet = earnedInterestNet
)

fun BankDepositDto.toEntity(): BankDepositEntity {
    val cleanStart = com.catalyst.ai.util.normalizeIsoDate(startDate).ifBlank { com.catalyst.ai.util.todayIso() }
    val safeDays = tenorDays.coerceAtLeast(1)
    val cleanMaturity = com.catalyst.ai.util.normalizeIsoDate(maturityDate)
        .ifBlank { com.catalyst.ai.util.BankVaultCalculator.computeMaturityDate(cleanStart, safeDays) }
    return BankDepositEntity(
        id = id.trim(),
        bankName = bankName.trim(),
        title = title.trim(),
        sourceAccount = sourceAccount.trim().ifBlank { bankName.trim() },
        principal = principal.coerceAtLeast(0.0),
        interestRatePa = interestRatePa.coerceAtLeast(0.0),
        taxRate = taxRate.coerceIn(0.0, 100.0),
        tenorDays = safeDays,
        tenorLabel = tenorLabel.trim().ifBlank { "$safeDays Hari" },
        startDate = cleanStart,
        maturityDate = cleanMaturity,
        rolloverMode = rolloverMode.trim().uppercase().ifBlank { BankDepositEntity.MODE_LIQUIDATE },
        status = status.trim().uppercase().ifBlank { BankDepositEntity.STATUS_ACTIVE },
        earnedInterestNet = earnedInterestNet.coerceAtLeast(0.0)
    )
}

@Serializable
data class BankDepositSyncRequest(
    val secret: String,
    val action: String = "depositUpsert",
    val deposit: BankDepositDto
)

@Serializable
data class BankDepositDeleteRequest(
    val secret: String,
    val action: String = "depositDelete",
    val id: String
)

@Serializable
data class BankDepositListRequest(
    val secret: String,
    val action: String = "depositList"
)

@Serializable
data class BankDepositListResponse(
    val ok: Boolean,
    val bankDeposits: List<BankDepositDto> = emptyList(),
    val error: String? = null
)

@Serializable
data class PushAllDataRequest(
    val secret: String,
    val action: String = "pushAllData",
    val transactions: List<TransactionDto> = emptyList(),
    val budgets: List<BudgetDto> = emptyList(),
    val goals: List<GoalDto> = emptyList(),
    val recurring: List<RecurringDto> = emptyList(),
    val debts: List<DebtDto> = emptyList(),
    val debtPayments: List<DebtPaymentDto> = emptyList(),
    val envelopes: List<EnvelopeDto> = emptyList(),
    val gifts: List<GiftDto> = emptyList(),
    val crypto: List<CryptoAssetDto> = emptyList(),
    val bankPockets: List<BankPocketDto> = emptyList(),
    val bankDeposits: List<BankDepositDto> = emptyList(),
    val businessTransactions: List<BusinessTransactionDto> = emptyList(),
    val creditCards: List<CreditCardDto> = emptyList(),
    val creditInstallments: List<CreditInstallmentDto> = emptyList(),
    val noSpendCheckIns: List<String> = emptyList(),
    val accountPrefs: AccountPrefsDto? = null
)

@Serializable
data class PushAllCounts(
    val transactions: Int = 0,
    val budgets: Int = 0,
    val goals: Int = 0,
    val recurring: Int = 0,
    val debts: Int = 0,
    val debtPayments: Int = 0,
    val envelopes: Int = 0,
    val gifts: Int = 0,
    val crypto: Int = 0,
    val bankPockets: Int = 0,
    val bankDeposits: Int = 0,
    val businessTransactions: Int = 0,
    val creditCards: Int = 0,
    val creditInstallments: Int = 0,
    val noSpendCheckIns: Int = 0
)

@Serializable
data class PushAllDataResponse(
    val ok: Boolean,
    val apiVersion: Int = 0,
    val counts: PushAllCounts? = null,
    val noSpendCheckIns: List<String>? = null,
    val accountPrefs: AccountPrefsDto? = null,
    val error: String? = null
)

@Serializable
data class StreakNoSpendToggleRequest(
    val secret: String,
    val action: String = "streakNoSpendToggle",
    val date: String,
    val enabled: Boolean
)

@Serializable
data class StreakNoSpendSyncRequest(
    val secret: String,
    val action: String = "streakNoSpendSync",
    val dates: List<String>,
    val mode: String = "merge"
)

@Serializable
data class StreakNoSpendResponse(
    val ok: Boolean,
    val apiVersion: Int = 0,
    val noSpendCheckIns: List<String>? = null,
    val error: String? = null
)

@Serializable
data class CustomCategoryDto(
    val name: String = "",
    val svgPath: String = "",
    val iconKey: String = "",
    val emoji: String = "",
    val tintHex: String = "#7C3AED",
    val bgHex: String = "#EDE9FE",
    val createdAt: Long = 0L
)

@Serializable
data class CustomBlockRuleDto(
    val id: String = "",
    val pattern: String = "",
    val appFilter: String = "",
    val createdAt: Long = 0L
)

fun normalizeCustomBlockRules(raw: List<CustomBlockRuleDto>): List<CustomBlockRuleDto> {
    val map = LinkedHashMap<String, CustomBlockRuleDto>()
    raw.forEachIndexed { idx, item ->
        val cleanPat = item.pattern.trim().replace(Regex("""\s+"""), " ").take(120)
        if (cleanPat.length < 2) return@forEachIndexed
        val cleanApp = item.appFilter.trim().take(60)
        val key = "${cleanPat.lowercase()}||${cleanApp.lowercase()}"
        if (key !in map && map.size < 120) {
            map[key] = CustomBlockRuleDto(
                id = item.id.trim().take(64).ifBlank { "blk_${idx + 1}_${item.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis()}" },
                pattern = cleanPat,
                appFilter = cleanApp,
                createdAt = item.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis()
            )
        }
    }
    return map.values.toList()
}

@Serializable
data class AccountPrefsDto(
    val accountOrder: List<String> = emptyList(),
    val addedAccounts: List<String> = emptyList(),
    val customAccountGroups: Map<String, String> = emptyMap(),
    val moneyOrder: List<String> = emptyList(),
    val hiddenMoneySections: List<String> = emptyList(),
    val customCategories: List<CustomCategoryDto> = emptyList(),
    val customBlockRules: List<CustomBlockRuleDto> = emptyList(),
    val updatedAt: Long = 0L
)

@Serializable
data class AccountPrefsSyncRequest(
    val secret: String,
    val action: String = "accountPrefsSync",
    val accountPrefs: AccountPrefsDto,
    val force: Boolean = false
)

@Serializable
data class AccountPrefsSyncResponse(
    val ok: Boolean,
    val apiVersion: Int = 0,
    val accountPrefs: AccountPrefsDto? = null,
    val error: String? = null
)

@Serializable
data class ResetAllDataRequest(
    val secret: String,
    val action: String = "resetAllData",
    val includeReception: Boolean = false,
    val resetAccountPrefs: Boolean = false
)

@Serializable
data class ResetAllDataResponse(
    val ok: Boolean,
    val apiVersion: Int = 0,
    val includeReception: Boolean = false,
    val totalCleared: Int = 0,
    val error: String? = null
)

// ---------- Mode Bisnis (TransaksiBisnis) cloud sync ----------

@Serializable
data class BusinessTransactionDto(
    val id: String = "",
    val tanggal: String = "",
    val jam: String = "",
    val jenis: String = BusinessTxType.PENJUALAN.code,
    val kategori: String = "",
    val deskripsi: String = "",
    val pihak: String = "",
    val jumlah: Double = 0.0,
    val akunKas: String = "Kas Tunai Toko",
    val sumber: String = "manual"
)

fun BusinessTransactionEntity.toDto() = BusinessTransactionDto(
    id = id,
    tanggal = tanggal,
    jam = jam,
    jenis = BusinessTxType.fromCode(jenis).code,
    kategori = kategori,
    deskripsi = deskripsi,
    pihak = pihak,
    jumlah = jumlah,
    akunKas = akunKas,
    sumber = sumber
)

fun BusinessTransactionDto.toEntity(): BusinessTransactionEntity {
    val type = BusinessTxType.fromCode(jenis)
    return BusinessTransactionEntity(
        id = id.trim(),
        tanggal = com.catalyst.ai.util.sanitizeIsoDate(tanggal, com.catalyst.ai.util.todayIso()),
        jam = jam.trim(),
        jenis = type.code,
        kategori = kategori.trim().ifBlank { BusinessCategories.defaultFor(type) },
        deskripsi = deskripsi.trim(),
        pihak = pihak.trim(),
        jumlah = jumlah.coerceAtLeast(0.0),
        akunKas = akunKas.trim().ifBlank { BusinessCashAccounts.defaults.first() },
        sumber = sumber.trim().ifBlank { "manual" }
    )
}

@Serializable
data class BusinessSyncRequest(
    val secret: String,
    val action: String = "businessUpsert",
    val businessTransaction: BusinessTransactionDto
)

@Serializable
data class BusinessBatchSyncRequest(
    val secret: String,
    val action: String = "businessBatchUpsert",
    val businessTransactions: List<BusinessTransactionDto>
)

@Serializable
data class BusinessDeleteRequest(
    val secret: String,
    val action: String = "businessDelete",
    val id: String
)

@Serializable
data class BusinessListRequest(
    val secret: String,
    val action: String = "businessList"
)

@Serializable
data class BusinessListResponse(
    val ok: Boolean,
    val apiVersion: Int = 0,
    val businessTransactions: List<BusinessTransactionDto> = emptyList(),
    val error: String? = null
)

// ---------- Kartu Kredit & PayLater cloud sync (API v14) ----------

@Serializable
data class CreditCardDto(
    val id: String = "",
    val name: String = "",
    val issuer: String = "",
    val cardType: String = CreditCardEntity.TYPE_CREDIT_CARD,
    val lastFour: String = "",
    val creditLimit: Double = 0.0,
    val billingDay: Int = 15,
    val dueDay: Int = 5,
    val linkedAccount: String = "",
    val accentHex: String = "#1E3A8A",
    val active: Boolean = true
)

fun CreditCardEntity.toDto() = CreditCardDto(
    id = id,
    name = name,
    issuer = issuer,
    cardType = cardType,
    lastFour = lastFour,
    creditLimit = creditLimit,
    billingDay = billingDay,
    dueDay = dueDay,
    linkedAccount = effectiveAccount,
    accentHex = accentHex,
    active = active
)

fun CreditCardDto.toEntity() = CreditCardEntity(
    id = id.trim(),
    name = name.trim().take(60),
    issuer = issuer.trim().take(40),
    cardType = cardType.trim().uppercase().ifBlank { CreditCardEntity.TYPE_CREDIT_CARD },
    lastFour = lastFour.filter(Char::isDigit).takeLast(4),
    creditLimit = creditLimit.coerceAtLeast(0.0),
    billingDay = billingDay.coerceIn(1, 28),
    dueDay = dueDay.coerceIn(1, 28),
    linkedAccount = linkedAccount.trim().ifBlank { name.trim().ifBlank { "Kartu Kredit" } },
    accentHex = accentHex.trim().ifBlank { "#1E3A8A" },
    active = active
)

@Serializable
data class CreditCardSyncRequest(
    val secret: String,
    val action: String = "creditCardUpsert",
    val creditCard: CreditCardDto
)

@Serializable
data class CreditCardDeleteRequest(
    val secret: String,
    val action: String = "creditCardDelete",
    val id: String
)

@Serializable
data class CreditInstallmentDto(
    val id: String = "",
    val cardId: String = "",
    val title: String = "",
    val totalAmount: Double = 0.0,
    val tenorMonths: Int = 3,
    val paidMonths: Int = 0,
    val monthlyAmount: Double = 0.0,
    val interestRateMonthly: Double = 0.0,
    val startDate: String = "",
    val catatan: String = "",
    val active: Boolean = true
)

fun CreditInstallmentEntity.toDto() = CreditInstallmentDto(
    id = id,
    cardId = cardId,
    title = title,
    totalAmount = totalAmount,
    tenorMonths = safeTenor,
    paidMonths = safePaid,
    monthlyAmount = effectiveMonthly,
    interestRateMonthly = interestRateMonthly,
    startDate = startDate,
    catatan = catatan,
    active = active
)

fun CreditInstallmentDto.toEntity(): CreditInstallmentEntity {
    val safeTenor = tenorMonths.coerceIn(1, 120)
    val safePaid = paidMonths.coerceIn(0, safeTenor)
    val safeTotal = totalAmount.coerceAtLeast(0.0)
    val safeMonthly = if (monthlyAmount > 0.0) monthlyAmount else (safeTotal / safeTenor)
    return CreditInstallmentEntity(
        id = id.trim(),
        cardId = cardId.trim(),
        title = title.trim().take(80),
        totalAmount = safeTotal,
        tenorMonths = safeTenor,
        paidMonths = safePaid,
        monthlyAmount = safeMonthly,
        interestRateMonthly = interestRateMonthly.coerceAtLeast(0.0),
        startDate = com.catalyst.ai.util.normalizeIsoDate(startDate).ifBlank { com.catalyst.ai.util.todayIso() },
        catatan = catatan.trim().take(160),
        active = active
    )
}

@Serializable
data class CreditInstallmentSyncRequest(
    val secret: String,
    val action: String = "creditInstallmentUpsert",
    val creditInstallment: CreditInstallmentDto
)

@Serializable
data class CreditInstallmentDeleteRequest(
    val secret: String,
    val action: String = "creditInstallmentDelete",
    val id: String
)

// ---------- Google Drive Receipt Photo sync (API v14) ----------

@Serializable
data class UploadReceiptPhotoRequest(
    val secret: String,
    val action: String = "uploadReceiptPhoto",
    val txId: String,
    val fileName: String,
    val mimeType: String = "image/jpeg",
    val base64: String
)

@Serializable
data class UploadReceiptPhotoResponse(
    val ok: Boolean,
    val apiVersion: Int = 0,
    val fileId: String = "",
    val fileName: String = "",
    val sizeBytes: Long = 0L,
    val error: String? = null
)

@Serializable
data class GetReceiptPhotoRequest(
    val secret: String,
    val action: String = "getReceiptPhoto",
    val fileId: String
)

@Serializable
data class GetReceiptPhotoResponse(
    val ok: Boolean,
    val apiVersion: Int = 0,
    val fileId: String = "",
    val mimeType: String = "image/jpeg",
    val base64: String = "",
    val error: String? = null
)

@Serializable
data class DeleteReceiptPhotoRequest(
    val secret: String,
    val action: String = "deleteReceiptPhoto",
    val fileId: String
)