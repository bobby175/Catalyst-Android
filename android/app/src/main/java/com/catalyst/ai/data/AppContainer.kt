package com.catalyst.ai.data

import android.content.Context
import android.util.Log
import com.catalyst.ai.network.AppUpdateChecker
import com.catalyst.ai.network.AppUpdateDownloader
import com.catalyst.ai.network.AppUpdateInfo
import com.catalyst.ai.network.CryptoMarketClient
import com.catalyst.ai.network.ExchangeRateClient
import com.catalyst.ai.network.GeminiClient
import com.catalyst.ai.network.InstallLaunchResult
import com.catalyst.ai.network.UpdateDownloadState
import com.catalyst.ai.network.WebhookClient
import com.catalyst.ai.notification.SuccessNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

data class CloudSyncResult(
    val pushedTransactions: Int = 0,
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
    val errors: Map<String, String> = emptyMap()
) {
    val totalFinancePulled: Int
        get() = transactions + budgets + goals + recurring + debts + debtPayments
    val totalPulled: Int
        get() = totalFinancePulled + envelopes + gifts + crypto + bankPockets + bankDeposits + businessTransactions
}

interface AppContainer {
    val database: AppDatabase
    val receiptPhotoStore: ReceiptPhotoStore
    val repository: TransactionRepository
    val budgetRepository: BudgetRepository
    val goalRepository: GoalRepository
    val recurringRepository: RecurringRepository
    val debtRepository: DebtRepository
    val envelopeRepository: EnvelopeRepository
    val cryptoRepository: CryptoRepository
    val bankVaultRepository: BankVaultRepository
    val businessRepository: BusinessRepository
    val creditCardRepository: CreditCardRepository
    val geminiClient: GeminiClient
    val webhookClient: WebhookClient
    val exchangeRateClient: ExchangeRateClient
    val cryptoMarketClient: CryptoMarketClient
    val telegramClient: com.catalyst.ai.network.TelegramClient
    val settingsRepository: SettingsRepository
    val lockSession: com.catalyst.ai.security.LockSession
    val configShareManager: ConfigShareManager
    val statsExporter: StatsExporter
    val merchantSuggester: MerchantSuggester
    val backupManager: BackupManager
    val successNotifier: SuccessNotifier
    val screenCaptureDao: ScreenCaptureDao
    val legacyServerWarning: StateFlow<String?>
    fun clearLegacyServerWarning()
    val availableUpdate: StateFlow<AppUpdateInfo?>
    val updateDownloadState: StateFlow<UpdateDownloadState>
    suspend fun checkAppUpdateAndNotify(force: Boolean = false): Result<AppUpdateInfo?>
    fun dismissUpdateBanner(versionCode: Int)
    fun startUpdateDownload(info: AppUpdateInfo)
    fun cancelUpdateDownload()
    fun installDownloadedUpdate(context: Context, filePath: String): InstallLaunchResult
    fun consumeAutoInstallPrompt(filePath: String): Boolean
    fun transactionDao(): TransactionDao
    fun launchReloadAllFromCloud(
        clearLocalFirst: Boolean = false,
        pushPendingFirst: Boolean = true,
        includeEnvelopes: Boolean = true,
        skipIfRecentMs: Long = 0L
    ): Deferred<CloudSyncResult>
    suspend fun reloadAllFromCloud(
        clearLocalFirst: Boolean = false,
        pushPendingFirst: Boolean = true,
        includeEnvelopes: Boolean = true,
        skipIfRecentMs: Long = 0L
    ): CloudSyncResult
    fun launchReloadEnvelopeFromCloud(clearLocalFirst: Boolean = false): Deferred<Int>
    fun launchReloadBusinessFromCloud(clearLocalFirst: Boolean = false): Deferred<Int>
    fun launchPushAllLocalToCloud(): Deferred<CloudSyncResult>
    fun launchConnectOrSwitchBackend(includeEnvelopes: Boolean = true): Deferred<CloudSyncResult>
    suspend fun clearLocalFinanceData(includeReception: Boolean = false)
    suspend fun resetAllDataKeepConnection(includeReception: Boolean = false): Result<Int>
    suspend fun applyInitialBalancesAfterReset(entries: List<com.catalyst.ai.util.InitialBalanceEntry>): Result<Int>
}

class DefaultAppContainer(context: Context) : AppContainer {

