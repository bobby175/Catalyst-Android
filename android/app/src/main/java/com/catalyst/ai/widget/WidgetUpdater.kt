package com.catalyst.ai.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.MainActivity
import com.catalyst.ai.R
import com.catalyst.ai.data.AppDatabase
import com.catalyst.ai.data.DebtType
import com.catalyst.ai.data.SettingsRepository
import com.catalyst.ai.data.WidgetNavigationHolder
import com.catalyst.ai.ui.canonicalAccountName
import com.catalyst.ai.ui.isBalanceAdjustmentCategory
import com.catalyst.ai.ui.styleForAccount
import com.catalyst.ai.util.currentMonthYM
import com.catalyst.ai.util.firstDayOfMonth
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.formatTanggalReadable
import com.catalyst.ai.util.lastDayOfMonth
import com.catalyst.ai.util.monthLabel
import com.catalyst.ai.util.monthYMOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

object WidgetUpdater {
    const val ACTION_TOGGLE_HIDE_BALANCE = "com.catalyst.ai.widget.TOGGLE_HIDE_BALANCE"
    const val ACTION_REFRESH_ALL = "com.catalyst.ai.widget.REFRESH_ALL"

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

    suspend fun refreshAllBlocking(context: Context) {
        val appCtx = context.applicationContext
        val mgr = AppWidgetManager.getInstance(appCtx)
        val dashIds = mgr.getAppWidgetIds(ComponentName(appCtx, DashboardWidgetProvider::class.java))
        val walletIds = mgr.getAppWidgetIds(ComponentName(appCtx, WalletWidgetProvider::class.java))
        val quickIds = mgr.getAppWidgetIds(ComponentName(appCtx, QuickActionsWidgetProvider::class.java))
        val moneyIds = mgr.getAppWidgetIds(ComponentName(appCtx, MoneyTrackerWidgetProvider::class.java))
        val debtIds = mgr.getAppWidgetIds(ComponentName(appCtx, DebtWidgetProvider::class.java))

        if (dashIds.isEmpty() && walletIds.isEmpty() && quickIds.isEmpty() && moneyIds.isEmpty() && debtIds.isEmpty()) {
            return
        }

        val db = AppDatabase.get(appCtx)
        val settingsRepo = (appCtx as? CatalystApp)?.container?.settingsRepository ?: SettingsRepository(appCtx)
        val appSettings = settingsRepo.get()
        val hide = appSettings.hideBalance

        val allTxs = runCatching { db.transactionDao().getAll() }.getOrDefault(emptyList())
        val ym = currentMonthYM()

        if (dashIds.isNotEmpty()) {
            val allIncome = allTxs.filter { it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }
            val allExpense = allTxs.filter { it.tipe.equals("Pengeluaran", true) }.sumOf { it.jumlah }
            val balance = allIncome - allExpense

            val monthlyNonTransfer = allTxs.filter {
                !isBalanceAdjustmentCategory(it.kategori) && monthYMOf(it.tanggal) == ym
            }
            val income = monthlyNonTransfer.filter { it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }
            val expense = monthlyNonTransfer.filter { it.tipe.equals("Pengeluaran", true) }.sumOf { it.jumlah }
            val views = RemoteViews(appCtx.packageName, R.layout.widget_dashboard).apply {
                setTextViewText(R.id.tv_dash_month, monthLabel(ym))
                setTextViewText(R.id.tv_dash_balance, if (hide) "Rp ••••••" else formatRupiah(balance))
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

        if (quickIds.isNotEmpty()) {
            val views = RemoteViews(appCtx.packageName, R.layout.widget_quick_actions).apply {
                setOnClickPendingIntent(R.id.btn_q_voice, navPendingIntent(appCtx, "voice"))
                setOnClickPendingIntent(R.id.btn_q_scan, navPendingIntent(appCtx, "scan"))
                setOnClickPendingIntent(R.id.btn_q_manual, navPendingIntent(appCtx, "add"))
                setOnClickPendingIntent(R.id.btn_q_transfer, navPendingIntent(appCtx, "transfer"))
            }
            mgr.updateAppWidget(quickIds, views)
        }

        if (walletIds.isNotEmpty() || moneyIds.isNotEmpty()) {
            val balanceByAcc = mutableMapOf<String, Double>()
            appSettings.addedAccounts.forEach { acc ->
                val canon = canonicalAccountName(acc)
                if (canon.isNotBlank()) balanceByAcc.putIfAbsent(canon, 0.0)
            }
            allTxs.forEach { tx ->
                val acc = canonicalAccountName(tx.akun.ifBlank { "Tunai" }).ifBlank { "Tunai" }
                val delta = if (tx.tipe.equals("Pemasukan", true)) tx.jumlah else -tx.jumlah
                balanceByAcc[acc] = (balanceByAcc[acc] ?: 0.0) + delta
            }
            if (balanceByAcc.isEmpty()) {
                balanceByAcc["Tunai"] = 0.0
            }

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

                    bindWalletRow(appCtx, this, R.id.wallet_row_1, R.id.tv_w1_name, R.id.tv_w1_tag, R.id.tv_w1_bal, top3.getOrNull(0), hide)
                    bindWalletRow(appCtx, this, R.id.wallet_row_2, R.id.tv_w2_name, R.id.tv_w2_tag, R.id.tv_w2_bal, top3.getOrNull(1), hide)
                    bindWalletRow(appCtx, this, R.id.wallet_row_3, R.id.tv_w3_name, R.id.tv_w3_tag, R.id.tv_w3_bal, top3.getOrNull(2), hide)

                    val activeCount = ordered.count { abs(it.value) > 0.01 }
                    val moreText = when {
                        activeCount > 3 -> "+ ${activeCount - 3} akun aktif lainnya · Tap untuk lihat semua"
                        else -> "Tap akun untuk pindah saldo · Total ${ordered.size} dompet"
                    }
                    setTextViewText(R.id.tv_wallet_more, moreText)
                    setOnClickPendingIntent(R.id.tv_wallet_more, navPendingIntent(appCtx, "home"))
                }
                mgr.updateAppWidget(walletIds, views)
            }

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

                val goals = runCatching { db.goalDao().getAll() }.getOrDefault(emptyList())
                    .filter { it.enabled }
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
                            if (hide) "Terpakai Rp •••• / Rp ••••"
                            else "${formatRupiah(spent)} / ${formatRupiah(b.limitAmount)}"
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
                            if (hide) "Terkumpul Rp •••• / Rp ••••"
                            else "${formatRupiah(curSaldo)} / ${formatRupiah(g.targetAmount)}"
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
        }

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
    }

    private fun bindWalletRow(
        ctx: Context,
        views: RemoteViews,
        rowId: Int,
        nameId: Int,
        tagId: Int,
        balId: Int,
        entry: Map.Entry<String, Double>?,
        hide: Boolean
    ) {
        if (entry == null) {
            views.setViewVisibility(rowId, android.view.View.GONE)
            return
        }
        views.setViewVisibility(rowId, android.view.View.VISIBLE)
        val style = styleForAccount(entry.key)
        views.setTextViewText(nameId, entry.key)
        views.setTextViewText(tagId, style.categoryLabel)
        views.setTextViewText(balId, if (hide) "Rp ••••" else formatRupiah(entry.value))
        views.setOnClickPendingIntent(rowId, navPendingIntent(ctx, "transfer:${entry.key}"))
    }

    private fun navPendingIntent(ctx: Context, target: String): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java).apply {
            action = "com.catalyst.ai.widget.OPEN"
            data = Uri.parse("catalyst://widget/$target")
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
