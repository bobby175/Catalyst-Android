package com.catalyst.ai.network

import android.util.Log
import com.catalyst.ai.data.DashboardDataRequest
import com.catalyst.ai.data.DashboardDataResponse
import com.catalyst.ai.data.DeleteRequest
import com.catalyst.ai.data.SetSecretRequest
import com.catalyst.ai.data.BalanceSnapshot
import com.catalyst.ai.data.BankDepositDeleteRequest
import com.catalyst.ai.data.BankDepositDto
import com.catalyst.ai.data.BankDepositListRequest
import com.catalyst.ai.data.BankDepositListResponse
import com.catalyst.ai.data.BankDepositSyncRequest
import com.catalyst.ai.data.BankPocketDeleteRequest
import com.catalyst.ai.data.BankPocketDto
import com.catalyst.ai.data.BankPocketListRequest
import com.catalyst.ai.data.BankPocketListResponse
import com.catalyst.ai.data.BankPocketSyncRequest
import com.catalyst.ai.data.BudgetDeleteRequest
import com.catalyst.ai.data.BudgetDto
import com.catalyst.ai.data.BudgetListRequest
import com.catalyst.ai.data.BudgetListResponse
import com.catalyst.ai.data.BudgetSyncRequest
import com.catalyst.ai.data.BusinessBatchSyncRequest
import com.catalyst.ai.data.BusinessDeleteRequest
import com.catalyst.ai.data.BusinessListRequest
import com.catalyst.ai.data.BusinessListResponse
import com.catalyst.ai.data.BusinessSyncRequest
import com.catalyst.ai.data.BusinessTransactionDto
import com.catalyst.ai.data.CreditCardDeleteRequest
import com.catalyst.ai.data.CreditCardDto
import com.catalyst.ai.data.CreditCardSyncRequest
import com.catalyst.ai.data.CreditInstallmentDeleteRequest
import com.catalyst.ai.data.CreditInstallmentDto
import com.catalyst.ai.data.CreditInstallmentSyncRequest
import com.catalyst.ai.data.CryptoAssetDto
import com.catalyst.ai.data.CryptoDeleteRequest
import com.catalyst.ai.data.CryptoListRequest
import com.catalyst.ai.data.CryptoListResponse
import com.catalyst.ai.data.CryptoSyncRequest
import com.catalyst.ai.data.DeleteReceiptPhotoRequest
import com.catalyst.ai.data.GetReceiptPhotoRequest
import com.catalyst.ai.data.GetReceiptPhotoResponse
import com.catalyst.ai.data.UploadReceiptPhotoRequest
import com.catalyst.ai.data.UploadReceiptPhotoResponse
import com.catalyst.ai.data.DebtDeleteRequest
import com.catalyst.ai.data.DebtDto
import com.catalyst.ai.data.DebtListRequest
import com.catalyst.ai.data.DebtListResponse
import com.catalyst.ai.data.DebtPaymentDeleteRequest
import com.catalyst.ai.data.DebtPaymentDto
import com.catalyst.ai.data.DebtPaymentListRequest
import com.catalyst.ai.data.DebtPaymentListResponse
import com.catalyst.ai.data.DebtPaymentSyncRequest
import com.catalyst.ai.data.DebtSyncRequest
import com.catalyst.ai.data.EnvelopeBatchSyncRequest
import com.catalyst.ai.data.EnvelopeDeleteRequest
import com.catalyst.ai.data.EnvelopeDto
import com.catalyst.ai.data.EnvelopeListRequest
import com.catalyst.ai.data.EnvelopeListResponse
import com.catalyst.ai.data.EnvelopeSyncRequest
import com.catalyst.ai.data.GiftBatchSyncRequest
import com.catalyst.ai.data.GiftDeleteRequest
import com.catalyst.ai.data.GiftDto
import com.catalyst.ai.data.GiftListRequest
import com.catalyst.ai.data.GiftListResponse
import com.catalyst.ai.data.GiftSyncRequest
import com.catalyst.ai.data.GoalDeleteRequest
import com.catalyst.ai.data.GoalDto
import com.catalyst.ai.data.GoalListRequest
import com.catalyst.ai.data.GoalListResponse
import com.catalyst.ai.data.GoalSyncRequest
import com.catalyst.ai.data.PushAllDataRequest
import com.catalyst.ai.data.PushAllDataResponse
import com.catalyst.ai.data.ResetAllDataRequest
import com.catalyst.ai.data.ResetAllDataResponse
import com.catalyst.ai.data.RecurringDeleteRequest
import com.catalyst.ai.data.RecurringDto
import com.catalyst.ai.data.RecurringListRequest
import com.catalyst.ai.data.RecurringListResponse
import com.catalyst.ai.data.RecurringSyncRequest
import com.catalyst.ai.data.SetSecretResponse
import com.catalyst.ai.data.AccountPrefsDto
import com.catalyst.ai.data.AccountPrefsSyncRequest
import com.catalyst.ai.data.AccountPrefsSyncResponse
import com.catalyst.ai.data.SetupTelegramBotRequest
import com.catalyst.ai.data.SettingsRepository
import com.catalyst.ai.data.StreakNoSpendResponse
import com.catalyst.ai.data.StreakNoSpendSyncRequest
import com.catalyst.ai.data.StreakNoSpendToggleRequest
import com.catalyst.ai.data.TelegramCreds
import com.catalyst.ai.data.TransactionDto
import com.catalyst.ai.data.TransferPayload
import com.catalyst.ai.data.UpdateRequest
import com.catalyst.ai.data.WebhookListRequest
import com.catalyst.ai.data.WebhookListResponse
import com.catalyst.ai.data.WebhookRequest
import com.catalyst.ai.data.WebhookResponse
import com.catalyst.ai.data.TransferRequest
import com.catalyst.ai.data.TransferResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class WebhookClient(
    private val http: OkHttpClient,
    private val json: Json,
    private val settings: SettingsRepository
) {
    val isConfigured: Boolean
        get() = settings.get().isConfigured

    suspend fun send(tx: TransactionDto, balances: BalanceSnapshot? = null, notify: Boolean = true): WebhookResponse = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)

        val tg = if (s.hasTelegram) TelegramCreds(s.telegramToken, s.telegramChatId) else null
        val body = json.encodeToString(
            WebhookRequest(secret = s.webhookSecret, transaction = tx, telegram = tg, notify = notify, balances = balances)
        ).toRequestBody("application/json".toMediaType())

        val resp = post(s.webhookUrl, body, parseAs = { json.decodeFromString<WebhookResponse>(it) }, fallback = { code, raw ->
            WebhookResponse(ok = false, error = friendlyPayloadError(s.webhookUrl, code, raw))
        })
        // Backend menolak (mis. secret salah / error Sheet) → biarkan transaksi tetap "pending"
        // supaya dicoba lagi, jangan ditandai tersinkron padahal belum masuk Sheet.
        if (!resp.ok) throw IOException(resp.error ?: "Gagal menyimpan ke cloud")
        resp
    }

    suspend fun fetchAll(): List<TransactionDto> = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)

        val body = json.encodeToString(WebhookListRequest(secret = s.webhookSecret, action = "list"))
            .toRequestBody("application/json".toMediaType())

        val resp: WebhookListResponse = post(s.webhookUrl, body, parseAs = {
            json.decodeFromString<WebhookListResponse>(it)
        }, fallback = { code, raw ->
            WebhookListResponse(ok = false, transactions = emptyList(), error = friendlyPayloadError(s.webhookUrl, code, raw))
        })

        if (!resp.ok) throw IOException(resp.error ?: "Gagal memuat data dari cloud")
        resp.transactions
    }

    /** Tarik semua dataset (transaksi, budget, goal, rutin, hutang, cicilan, resepsi) dalam 1 request. */
    suspend fun fetchDashboardData(): DashboardDataResponse = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val cleanUrl = normalizeUrl(s.webhookUrl)
        val tag = shortDeploymentTag(cleanUrl)

        val body = json.encodeToString(DashboardDataRequest(secret = s.webhookSecret))
            .toRequestBody("application/json".toMediaType())

        val req = Request.Builder().url(cleanUrl).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val errMsg = friendlyPayloadError(cleanUrl, resp.code, text)
                Log.w(LOG_TAG, "dashboardData HTTP ${resp.code} ($tag): $errMsg")
                throw IOException("Dashboard HTTP ${resp.code}: $errMsg")
            }
            val parsed = parseDashboardData(text) ?: run {
                val errMsg = friendlyPayloadError(cleanUrl, resp.code, text)
                Log.w(LOG_TAG, "dashboardData unparseable ($tag): $errMsg")
                throw IOException(errMsg)
            }
            if (!parsed.ok) {
                Log.w(LOG_TAG, "dashboardData ok=false v${parsed.apiVersion} ($tag): ${parsed.error}")
                throw IOException(parsed.error ?: "Gagal memuat dashboardData")
            }
            Log.i(
                LOG_TAG,
                "dashboardData ok=true v${parsed.apiVersion} ($tag): tx=${parsed.transactions?.size}, debts=${parsed.debts?.size}, pay=${parsed.debtPayments?.size}"
            )
            parsed
        }
    }

    private inline fun <reified T> decodeListField(obj: JsonObject, key: String): List<T>? {
        val el = obj[key] ?: return null
        if (el is JsonNull) return null
        val arr = el as? JsonArray ?: return null
        return arr.mapNotNull { item ->
            runCatching { json.decodeFromJsonElement<T>(item) }.getOrNull()
        }
    }

    /**
     * Parse DashboardDataResponse secara per-elemen: jika satu baris di salah satu sheet
     * memiliki tipe data tak terduga (mis. sheet lama), array lainnya tetap berhasil diparse utuh.
     */
    private fun parseDashboardData(text: String): DashboardDataResponse? {
        val obj = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return null
        val ok = obj["ok"]?.jsonPrimitive?.booleanOrNull ?: false
        val apiVer = obj["apiVersion"]?.jsonPrimitive?.intOrNull ?: 0
        val err = obj["error"]?.jsonPrimitive?.contentOrNull
        if (!ok) return DashboardDataResponse(ok = false, apiVersion = apiVer, error = err)

        return DashboardDataResponse(
            ok = true,
            apiVersion = apiVer,
            transactions = decodeListField<TransactionDto>(obj, "transactions"),
            budgets = decodeListField<BudgetDto>(obj, "budgets"),
            goals = decodeListField<GoalDto>(obj, "goals"),
            recurring = decodeListField<RecurringDto>(obj, "recurring"),
            debts = decodeListField<DebtDto>(obj, "debts"),
            debtPayments = decodeListField<DebtPaymentDto>(obj, "debtPayments"),
            envelopes = decodeListField<EnvelopeDto>(obj, "envelopes"),
            gifts = decodeListField<GiftDto>(obj, "gifts"),
            crypto = decodeListField<CryptoAssetDto>(obj, "crypto"),
            bankPockets = decodeListField<BankPocketDto>(obj, "bankPockets"),
            bankDeposits = decodeListField<BankDepositDto>(obj, "bankDeposits"),
            businessTransactions = decodeListField<BusinessTransactionDto>(obj, "businessTransactions"),
            noSpendCheckIns = decodeListField<String>(obj, "noSpendCheckIns"),
            accountPrefs = obj["accountPrefs"]?.takeUnless { it is JsonNull }?.let { el ->
                runCatching { json.decodeFromJsonElement<AccountPrefsDto>(el) }.getOrNull()
            }
        )
    }

    suspend fun sendTransfer(payload: TransferPayload, balances: BalanceSnapshot? = null, notify: Boolean = true): TransferResponse = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)

        val tg = if (s.hasTelegram) TelegramCreds(s.telegramToken, s.telegramChatId) else null
        val body = json.encodeToString(
            TransferRequest(secret = s.webhookSecret, transfer = payload, telegram = tg, notify = notify, balances = balances)
        ).toRequestBody("application/json".toMediaType())

        val resp = post(s.webhookUrl, body, parseAs = {
            json.decodeFromString<TransferResponse>(it)
        }, fallback = { code, raw -> TransferResponse(ok = false, error = friendlyPayloadError(s.webhookUrl, code, raw)) })

        if (!resp.ok) throw IOException(resp.error ?: "Gagal melakukan transfer")
        resp
    }

    suspend fun update(tx: TransactionDto): WebhookResponse = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val body = json.encodeToString(UpdateRequest(secret = s.webhookSecret, transaction = tx))
            .toRequestBody("application/json".toMediaType())
        val resp = post(s.webhookUrl, body, parseAs = { json.decodeFromString<WebhookResponse>(it) }, fallback = { code, raw ->
            WebhookResponse(ok = false, error = friendlyPayloadError(s.webhookUrl, code, raw))
        })
        if (!resp.ok) throw IOException(resp.error ?: "Gagal update")
        resp
    }

    suspend fun delete(id: String): WebhookResponse = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val body = json.encodeToString(DeleteRequest(secret = s.webhookSecret, id = id))
            .toRequestBody("application/json".toMediaType())
        val resp = post(s.webhookUrl, body, parseAs = { json.decodeFromString<WebhookResponse>(it) }, fallback = { code, raw ->
            WebhookResponse(ok = false, error = friendlyPayloadError(s.webhookUrl, code, raw))
        })
        if (!resp.ok) throw IOException(resp.error ?: "Gagal hapus")
        resp
    }

    private fun checkActionOk(url: String, body: okhttp3.RequestBody): Boolean = runCatching {
        val cleanUrl = normalizeUrl(url)
        val tag = shortDeploymentTag(cleanUrl)
        val req = Request.Builder().url(cleanUrl).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                Log.w(LOG_TAG, "postAction HTTP ${resp.code} ($tag)")
                return@use false
            }
            val parsed = json.decodeFromString<WebhookResponse>(text)
            if (!parsed.ok) {
                Log.w(LOG_TAG, "postAction ok=false ($tag): ${parsed.error}")
            }
            parsed.ok
        }
    }.onFailure { e ->
        Log.w(LOG_TAG, "postAction exception (${shortDeploymentTag(url)}): ${e.message}")
    }.getOrDefault(false)

    suspend fun pushAllData(buildBody: (secret: String) -> PushAllDataRequest): PushAllDataResponse =
        withContext(Dispatchers.IO) {
            val s = settings.get()
            ensureConfigured(s.webhookUrl)
            val cleanUrl = normalizeUrl(s.webhookUrl)
            val tag = shortDeploymentTag(cleanUrl)
            val body = json.encodeToString(buildBody(s.webhookSecret))
                .toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url(cleanUrl).post(body).build()
            http.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = friendlyPayloadError(cleanUrl, resp.code, text)
                    Log.w(LOG_TAG, "pushAllData HTTP ${resp.code} ($tag): $errMsg")
                    throw IOException("Push HTTP ${resp.code}: $errMsg")
                }
                val parsed = runCatching { json.decodeFromString<PushAllDataResponse>(text) }
                    .getOrElse { e -> throw IOException(friendlyPayloadError(cleanUrl, resp.code, text, e)) }
                if (!parsed.ok) {
                    Log.w(LOG_TAG, "pushAllData ok=false ($tag): ${parsed.error}")
                    throw IOException(parsed.error ?: "Gagal mengunggah semua data ke Google Sheet")
                }
                Log.i(LOG_TAG, "pushAllData ok=true v${parsed.apiVersion} ($tag): ${parsed.counts}")
                parsed
            }
        }

    private inline fun <reified T> postMainJson(buildBody: (secret: String) -> T): Boolean {
        val s = settings.get()
        if (!s.isConfigured) return false
        val body = json.encodeToString(buildBody(s.webhookSecret))
            .toRequestBody("application/json".toMediaType())
        return checkActionOk(s.webhookUrl, body)
    }

    // ---------- Budget & Goal cloud sync (wajib cek ok=true agar gagal tidak dianggap sukses) ----------

    suspend fun syncBudget(b: BudgetDto): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> BudgetSyncRequest(secret = sec, budget = b) }
    }

    suspend fun deleteBudget(id: String): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> BudgetDeleteRequest(secret = sec, id = id) }
    }

    suspend fun syncGoal(g: GoalDto): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> GoalSyncRequest(secret = sec, goal = g) }
    }

    suspend fun deleteGoal(id: String): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> GoalDeleteRequest(secret = sec, id = id) }
    }

    suspend fun fetchBudgets(): List<BudgetDto> = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val cleanUrl = normalizeUrl(s.webhookUrl)
        val body = json.encodeToString(BudgetListRequest(secret = s.webhookSecret))
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(cleanUrl).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Budget list ${resp.code}: ${friendlyPayloadError(cleanUrl, resp.code, text)}")
            val parsed = runCatching { json.decodeFromString<BudgetListResponse>(text) }
                .getOrElse { e -> throw IOException(friendlyPayloadError(cleanUrl, resp.code, text, e)) }
            if (!parsed.ok) throw IOException(parsed.error ?: "Gagal memuat budget")
            parsed.budgets
        }
    }

    suspend fun fetchGoals(): List<GoalDto> = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val cleanUrl = normalizeUrl(s.webhookUrl)
        val body = json.encodeToString(GoalListRequest(secret = s.webhookSecret))
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(cleanUrl).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Goal list ${resp.code}: ${friendlyPayloadError(cleanUrl, resp.code, text)}")
            val parsed = runCatching { json.decodeFromString<GoalListResponse>(text) }
                .getOrElse { e -> throw IOException(friendlyPayloadError(cleanUrl, resp.code, text, e)) }
            if (!parsed.ok) throw IOException(parsed.error ?: "Gagal memuat goal")
            parsed.goals
        }
    }

    suspend fun syncRecurring(r: RecurringDto): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> RecurringSyncRequest(secret = sec, recurring = r) }
    }

    suspend fun deleteRecurring(id: String): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> RecurringDeleteRequest(secret = sec, id = id) }
    }

    /**
     * Ambil aturan berulang dari cloud. Melempar exception kalau gagal (jaringan, HTTP error,
     * respons tidak valid, atau ok=false) supaya pemanggil bisa membedakan "gagal" dari
     * "memang kosong" — penting karena hasil kosong dipakai untuk menghapus aturan lokal.
     */
    suspend fun fetchRecurring(): List<RecurringDto> = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val body = json.encodeToString(RecurringListRequest(secret = s.webhookSecret))
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(normalizeUrl(s.webhookUrl)).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Recurring list ${resp.code}: ${friendlyPayloadError(s.webhookUrl, resp.code, text)}")
            val parsed = runCatching { json.decodeFromString<RecurringListResponse>(text) }
                .getOrElse { e -> throw IOException(friendlyPayloadError(s.webhookUrl, resp.code, text, e)) }
            if (!parsed.ok) throw IOException(parsed.error ?: "Gagal memuat transaksi berulang")
            parsed.recurring
        }
    }

    // ---------- Debt & Receivable (Hutang & Piutang) cloud sync ----------

    suspend fun syncDebt(d: DebtDto): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> DebtSyncRequest(secret = sec, debt = d) }
    }

    suspend fun deleteDebt(id: String): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> DebtDeleteRequest(secret = sec, id = id) }
    }

    suspend fun fetchDebts(): List<DebtDto> = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val body = json.encodeToString(DebtListRequest(secret = s.webhookSecret))
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(normalizeUrl(s.webhookUrl)).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Debt list ${resp.code}: ${friendlyPayloadError(s.webhookUrl, resp.code, text)}")
            val parsed = runCatching { json.decodeFromString<DebtListResponse>(text) }
                .getOrElse { e -> throw IOException(friendlyPayloadError(s.webhookUrl, resp.code, text, e)) }
            if (!parsed.ok) throw IOException(parsed.error ?: "Gagal memuat data hutang")
            parsed.debts
        }
    }

    suspend fun syncDebtPayment(p: DebtPaymentDto): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> DebtPaymentSyncRequest(secret = sec, payment = p) }
    }

    suspend fun deleteDebtPayment(id: String): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> DebtPaymentDeleteRequest(secret = sec, id = id) }
    }

    // ---------- Crypto Portfolio & Watchlist cloud sync ----------

    suspend fun syncCrypto(c: CryptoAssetDto): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> CryptoSyncRequest(secret = sec, crypto = c) }
    }

    suspend fun deleteCrypto(id: String): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> CryptoDeleteRequest(secret = sec, id = id) }
    }

    suspend fun fetchCrypto(): List<CryptoAssetDto> = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val cleanUrl = normalizeUrl(s.webhookUrl)
        val body = json.encodeToString(CryptoListRequest(secret = s.webhookSecret))
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(cleanUrl).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Crypto list ${resp.code}: ${friendlyPayloadError(cleanUrl, resp.code, text)}")
            val parsed = runCatching { json.decodeFromString<CryptoListResponse>(text) }
                .getOrElse { e -> throw IOException(friendlyPayloadError(cleanUrl, resp.code, text, e)) }
            if (!parsed.ok) throw IOException(parsed.error ?: "Gagal memuat data crypto")
            parsed.crypto
        }
    }

    // ---------- Bank Pockets & Deposits (Kantong Bank & Deposito) cloud sync ----------

    suspend fun syncPocket(p: BankPocketDto): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> BankPocketSyncRequest(secret = sec, pocket = p) }
    }

    suspend fun deletePocket(id: String): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> BankPocketDeleteRequest(secret = sec, id = id) }
    }

    // ---------- Kartu Kredit & PayLater cloud sync (API v14) ----------

    suspend fun syncCreditCard(card: CreditCardDto): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> CreditCardSyncRequest(secret = sec, creditCard = card) }
    }

    suspend fun deleteCreditCard(id: String): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> CreditCardDeleteRequest(secret = sec, id = id) }
    }

    suspend fun syncCreditInstallment(item: CreditInstallmentDto): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> CreditInstallmentSyncRequest(secret = sec, creditInstallment = item) }
    }

    suspend fun deleteCreditInstallment(id: String): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> CreditInstallmentDeleteRequest(secret = sec, id = id) }
    }

    // ---------- Google Drive Receipt Photo sync (API v14) ----------

    suspend fun uploadReceiptPhoto(
        txId: String,
        base64: String,
        fileName: String = "struk_$txId.jpg"
    ): UploadReceiptPhotoResponse = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val body = json.encodeToString(
            UploadReceiptPhotoRequest(
                secret = s.webhookSecret,
                txId = txId,
                fileName = fileName,
                base64 = base64
            )
        ).toRequestBody("application/json".toMediaType())
        val resp = post(s.webhookUrl, body, parseAs = {
            json.decodeFromString<UploadReceiptPhotoResponse>(it)
        }, fallback = { code, raw ->
            UploadReceiptPhotoResponse(ok = false, error = friendlyPayloadError(s.webhookUrl, code, raw))
        })
        if (!resp.ok) throw IOException(resp.error ?: "Gagal mengunggah foto struk ke Google Drive")
        resp
    }

    suspend fun getReceiptPhoto(fileId: String): GetReceiptPhotoResponse = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val body = json.encodeToString(
            GetReceiptPhotoRequest(secret = s.webhookSecret, fileId = fileId)
        ).toRequestBody("application/json".toMediaType())
        val resp = post(s.webhookUrl, body, parseAs = {
            json.decodeFromString<GetReceiptPhotoResponse>(it)
        }, fallback = { code, raw ->
            GetReceiptPhotoResponse(ok = false, error = friendlyPayloadError(s.webhookUrl, code, raw))
        })
        if (!resp.ok) throw IOException(resp.error ?: "Gagal memuat foto struk dari Google Drive")
        resp
    }

    suspend fun deleteReceiptPhoto(fileId: String): Boolean = withContext(Dispatchers.IO) {
        if (fileId.isBlank()) return@withContext false
        postMainJson { sec -> DeleteReceiptPhotoRequest(secret = sec, fileId = fileId) }
    }

    suspend fun fetchPockets(): List<BankPocketDto> = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val cleanUrl = normalizeUrl(s.webhookUrl)
        val body = json.encodeToString(BankPocketListRequest(secret = s.webhookSecret))
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(cleanUrl).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Pocket list ${resp.code}: ${friendlyPayloadError(cleanUrl, resp.code, text)}")
            val parsed = runCatching { json.decodeFromString<BankPocketListResponse>(text) }
                .getOrElse { e -> throw IOException(friendlyPayloadError(cleanUrl, resp.code, text, e)) }
            if (!parsed.ok) throw IOException(parsed.error ?: "Gagal memuat data kantong bank")
            parsed.bankPockets
        }
    }

    suspend fun syncDeposit(d: BankDepositDto): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> BankDepositSyncRequest(secret = sec, deposit = d) }
    }

    suspend fun deleteDeposit(id: String): Boolean = withContext(Dispatchers.IO) {
        postMainJson { sec -> BankDepositDeleteRequest(secret = sec, id = id) }
    }

    suspend fun fetchDeposits(): List<BankDepositDto> = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val cleanUrl = normalizeUrl(s.webhookUrl)
        val body = json.encodeToString(BankDepositListRequest(secret = s.webhookSecret))
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(cleanUrl).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Deposit list ${resp.code}: ${friendlyPayloadError(cleanUrl, resp.code, text)}")
            val parsed = runCatching { json.decodeFromString<BankDepositListResponse>(text) }
                .getOrElse { e -> throw IOException(friendlyPayloadError(cleanUrl, resp.code, text, e)) }
            if (!parsed.ok) throw IOException(parsed.error ?: "Gagal memuat data deposito")
            parsed.bankDeposits
        }
    }

    /** Tersedia backend untuk amplop resepsi & kasih kado (pakai backend khusus jika diisi, selain itu ikut backend utama). */
    val isEnvelopeConfigured: Boolean get() = settings.get().isEnvelopeCloudConfigured

    /** Tersedia backend untuk Mode Bisnis (pakai backend khusus jika diisi, selain itu ikut backend utama). */
    val isBusinessConfigured: Boolean get() = settings.get().isBusinessCloudConfigured

    private inline fun <reified T> postBusinessJson(buildBody: (secret: String) -> T): Boolean {
        val s = settings.get()
        val targetUrl = s.effectiveBusinessUrl()
        val targetSecret = s.effectiveBusinessSecret()
        if (targetUrl.isBlank() || targetSecret.isBlank()) return false
        val body = json.encodeToString(buildBody(targetSecret))
            .toRequestBody("application/json".toMediaType())
        return checkActionOk(targetUrl, body)
    }

    suspend fun syncBusinessTx(item: BusinessTransactionDto): Boolean = withContext(Dispatchers.IO) {
        postBusinessJson { sec -> BusinessSyncRequest(secret = sec, businessTransaction = item) }
    }

    suspend fun syncBusinessBatch(list: List<BusinessTransactionDto>): Boolean = withContext(Dispatchers.IO) {
        if (list.isEmpty()) return@withContext true
        postBusinessJson { sec -> BusinessBatchSyncRequest(secret = sec, businessTransactions = list) }
    }

    suspend fun deleteBusinessTx(id: String): Boolean = withContext(Dispatchers.IO) {
        postBusinessJson { sec -> BusinessDeleteRequest(secret = sec, id = id) }
    }

    suspend fun fetchBusinessTxs(): List<BusinessTransactionDto> = withContext(Dispatchers.IO) {
        val s = settings.get()
        val targetUrl = normalizeUrl(s.effectiveBusinessUrl())
        val targetSecret = s.effectiveBusinessSecret()
        ensureConfigured(targetUrl)
        val body = json.encodeToString(BusinessListRequest(secret = targetSecret))
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(targetUrl).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Business list ${resp.code}: ${friendlyPayloadError(targetUrl, resp.code, text)}")
            val parsed = runCatching { json.decodeFromString<BusinessListResponse>(text) }
                .getOrElse { e -> throw IOException(friendlyPayloadError(targetUrl, resp.code, text, e)) }
            if (!parsed.ok) throw IOException(parsed.error ?: "Gagal memuat data bisnis")
            parsed.businessTransactions
        }
    }

    private inline fun <reified T> postEnvelopeJson(buildBody: (secret: String) -> T): Boolean {
        val s = settings.get()
        val targetUrl = s.effectiveEnvelopeUrl()
        val targetSecret = s.effectiveEnvelopeSecret()
        if (targetUrl.isBlank() || targetSecret.isBlank()) return false
        val body = json.encodeToString(buildBody(targetSecret))
            .toRequestBody("application/json".toMediaType())
        return checkActionOk(targetUrl, body)
    }

    suspend fun syncEnvelope(e: EnvelopeDto): Boolean = withContext(Dispatchers.IO) {
        postEnvelopeJson { sec -> EnvelopeSyncRequest(secret = sec, envelope = e) }
    }

    suspend fun syncEnvelopesBatch(list: List<EnvelopeDto>): Boolean = withContext(Dispatchers.IO) {
        if (list.isEmpty()) return@withContext true
        postEnvelopeJson { sec -> EnvelopeBatchSyncRequest(secret = sec, envelopes = list) }
    }

    suspend fun deleteEnvelope(id: String): Boolean = withContext(Dispatchers.IO) {
        postEnvelopeJson { sec -> EnvelopeDeleteRequest(secret = sec, id = id) }
    }

    suspend fun fetchEnvelopes(): List<EnvelopeDto> = withContext(Dispatchers.IO) {
        val s = settings.get()
        val targetUrl = normalizeUrl(s.effectiveEnvelopeUrl())
        val targetSecret = s.effectiveEnvelopeSecret()
        ensureConfigured(targetUrl)
        val body = json.encodeToString(EnvelopeListRequest(secret = targetSecret))
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(targetUrl).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Envelope list ${resp.code}: ${friendlyPayloadError(targetUrl, resp.code, text)}")
            val parsed = runCatching { json.decodeFromString<EnvelopeListResponse>(text) }
                .getOrElse { e -> throw IOException(friendlyPayloadError(targetUrl, resp.code, text, e)) }
            if (!parsed.ok) throw IOException(parsed.error ?: "Gagal memuat data amplop")
            parsed.envelopes
        }
    }

    suspend fun syncGift(g: GiftDto): Boolean = withContext(Dispatchers.IO) {
        postEnvelopeJson { sec -> GiftSyncRequest(secret = sec, gift = g) }
    }

    suspend fun syncGiftsBatch(list: List<GiftDto>): Boolean = withContext(Dispatchers.IO) {
        if (list.isEmpty()) return@withContext true
        postEnvelopeJson { sec -> GiftBatchSyncRequest(secret = sec, gifts = list) }
    }

    suspend fun deleteGift(id: String): Boolean = withContext(Dispatchers.IO) {
        postEnvelopeJson { sec -> GiftDeleteRequest(secret = sec, id = id) }
    }

    suspend fun fetchGifts(): List<GiftDto> = withContext(Dispatchers.IO) {
        val s = settings.get()
        val targetUrl = normalizeUrl(s.effectiveEnvelopeUrl())
        val targetSecret = s.effectiveEnvelopeSecret()
        ensureConfigured(targetUrl)
        val body = json.encodeToString(GiftListRequest(secret = targetSecret))
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(targetUrl).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Gift list ${resp.code}: ${friendlyPayloadError(targetUrl, resp.code, text)}")
            val parsed = runCatching { json.decodeFromString<GiftListResponse>(text) }
                .getOrElse { e -> throw IOException(friendlyPayloadError(targetUrl, resp.code, text, e)) }
            if (!parsed.ok) throw IOException(parsed.error ?: "Gagal memuat data kasih kado")
            parsed.gifts
        }
    }

    suspend fun testEnvelopeConnection(url: String, secret: String): TestResult = withContext(Dispatchers.IO) {
        val cleanUrl = normalizeUrl(url)
        val urlErr = validateScriptUrlError(cleanUrl, secret)
        if (urlErr != null) return@withContext urlErr
        runCatching {
            val payload = json.encodeToString(EnvelopeListRequest(secret = secret))
                .toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url(cleanUrl).post(payload).build()
            http.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@use TestResult.Network(friendlyPayloadError(cleanUrl, resp.code, text))
                }
                val parsed = runCatching { json.decodeFromString<EnvelopeListResponse>(text) }.getOrNull()
                when {
                    parsed == null -> TestResult.Network(friendlyPayloadError(cleanUrl, resp.code, text))
                    parsed.ok -> TestResult.Ok(parsed.envelopes.size)
                    parsed.error?.contains("Unauthorized", true) == true -> TestResult.SecretMismatch
                    else -> TestResult.Network(parsed.error ?: "Backend menolak")
                }
            }
        }.getOrElse { e -> TestResult.Network(friendlyNetworkError(e)) }
    }

    suspend fun fetchDebtPayments(): List<DebtPaymentDto> = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val cleanUrl = normalizeUrl(s.webhookUrl)
        val body = json.encodeToString(DebtPaymentListRequest(secret = s.webhookSecret))
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url(cleanUrl).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Debt payment list ${resp.code}: ${friendlyPayloadError(cleanUrl, resp.code, text)}")
            val parsed = runCatching { json.decodeFromString<DebtPaymentListResponse>(text) }
                .getOrElse { e -> throw IOException(friendlyPayloadError(cleanUrl, resp.code, text, e)) }
            if (!parsed.ok) throw IOException(parsed.error ?: "Gagal memuat riwayat cicilan")
            parsed.payments
        }
    }

    /**
     * Tes konfigurasi: kirim action=dashboardData (fallback ke action=list jika script lama).
     * Memvalidasi URL hidup, secret cocok, dan versi Code.gs sudah v3.
     */
    suspend fun testConnection(url: String, secret: String): TestResult = withContext(Dispatchers.IO) {
        val cleanUrl = normalizeUrl(url)
        val tag = shortDeploymentTag(cleanUrl)
        val urlErr = validateScriptUrlError(cleanUrl, secret)
        if (urlErr != null) return@withContext urlErr

        runCatching {
            val dashPayload = json.encodeToString(DashboardDataRequest(secret = secret))
                .toRequestBody("application/json".toMediaType())
            val dashReq = Request.Builder().url(cleanUrl).post(dashPayload).build()
            val dashResult: TestResult? = http.newCall(dashReq).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = friendlyPayloadError(cleanUrl, resp.code, text)
                    Log.w(LOG_TAG, "testConnection HTTP ${resp.code} ($tag): $msg")
                    return@use TestResult.Network(msg)
                }
                val dash = parseDashboardData(text)
                if (dash != null) {
                    if (dash.ok) {
                        val hasLegacyDebts = dash.debts?.any { it.id.isNotBlank() && it.personName.isBlank() } == true
                        val legacyMsg = if (dash.debts == null || dash.debtPayments == null || hasLegacyDebts) {
                            "URL $tag masih menjalankan skema lama (sheet 'Debts'/belum ada RiwayatHutang). Di Apps Script: Terapkan > Kelola deployment > pastikan akhiran URL ($tag) > Edit > Versi baru > Terapkan."
                        } else null
                        val txCount = dash.transactions?.size ?: 0
                        Log.i(LOG_TAG, "testConnection ok ($tag) v${dash.apiVersion}: tx=$txCount, debts=${dash.debts?.size}")
                        return@use TestResult.Ok(
                            transactionCount = txCount,
                            debtCount = dash.debts?.size ?: 0,
                            apiVersion = dash.apiVersion,
                            legacyWarning = legacyMsg
                        )
                    }
                    val err = dash.error.orEmpty()
                    Log.w(LOG_TAG, "testConnection dash ok=false ($tag): $err")
                    if (err.contains("Unauthorized", true)) {
                        return@use TestResult.SecretMismatch
                    }
                    // Jika gagal karena script sangat lama membalas Missing transaction, lanjut fallback action=list; selain itu tampilkan error server langsung
                    if (!err.contains("Missing transaction", true)) {
                        return@use TestResult.Network("${err.ifBlank { "Backend menolak permintaan" }} ($tag)")
                    }
                    null
                } else if (text.trimStart().startsWith("<")) {
                    TestResult.Network(friendlyPayloadError(cleanUrl, resp.code, text))
                } else {
                    null
                }
            }
            if (dashResult != null) return@runCatching dashResult

            // Fallback untuk Code.gs sangat lama yang belum punya action=dashboardData
            val payload = json.encodeToString(WebhookListRequest(secret = secret, action = "list"))
                .toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url(cleanUrl).post(payload).build()
            http.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@use TestResult.Network(friendlyPayloadError(cleanUrl, resp.code, text))
                }
                val parsed = runCatching { json.decodeFromString<WebhookListResponse>(text) }.getOrNull()
                when {
                    parsed == null -> TestResult.Network(friendlyPayloadError(cleanUrl, resp.code, text))
                    parsed.ok -> TestResult.Ok(
                        transactionCount = parsed.transactions.size,
                        debtCount = 0,
                        apiVersion = 0,
                        legacyWarning = "URL $tag masih memakai Code.gs lama (Missing transaction). Di Apps Script buka Terapkan > Kelola deployment: pastikan akhiran URL cocok ($tag) lalu Edit > Versi baru — atau tempel URL /exec terbaru ke kolom di atas lalu tekan Simpan."
                    )
                    parsed.error?.contains("Unauthorized", true) == true -> TestResult.SecretMismatch
                    else -> TestResult.Network("${parsed.error ?: "Backend menolak"} ($tag)")
                }
            }
        }.getOrElse { e -> TestResult.Network(friendlyNetworkError(e)) }
    }

    private fun normalizeUrl(url: String): String =
        url.trim()
            .replace("\\s".toRegex(), "")
            .replace(Regex("/macros/u/\\d+/s/"), "/macros/s/")

    private fun validateScriptUrlError(cleanUrl: String, secret: String): TestResult? {
        if (cleanUrl.isBlank()) return TestResult.UrlEmpty
        if (secret.isBlank()) return TestResult.SecretEmpty
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return TestResult.Network("URL harus diawali https:// (cek lagi URL Apps Script).")
        }
        if (!cleanUrl.contains("script.google.com", ignoreCase = true)) {
            return TestResult.Network("URL sepertinya bukan Apps Script. Pastikan disalin lengkap dan diakhiri /exec.")
        }
        if (cleanUrl.endsWith("/dev", ignoreCase = true)) {
            return TestResult.Network("URL berakhiran /dev (khusus tes browser). Gunakan URL Web App dari menu Deploy yang berakhiran /exec.")
        }
        return null
    }

    private fun friendlyPayloadError(
        url: String,
        httpCode: Int,
        body: String,
        parseError: Throwable? = null
    ): String {
        val trimmed = body.trim()
        if (url.endsWith("/dev", ignoreCase = true)) {
            return "URL berakhiran /dev. Gunakan URL Deployment Apps Script yang berakhiran /exec."
        }
        if (trimmed.startsWith("<")) {
            return when {
                trimmed.contains("accounts.google.com", ignoreCase = true) ||
                    trimmed.contains("ServiceLogin", ignoreCase = true) ||
                    trimmed.contains("Sign in", ignoreCase = true) ->
                    "Apps Script meminta login Google. Saat Deploy di Apps Script, pastikan 'Who has access / Yang memiliki akses' diubah jadi 'Anyone / Siapa saja'."
                trimmed.contains("Script function not found", ignoreCase = true) ||
                    trimmed.contains("doPost", ignoreCase = true) ->
                    "Fungsi doPost tidak ditemukan di Apps Script. Pastikan seluruh isi Code.gs sudah di-paste lalu Deploy versi baru."
                else ->
                    "Server membalas halaman HTML (HTTP $httpCode). Cek izin 'Who has access: Anyone' & pastikan URL benar (/exec)."
            }
        }
        return parseError?.message ?: "Respons tidak dikenal (HTTP $httpCode)"
    }

    /** Ubah exception jaringan jadi pesan yang mudah dimengerti. */
    private fun friendlyNetworkError(e: Throwable): String = when (e) {
        is java.net.UnknownHostException ->
            "Tidak bisa terhubung. Pastikan HP terhubung internet (data/WiFi aktif) lalu coba lagi."
        is java.net.SocketTimeoutException ->
            "Koneksi timeout. Jaringan lambat, coba lagi."
        is javax.net.ssl.SSLException ->
            "Masalah SSL/sertifikat. Cek tanggal & jam HP sudah benar."
        is java.io.IOException ->
            "Gagal jaringan: ${e.message ?: "tidak diketahui"}"
        else -> e.message ?: "Error jaringan"
    }

    /** Backwards-compat (GET ping). */
    suspend fun ping(url: String): Boolean = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext false
        runCatching {
            val req = Request.Builder().url(url).get().build()
            http.newCall(req).execute().use { resp -> resp.isSuccessful }
        }.getOrDefault(false)
    }

    sealed class TestResult {
        data class Ok(
            val transactionCount: Int,
            val debtCount: Int = 0,
            val apiVersion: Int = 0,
            val legacyWarning: String? = null
        ) : TestResult()
        data object UrlEmpty : TestResult()
        data object SecretEmpty : TestResult()
        data object SecretMismatch : TestResult()
        data class Network(val message: String) : TestResult()
    }

    /**
     * Push secret baru ke Apps Script.
     * - Jika belum ada secret di Apps Script (bootstrap), oldSecret bisa kosong
     * - Jika sudah ada, oldSecret harus cocok (yang sedang aktif sebelum diganti)
     */
    suspend fun setRemoteSecret(url: String, oldSecret: String, newSecret: String): SetSecretResult =
        withContext(Dispatchers.IO) {
            val cleanUrl = normalizeUrl(url)
            if (cleanUrl.isBlank()) return@withContext SetSecretResult.UrlEmpty
            if (newSecret.length < 8) return@withContext SetSecretResult.NewSecretTooShort
            if (cleanUrl.endsWith("/dev", ignoreCase = true)) {
                return@withContext SetSecretResult.Network("URL /dev tidak bisa dipakai; gunakan URL Deployment yang berakhiran /exec.")
            }

            runCatching {
                val payload = json.encodeToString(
                    SetSecretRequest(oldSecret = oldSecret, newSecret = newSecret)
                ).toRequestBody("application/json".toMediaType())

                val req = Request.Builder().url(cleanUrl).post(payload).build()
                http.newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@use SetSecretResult.Network(friendlyPayloadError(cleanUrl, resp.code, text))
                    }
                    val parsed = runCatching { json.decodeFromString<SetSecretResponse>(text) }.getOrNull()
                    when {
                        parsed == null -> SetSecretResult.Network(friendlyPayloadError(cleanUrl, resp.code, text))
                        parsed.ok -> SetSecretResult.Ok(parsed.message ?: "Berhasil")
                        parsed.error?.contains("Unauthorized", true) == true -> SetSecretResult.OldSecretMismatch
                        else -> SetSecretResult.Network(parsed.error ?: "Backend menolak")
                    }
                }
            }.getOrElse { e -> SetSecretResult.Network(friendlyNetworkError(e)) }
        }

    sealed class SetSecretResult {
        data class Ok(val message: String) : SetSecretResult()
        data object UrlEmpty : SetSecretResult()
        data object NewSecretTooShort : SetSecretResult()
        data object OldSecretMismatch : SetSecretResult()
        data class Network(val message: String) : SetSecretResult()
    }

    /**
     * Aktifkan bot cek-saldo: kirim token+chatId ke Apps Script yang akan
     * menyimpannya + mendaftarkan webhook bot ke URL Web App.
     */
    suspend fun setupTelegramBot(): SetSecretResult = withContext(Dispatchers.IO) {
        val s = settings.get()
        if (s.webhookUrl.isBlank()) return@withContext SetSecretResult.UrlEmpty
        if (s.telegramToken.isBlank() || s.telegramChatId.isBlank()) {
            return@withContext SetSecretResult.Network("Isi & simpan Bot Token + Chat ID dulu.")
        }
        runCatching {
            val payload = json.encodeToString(
                SetupTelegramBotRequest(
                    secret = s.webhookSecret,
                    token = s.telegramToken,
                    chatId = s.telegramChatId,
                    webAppUrl = s.webhookUrl
                )
            ).toRequestBody("application/json".toMediaType())

            val req = Request.Builder().url(s.webhookUrl).post(payload).build()
            http.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@use SetSecretResult.Network("HTTP ${resp.code}")
                val parsed = runCatching { json.decodeFromString<SetSecretResponse>(text) }.getOrNull()
                when {
                    parsed == null -> SetSecretResult.Network("Respons tidak dikenal")
                    parsed.ok -> SetSecretResult.Ok(parsed.message ?: "Bot aktif")
                    parsed.error?.contains("Unauthorized", true) == true -> SetSecretResult.OldSecretMismatch
                    else -> SetSecretResult.Network(parsed.error ?: "Backend menolak")
                }
            }
        }.getOrElse { e -> SetSecretResult.Network(e.message ?: "Error jaringan") }
    }

    suspend fun syncStreakNoSpendToggle(isoDate: String, enabled: Boolean): StreakNoSpendResponse = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val body = json.encodeToString(
            StreakNoSpendToggleRequest(secret = s.webhookSecret, date = isoDate, enabled = enabled)
        ).toRequestBody("application/json".toMediaType())
        val resp = post(s.webhookUrl, body, parseAs = {
            json.decodeFromString<StreakNoSpendResponse>(it)
        }, fallback = { code, raw -> StreakNoSpendResponse(ok = false, error = friendlyPayloadError(s.webhookUrl, code, raw)) })
        if (!resp.ok) throw IOException(resp.error ?: "Gagal menyinkronkan Check-in Api Streak")
        resp
    }

    suspend fun syncStreakNoSpendSync(dates: List<String>, mode: String = "merge"): StreakNoSpendResponse = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val body = json.encodeToString(
            StreakNoSpendSyncRequest(secret = s.webhookSecret, dates = dates, mode = mode)
        ).toRequestBody("application/json".toMediaType())
        val resp = post(s.webhookUrl, body, parseAs = {
            json.decodeFromString<StreakNoSpendResponse>(it)
        }, fallback = { code, raw -> StreakNoSpendResponse(ok = false, error = friendlyPayloadError(s.webhookUrl, code, raw)) })
        if (!resp.ok) throw IOException(resp.error ?: "Gagal menyinkronkan daftar Check-in Api Streak")
        resp
    }

    suspend fun syncAccountPrefs(prefs: AccountPrefsDto, force: Boolean = false): AccountPrefsSyncResponse = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        val body = json.encodeToString(
            AccountPrefsSyncRequest(secret = s.webhookSecret, accountPrefs = prefs, force = force)
        ).toRequestBody("application/json".toMediaType())
        val resp = post(s.webhookUrl, body, parseAs = {
            json.decodeFromString<AccountPrefsSyncResponse>(it)
        }, fallback = { code, raw -> AccountPrefsSyncResponse(ok = false, error = friendlyPayloadError(s.webhookUrl, code, raw)) })
        if (!resp.ok) throw IOException(resp.error ?: "Gagal menyinkronkan tata letak dompet")
        resp
    }

    /** Exception khusus ketika Apps Script pengguna masih di bawah v10 (belum mendukung resetAllData). */
    class OutdatedAppsScriptException(message: String) : IOException(message)

    suspend fun resetAllCloudData(
        includeReception: Boolean = false,
        resetAccountPrefs: Boolean = false
    ): ResetAllDataResponse = withContext(Dispatchers.IO) {
        val s = settings.get()
        ensureConfigured(s.webhookUrl)
        resetAllCloudDataAt(
            url = s.webhookUrl,
            secret = s.webhookSecret,
            includeReception = includeReception,
            resetAccountPrefs = resetAccountPrefs
        )
    }

    suspend fun resetAllCloudDataAt(
        url: String,
        secret: String,
        includeReception: Boolean = false,
        resetAccountPrefs: Boolean = false
    ): ResetAllDataResponse = withContext(Dispatchers.IO) {
        ensureConfigured(url)
        val body = json.encodeToString(
            ResetAllDataRequest(
                secret = secret,
                includeReception = includeReception,
                resetAccountPrefs = resetAccountPrefs
            )
        ).toRequestBody("application/json".toMediaType())
        val resp = post(url, body, parseAs = {
            json.decodeFromString<ResetAllDataResponse>(it)
        }, fallback = { code, raw ->
            ResetAllDataResponse(ok = false, error = friendlyPayloadError(url, code, raw))
        })
        val errText = resp.error.orEmpty()
        val isOutdated = (!resp.ok && errText.contains("Missing transaction", ignoreCase = true)) ||
            (resp.ok && resp.apiVersion in 1..9)
        if (isOutdated) {
            throw OutdatedAppsScriptException(
                "Apps Script Anda masih versi lama (< v10). Salin Code.gs terbaru lalu perbarui deployment di Google Apps Script (Deploy → Manage deployments → Edit → New version), kemudian coba reset lagi."
            )
        }
        if (!resp.ok) throw IOException(errText.ifBlank { "Gagal mereset data di Google Sheet." })
        resp
    }

    private fun ensureConfigured(url: String) {
        require(url.isNotBlank()) {
            "Webhook URL belum diatur. Buka Pengaturan untuk mengisinya."
        }
    }

    private inline fun <T> post(
        url: String,
        body: okhttp3.RequestBody,
        crossinline parseAs: (String) -> T,
        crossinline fallback: (code: Int, rawBody: String) -> T
    ): T {
        val req = Request.Builder().url(normalizeUrl(url)).post(body).build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IOException("Webhook ${resp.code}: ${friendlyPayloadError(url, resp.code, text)}")
            return runCatching { parseAs(text) }.getOrElse { fallback(resp.code, text) }
        }
    }

    companion object {
        private const val LOG_TAG = "CatalystSync"

        /** Tampilkan akhiran ID deployment (mis. `...O4Yn27x4AG/exec`) agar mudah dicocokkan tanpa mengekspos URL penuh. */
        fun shortDeploymentTag(url: String): String {
            val clean = url.trim().replace("\\s".toRegex(), "")
            if (clean.isBlank()) return "(URL kosong)"
            val match = Regex("/s/([^/?#]+)(/[a-zA-Z0-9_-]+)?").find(clean)
            if (match != null) {
                val id = match.groupValues[1]
                val suffix = match.groupValues[2].ifBlank { "/exec" }
                val tail = if (id.length > 10) "...${id.takeLast(10)}" else id
                return "$tail$suffix"
            }
            return if (clean.length > 18) "...${clean.takeLast(18)}" else clean
        }
    }
}