    private val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        encodeDefaults = true
    }

    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val db = AppDatabase.get(context)
    override val database: AppDatabase get() = db
    override val receiptPhotoStore: ReceiptPhotoStore = ReceiptPhotoStore(context)

    override val settingsRepository: SettingsRepository = SettingsRepository(context)

    override val lockSession = com.catalyst.ai.security.LockSession(settingsRepository)

    override val configShareManager: ConfigShareManager = ConfigShareManager(context, settingsRepository)

    override val statsExporter: StatsExporter = StatsExporter(context, settingsRepository)

    override val webhookClient: WebhookClient = WebhookClient(
        http = http,
        json = json,
        settings = settingsRepository
    )

    override val exchangeRateClient: ExchangeRateClient = ExchangeRateClient(
        http = http,
        json = json
    )

    override val cryptoMarketClient: CryptoMarketClient = CryptoMarketClient(
        http = http,
        json = json,
        fxClient = exchangeRateClient
    )

    override val telegramClient = com.catalyst.ai.network.TelegramClient(
        http = http,
        settings = settingsRepository
    )

    override val geminiClient: GeminiClient = GeminiClient(
        http = http,
        json = json,
        settings = settingsRepository
    )

    override val repository: TransactionRepository =
        TransactionRepository(db.transactionDao(), webhookClient, receiptPhotoStore)

    override val budgetRepository: BudgetRepository =
        BudgetRepository(
            db.budgetDao(),
            db.transactionDao(),
            telegramClient,
            webhookClient,
            PendingIdStore(context, "budget")
        )

    override val goalRepository: GoalRepository =
        GoalRepository(
            db.goalDao(),
            repository,
            telegramClient,
            webhookClient,
            PendingIdStore(context, "goal")
        )

    override val recurringRepository: RecurringRepository =
        RecurringRepository(
            db.recurringDao(),
            repository,
            webhookClient,
            PendingIdStore(context, "recurring")
        )

    override val debtRepository: DebtRepository =
        DebtRepository(
            db.debtDao(),
            repository,
            webhookClient,
            PendingIdStore(context, "debt"),
            PendingIdStore(context, "debt_payment")
        )

    override val envelopeRepository: EnvelopeRepository =
        EnvelopeRepository(
            db.envelopeDao(),
            db.giftDao(),
            webhookClient,
            PendingIdStore(context, "envelope"),
            PendingIdStore(context, "reception_gift")
        )

    override val cryptoRepository: CryptoRepository =
        CryptoRepository(
            db.cryptoDao(),
            cryptoMarketClient,
            repository,
            webhookClient,
            PendingIdStore(context, "crypto")
        )

    override val bankVaultRepository: BankVaultRepository =
        BankVaultRepository(
            dao = db.bankVaultDao(),
            txDao = db.transactionDao(),
            txRepo = repository,
            settings = settingsRepository,
            webhook = webhookClient,
            pendingPockets = PendingIdStore(context, "bank_pocket"),
            pendingDeposits = PendingIdStore(context, "bank_deposit")
        )

    override val businessRepository: BusinessRepository =
        BusinessRepository(
            dao = db.businessDao(),
            webhook = webhookClient,
            pendingUpload = PendingIdStore(context, "business_tx")
        )

    override val creditCardRepository: CreditCardRepository =
        CreditCardRepository(
            dao = db.creditCardDao(),
            webhook = webhookClient,
            settings = settingsRepository,
            txRepo = repository
        )

    override val merchantSuggester: MerchantSuggester = MerchantSuggester(db.transactionDao())

    override val backupManager: BackupManager = BackupManager(context, db, settingsRepository)

    override val successNotifier: SuccessNotifier =
        SuccessNotifier(context, settingsRepository, geminiClient)

    private val appUpdateChecker: AppUpdateChecker =
        AppUpdateChecker(http, json, settingsRepository)

    private val appUpdateDownloader: AppUpdateDownloader =
        AppUpdateDownloader(context, http)

    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    override val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate
    override val updateDownloadState: StateFlow<UpdateDownloadState> = appUpdateDownloader.state

    override fun startUpdateDownload(info: AppUpdateInfo) {
        appUpdateDownloader.startDownload(info, appScope)
    }

    override fun cancelUpdateDownload() {
        appUpdateDownloader.cancelDownload()
    }

    override fun installDownloadedUpdate(context: Context, filePath: String): InstallLaunchResult =
        appUpdateDownloader.launchInstall(context, filePath)

    override fun consumeAutoInstallPrompt(filePath: String): Boolean =
        appUpdateDownloader.consumeAutoInstallPrompt(filePath)

    override suspend fun checkAppUpdateAndNotify(force: Boolean): Result<AppUpdateInfo?> {
        val res = appUpdateChecker.checkForUpdate(force = force)
        res.onSuccess { info ->
            if (info != null) {
                if (force || settingsRepository.dismissedUpdateCode() < info.versionCode) {
                    _availableUpdate.value = info
                }
                successNotifier.announceAppUpdate(info)
            } else {
                appUpdateDownloader.cleanupInstalledUpdates()
                if (force) {
                    _availableUpdate.value = null
                }
            }
        }
        return res
    }

    override fun dismissUpdateBanner(versionCode: Int) {
        if (versionCode > 0) settingsRepository.setDismissedUpdateCode(versionCode)
        _availableUpdate.value = null
    }

    override val screenCaptureDao: ScreenCaptureDao = db.screenCaptureDao()

    override fun transactionDao(): TransactionDao = db.transactionDao()

    private val appContext: Context = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    @Volatile private var activeClearReload: Deferred<CloudSyncResult>? = null
    @Volatile private var lastFullSyncAtMs: Long = 0L
    @Volatile private var lastSyncResult: CloudSyncResult = CloudSyncResult()
    private val _legacyServerWarning = MutableStateFlow<String?>(null)
    override val legacyServerWarning: StateFlow<String?> = _legacyServerWarning
    override fun clearLegacyServerWarning() {
        _legacyServerWarning.value = null
    }

    override fun launchReloadAllFromCloud(
        clearLocalFirst: Boolean,
        pushPendingFirst: Boolean,
        includeEnvelopes: Boolean,
        skipIfRecentMs: Long
    ): Deferred<CloudSyncResult> {
        val existingClear = activeClearReload
        if (!clearLocalFirst && skipIfRecentMs > 0L && existingClear != null && existingClear.isActive) {
            return existingClear
        }
        val job = appScope.async {
            reloadAllFromCloud(
                clearLocalFirst = clearLocalFirst,
                pushPendingFirst = pushPendingFirst,
                includeEnvelopes = includeEnvelopes,
                skipIfRecentMs = skipIfRecentMs
            )
        }
        if (clearLocalFirst) {
            activeClearReload = job
        }
        return job
    }

    override suspend fun reloadAllFromCloud(
        clearLocalFirst: Boolean,
        pushPendingFirst: Boolean,
        includeEnvelopes: Boolean,
        skipIfRecentMs: Long
    ): CloudSyncResult = syncMutex.withLock {
        val now = System.currentTimeMillis()
        if (!clearLocalFirst && skipIfRecentMs > 0L && (now - lastFullSyncAtMs) < skipIfRecentMs) {
            return@withLock lastSyncResult
        }

        if (clearLocalFirst) {
            lastFullSyncAtMs = 0L
            repository.clearLocal()
            budgetRepository.clearLocal()
            goalRepository.clearLocal()
            recurringRepository.clearLocal()
            debtRepository.clearLocal()
            cryptoRepository.clearLocal()
            bankVaultRepository.clearLocal()
            creditCardRepository.clearLocal()
            if (includeEnvelopes) {
                envelopeRepository.clearLocal()
            }
        }

        val currentSettings = settingsRepository.get()
        if (!currentSettings.isConfigured) {
            val envCount = if (includeEnvelopes && currentSettings.isEnvelopeCloudConfigured) {
                if (pushPendingFirst && !clearLocalFirst) runCatching { envelopeRepository.pushPending() }
                runCatching { envelopeRepository.pullFromCloud() }.getOrDefault(0)
            } else 0
            val res = CloudSyncResult(envelopes = envCount)
            lastSyncResult = res
            return@withLock res
        }

        val errors = linkedMapOf<String, String>()
        var pushedTx = 0
        if (pushPendingFirst && !clearLocalFirst) {
            coroutineScope {
                val pTx = async { runCatching { repository.syncPending() }.getOrDefault(0) }
                val pBud = async { runCatching { budgetRepository.pushPending() }.getOrDefault(0) }
                val pGoal = async { runCatching { goalRepository.pushPending() }.getOrDefault(0) }
                val pRec = async { runCatching { recurringRepository.pushPending() }.getOrDefault(0) }
                val pDebt = async { runCatching { debtRepository.pushPending() } }
                val pCrypto = async { runCatching { cryptoRepository.pushPending() }.getOrDefault(0) }
                val pVault = async { runCatching { bankVaultRepository.pushPending() }.getOrDefault(0) }
                val pEnv = async {
                    if (includeEnvelopes && currentSettings.isEnvelopeCloudConfigured) {
                        runCatching { envelopeRepository.pushPending() }
                    }
                }
                pushedTx = pTx.await()
                pBud.await()
                pGoal.await()
                pRec.await()
                pDebt.await()
                pCrypto.await()
                pVault.await()
                pEnv.await()
            }
        }

        val mainTag = WebhookClient.shortDeploymentTag(currentSettings.webhookUrl)
        val fetchStartedAt = System.currentTimeMillis()
        val dashRes = runCatching { webhookClient.fetchDashboardData() }
        val dash = dashRes.getOrNull()
        val dashErr = dashRes.exceptionOrNull()
        val isLegacyMissingTx = dash == null &&
            dashErr?.message?.contains("Missing transaction", ignoreCase = true) == true

        if (dash == null && !isLegacyMissingTx) {
            val rawMsg = dashErr?.message ?: "Gagal memuat data dari cloud"
            Log.w("CatalystSync", "reloadAllFromCloud aborted ($mainTag): $rawMsg")
            val failRes = CloudSyncResult(
                pushedTransactions = pushedTx,
                errors = mapOf("Transaksi" to "$rawMsg ($mainTag)")
            )
            lastSyncResult = failRes
            return@withLock failRes
        }

        val result = coroutineScope {
            val txDef = async {
                runCatching {
                    val list = dash?.transactions
                    if (list != null) repository.applyRemote(list, fetchStartedAt)
                    else repository.pullFromCloud()
                }
            }
            val budgetDef = async {
                runCatching {
                    val list = dash?.budgets
                    if (list != null) budgetRepository.applyRemote(list)
                    else budgetRepository.pullFromCloud()
                }
            }
            val goalDef = async {
                runCatching {
                    val list = dash?.goals
                    if (list != null) goalRepository.applyRemote(list)
                    else goalRepository.pullFromCloud()
                }
            }
            val recDef = async {
                runCatching {
                    val list = dash?.recurring
                    if (list != null) recurringRepository.applyRemote(list)
                    else recurringRepository.pullFromCloud()
                }
            }
            val debtDef = async {
                runCatching {
                    val list = dash?.debts
                    if (list != null) debtRepository.applyRemoteDebts(list)
                    else debtRepository.pullDebtsFromCloud()
                }
            }
            val debtPayDef = async {
                runCatching {
                    val list = dash?.debtPayments
                    if (list != null) debtRepository.applyRemotePayments(list)
                    else debtRepository.pullPaymentsFromCloud()
                }
            }
            val cryptoDef = async {
                runCatching {
                    val list = dash?.crypto
                    // Jika backend v3/v4 belum mengirim array `crypto`, jangan gagalkan sync atau tampilkan warning lama
                    if (list != null) cryptoRepository.applyRemote(list) else 0
                }
            }
            val pocketDef = async {
                runCatching {
                    val list = dash?.bankPockets
                    if (list != null) bankVaultRepository.applyRemotePockets(list) else 0
                }
            }
            val depositDef = async {
                runCatching {
                    val list = dash?.bankDeposits
                    if (list != null) bankVaultRepository.applyRemoteDeposits(list) else 0
                }
            }
            val creditCardDef = async {
                runCatching {
                    val apiVer = dash?.apiVersion ?: 0
                    creditCardRepository.applyRemote(dash?.creditCards, dash?.creditInstallments, apiVer)
                    (dash?.creditCards?.size ?: 0) + (dash?.creditInstallments?.size ?: 0)
                }
            }
            val businessDef = async {
                runCatching {
                    if (!currentSettings.isBusinessCloudConfigured) {
                        0
                    } else if (!currentSettings.hasCustomBusinessBackend && dash?.businessTransactions != null) {
                        businessRepository.applyRemote(dash.businessTransactions)
                    } else if (currentSettings.hasCustomBusinessBackend) {
                        businessRepository.pullFromCloud()
                    } else {
                        0
                    }
                }
            }
            val streakDef = async {
                runCatching {
                    val cloudDates = dash?.noSpendCheckIns
                    val apiVer = dash?.apiVersion ?: 0
                    if (cloudDates != null) {
                        reconcileCloudNoSpendCheckIns(cloudDates, apiVer, currentSettings.webhookUrl)
                    }
                    val cloudAcctPrefs = dash?.accountPrefs
                    if (cloudAcctPrefs != null) {
                        reconcileCloudAccountPrefs(cloudAcctPrefs, apiVer, currentSettings.webhookUrl)
                    }
                }
            }
            val envDef = async {
                if (!includeEnvelopes || !currentSettings.isEnvelopeCloudConfigured) {
                    Result.success(0 to 0)
                } else {
                    val canUseDash = !currentSettings.hasCustomEnvelopeBackend &&
                        dash?.envelopes != null && dash.gifts != null
                    if (canUseDash) {
                        runCatching {
                            val eAdded = envelopeRepository.applyRemoteEnvelopes(dash!!.envelopes!!)
                            val gAdded = envelopeRepository.applyRemoteGifts(dash.gifts!!)
                            eAdded to gAdded
                        }
                    } else if (currentSettings.hasCustomEnvelopeBackend) {
                        val customRes = runCatching { envelopeRepository.pullFromCloud() to 0 }
                        if (customRes.isFailure && !currentSettings.receptionModeEnabled) {
                            // Jika Mode Resepsi mati dan user punya sisa URL custom resepsi lama yang error,
                            // fallback ke data resepsi dari sheet utama (jika ada) tanpa menggagalkan sync Home.
                            val eAdded = dash?.envelopes?.let {
                                runCatching { envelopeRepository.applyRemoteEnvelopes(it) }.getOrDefault(0)
                            } ?: 0
                            val gAdded = dash?.gifts?.let {
                                runCatching { envelopeRepository.applyRemoteGifts(it) }.getOrDefault(0)
                            } ?: 0
                            Result.success(eAdded to gAdded)
                        } else {
                            customRes
                        }
                    } else {
                        runCatching {
                            envelopeRepository.pullFromCloud() to 0
                        }
                    }
                }
            }

            fun <T> Result<T>.orRecordError(label: String): T? =
                onFailure { errors[label] = it.message ?: "Gagal memuat" }.getOrNull()

            val envLabel = if (currentSettings.hasCustomEnvelopeBackend) {
                "Resepsi ${WebhookClient.shortDeploymentTag(currentSettings.envelopeWebhookUrl)}"
            } else {
                "Resepsi"
            }

            val txRes = txDef.await()
            val txCount = txRes.orRecordError("Transaksi") ?: 0
            val budgetCount = budgetDef.await().orRecordError("Budget") ?: 0
            val goalCount = goalDef.await().orRecordError("Goal") ?: 0
            val recCount = recDef.await().orRecordError("Transaksi Berulang") ?: 0
            val debtRes = debtDef.await()
            val debtCount = debtRes.orRecordError("Hutang/Piutang") ?: 0
            val payRes = debtPayDef.await()
            val payCount = payRes.orRecordError("Riwayat Cicilan") ?: 0
            val cryptoCount = cryptoDef.await().getOrDefault(0)
            val pocketCount = pocketDef.await().getOrDefault(0)
            val depositCount = depositDef.await().getOrDefault(0)
            creditCardDef.await()
            val businessCount = businessDef.await().getOrDefault(0)
            streakDef.await()
            val (envCount, giftCount) = envDef.await().orRecordError(envLabel) ?: (0 to 0)

            val hasLegacyDebtPayload = dash?.debts?.any { it.id.isNotBlank() && it.personName.isBlank() } == true
            val missingDebtSchema = dash != null && (dash.debts == null || dash.debtPayments == null || hasLegacyDebtPayload)
            val fallbackLegacyDebt = isLegacyMissingTx && txRes.isSuccess && (debtRes.isFailure || payRes.isFailure)
            if (missingDebtSchema || fallbackLegacyDebt) {
                val warn = "URL Apps Script aktif di HP ($mainTag) masih menjalankan Code.gs versi lama (Missing transaction). Buka Pengaturan > Setting Backend: pastikan akhiran URL cocok ($mainTag) di Terapkan > Kelola deployment > Edit > Versi baru, atau tempel URL /exec terbaru lalu tekan Simpan."
                _legacyServerWarning.value = warn
                val legacyErrMsg = "URL $mainTag masih Code.gs lama (Missing transaction)"
                if (errors["Hutang/Piutang"] == null || errors["Hutang/Piutang"]?.contains("Missing transaction", true) == true) {
                    errors["Hutang/Piutang"] = legacyErrMsg
                }
                if (errors["Riwayat Cicilan"]?.contains("Missing transaction", true) == true) {
                    errors["Riwayat Cicilan"] = legacyErrMsg
                }
                if (errors[envLabel]?.contains("Missing transaction", true) == true) {
                    errors[envLabel] = legacyErrMsg
                }
            } else if (debtRes.isSuccess && payRes.isSuccess && !hasLegacyDebtPayload) {
                _legacyServerWarning.value = null
            }

            CloudSyncResult(
                pushedTransactions = pushedTx,
                transactions = txCount,
                budgets = budgetCount,
                goals = goalCount,
                recurring = recCount,
                debts = debtCount,
                debtPayments = payCount,
                envelopes = envCount,
                gifts = giftCount,
                crypto = cryptoCount,
                bankPockets = pocketCount,
                bankDeposits = depositCount,
                businessTransactions = businessCount,
                errors = errors.toMap()
            )
        }

        if (result.errors.isEmpty()) {
            lastFullSyncAtMs = System.currentTimeMillis()
        }
        lastSyncResult = result
        result
    }

    override fun launchReloadEnvelopeFromCloud(clearLocalFirst: Boolean): Deferred<Int> = appScope.async {
        syncMutex.withLock {
            if (clearLocalFirst) {
                envelopeRepository.clearLocal()
            } else {
                runCatching { envelopeRepository.pushPending() }
            }
            if (settingsRepository.get().isEnvelopeCloudConfigured) {
                runCatching { envelopeRepository.pullFromCloud() }.getOrDefault(0)
            } else 0
        }
    }

    override fun launchReloadBusinessFromCloud(clearLocalFirst: Boolean): Deferred<Int> = appScope.async {
        syncMutex.withLock {
            val s = settingsRepository.get()
            if (!s.isBusinessCloudConfigured) return@withLock 0
            if (clearLocalFirst) {
                // Jika tujuan kosong sementara lokal punya data bisnis, unggah dulu agar tidak hilang saat migrasi.
                val remoteProbe = runCatching { webhookClient.fetchBusinessTxs() }.getOrNull()
                val localRows = businessRepository.getAll()
                if (remoteProbe != null && remoteProbe.isEmpty() && localRows.isNotEmpty()) {
                    runCatching { businessRepository.pushAllLocalBatch() }
                    return@withLock localRows.size
                }
                businessRepository.clearLocal()
                return@withLock if (remoteProbe != null) {
                    runCatching { businessRepository.applyRemote(remoteProbe) }.getOrDefault(0)
                } else {
                    runCatching { businessRepository.pullFromCloud() }.getOrDefault(0)
                }
            }
            runCatching { businessRepository.pullFromCloud() }.getOrDefault(0)
        }
    }

    private suspend fun hasAnyLocalData(): Boolean =
        db.transactionDao().getAll().isNotEmpty() ||
            db.budgetDao().getAll().isNotEmpty() ||
            db.goalDao().getAll().isNotEmpty() ||
            db.recurringDao().getAll().isNotEmpty() ||
            db.debtDao().getAll().isNotEmpty() ||
            db.envelopeDao().getAll().isNotEmpty() ||
            db.giftDao().getAll().isNotEmpty() ||
            db.cryptoDao().getAll().isNotEmpty() ||
            db.bankVaultDao().getAllPockets().isNotEmpty() ||
            db.bankVaultDao().getAllDeposits().isNotEmpty()

    private suspend fun pushAllLocalToCloudUnlocked(): CloudSyncResult {
        val currentSettings = settingsRepository.get()
        if (!currentSettings.isConfigured) {
            return CloudSyncResult(errors = mapOf("Transaksi" to "URL & Secret backend belum diatur"))
        }
        val mainTag = WebhookClient.shortDeploymentTag(currentSettings.webhookUrl)
        val txs = db.transactionDao().getAll()
        val budgets = db.budgetDao().getAll()
        val goals = db.goalDao().getAll()
        val recurring = db.recurringDao().getAll()
        val debts = db.debtDao().getAll()
        val debtMap = debts.associateBy { it.id }
        val payments = db.debtDao().getAllPayments()
        val envelopes = db.envelopeDao().getAll()
        val gifts = db.giftDao().getAll()
        val cryptoAssets = db.cryptoDao().getAll()
        val bankPockets = db.bankVaultDao().getAllPockets()
        val bankDeposits = db.bankVaultDao().getAllDeposits()
        val businessTxs = db.businessDao().getAll()
        val creditCards = db.creditCardDao().getAllCards()
        val creditInstallments = db.creditCardDao().getAllInstallments()
        val useCustomEnv = currentSettings.hasCustomEnvelopeBackend
        val useCustomBiz = currentSettings.hasCustomBusinessBackend

        val bulkRes = runCatching {
            webhookClient.pushAllData { sec ->
                PushAllDataRequest(
                    secret = sec,
                    transactions = txs.map { it.toDto() },
                    budgets = budgets.map { it.toDto() },
                    goals = goals.map { it.toDto() },
                    recurring = recurring.map { it.toDto() },
                    debts = debts.map { it.toDto() },
                    debtPayments = payments.map { it.toDto(debtMap[it.debtId]) },
                    envelopes = if (useCustomEnv) emptyList() else envelopes.map { it.toDto() },
                    gifts = if (useCustomEnv) emptyList() else gifts.map { it.toDto() },
                    crypto = cryptoAssets.map { it.toDto() },
                    bankPockets = bankPockets.map { it.toDto() },
                    bankDeposits = bankDeposits.map { it.toDto() },
                    businessTransactions = if (useCustomBiz) emptyList() else businessTxs.map { it.toDto() },
                    creditCards = creditCards.map { it.toDto() },
                    creditInstallments = creditInstallments.map { it.toDto() },
                    noSpendCheckIns = currentSettings.noSpendCheckIns,
                    accountPrefs = settingsRepository.currentAccountPrefsDto()
                )
            }
        }

        val errors = linkedMapOf<String, String>()
        if (bulkRes.isSuccess) {
            bulkRes.getOrNull()?.noSpendCheckIns?.let { mergedDates ->
                settingsRepository.replaceNoSpendCheckIns(mergedDates, syncedUrl = currentSettings.webhookUrl)
                settingsRepository.clearAllPendingNoSpendToggles(syncedUrl = currentSettings.webhookUrl)
            }
            bulkRes.getOrNull()?.accountPrefs?.let { savedPrefs ->
                val respVer = bulkRes.getOrNull()?.apiVersion ?: 0
                val moneyPersisted = respVer >= 9 ||
                    savedPrefs.moneyOrder.isNotEmpty() ||
                    currentSettings.moneyOrder == DEFAULT_MONEY_ORDER
                if (moneyPersisted) {
                    settingsRepository.markAccountPrefsSynced(savedPrefs.updatedAt, currentSettings.webhookUrl)
                }
            }
            txs.forEach { db.transactionDao().markSynced(it.id) }
            PendingIdStore(appContext, "budget").resetForNewBackend()
            PendingIdStore(appContext, "goal").resetForNewBackend()
            PendingIdStore(appContext, "recurring").resetForNewBackend()
            PendingIdStore(appContext, "debt").resetForNewBackend()
            PendingIdStore(appContext, "debt_payment").resetForNewBackend()
            PendingIdStore(appContext, "crypto").resetForNewBackend()
            PendingIdStore(appContext, "bank_pocket").resetForNewBackend()
            PendingIdStore(appContext, "bank_deposit").resetForNewBackend()
            if (!useCustomEnv) {
                PendingIdStore(appContext, "envelope").resetForNewBackend()
                PendingIdStore(appContext, "reception_gift").resetForNewBackend()
            }
            _legacyServerWarning.value = null
        } else {
            val errMsg = bulkRes.exceptionOrNull()?.message.orEmpty()
            // Fallback ke pengiriman satu per satu jika Code.gs masih v3 (belum punya pushAllData)
            if (errMsg.contains("Missing transaction", ignoreCase = true)) {
                val snapshot = runCatching { repository.balanceSnapshot() }.getOrNull()
                for (tx in txs) {
                    runCatching {
                        webhookClient.send(tx.toDto(), balances = snapshot, notify = false)
                        db.transactionDao().markSynced(tx.id)
                    }.onFailure { e -> errors.putIfAbsent("Transaksi", e.message ?: "Gagal upload") }
                }
                for (b in budgets) {
                    if (!webhookClient.syncBudget(b.toDto())) errors.putIfAbsent("Budget", "Gagal upload budget")
                }
                for (g in goals) {
                    if (!webhookClient.syncGoal(g.toDto())) errors.putIfAbsent("Goal", "Gagal upload goal")
                }
                for (r in recurring) {
                    if (!webhookClient.syncRecurring(r.toDto())) errors.putIfAbsent("Transaksi Berulang", "Gagal upload rutin")
                }
                for (d in debts) {
                    if (!webhookClient.syncDebt(d.toDto())) errors.putIfAbsent("Hutang/Piutang", "Gagal upload hutang ($mainTag)")
                }
                for (p in payments) {
                    if (!webhookClient.syncDebtPayment(p.toDto(debtMap[p.debtId]))) {
                        errors.putIfAbsent("Riwayat Cicilan", "Gagal upload cicilan")
                    }
                }
                if (!useCustomEnv) {
                    if (envelopes.isNotEmpty() && !webhookClient.syncEnvelopesBatch(envelopes.map { it.toDto() })) {
                        errors.putIfAbsent("Resepsi", "Gagal upload amplop resepsi")
                    }
                    if (gifts.isNotEmpty() && !webhookClient.syncGiftsBatch(gifts.map { it.toDto() })) {
                        errors.putIfAbsent("Resepsi", "Gagal upload kado resepsi")
                    }
                }
            } else {
                errors["Transaksi"] = "${errMsg.ifBlank { "Gagal upload ke Google Sheet" }} ($mainTag)"
            }
        }

        if (useCustomEnv) {
            if (envelopes.isNotEmpty() && !webhookClient.syncEnvelopesBatch(envelopes.map { it.toDto() })) {
                errors["Resepsi"] = "Gagal upload amplop ke URL khusus Resepsi"
            }
            if (gifts.isNotEmpty() && !webhookClient.syncGiftsBatch(gifts.map { it.toDto() })) {
                errors["Resepsi"] = "Gagal upload kado ke URL khusus Resepsi"
            }
        }

        val res = CloudSyncResult(
            pushedTransactions = txs.size,
            transactions = txs.size,
            budgets = budgets.size,
            goals = goals.size,
            recurring = recurring.size,
            debts = debts.size,
            debtPayments = payments.size,
            envelopes = envelopes.size,
            gifts = gifts.size,
            crypto = cryptoAssets.size,
            bankPockets = bankPockets.size,
            bankDeposits = bankDeposits.size,
            errors = errors.toMap()
        )
        if (errors.isEmpty()) {
            lastFullSyncAtMs = System.currentTimeMillis()
        }
        lastSyncResult = res
        return res
    }

    override fun launchPushAllLocalToCloud(): Deferred<CloudSyncResult> = appScope.async {
        syncMutex.withLock {
            pushAllLocalToCloudUnlocked()
        }
    }

    override fun launchConnectOrSwitchBackend(includeEnvelopes: Boolean): Deferred<CloudSyncResult> {
        val job = appScope.async {
            val currentSettings = settingsRepository.get()
            if (!currentSettings.isConfigured) {
                return@async CloudSyncResult()
            }
            // Cek dulu apakah Google Sheet tujuan kosong total sementara HP punya data lokal:
            // Jika Sheet baru masih kosong, otomatis unggah seluruh data HP ke Sheet baru (jangan dihapus!).
            val probe = runCatching { webhookClient.fetchDashboardData() }.getOrNull()
            val remoteEmpty = probe != null &&
                probe.transactions.isNullOrEmpty() &&
                probe.budgets.isNullOrEmpty() &&
                probe.goals.isNullOrEmpty() &&
                probe.recurring.isNullOrEmpty() &&
                probe.debts.isNullOrEmpty() &&
                probe.debtPayments.isNullOrEmpty() &&
                probe.envelopes.isNullOrEmpty() &&
                probe.gifts.isNullOrEmpty() &&
                probe.crypto.isNullOrEmpty() &&
                probe.bankPockets.isNullOrEmpty() &&
                probe.bankDeposits.isNullOrEmpty()
            if (remoteEmpty && hasAnyLocalData()) {
                syncMutex.withLock {
                    pushAllLocalToCloudUnlocked()
                }
            } else {
                reloadAllFromCloud(
                    clearLocalFirst = true,
                    pushPendingFirst = false,
                    includeEnvelopes = includeEnvelopes,
                    skipIfRecentMs = 0L
                )
            }
        }
        activeClearReload = job
        return job
    }

    /**
     * Rekonsiliasi 2 arah daftar Check-in Rp 0 (Api Streak) antara lokal HP dan cloud Apps Script.
     * - Jika ada toggle offline tertunda, replay ke atas state cloud lalu push ke cloud.
     * - Jika migrasi pertama kali ke backend v7 dan ada check-in lokal lama, gabungkan (merge) ke cloud.
     * - Selain itu adopsi state cloud secara penuh agar toggle/pembatalan dari Web langsung tercermin di HP.
     */
    private suspend fun reconcileCloudNoSpendCheckIns(
        cloudDates: List<String>,
        apiVersion: Int,
        webhookUrl: String
    ) {
        val cleanCloud = cloudDates.map { com.catalyst.ai.util.normalizeIsoDate(it) }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
        val pending = settingsRepository.getPendingNoSpendToggles()
        val localDates = settingsRepository.get().noSpendCheckIns
        val alreadySynced = settingsRepository.isNoSpendSyncedForUrl(webhookUrl)

        if (pending.isNotEmpty()) {
            val merged = cleanCloud.toMutableSet()
            pending.forEach { (date, enabled) ->
                val clean = com.catalyst.ai.util.normalizeIsoDate(date)
                if (clean.isNotBlank()) {
                    if (enabled) merged.add(clean) else merged.remove(clean)
                }
            }
            val finalList = merged.sorted().takeLast(400)
            settingsRepository.replaceNoSpendCheckIns(finalList)
            if (apiVersion >= 7) {
                runCatching { webhookClient.syncStreakNoSpendSync(finalList, mode = "replace") }
                    .onSuccess { resp ->
                        resp.noSpendCheckIns?.let {
                            settingsRepository.replaceNoSpendCheckIns(it, syncedUrl = webhookUrl)
                        }
                        settingsRepository.clearAllPendingNoSpendToggles(syncedUrl = webhookUrl)
                    }
            }
            return
        }

        val hasUnsyncedLocal = !alreadySynced && localDates.any { it !in cleanCloud }
        if (hasUnsyncedLocal) {
            val merged = (cleanCloud + localDates).distinct().sorted().takeLast(400)
            settingsRepository.replaceNoSpendCheckIns(merged)
            if (apiVersion >= 7) {
                runCatching { webhookClient.syncStreakNoSpendSync(merged, mode = "merge") }
                    .onSuccess { resp ->
                        resp.noSpendCheckIns?.let {
                            settingsRepository.replaceNoSpendCheckIns(it, syncedUrl = webhookUrl)
                        }
                        settingsRepository.clearAllPendingNoSpendToggles(syncedUrl = webhookUrl)
                    }
            }
            return
        }

        settingsRepository.replaceNoSpendCheckIns(
            cleanCloud,
            syncedUrl = if (apiVersion >= 7) webhookUrl else null
        )
    }

    /**
     * Rekonsiliasi 2 arah tata letak dompet & menu Money (`accountOrder`, `addedAccounts`,
     * `customAccountGroups`, `moneyOrder`) antara HP Android dan Web Dashboard melalui Apps Script v8/v9.
     */
    private suspend fun reconcileCloudAccountPrefs(
        cloud: AccountPrefsDto,
        apiVersion: Int,
        webhookUrl: String
    ) {
        val localDirty = settingsRepository.isAccountPrefsDirty()
        val localAt = settingsRepository.accountPrefsUpdatedAt()
        val alreadySynced = settingsRepository.isAccountPrefsSyncedForUrl(webhookUrl)
        val curSettings = settingsRepository.get()
        val curMoneyOrder = normalizeMoneyOrder(curSettings.moneyOrder)
        val curMoneyHidden = normalizeHiddenMoneySections(curSettings.hiddenMoneySections)
        val curCustomCats = curSettings.customCategories
        val curCustomBlocks = normalizeCustomBlockRules(curSettings.customBlockRules)
        val cloudEmpty = cloud.updatedAt <= 0L &&
            cloud.accountOrder.isEmpty() &&
            cloud.addedAccounts.isEmpty() &&
            cloud.moneyOrder.isEmpty() &&
            cloud.hiddenMoneySections.isEmpty() &&
            cloud.customCategories.isEmpty() &&
            cloud.customBlockRules.isEmpty()
        val localHasCustomMoneyOrderNotOnCloud = apiVersion >= 9 &&
            cloud.moneyOrder.isEmpty() &&
            curMoneyOrder != DEFAULT_MONEY_ORDER
        val localHasHiddenMoneyNotOnCloud = apiVersion >= 11 &&
            cloud.hiddenMoneySections.isEmpty() &&
            curMoneyHidden.isNotEmpty()
        val localHasCustomCatsNotOnCloud = apiVersion >= 13 &&
            cloud.customCategories.isEmpty() &&
            curCustomCats.isNotEmpty()
        val localHasCustomBlocksNotOnCloud = apiVersion >= 14 &&
            cloud.customBlockRules.isEmpty() &&
            curCustomBlocks.isNotEmpty()

        val shouldPushLocal = localDirty ||
            (cloudEmpty && !alreadySynced) ||
            localHasCustomMoneyOrderNotOnCloud ||
            localHasHiddenMoneyNotOnCloud ||
            localHasCustomCatsNotOnCloud ||
            localHasCustomBlocksNotOnCloud ||
            (localAt > cloud.updatedAt && localAt > 0L)

        if (shouldPushLocal) {
            if (apiVersion >= 8) {
                val dto = settingsRepository.currentAccountPrefsDto()
                runCatching {
                    webhookClient.syncAccountPrefs(
                        dto,
                        force = localDirty || localHasCustomMoneyOrderNotOnCloud || localHasHiddenMoneyNotOnCloud || localHasCustomCatsNotOnCloud || localHasCustomBlocksNotOnCloud
                    )
                }
                    .onSuccess { resp ->
                        val saved = resp.accountPrefs ?: dto
                        val moneyPersisted = resp.apiVersion >= 9 ||
                            saved.moneyOrder.isNotEmpty() ||
                            curMoneyOrder == DEFAULT_MONEY_ORDER
                        val catsPersisted = resp.apiVersion >= 13 ||
                            saved.customCategories.isNotEmpty() ||
                            curCustomCats.isEmpty()
                        val blocksPersisted = resp.apiVersion >= 14 ||
                            saved.customBlockRules.isNotEmpty() ||
                            curCustomBlocks.isEmpty()
                        if (moneyPersisted && catsPersisted && blocksPersisted) {
                            settingsRepository.markAccountPrefsSynced(saved.updatedAt, webhookUrl)
                        }
                    }
            }
            return
        }

        if (cloud.accountOrder.isNotEmpty() ||
            cloud.addedAccounts.isNotEmpty() ||
            cloud.moneyOrder.isNotEmpty() ||
            cloud.hiddenMoneySections.isNotEmpty() ||
            cloud.customCategories.isNotEmpty() ||
            cloud.customBlockRules.isNotEmpty()
        ) {
            settingsRepository.applyRemoteAccountPrefs(
                remote = cloud,
                syncedUrl = if (apiVersion >= 8) webhookUrl else null,
                apiVersion = apiVersion
            )
        }
    }

    override suspend fun clearLocalFinanceData(includeReception: Boolean) {
        syncMutex.withLock {
            clearLocalFinanceDataUnlocked(includeReception = includeReception)
        }
    }

    private suspend fun clearLocalFinanceDataUnlocked(includeReception: Boolean) {
        lastFullSyncAtMs = 0L
        repository.clearLocal()
        budgetRepository.clearLocal()
        goalRepository.clearLocal()
        recurringRepository.clearLocal()
        debtRepository.clearLocal()
        cryptoRepository.clearLocal()
        bankVaultRepository.clearLocal()
        creditCardRepository.clearLocal()
        receiptPhotoStore.clearAllLocal()
        runCatching { db.notificationLogDao().deleteAll() }
        runCatching { db.screenCaptureDao().deleteAll() }
        if (includeReception) {
            envelopeRepository.clearLocal()
        }
        val curUrl = settingsRepository.get().webhookUrl.ifBlank { null }
        settingsRepository.replaceNoSpendCheckIns(emptyList(), syncedUrl = curUrl)
        settingsRepository.clearAllPendingNoSpendToggles(syncedUrl = curUrl)
        com.catalyst.ai.widget.WidgetUpdater.scheduleRefresh(appContext, delayMs = 0L)
    }

    override suspend fun resetAllDataKeepConnection(includeReception: Boolean): Result<Int> = runCatching {
        syncMutex.withLock {
            val cur = settingsRepository.get()
            var totalCleared = 0
            if (cur.isConfigured) {
                val mainReset = webhookClient.resetAllCloudData(
                    includeReception = includeReception && !cur.hasCustomEnvelopeBackend,
                    resetAccountPrefs = false
                )
                totalCleared += mainReset.totalCleared
            }
            if (includeReception && cur.hasCustomEnvelopeBackend) {
                val envReset = webhookClient.resetAllCloudDataAt(
                    url = cur.effectiveEnvelopeUrl(),
                    secret = cur.effectiveEnvelopeSecret(),
                    includeReception = true,
                    resetAccountPrefs = false
                )
                totalCleared += envReset.totalCleared
            }
            clearLocalFinanceDataUnlocked(includeReception = includeReception)
            totalCleared
        }
    }

    override suspend fun applyInitialBalancesAfterReset(
        entries: List<com.catalyst.ai.util.InitialBalanceEntry>
    ): Result<Int> = runCatching {
        val sanitized = com.catalyst.ai.util.InitialBalanceHelper.sanitizeEntries(entries)
        sanitized.forEach { entry ->
            settingsRepository.addAccount(entry.wallet)
        }
        val txs = com.catalyst.ai.util.InitialBalanceHelper.buildTransactions(sanitized)
        txs.forEach { tx ->
            repository.saveAndSync(tx, notify = false, announce = false)
        }
        com.catalyst.ai.widget.WidgetUpdater.scheduleRefresh(appContext, delayMs = 0L)
        txs.size
    }

    private fun pushAccountPrefsAsync() {
        val cur = settingsRepository.get()
        if (!cur.isConfigured) return
        val dto = settingsRepository.currentAccountPrefsDto()
        val curMoneyOrder = normalizeMoneyOrder(cur.moneyOrder)
        appScope.launch {
            runCatching { webhookClient.syncAccountPrefs(dto, force = true) }
                .onSuccess { resp ->
                    val saved = resp.accountPrefs ?: dto
                    val moneyPersisted = resp.apiVersion >= 9 ||
                        saved.moneyOrder.isNotEmpty() ||
                        curMoneyOrder == DEFAULT_MONEY_ORDER
                    val catsPersisted = resp.apiVersion >= 13 ||
                        saved.customCategories.isNotEmpty() ||
                        cur.customCategories.isEmpty()
                    val blocksPersisted = resp.apiVersion >= 14 ||
                        saved.customBlockRules.isNotEmpty() ||
                        cur.customBlockRules.isEmpty()
                    if (moneyPersisted && catsPersisted && blocksPersisted) {
                        settingsRepository.markAccountPrefsSynced(saved.updatedAt, cur.webhookUrl)
                    }
                }
        }
    }

    init {
        // Hook agar saat transaksi save, Budget threshold ke-check otomatis
        repository.onAfterSave = { tx ->
            budgetRepository.maybeNotifyThreshold(tx.kategori)
        }
        // Notifikasi "pencatatan berhasil" (tidak memblokir proses simpan)
        repository.onRecorded = { event ->
            successNotifier.announceAsync(event)
        }
        // Auto-refresh Widget layar utama saat database atau preferensi berubah
        db.invalidationTracker.addObserver(
            object : androidx.room.InvalidationTracker.Observer(
                "transactions", "budgets", "goals", "debts", "debt_payments", "recurring_rules",
                "bank_pockets", "bank_deposits", "crypto_assets", "reception_envelopes",
                "reception_gifts", "business_transactions", "notification_logs"
            ) {
                override fun onInvalidated(tables: Set<String>) {
                    com.catalyst.ai.widget.WidgetUpdater.scheduleRefresh(appContext)
                }
            }
        )
        settingsRepository.onDisplayPrefChanged = {
            com.catalyst.ai.widget.WidgetUpdater.scheduleRefresh(appContext, delayMs = 50L)
        }
        settingsRepository.onAccountPrefsChanged = {
            pushAccountPrefsAsync()
        }
        // Bersihkan cache APK lama yang sudah terpasang & cek pembaruan secara diam-diam (maks 1x per 6 jam)
        appScope.launch {
            runCatching { appUpdateDownloader.cleanupInstalledUpdates() }
            runCatching { checkAppUpdateAndNotify(force = false) }
        }
    }
}
