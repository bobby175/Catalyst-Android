package com.catalyst.ai.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.MainActivity
import com.catalyst.ai.R
import com.catalyst.ai.data.AppDatabase
import com.catalyst.ai.data.BankDepositEntity
import com.catalyst.ai.data.CryptoAssetEntity
import com.catalyst.ai.data.DebtType
import com.catalyst.ai.data.RecurringRuleEntity
import com.catalyst.ai.data.SettingsRepository
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.data.WidgetNavigationHolder
import com.catalyst.ai.ui.canonicalAccountName
import com.catalyst.ai.ui.isBalanceAdjustmentCategory
import com.catalyst.ai.ui.loadOfficialAccountLogoBitmap
import com.catalyst.ai.ui.styleForAccount
import com.catalyst.ai.util.AssetGrowthTrend
import com.catalyst.ai.util.BankVaultCalculator
import com.catalyst.ai.util.BusinessCalculator
import com.catalyst.ai.util.StreakCalculator
import com.catalyst.ai.util.WeekDayState
import com.catalyst.ai.util.currentMonthYM
import com.catalyst.ai.util.firstDayOfMonth
import com.catalyst.ai.util.formatMonthlyAssetGrowth
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.formatTanggalReadable
import com.catalyst.ai.util.lastDayOfMonth
import com.catalyst.ai.util.monthLabel
import com.catalyst.ai.util.monthYMOf
import com.catalyst.ai.util.shortTanggalReadable
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object WidgetUpdater {
    const val ACTION_TOGGLE_HIDE_BALANCE = "com.catalyst.ai.widget.TOGGLE_HIDE_BALANCE"
    const val ACTION_REFRESH_ALL = "com.catalyst.ai.widget.REFRESH_ALL"
    const val ACTION_TOGGLE_NO_SPEND = "com.catalyst.ai.widget.TOGGLE_NO_SPEND"
    const val ACTION_REFRESH_CRYPTO = "com.catalyst.ai.widget.REFRESH_CRYPTO"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var debounceJob: Job? = null

    fun scheduleRefresh(context: Context, delayMs: Long = 220L) {
        val appCtx = context.applicationContext
        debounceJob?.cancel()
        debounceJob = scope.launch {
            if (delayMs > 0) delay(delayMs)
            refreshAllBlocking(appCtx)
        }
    }

    internal fun formatSignedPctCompact(pct: Double): String {
        if (!pct.isFinite()) return "0,0%"
        val clamped = pct.coerceIn(-999.9, 999.9)
        val sign = if (clamped >= 0.0) "+" else "-"
        return "$sign${String.format(Locale.forLanguageTag("id-ID"), "%.1f", abs(clamped))}%"
    }

    internal fun frequencyLabelId(freq: String): String = when (freq.uppercase(Locale.US)) {
        "DAILY" -> "Harian"
        "WEEKLY" -> "Mingguan"
        "YEARLY" -> "Tahunan"
        else -> "Bulanan"
    }

    internal fun computeSavingRatePct(income: Double, expense: Double): Int {
        if (!income.isFinite() || income <= 0.0) return 0
        return (((income - expense) / income) * 100.0).roundToInt().coerceIn(-99, 100)
    }

    suspend fun refreshAllBlocking(context: Context) {
        val appCtx = context.applicationContext
        val mgr = AppWidgetManager.getInstance(appCtx)

        val dashIds = mgr.getAppWidgetIds(ComponentName(appCtx, DashboardWidgetProvider::class.java))
        val quickIds = mgr.getAppWidgetIds(ComponentName(appCtx, QuickActionsWidgetProvider::class.java))
        val walletIds = mgr.getAppWidgetIds(ComponentName(appCtx, WalletWidgetProvider::class.java))
        val moneyIds = mgr.getAppWidgetIds(ComponentName(appCtx, MoneyTrackerWidgetProvider::class.java))
        val debtIds = mgr.getAppWidgetIds(ComponentName(appCtx, DebtWidgetProvider::class.java))
        val streakIds = mgr.getAppWidgetIds(ComponentName(appCtx, StreakWidgetProvider::class.java))
        val vaultIds = mgr.getAppWidgetIds(ComponentName(appCtx, BankVaultWidgetProvider::class.java))
        val cryptoIds = mgr.getAppWidgetIds(ComponentName(appCtx, CryptoWidgetProvider::class.java))
        val statsIds = mgr.getAppWidgetIds(ComponentName(appCtx, StatsWidgetProvider::class.java))
        val recurringIds = mgr.getAppWidgetIds(ComponentName(appCtx, RecurringWidgetProvider::class.java))
        val receptionIds = mgr.getAppWidgetIds(ComponentName(appCtx, ReceptionWidgetProvider::class.java))
        val businessIds = mgr.getAppWidgetIds(ComponentName(appCtx, BusinessWidgetProvider::class.java))
        val autoIds = mgr.getAppWidgetIds(ComponentName(appCtx, AutoCaptureWidgetProvider::class.java))

        val anyActive = dashIds.isNotEmpty() || quickIds.isNotEmpty() || walletIds.isNotEmpty() ||
            moneyIds.isNotEmpty() || debtIds.isNotEmpty() || streakIds.isNotEmpty() ||
            vaultIds.isNotEmpty() || cryptoIds.isNotEmpty() || statsIds.isNotEmpty() ||
            recurringIds.isNotEmpty() || receptionIds.isNotEmpty() || businessIds.isNotEmpty() ||
            autoIds.isNotEmpty()
        if (!anyActive) return

        val db = AppDatabase.get(appCtx)
        val settingsRepo = (appCtx as? CatalystApp)?.container?.settingsRepository ?: SettingsRepository(appCtx)
        val appSettings = settingsRepo.get()
        val hide = appSettings.hideBalance
        val ym = currentMonthYM()

        val needsTxs = dashIds.isNotEmpty() || walletIds.isNotEmpty() || moneyIds.isNotEmpty() ||
            streakIds.isNotEmpty() || vaultIds.isNotEmpty() || statsIds.isNotEmpty() || autoIds.isNotEmpty()
        val allTxs = if (needsTxs) runCatching { db.transactionDao().getAll() }.getOrDefault(emptyList()) else emptyList()

        val streakStats by lazy {
            StreakCalculator.calculate(
                transactionDates = allTxs.map { it.tanggal },
                noSpendDates = appSettings.noSpendCheckIns,
                today = todayIso()
            )
        }

        val balanceByAcc by lazy {
            val map = mutableMapOf<String, Double>()
            appSettings.addedAccounts.forEach { acc ->
                val canon = canonicalAccountName(acc)
                if (canon.isNotBlank()) map.putIfAbsent(canon, 0.0)
            }
            allTxs.forEach { tx ->
                val acc = canonicalAccountName(tx.akun.ifBlank { "Tunai" }).ifBlank { "Tunai" }
                val delta = if (tx.tipe.equals("Pemasukan", true)) tx.jumlah else -tx.jumlah
                map[acc] = (map[acc] ?: 0.0) + delta
            }
            if (map.isEmpty()) map["Tunai"] = 0.0
            map
        }

        val emeraldFg = ContextCompat.getColor(appCtx, R.color.widget_emerald_fg)
        val roseFg = ContextCompat.getColor(appCtx, R.color.widget_rose_fg)
        val textSecondary = ContextCompat.getColor(appCtx, R.color.widget_text_secondary)
        val orangeFg = ContextCompat.getColor(appCtx, R.color.widget_orange_fg)
        val cyanFg = ContextCompat.getColor(appCtx, R.color.widget_cyan_fg)

        // 1. Dashboard (Total Aset & Aksi Cepat)
        if (dashIds.isNotEmpty()) {
            val allIncome = allTxs.filter { it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }
            val allExpense = allTxs.filter { it.tipe.equals("Pengeluaran", true) }.sumOf { it.jumlah }
            val balance = allIncome - allExpense

            val monthlyNonTransfer = allTxs.filter {
                !isBalanceAdjustmentCategory(it.kategori) && monthYMOf(it.tanggal) == ym
            }
            val income = monthlyNonTransfer.filter { it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }
            val expense = monthlyNonTransfer.filter { it.tipe.equals("Pengeluaran", true) }.sumOf { it.jumlah }
            val growth = formatMonthlyAssetGrowth(income - expense, hidden = hide, currentBalance = balance)
            val growthColor = when (growth.trend) {
                AssetGrowthTrend.POSITIVE -> Color.parseColor("#FFD1FAE5")
                AssetGrowthTrend.NEGATIVE -> Color.parseColor("#FFFFCDD2")
                AssetGrowthTrend.NEUTRAL -> Color.parseColor("#E6FFFFFF")
            }

            val views = RemoteViews(appCtx.packageName, R.layout.widget_dashboard).apply {
                setTextViewText(R.id.tv_dash_month, monthLabel(ym))
                setTextViewText(R.id.tv_dash_streak, "🔥 ${streakStats.currentStreak}")
                setTextViewText(R.id.tv_dash_balance, if (hide) "Rp ••••••" else formatRupiah(balance))
                setTextViewText(R.id.tv_dash_growth, growth.text)
                setTextColor(R.id.tv_dash_growth, growthColor)
                setTextViewText(R.id.tv_dash_income, if (hide) "↗ ••••" else "↗ ${formatRupiah(income)}")
                setTextViewText(R.id.tv_dash_expense, if (hide) "↘ ••••" else "↘ ${formatRupiah(expense)}")
                setImageViewResource(R.id.btn_dash_eye, if (hide) R.drawable.ic_w_eye_off else R.drawable.ic_w_eye)

                setOnClickPendingIntent(R.id.btn_open_home, navPendingIntent(appCtx, "home"))
                setOnClickPendingIntent(R.id.btn_dash_eye, actionPendingIntent(appCtx, ACTION_TOGGLE_HIDE_BALANCE, 901))
                setOnClickPendingIntent(R.id.btn_dash_refresh, actionPendingIntent(appCtx, ACTION_REFRESH_ALL, 902))
                setOnClickPendingIntent(R.id.btn_dash_voice, navPendingIntent(appCtx, "voice"))
                setOnClickPendingIntent(R.id.btn_dash_scan, navPendingIntent(appCtx, "scan"))
                setOnClickPendingIntent(R.id.btn_dash_manual, navPendingIntent(appCtx, "add"))
                setOnClickPendingIntent(R.id.btn_dash_transfer, navPendingIntent(appCtx, "transfer"))
            }
            mgr.updateAppWidget(dashIds, views)
        }

        // 2. Quick Actions (Catat Cepat AI)
        if (quickIds.isNotEmpty()) {
            val views = RemoteViews(appCtx.packageName, R.layout.widget_quick_actions).apply {
                setOnClickPendingIntent(R.id.btn_q_voice, navPendingIntent(appCtx, "voice"))
                setOnClickPendingIntent(R.id.btn_q_scan, navPendingIntent(appCtx, "scan"))
                setOnClickPendingIntent(R.id.btn_q_manual, navPendingIntent(appCtx, "add"))
                setOnClickPendingIntent(R.id.btn_q_transfer, navPendingIntent(appCtx, "transfer"))
            }
            mgr.updateAppWidget(quickIds, views)
        }

        // 3. Wallets (Dompet & Akun dengan logo bank resmi)
        if (walletIds.isNotEmpty()) {
            val orderMap = appSettings.accountOrder.withIndex().associate { it.value.lowercase() to it.index }
            val ordered = balanceByAcc.entries.sortedWith(
                compareByDescending<Map.Entry<String, Double>> { abs(it.value) > 0.01 }
                    .thenBy { orderMap[it.key.lowercase()] ?: Int.MAX_VALUE }
                    .thenBy { it.key.lowercase() }
            )
            val totalAll = ordered.sumOf { it.value }
            val top3 = ordered.take(3)
            val views = RemoteViews(appCtx.packageName, R.layout.widget_wallets).apply {
                setImageViewResource(R.id.btn_wallet_eye, if (hide) R.drawable.ic_w_eye_off else R.drawable.ic_w_eye)
                setTextViewText(R.id.tv_wallet_total, if (hide) "Rp ••••••" else formatRupiah(totalAll))
                setOnClickPendingIntent(R.id.btn_wallet_eye, actionPendingIntent(appCtx, ACTION_TOGGLE_HIDE_BALANCE, 903))
                setOnClickPendingIntent(R.id.btn_wallet_transfer, navPendingIntent(appCtx, "transfer"))
                setOnClickPendingIntent(R.id.widget_wallets_root, navPendingIntent(appCtx, "home"))

                bindWalletRow(appCtx, this, R.id.wallet_row_1, R.id.iv_w1_logo, R.id.tv_w1_name, R.id.tv_w1_tag, R.id.tv_w1_bal, top3.getOrNull(0), hide)
                bindWalletRow(appCtx, this, R.id.wallet_row_2, R.id.iv_w2_logo, R.id.tv_w2_name, R.id.tv_w2_tag, R.id.tv_w2_bal, top3.getOrNull(1), hide)
                bindWalletRow(appCtx, this, R.id.wallet_row_3, R.id.iv_w3_logo, R.id.tv_w3_name, R.id.tv_w3_tag, R.id.tv_w3_bal, top3.getOrNull(2), hide)

                val activeCount = ordered.count { abs(it.value) > 0.01 }
                val moreText = when {
                    activeCount > 3 -> "+ ${activeCount - 3} akun aktif lainnya · Tap dompet untuk riwayat"
                    else -> "Tap dompet untuk riwayat · Total ${ordered.size} akun"
                }
                setTextViewText(R.id.tv_wallet_more, moreText)
                setOnClickPendingIntent(R.id.tv_wallet_more, navPendingIntent(appCtx, "home"))
            }
            mgr.updateAppWidget(walletIds, views)
        }

        // 4. Budget & Goal
        if (moneyIds.isNotEmpty()) {
            val budgets = runCatching { db.budgetDao().getEnabledByMonth(ym) }.getOrDefault(emptyList())
            val (start, end) = firstDayOfMonth(ym) to lastDayOfMonth(ym)
            val topBudget = budgets.map { b ->
                val spent = allTxs.asSequence()
                    .filter { it.tipe.equals("Pengeluaran", true) && !it.kategori.equals("Transfer", true) }
                    .filter { it.kategori.equals(b.kategori, true) && it.tanggal in start..end }
                    .sumOf { it.jumlah }
                val pct = if (b.limitAmount > 0) (spent / b.limitAmount) * 100.0 else 0.0
                Triple(b, spent, pct)
            }.maxByOrNull { it.third }

            val goals = runCatching { db.goalDao().getAll() }.getOrDefault(emptyList()).filter { it.enabled }
            val topGoal = goals.map { g ->
                val curSaldo = balanceByAcc[g.goalAkun] ?: g.currentAmount
                val pct = if (g.targetAmount > 0) ((curSaldo / g.targetAmount) * 100.0).coerceIn(0.0, 100.0) else 0.0
                Triple(g, curSaldo, pct)
            }.maxByOrNull { it.third }

            val views = RemoteViews(appCtx.packageName, R.layout.widget_money_tracker).apply {
                setTextViewText(R.id.tv_money_month, monthLabel(ym))
                if (topBudget != null) {
                    val (b, spent, pct) = topBudget
                    val pctInt = pct.roundToInt().coerceIn(0, 100)
                    setTextViewText(
                        R.id.tv_budget_title,
                        if (budgets.size > 1) "Budget: ${b.kategori} (+${budgets.size - 1})" else "Budget: ${b.kategori}"
                    )
                    setTextViewText(R.id.tv_budget_stat, "${pct.roundToInt()}%")
                    setTextViewText(
                        R.id.tv_budget_detail,
                        if (hide) "Terpakai Rp •••• / Rp ••••" else "${formatRupiah(spent)} / ${formatRupiah(b.limitAmount)}"
                    )
                    setProgressBar(R.id.pb_budget, 100, pctInt, false)
                } else {
                    setTextViewText(R.id.tv_budget_title, "Budget Bulanan")
                    setTextViewText(R.id.tv_budget_stat, "0%")
                    setTextViewText(R.id.tv_budget_detail, "Belum ada budget aktif bulan ini")
                    setProgressBar(R.id.pb_budget, 100, 0, false)
                }

                if (topGoal != null) {
                    val (g, curSaldo, pct) = topGoal
                    val pctInt = pct.roundToInt().coerceIn(0, 100)
                    setTextViewText(
                        R.id.tv_goal_title,
                        if (goals.size > 1) "Goal: ${g.name} (+${goals.size - 1})" else "Goal: ${g.name}"
                    )
                    setTextViewText(R.id.tv_goal_stat, "${pct.roundToInt()}%")
                    setTextViewText(
                        R.id.tv_goal_detail,
                        if (hide) "Terkumpul Rp •••• / Rp ••••" else "${formatRupiah(curSaldo)} / ${formatRupiah(g.targetAmount)}"
                    )
                    setProgressBar(R.id.pb_goal, 100, pctInt, false)
                } else {
                    setTextViewText(R.id.tv_goal_title, "Goal Tabungan")
                    setTextViewText(R.id.tv_goal_stat, "0%")
                    setTextViewText(R.id.tv_goal_detail, "Tap untuk buat target tabungan")
                    setProgressBar(R.id.pb_goal, 100, 0, false)
                }

                setOnClickPendingIntent(R.id.btn_money_budget, navPendingIntent(appCtx, "budget"))
                setOnClickPendingIntent(R.id.btn_money_goal, navPendingIntent(appCtx, "goal"))
            }
            mgr.updateAppWidget(moneyIds, views)
        }

        // 5. Debt (Hutang & Piutang)
        if (debtIds.isNotEmpty()) {
            val debts = runCatching { db.debtDao().getAll() }.getOrDefault(emptyList())
            val activeHutang = debts.filter { !it.settled && it.debtType == DebtType.HUTANG }
            val activePiutang = debts.filter { !it.settled && it.debtType == DebtType.PIUTANG }
            val sumHutang = activeHutang.sumOf { it.remaining }
            val sumPiutang = activePiutang.sumOf { it.remaining }
            val nearestDue = (activeHutang + activePiutang)
                .filter { it.dueDate.isNotBlank() }
                .minByOrNull { it.dueDate }

            val views = RemoteViews(appCtx.packageName, R.layout.widget_debt).apply {
                setTextViewText(R.id.tv_debt_hutang_amt, if (hide) "Rp ••••" else formatRupiah(sumHutang))
                setTextViewText(R.id.tv_debt_hutang_cnt, "${activeHutang.size} belum lunas")
                setTextViewText(R.id.tv_debt_piutang_amt, if (hide) "Rp ••••" else formatRupiah(sumPiutang))
                setTextViewText(R.id.tv_debt_piutang_cnt, "${activePiutang.size} belum lunas")
                setTextViewText(
                    R.id.tv_debt_note,
                    nearestDue?.let {
                        "Tempo terdekat: ${it.personName} (${formatTanggalReadable(it.dueDate)})"
                    } ?: "Tap kartu untuk bayar cicilan & riwayat"
                )
                setOnClickPendingIntent(R.id.btn_debt_hutang, navPendingIntent(appCtx, "debt:HUTANG"))
                setOnClickPendingIntent(R.id.btn_debt_piutang, navPendingIntent(appCtx, "debt:PIUTANG"))
                setOnClickPendingIntent(R.id.btn_debt_add, navPendingIntent(appCtx, "debt_add"))
            }
            mgr.updateAppWidget(debtIds, views)
        }

        // 6. Api Streak & Hari Hemat
        if (streakIds.isNotEmpty()) {
            val st = streakStats
            val statusText = when {
                st.checkedInNoSpendToday -> "Hari Hemat aktif · Api menyala aman!"
                st.loggedToday -> "Sudah mencatat hari ini · Api tetap menyala!"
                st.isAtRisk -> "Belum catat hari ini! Jaga apimu tetap menyala"
                else -> "Mulai catat atau check-in Hari Hemat hari ini"
            }
            val dayIds = intArrayOf(
                R.id.tv_day_0, R.id.tv_day_1, R.id.tv_day_2,
                R.id.tv_day_3, R.id.tv_day_4, R.id.tv_day_5, R.id.tv_day_6
            )
            val views = RemoteViews(appCtx.packageName, R.layout.widget_streak).apply {
                setTextViewText(R.id.tv_streak_tier, st.tier.title)
                setTextViewText(R.id.tv_streak_shield, "🛡️ ${st.shieldsAvailable}")
                setTextViewText(R.id.tv_streak_days, "🔥 ${st.currentStreak} Hari")
                setTextViewText(R.id.tv_streak_status, statusText)
                setTextViewText(R.id.tv_streak_best, "Rekor ${st.bestStreak} hr")
                setTextViewText(
                    R.id.btn_streak_nospend,
                    if (st.checkedInNoSpendToday) "✓ Hari Hemat Aktif" else "✓ Check-in Hari Hemat"
                )

                st.weekDays.take(7).forEachIndexed { idx, wd ->
                    val viewId = dayIds[idx]
                    setTextViewText(viewId, wd.label)
                    when (wd.state) {
                        WeekDayState.ACTIVE -> {
                            setInt(viewId, "setBackgroundResource", R.drawable.widget_day_active)
                            setTextColor(viewId, Color.WHITE)
                        }
                        WeekDayState.FROZEN -> {
                            setInt(viewId, "setBackgroundResource", R.drawable.widget_day_frozen)
                            setTextColor(viewId, cyanFg)
                        }
                        WeekDayState.TODAY_PENDING -> {
                            setInt(viewId, "setBackgroundResource", R.drawable.widget_day_today)
                            setTextColor(viewId, orangeFg)
                        }
                        WeekDayState.MISSED, WeekDayState.FUTURE -> {
                            setInt(viewId, "setBackgroundResource", R.drawable.widget_day_missed)
                            setTextColor(viewId, textSecondary)
                        }
                    }
                }

                setOnClickPendingIntent(R.id.widget_streak_root, navPendingIntent(appCtx, "home"))
                setOnClickPendingIntent(R.id.btn_streak_nospend, actionPendingIntent(appCtx, ACTION_TOGGLE_NO_SPEND, 904))
                setOnClickPendingIntent(R.id.btn_streak_add, navPendingIntent(appCtx, "add"))
            }
            mgr.updateAppWidget(streakIds, views)
        }

        // 7. Kantong Bank & Deposito
        if (vaultIds.isNotEmpty()) {
            val pockets = runCatching { db.bankVaultDao().getAllPockets() }.getOrDefault(emptyList()).filter { it.active }
            val deposits = runCatching { db.bankVaultDao().getAllDeposits() }.getOrDefault(emptyList())
            val activeDeposits = deposits.filter { it.status.equals(BankDepositEntity.STATUS_ACTIVE, true) }

            data class VaultRowData(val title: String, val meta: String, val amount: Double, val bankName: String)

            val pocketRows = pockets.map { p ->
                val accName = p.accountName()
                val bal = balanceByAcc.entries
                    .firstOrNull { it.key.equals(accName, ignoreCase = true) }?.value ?: 0.0
                val rateLabel = "${String.format(Locale.forLanguageTag("id-ID"), "%.2f", p.interestRatePa).trimEnd('0').trimEnd(',')}%/thn"
                VaultRowData("${p.bankName} · ${p.name}", rateLabel, bal, p.bankName)
            }
            val depositRows = activeDeposits.map { d ->
                val yieldSummary = BankVaultCalculator.calculateDepositYield(d)
                VaultRowData("${d.bankName} · Dep. ${d.title}", "${yieldSummary.daysRemaining}h lagi", d.principal, d.bankName)
            }

            val totalPocketBal = pocketRows.sumOf { it.amount }
            val totalDepositBal = activeDeposits.sumOf { it.principal }
            val totalVaultBal = totalPocketBal + totalDepositBal
            val monthlyInterestNet = pockets.sumOf { p ->
                val accName = p.accountName()
                val bal = balanceByAcc.entries.firstOrNull { it.key.equals(accName, ignoreCase = true) }?.value ?: 0.0
                BankVaultCalculator.estimateMonthlyInterest(bal, p.interestRatePa, p.taxRate, days = 30).net
            } + activeDeposits.sumOf { d ->
                BankVaultCalculator.estimateMonthlyInterest(d.principal, d.interestRatePa, d.taxRate, days = 30).net
            }

            val topRows = (pocketRows + depositRows).sortedByDescending { abs(it.amount) }.take(3)
            val firstBank = topRows.firstOrNull()?.bankName.orEmpty()

            val views = RemoteViews(appCtx.packageName, R.layout.widget_bank_vault).apply {
                setImageViewResource(R.id.btn_vault_eye, if (hide) R.drawable.ic_w_eye_off else R.drawable.ic_w_eye)
                setTextViewText(R.id.tv_vault_counts, "${pockets.size} Kantong · ${activeDeposits.size} Deposito Aktif")
                setTextViewText(R.id.tv_vault_total, if (hide) "Rp ••••••" else formatRupiah(totalVaultBal))
                setTextViewText(
                    R.id.tv_vault_interest,
                    if (hide) "+••••/bln" else "+${formatRupiah(monthlyInterestNet)}/bln"
                )

                val rowSpecs = listOf(
                    Triple(R.id.vault_row_1, R.id.tv_v1_name, Pair(R.id.tv_v1_meta, R.id.tv_v1_bal)),
                    Triple(R.id.vault_row_2, R.id.tv_v2_name, Pair(R.id.tv_v2_meta, R.id.tv_v2_bal)),
                    Triple(R.id.vault_row_3, R.id.tv_v3_name, Pair(R.id.tv_v3_meta, R.id.tv_v3_bal))
                )
                rowSpecs.forEachIndexed { idx, (rowId, nameId, pair) ->
                    val item = topRows.getOrNull(idx)
                    if (item == null) {
                        setViewVisibility(rowId, View.GONE)
                    } else {
                        setViewVisibility(rowId, View.VISIBLE)
                        setTextViewText(nameId, item.title)
                        setTextViewText(pair.first, item.meta)
                        setTextViewText(pair.second, if (hide) "Rp ••••" else formatRupiah(item.amount))
                        setOnClickPendingIntent(rowId, navPendingIntent(appCtx, "vault:${item.bankName}"))
                    }
                }
                setViewVisibility(R.id.tv_vault_empty, if (topRows.isEmpty()) View.VISIBLE else View.GONE)

                setOnClickPendingIntent(R.id.btn_vault_eye, actionPendingIntent(appCtx, ACTION_TOGGLE_HIDE_BALANCE, 905))
                val targetVault = if (firstBank.isNotBlank()) "vault:$firstBank" else "vault"
                setOnClickPendingIntent(R.id.btn_vault_open, navPendingIntent(appCtx, targetVault))
                setOnClickPendingIntent(R.id.widget_vault_root, navPendingIntent(appCtx, targetVault))
            }
            mgr.updateAppWidget(vaultIds, views)
        }

        // 8. Portofolio Crypto
        if (cryptoIds.isNotEmpty()) {
            val coins = runCatching { db.cryptoDao().getAll() }.getOrDefault(emptyList())
                .sortedWith(
                    compareByDescending<CryptoAssetEntity> { it.isHolding }
                        .thenByDescending { it.currentValueIdr }
                        .thenBy { if (it.marketCapRank > 0) it.marketCapRank else Int.MAX_VALUE }
                )
            val holdings = coins.filter { it.isHolding }
            val totalAsset = holdings.sumOf { it.currentValueIdr }
            val totalCost = holdings.sumOf { it.costBasisIdr }
            val totalProfit = totalAsset - totalCost
            val totalProfitPct = if (totalCost > 0.0) (totalProfit / totalCost) * 100.0 else 0.0
            val topCoins = coins.take(3)

            val views = RemoteViews(appCtx.packageName, R.layout.widget_crypto).apply {
                setTextViewText(R.id.tv_crypto_total, if (hide) "Rp ••••••" else formatRupiah(totalAsset))
                if (totalCost > 0.0) {
                    setTextViewText(R.id.tv_crypto_pnl, if (hide) "••••" else formatSignedPctCompact(totalProfitPct))
                    setTextColor(R.id.tv_crypto_pnl, if (totalProfit >= 0.0) emeraldFg else roseFg)
                    setInt(
                        R.id.tv_crypto_pnl,
                        "setBackgroundResource",
                        if (totalProfit >= 0.0) R.drawable.widget_pill_emerald else R.drawable.widget_pill_rose
                    )
                } else {
                    setTextViewText(R.id.tv_crypto_pnl, "${coins.size} koin")
                    setTextColor(R.id.tv_crypto_pnl, emeraldFg)
                    setInt(R.id.tv_crypto_pnl, "setBackgroundResource", R.drawable.widget_pill_emerald)
                }
                setTextViewText(
                    R.id.tv_crypto_meta,
                    "${holdings.size} aset · ${coins.size - holdings.size} pantau"
                )

                val cRows = listOf(
                    arrayOf(R.id.crypto_row_1, R.id.tv_c1_sym, R.id.tv_c1_name, R.id.tv_c1_price, R.id.tv_c1_chg),
                    arrayOf(R.id.crypto_row_2, R.id.tv_c2_sym, R.id.tv_c2_name, R.id.tv_c2_price, R.id.tv_c2_chg),
                    arrayOf(R.id.crypto_row_3, R.id.tv_c3_sym, R.id.tv_c3_name, R.id.tv_c3_price, R.id.tv_c3_chg)
                )
                cRows.forEachIndexed { idx, ids ->
                    val coin = topCoins.getOrNull(idx)
                    if (coin == null) {
                        setViewVisibility(ids[0], View.GONE)
                    } else {
                        setViewVisibility(ids[0], View.VISIBLE)
                        setTextViewText(ids[1], coin.symbol.uppercase(Locale.US))
                        setTextViewText(ids[2], coin.name)
                        setTextViewText(ids[3], if (coin.lastPriceIdr > 0.0) formatRupiah(coin.lastPriceIdr) else "—")
                        val up = coin.change24hPct >= 0.0
                        setTextViewText(ids[4], "${if (up) "▲" else "▼"}${formatSignedPctCompact(coin.change24hPct)}")
                        setTextColor(ids[4], if (up) emeraldFg else roseFg)
                        setOnClickPendingIntent(ids[0], navPendingIntent(appCtx, "crypto:${coin.coinId}"))
                    }
                }
                setViewVisibility(R.id.tv_crypto_empty, if (topCoins.isEmpty()) View.VISIBLE else View.GONE)
                setOnClickPendingIntent(R.id.widget_crypto_root, navPendingIntent(appCtx, "crypto"))
                setOnClickPendingIntent(R.id.btn_crypto_refresh, actionPendingIntent(appCtx, ACTION_REFRESH_CRYPTO, 906))
            }
            mgr.updateAppWidget(cryptoIds, views)
        }

        // 9. Statistik Bulanan
        if (statsIds.isNotEmpty()) {
            val monthly = allTxs.filter {
                !isBalanceAdjustmentCategory(it.kategori) && monthYMOf(it.tanggal) == ym
            }
            val inc = monthly.filter { it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }
            val exp = monthly.filter { it.tipe.equals("Pengeluaran", true) }.sumOf { it.jumlah }
            val net = inc - exp
            val saveRate = computeSavingRatePct(inc, exp)
            val spendRatio = if (inc > 0.0) ((exp / inc) * 100.0).roundToInt().coerceIn(0, 100) else if (exp > 0.0) 100 else 0

            val topCats = monthly
                .filter { it.tipe.equals("Pengeluaran", true) && !it.kategori.equals("Transfer", true) }
                .groupBy { it.kategori.ifBlank { "Lainnya" } }
                .map { (cat, list) -> cat to list.sumOf { it.jumlah } }
                .sortedByDescending { it.second }
                .take(3)

            val views = RemoteViews(appCtx.packageName, R.layout.widget_stats).apply {
                setTextViewText(R.id.tv_stats_month, monthLabel(ym))
                setTextViewText(R.id.tv_stats_rate, if (saveRate >= 0) "Hemat $saveRate%" else "Defisit ${abs(saveRate)}%")
                setTextViewText(
                    R.id.tv_stats_net,
                    when {
                        hide -> "Rp ••••••"
                        net > 0.0 -> "+${formatRupiah(net)}"
                        net < 0.0 -> "-${formatRupiah(abs(net))}"
                        else -> formatRupiah(0.0)
                    }
                )
                setTextColor(R.id.tv_stats_net, if (net >= 0.0) emeraldFg else roseFg)
                setTextViewText(
                    R.id.tv_stats_summary,
                    if (hide) "Masuk Rp •••• · Keluar Rp ••••"
                    else "Masuk ${formatRupiah(inc)} · Keluar ${formatRupiah(exp)}"
                )
                setProgressBar(R.id.pb_stats_ratio, 100, spendRatio, false)

                val sRows = listOf(
                    arrayOf(R.id.stat_row_1, R.id.tv_s1_cat, R.id.tv_s1_pct, R.id.tv_s1_amt),
                    arrayOf(R.id.stat_row_2, R.id.tv_s2_cat, R.id.tv_s2_pct, R.id.tv_s2_amt),
                    arrayOf(R.id.stat_row_3, R.id.tv_s3_cat, R.id.tv_s3_pct, R.id.tv_s3_amt)
                )
                sRows.forEachIndexed { idx, ids ->
                    val entry = topCats.getOrNull(idx)
                    if (entry == null) {
                        setViewVisibility(ids[0], View.GONE)
                    } else {
                        val pct = if (exp > 0.0) ((entry.second / exp) * 100.0).roundToInt() else 0
                        setViewVisibility(ids[0], View.VISIBLE)
                        setTextViewText(ids[1], "${idx + 1}. ${entry.first}")
                        setTextViewText(ids[2], "$pct%")
                        setTextViewText(ids[3], if (hide) "Rp ••••" else formatRupiah(entry.second))
                    }
                }
                setViewVisibility(R.id.tv_stats_empty, if (topCats.isEmpty()) View.VISIBLE else View.GONE)
                setOnClickPendingIntent(R.id.widget_stats_root, navPendingIntent(appCtx, "stats"))
            }
            mgr.updateAppWidget(statsIds, views)
        }

        // 10. Transaksi Berulang
        if (recurringIds.isNotEmpty()) {
            val rules = runCatching { db.recurringDao().getAll() }.getOrDefault(emptyList())
            val activeRules = rules.filter { it.enabled }.sortedBy { it.nextRunDate }
            val topRules = activeRules.take(3)
            val totalMonthlyOut = activeRules
                .filter { it.tipe.equals("Pengeluaran", true) }
                .sumOf { it.jumlah }

            val views = RemoteViews(appCtx.packageName, R.layout.widget_recurring).apply {
                setTextViewText(R.id.tv_rec_count, "${activeRules.size} aktif")
                val rRows = listOf(
                    arrayOf(R.id.rec_row_1, R.id.tv_r1_title, R.id.tv_r1_due, R.id.tv_r1_amt),
                    arrayOf(R.id.rec_row_2, R.id.tv_r2_title, R.id.tv_r2_due, R.id.tv_r2_amt),
                    arrayOf(R.id.rec_row_3, R.id.tv_r3_title, R.id.tv_r3_due, R.id.tv_r3_amt)
                )
                rRows.forEachIndexed { idx, ids ->
                    bindRecurringRow(this, ids, topRules.getOrNull(idx), hide, emeraldFg, roseFg)
                }
                setTextViewText(
                    R.id.tv_rec_footer,
                    when {
                        activeRules.isEmpty() -> "Belum ada jadwal rutin · Tap + Jadwal untuk menambahkan"
                        hide -> "${activeRules.size} jadwal otomatis aktif · Tap untuk kelola"
                        else -> "Total rutin keluar: ${formatRupiah(totalMonthlyOut)} · Tap untuk kelola"
                    }
                )
                setOnClickPendingIntent(R.id.widget_rec_root, navPendingIntent(appCtx, "recurring"))
                setOnClickPendingIntent(R.id.btn_rec_add, navPendingIntent(appCtx, "recurring_add"))
            }
            mgr.updateAppWidget(recurringIds, views)
        }

        // 11. Amplop & Kado Resepsi
        if (receptionIds.isNotEmpty()) {
            val envelopes = runCatching { db.envelopeDao().getAll() }.getOrDefault(emptyList())
            val gifts = runCatching { db.giftDao().getAll() }.getOrDefault(emptyList())
            val totalIn = envelopes.sumOf { it.amount }
            val totalOut = gifts.sumOf { it.amount }
            val repliedCount = envelopes.count { it.isReplied }
            val unrepliedCount = envelopes.size - repliedCount

            val views = RemoteViews(appCtx.packageName, R.layout.widget_reception).apply {
                setTextViewText(R.id.tv_recp_in_amt, if (hide) "Rp ••••" else formatRupiah(totalIn))
                setTextViewText(R.id.tv_recp_in_cnt, "${envelopes.size} tamu")
                setTextViewText(R.id.tv_recp_out_amt, if (hide) "Rp ••••" else formatRupiah(totalOut))
                setTextViewText(R.id.tv_recp_out_cnt, "${gifts.size} acara")
                setTextViewText(
                    R.id.tv_recp_note,
                    if (envelopes.isEmpty() && gifts.isEmpty()) {
                        "Terpisah dari saldo utama · Tap untuk mulai mencatat"
                    } else {
                        "$repliedCount sudah dibalas · $unrepliedCount belum dibalas"
                    }
                )
                setOnClickPendingIntent(R.id.widget_recp_root, navPendingIntent(appCtx, "envelopes"))
                setOnClickPendingIntent(R.id.btn_recp_open, navPendingIntent(appCtx, "envelopes"))
            }
            mgr.updateAppWidget(receptionIds, views)
        }

        // 12. Mode Bisnis · Laba Rugi & Kas Usaha
        if (businessIds.isNotEmpty()) {
            val bizTxs = runCatching { db.businessDao().getAll() }.getOrDefault(emptyList())
            val pnl = BusinessCalculator.computeSummary(bizTxs, ym)
            val marginInt = pnl.marginPct.roundToInt()

            val views = RemoteViews(appCtx.packageName, R.layout.widget_business).apply {
                setTextViewText(R.id.tv_biz_month, pnl.monthLabel)
                setImageViewResource(R.id.btn_biz_eye, if (hide) R.drawable.ic_w_eye_off else R.drawable.ic_w_eye)
                setTextViewText(
                    R.id.tv_biz_profit,
                    when {
                        hide -> "Rp ••••••"
                        pnl.labaBersih < 0.0 -> "-${formatRupiah(abs(pnl.labaBersih))}"
                        else -> formatRupiah(pnl.labaBersih)
                    }
                )
                setTextViewText(R.id.tv_biz_margin, "Margin $marginInt%")
                setTextViewText(
                    R.id.tv_biz_cash,
                    if (hide) "Kas Usaha: Rp •••••• · ${pnl.txCount} trx"
                    else "Kas Usaha: ${formatRupiah(pnl.totalSaldoKasUsaha)} · ${pnl.txCount} trx"
                )
                setTextViewText(R.id.tv_biz_omzet, if (hide) "Rp ••••" else formatRupiah(pnl.omzet))
                setTextViewText(R.id.tv_biz_cost, if (hide) "Rp ••••" else formatRupiah(pnl.totalBiaya))

                setOnClickPendingIntent(R.id.widget_biz_root, navPendingIntent(appCtx, "business"))
                setOnClickPendingIntent(R.id.btn_biz_add, navPendingIntent(appCtx, "business_add"))
                setOnClickPendingIntent(R.id.btn_biz_eye, actionPendingIntent(appCtx, ACTION_TOGGLE_HIDE_BALANCE, 907))
            }
            mgr.updateAppWidget(businessIds, views)
        }

        // 13. Catat Otomatis & Riwayat Terbaru
        if (autoIds.isNotEmpty()) {
            val logs = runCatching { db.notificationLogDao().getRecentLogsOnce(100) }.getOrDefault(emptyList())
            val recentTxs = allTxs
                .sortedWith(compareByDescending<TransactionEntity> { it.tanggal }.thenByDescending { it.jam })
                .take(3)

            val views = RemoteViews(appCtx.packageName, R.layout.widget_auto_capture).apply {
                setTextViewText(R.id.btn_auto_badge, "Auto · ${logs.size}")
                val tRows = listOf(
                    arrayOf(R.id.tx_row_1, R.id.tv_t1_title, R.id.tv_t1_meta, R.id.tv_t1_amt),
                    arrayOf(R.id.tx_row_2, R.id.tv_t2_title, R.id.tv_t2_meta, R.id.tv_t2_amt),
                    arrayOf(R.id.tx_row_3, R.id.tv_t3_title, R.id.tv_t3_meta, R.id.tv_t3_amt)
                )
                tRows.forEachIndexed { idx, ids ->
                    bindRecentTxRow(this, ids, recentTxs.getOrNull(idx), hide, emeraldFg, roseFg)
                }
                setTextViewText(
                    R.id.tv_auto_footer,
                    if (recentTxs.isEmpty()) "Belum ada transaksi · Tap Auto untuk atur MacroDroid"
                    else "Tap Auto untuk log MacroDroid · Tap daftar untuk Riwayat"
                )
                setOnClickPendingIntent(R.id.widget_auto_root, navPendingIntent(appCtx, "history"))
                setOnClickPendingIntent(R.id.btn_auto_badge, navPendingIntent(appCtx, "auto-capture"))
                setOnClickPendingIntent(R.id.btn_auto_refresh, actionPendingIntent(appCtx, ACTION_REFRESH_ALL, 908))
            }
            mgr.updateAppWidget(autoIds, views)
        }
    }

    private fun bindWalletRow(
        ctx: Context,
        views: RemoteViews,
        rowId: Int,
        logoId: Int,
        nameId: Int,
        tagId: Int,
        balId: Int,
        entry: Map.Entry<String, Double>?,
        hide: Boolean
    ) {
        if (entry == null) {
            views.setViewVisibility(rowId, View.GONE)
            return
        }
        views.setViewVisibility(rowId, View.VISIBLE)
        val style = styleForAccount(entry.key)
        val logoBmp = loadOfficialAccountLogoBitmap(ctx, entry.key, sizePx = 56)
        if (logoBmp != null) {
            views.setImageViewBitmap(logoId, logoBmp)
        } else {
            views.setImageViewResource(logoId, R.drawable.ic_widget_wallet)
        }
        views.setTextViewText(nameId, entry.key)
        views.setTextViewText(tagId, style.categoryLabel)
        views.setTextViewText(balId, if (hide) "Rp ••••" else formatRupiah(entry.value))
        views.setOnClickPendingIntent(rowId, navPendingIntent(ctx, "history:${entry.key}"))
    }

    private fun bindRecurringRow(
        views: RemoteViews,
        ids: Array<Int>,
        rule: RecurringRuleEntity?,
        hide: Boolean,
        emeraldFg: Int,
        roseFg: Int
    ) {
        if (rule == null) {
            views.setViewVisibility(ids[0], View.GONE)
            return
        }
        views.setViewVisibility(ids[0], View.VISIBLE)
        val title = rule.merchant.ifBlank { rule.deskripsi.ifBlank { rule.kategori } }
        val isIncome = rule.tipe.equals("Pemasukan", true)
        views.setTextViewText(ids[1], title)
        views.setTextViewText(ids[2], "${frequencyLabelId(rule.frequency)} · ${shortTanggalReadable(rule.nextRunDate)} · ${rule.akun}")
        views.setTextViewText(ids[3], if (hide) "Rp ••••" else "${if (isIncome) "+" else "-"}${formatRupiah(rule.jumlah)}")
        views.setTextColor(ids[3], if (isIncome) emeraldFg else roseFg)
    }

    private fun bindRecentTxRow(
        views: RemoteViews,
        ids: Array<Int>,
        tx: TransactionEntity?,
        hide: Boolean,
        emeraldFg: Int,
        roseFg: Int
    ) {
        if (tx == null) {
            views.setViewVisibility(ids[0], View.GONE)
            return
        }
        views.setViewVisibility(ids[0], View.VISIBLE)
        val title = tx.merchant.ifBlank { tx.deskripsi.ifBlank { tx.kategori.ifBlank { "Transaksi" } } }
        val isIncome = tx.tipe.equals("Pemasukan", true)
        val akun = tx.akun.ifBlank { "Tunai" }
        views.setTextViewText(ids[1], title)
        views.setTextViewText(ids[2], "$akun · ${shortTanggalReadable(tx.tanggal)}")
        views.setTextViewText(ids[3], if (hide) "Rp ••••" else "${if (isIncome) "+" else "-"}${formatRupiah(tx.jumlah)}")
        views.setTextColor(ids[3], if (isIncome) emeraldFg else roseFg)
    }

    private fun navPendingIntent(ctx: Context, target: String): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java).apply {
            action = "com.catalyst.ai.widget.OPEN"
            data = Uri.parse("catalyst://widget/${Uri.encode(target)}")
            putExtra(WidgetNavigationHolder.EXTRA_WIDGET_TARGET, target)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            ctx,
            target.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionPendingIntent(ctx: Context, actionName: String, requestCode: Int): PendingIntent {
        val intent = Intent(ctx, WidgetActionReceiver::class.java).apply {
            action = actionName
            data = Uri.parse("catalyst://widget_action/$actionName")
        }
        return PendingIntent.getBroadcast(
            ctx,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

abstract class BaseCatalystWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                WidgetUpdater.refreshAllBlocking(context)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        WidgetUpdater.scheduleRefresh(context, delayMs = 0L)
    }
}
