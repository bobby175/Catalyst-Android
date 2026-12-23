package com.catalyst.ai.ui

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.BudgetRepository
import com.catalyst.ai.data.BudgetView
import com.catalyst.ai.data.DEFAULT_STATS_SECTIONS
import com.catalyst.ai.data.GoalRepository
import com.catalyst.ai.data.GoalView
import com.catalyst.ai.data.SettingsRepository
import com.catalyst.ai.data.StatsPreferences
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.data.TransactionRepository
import com.catalyst.ai.network.GeminiClient
import com.catalyst.ai.util.addMonths
import com.catalyst.ai.util.currentMonthYM
import com.catalyst.ai.util.firstDayOfMonth
import com.catalyst.ai.util.lastDayOfMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DailyBucket(
    val tanggal: String,        // YYYY-MM-DD
    val day: Int,               // 1..31
    val income: Double,
    val expense: Double
)

/** Titik grafik tren generik (dipakai untuk harian/mingguan/bulanan). */
data class ChartPoint(
    val label: String,
    val income: Double,
    val expense: Double
)

enum class ChartGranularity { HARIAN, MINGGUAN, BULANAN }

data class CategorySlice(
    val name: String,
    val amount: Double,
    val color: Color,
    val percent: Float
)

data class MerchantStat(
    val name: String,
    val amount: Double,
    val count: Int
)

data class WalletStat(
    val akun: String,
    val expense: Double,
    val income: Double,
    val txCount: Int,
    val expensePercent: Float
)

data class CategoryCompareItem(
    val kategori: String,
    val current: Double,
    val previous: Double,
    val changePct: Double?,
    val isNew: Boolean
)

data class StatsState(
    val ym: String = "",
    val monthLabel: String = "",
    val daily: List<DailyBucket> = emptyList(),
    val firstWeekdayMonBased: Int = 1,
    val chartPoints: List<ChartPoint> = emptyList(),
    val granularity: ChartGranularity = ChartGranularity.HARIAN,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val prevTotalIncome: Double = 0.0,
    val prevTotalExpense: Double = 0.0,
    val expenseMoMPct: Double? = null,
    val savingsRatePct: Double = 0.0,
    val avgDaily: Double = 0.0,
    val busiestDayIso: String = "",
    val busiestDayAmount: Double = 0.0,
    val busiestWeekdayLabel: String = "",
    val categoryBreakdown: List<CategorySlice> = emptyList(),
    val incomeCategoryBreakdown: List<CategorySlice> = emptyList(),
    val topMerchants: List<MerchantStat> = emptyList(),
    val walletBreakdown: List<WalletStat> = emptyList(),
    val compareItems: List<CategoryCompareItem> = emptyList(),
    val totalTransactions: Int = 0,
    val transactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetView> = emptyList(),
    val goals: List<GoalView> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(
    private val repo: TransactionRepository,
    private val budgetRepo: BudgetRepository,
    private val goalRepo: GoalRepository,
    private val geminiClient: GeminiClient,
    private val settingsRepo: SettingsRepository
) : ViewModel() {

    private val _ym = MutableStateFlow(currentMonthYM())
    val ym: StateFlow<String> = _ym

    private val _granularity = MutableStateFlow(ChartGranularity.HARIAN)
    val granularity: StateFlow<ChartGranularity> = _granularity

    private val _aiInsight = MutableStateFlow<String?>(null)
    val aiInsight: StateFlow<String?> = _aiInsight

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError

    val statsPrefs: StateFlow<StatsPreferences> = settingsRepo.settings
        .map { it.statsPreferences.normalized() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, settingsRepo.get().statsPreferences.normalized())

    val hideBalance: StateFlow<Boolean> = settingsRepo.settings
        .map { it.hideBalance }
        .stateIn(viewModelScope, SharingStarted.Eagerly, settingsRepo.get().hideBalance)

    val state: StateFlow<StatsState> = combine(
        _ym.flatMapLatest { ym ->
            combine(
                repo.observeAll(),
                budgetRepo.observeMonth(ym),
                goalRepo.observeAll(),
                settingsRepo.settings
            ) { txs, budgets, goals, appSettings ->
                Quad(txs, budgets, goals, appSettings.accountOrder)
            }
        },
        _ym,
        _granularity
    ) { (txs, budgets, goals, accountOrder), ym, gran ->
        compute(ym, txs, budgets, goals, accountOrder, gran)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, StatsState())

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    fun nextMonth() {
        _ym.value = addMonths(_ym.value, 1)
        clearAiInsight()
    }

    fun prevMonth() {
        _ym.value = addMonths(_ym.value, -1)
        clearAiInsight()
    }

    fun setGranularity(g: ChartGranularity) { _granularity.value = g }

    fun updateStatsPrefs(transform: (StatsPreferences) -> StatsPreferences) {
        val updated = transform(settingsRepo.get().statsPreferences.normalized()).normalized()
        settingsRepo.setStatsPreferences(updated)
    }

    fun resetStatsPrefs() {
        settingsRepo.setStatsPreferences(StatsPreferences())
    }

    fun applyStatsPreset(preset: String) {
        val p = when (preset) {
            "web" -> StatsPreferences(
                useTabs = false,
                useBarChart = false,
                showHeroSavingsRing = false,
                enabledSections = listOf("cashflow", "category", "merchants", "compare", "ai", "export"),
                sectionOrder = listOf("cashflow", "category", "merchants", "compare", "ai", "heatmap", "wallets", "progress", "export")
            )
            "health" -> StatsPreferences(
                useTabs = true,
                useBarChart = false,
                showHeroSavingsRing = true,
                enabledSections = listOf("ai", "cashflow", "category", "merchants", "compare", "progress"),
                sectionOrder = listOf("ai", "cashflow", "category", "merchants", "compare", "progress", "heatmap", "wallets", "export")
            )
            "pro" -> StatsPreferences(
                useTabs = false,
                useBarChart = false,
                showHeroSavingsRing = true,
                enabledSections = listOf("heatmap", "cashflow", "category", "wallets", "merchants", "compare", "ai", "export"),
                sectionOrder = listOf("heatmap", "cashflow", "category", "wallets", "merchants", "compare", "ai", "progress", "export")
            )
            else -> StatsPreferences(
                useTabs = false,
                useBarChart = false,
                showHeroSavingsRing = true,
                enabledSections = DEFAULT_STATS_SECTIONS,
                sectionOrder = DEFAULT_STATS_SECTIONS
            )
        }
        settingsRepo.setStatsPreferences(p.normalized())
    }

    fun analyzeWithAi() {
        if (_aiLoading.value) return
        val snapshot = state.value
        viewModelScope.launch {
            _aiLoading.value = true
            _aiError.value = null
            runCatching {
                geminiClient.generateText(buildAiPrompt(snapshot))
            }.onSuccess { text ->
                _aiInsight.value = text
            }.onFailure { e ->
                _aiError.value = friendlyAiError(e)
            }
            _aiLoading.value = false
        }
    }

    fun clearAiInsight() {
        _aiInsight.value = null
        _aiError.value = null
    }

    private fun compute(
        ym: String,
        all: List<TransactionEntity>,
        budgets: List<BudgetView>,
        goals: List<GoalView>,
        accountOrder: List<String>,
        gran: ChartGranularity
    ): StatsState {
        val start = firstDayOfMonth(ym)
        val end = lastDayOfMonth(ym)

        val monthTxs = all.filter {
            it.tanggal in start..end && !isBalanceAdjustmentCategory(it.kategori)
        }

        val prevYm = addMonths(ym, -1)
        val prevStart = firstDayOfMonth(prevYm)
        val prevEnd = lastDayOfMonth(prevYm)
        val prevMonthTxs = all.filter {
            it.tanggal in prevStart..prevEnd && !isBalanceAdjustmentCategory(it.kategori)
        }

        val daily = buildDailyBuckets(ym, monthTxs)
        val firstWeekday = computeFirstWeekdayMonBased(ym)
        val chartPoints = when (gran) {
            ChartGranularity.HARIAN -> daily.map {
                ChartPoint(it.day.toString(), it.income, it.expense)
            }
            ChartGranularity.MINGGUAN -> buildWeeklyPoints(daily)
            ChartGranularity.BULANAN -> buildMonthlyPoints(ym, all)
        }

        val expenseTxs = monthTxs.filter { it.tipe.equals("Pengeluaran", true) }
        val incomeTxs = monthTxs.filter { it.tipe.equals("Pemasukan", true) }
        val totalIncome = incomeTxs.sumOf { it.jumlah }
        val totalExpense = expenseTxs.sumOf { it.jumlah }

        val prevTotalIncome = prevMonthTxs.filter { it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }
        val prevTotalExpense = prevMonthTxs.filter { it.tipe.equals("Pengeluaran", true) }.sumOf { it.jumlah }
        val expenseMoMPct = if (prevTotalExpense > 0) ((totalExpense - prevTotalExpense) / prevTotalExpense) * 100.0 else null
        val savingsRatePct = if (totalIncome > 0) ((totalIncome - totalExpense) / totalIncome) * 100.0 else 0.0

        val daysWithTx = daily.count { it.income > 0 || it.expense > 0 }.coerceAtLeast(1)
        val avgDaily = totalExpense / daysWithTx

        val busiest = daily.maxByOrNull { it.expense }
        val busiestDayIso = if (busiest != null && busiest.expense > 0) busiest.tanggal else ""
        val busiestDayAmount = busiest?.expense ?: 0.0
        val busiestWeekdayLabel = computeBusiestWeekday(expenseTxs)

        val palette = chartPalette()
        val expenseSlices = buildSlices(expenseTxs, totalExpense, palette)
        val incomeSlices = buildSlices(incomeTxs, totalIncome, palette)

        // Top Merchants (Pengeluaran)
        val merchantMap = LinkedHashMap<String, MerchantStat>()
        expenseTxs.filter { it.merchant.isNotBlank() }.forEach { tx ->
            val key = tx.merchant.trim().lowercase()
            val cur = merchantMap[key]
            merchantMap[key] = if (cur == null) {
                MerchantStat(tx.merchant.trim(), tx.jumlah, 1)
            } else {
                cur.copy(amount = cur.amount + tx.jumlah, count = cur.count + 1)
            }
        }
        val topMerchants = merchantMap.values.sortedByDescending { it.amount }.take(5)

        // Wallet / Account Breakdown
        val orderIdx = accountOrder.withIndex().associate { it.value.lowercase() to it.index }
        val walletMap = LinkedHashMap<String, Triple<Double, Double, Int>>()
        monthTxs.forEach { tx ->
            val acc = tx.akun.ifBlank { "Tunai" }
            val (curExp, curInc, cnt) = walletMap[acc] ?: Triple(0.0, 0.0, 0)
            val addExp = if (tx.tipe.equals("Pengeluaran", true)) tx.jumlah else 0.0
            val addInc = if (tx.tipe.equals("Pemasukan", true)) tx.jumlah else 0.0
            walletMap[acc] = Triple(curExp + addExp, curInc + addInc, cnt + 1)
        }
        val walletBreakdown = walletMap.entries
            .map { (acc, v) ->
                WalletStat(
                    akun = acc,
                    expense = v.first,
                    income = v.second,
                    txCount = v.third,
                    expensePercent = if (totalExpense > 0) (v.first / totalExpense).toFloat() else 0f
                )
            }
            .sortedWith(
                compareByDescending<WalletStat> { it.expense }
                    .thenBy { orderIdx[it.akun.lowercase()] ?: Int.MAX_VALUE }
                    .thenBy { it.akun.lowercase() }
            )

        // Dibanding Bulan Lalu (MoM per kategori pengeluaran)
        val nowCat = expenseTxs.groupBy { it.kategori.ifBlank { "Lainnya" } }
            .mapValues { (_, list) -> list.sumOf { it.jumlah } }
        val prevCat = prevMonthTxs.filter { it.tipe.equals("Pengeluaran", true) }
            .groupBy { it.kategori.ifBlank { "Lainnya" } }
            .mapValues { (_, list) -> list.sumOf { it.jumlah } }
        val allCats = (nowCat.keys + prevCat.keys).distinct()
        val compareItems = allCats
            .map { cat ->
                val cur = nowCat[cat] ?: 0.0
                val prev = prevCat[cat] ?: 0.0
                val isNew = prev <= 0.0 && cur > 0.0
                val changePct = if (prev > 0.0) ((cur - prev) / prev) * 100.0 else null
                CategoryCompareItem(cat, cur, prev, changePct, isNew)
            }
            .filter { it.current > 0.0 || it.previous > 0.0 }
            .sortedByDescending { it.current }
            .take(8)

        return StatsState(
            ym = ym,
            monthLabel = formatMonthLabel(ym),
            daily = daily,
            firstWeekdayMonBased = firstWeekday,
            chartPoints = chartPoints,
            granularity = gran,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            prevTotalIncome = prevTotalIncome,
            prevTotalExpense = prevTotalExpense,
            expenseMoMPct = expenseMoMPct,
            savingsRatePct = savingsRatePct,
            avgDaily = avgDaily,
            busiestDayIso = busiestDayIso,
            busiestDayAmount = busiestDayAmount,
            busiestWeekdayLabel = busiestWeekdayLabel,
            categoryBreakdown = expenseSlices,
            incomeCategoryBreakdown = incomeSlices,
            topMerchants = topMerchants,
            walletBreakdown = walletBreakdown,
            compareItems = compareItems,
            totalTransactions = monthTxs.size,
            transactions = monthTxs.sortedByDescending { it.tanggal + " " + it.jam },
            budgets = budgets,
            goals = goals.filter { it.goal.enabled }
        )
    }

    private fun buildSlices(
        txs: List<TransactionEntity>,
        total: Double,
        palette: List<Color>
    ): List<CategorySlice> {
        val byCategory = txs.groupBy { it.kategori.ifBlank { "Lainnya" } }
            .mapValues { (_, list) -> list.sumOf { it.jumlah } }
            .toList()
            .sortedByDescending { it.second }
        return byCategory.mapIndexed { i, (name, amount) ->
            CategorySlice(
                name = name,
                amount = amount,
                color = palette[i % palette.size],
                percent = if (total > 0) (amount / total).toFloat() else 0f
            )
        }
    }

    private fun computeFirstWeekdayMonBased(ym: String): Int = runCatching {
        val parts = ym.split("-")
        val cal = Calendar.getInstance().apply {
            clear()
            set(parts[0].toInt(), parts[1].toInt() - 1, 1)
        }
        when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            else -> 7
        }
    }.getOrDefault(1)

    private fun computeBusiestWeekday(expenseTxs: List<TransactionEntity>): String {
        if (expenseTxs.isEmpty()) return ""
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val totals = HashMap<Int, Double>()
        expenseTxs.forEach { tx ->
            runCatching {
                val d = fmt.parse(tx.tanggal) ?: return@runCatching
                val c = Calendar.getInstance().apply { time = d }
                val dow = c.get(Calendar.DAY_OF_WEEK)
                totals[dow] = (totals[dow] ?: 0.0) + tx.jumlah
            }
        }
        val top = totals.maxByOrNull { it.value }?.key ?: return ""
        return when (top) {
            Calendar.MONDAY -> "Senin"
            Calendar.TUESDAY -> "Selasa"
            Calendar.WEDNESDAY -> "Rabu"
            Calendar.THURSDAY -> "Kamis"
            Calendar.FRIDAY -> "Jumat"
            Calendar.SATURDAY -> "Sabtu"
            Calendar.SUNDAY -> "Minggu"
            else -> ""
        }
    }

    private fun buildAiPrompt(state: StatsState): String {
        val topCategories = state.categoryBreakdown.take(5).joinToString("\n") {
            "- ${it.name}: ${rupiahPlain(it.amount)} (${(it.percent * 100).toInt()}%)"
        }.ifBlank { "- Tidak ada pengeluaran kategori" }

        val topExpenses = state.transactions
            .filter { it.tipe.equals("Pengeluaran", true) }
            .sortedByDescending { it.jumlah }
            .take(8)
            .joinToString("\n") {
                "- ${it.tanggal} | ${it.kategori} | ${it.akun} | ${it.merchant.ifBlank { "-" }} | ${rupiahPlain(it.jumlah)}"
            }.ifBlank { "- Tidak ada transaksi pengeluaran" }

        val budgets = state.budgets.take(8).joinToString("\n") {
            "- ${it.budget.kategori}: terpakai ${rupiahPlain(it.spent)} dari ${rupiahPlain(it.budget.limitAmount)}, progress ${"%.0f".format(it.progress)}%, sisa ${rupiahPlain(it.sisa)}"
        }.ifBlank { "- Tidak ada budget aktif" }

        val goals = state.goals.take(6).joinToString("\n") {
            "- ${it.goal.name}: saldo ${rupiahPlain(it.saldo)} dari target ${rupiahPlain(it.goal.targetAmount)}, progress ${"%.0f".format(it.progress)}%, deadline ${it.goal.deadline}"
        }.ifBlank { "- Tidak ada goal aktif" }

        val activeDays = state.daily.filter { it.income > 0 || it.expense > 0 }
        val highestExpenseDay = activeDays.maxByOrNull { it.expense }
        val dailyInfo = highestExpenseDay?.let {
            "Hari pengeluaran terbesar: ${it.tanggal}, ${rupiahPlain(it.expense)}"
        } ?: "Belum ada hari dengan transaksi"

        return """
            Kamu adalah analis keuangan pribadi untuk pengguna Indonesia.
            Analisis data berikut dengan bahasa Indonesia yang ringkas, ramah, dan praktis.
            Jangan mengarang angka di luar data. Jika data kurang, sebutkan dengan wajar.
            Berikan output dalam format:
            1. Ringkasan kondisi bulan ini
            2. Temuan penting
            3. Risiko atau kebiasaan boros
            4. Saran aksi 3 langkah
            5. Target hemat realistis

            Data bulan: ${state.monthLabel.ifBlank { state.ym }}
            Total pemasukan: ${rupiahPlain(state.totalIncome)}
            Total pengeluaran: ${rupiahPlain(state.totalExpense)}
            Selisih bulan ini: ${rupiahPlain(state.totalIncome - state.totalExpense)}
            Rata-rata pengeluaran harian aktif: ${rupiahPlain(state.avgDaily)}
            Total transaksi: ${state.totalTransactions}
            $dailyInfo

            Top kategori pengeluaran:
            $topCategories

            Transaksi pengeluaran terbesar:
            $topExpenses

            Budget:
            $budgets

            Goal:
            $goals
        """.trimIndent()
    }

    private fun rupiahPlain(v: Double): String {
        val sign = if (v < 0) "-" else ""
        val abs = kotlin.math.abs(v).toLong()
        return "Rp $sign${"%,d".format(abs).replace(",", ".")}"
    }

    private fun friendlyAiError(e: Throwable): String {
        val raw = e.message.orEmpty()
        return when {
            raw.contains("API key", ignoreCase = true) -> "Gemini API key belum diatur. Buka Pengaturan."
            raw.contains("403") || raw.contains("401") -> "Gemini API key tidak valid atau belum punya akses."
            raw.contains("429") -> "Kuota Gemini sedang habis atau terlalu banyak request. Coba lagi nanti."
            raw.contains("timeout", ignoreCase = true) -> "Koneksi ke Gemini timeout. Coba lagi."
            raw.isNotBlank() -> raw
            else -> "Analisis AI gagal. Coba lagi."
        }
    }

    private fun buildDailyBuckets(ym: String, txs: List<TransactionEntity>): List<DailyBucket> {
        val parts = ym.split("-")
        val year = parts[0].toInt()
        val month = parts[1].toInt()
        val cal = Calendar.getInstance().apply {
            clear(); set(year, month - 1, 1)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val byDay = txs.groupBy { it.tanggal }
        val list = mutableListOf<DailyBucket>()
        for (d in 1..daysInMonth) {
            val iso = "%04d-%02d-%02d".format(year, month, d)
            val day = byDay[iso].orEmpty()
            val income = day.filter { it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }
            val expense = day.filter { it.tipe.equals("Pengeluaran", true) }.sumOf { it.jumlah }
            list.add(DailyBucket(iso, d, income, expense))
        }
        return list
    }

    private fun buildWeeklyPoints(daily: List<DailyBucket>): List<ChartPoint> {
        if (daily.isEmpty()) return emptyList()
        val weeks = LinkedHashMap<Int, Pair<Double, Double>>()
        daily.forEach { b ->
            val weekIdx = (b.day - 1) / 7
            val (inc, exp) = weeks[weekIdx] ?: (0.0 to 0.0)
            weeks[weekIdx] = (inc + b.income) to (exp + b.expense)
        }
        return weeks.entries.sortedBy { it.key }.map { (idx, v) ->
            ChartPoint("Mg ${idx + 1}", v.first, v.second)
        }
    }

    private fun buildMonthlyPoints(ym: String, all: List<TransactionEntity>): List<ChartPoint> {
        val nonTransfer = all.filter { !isBalanceAdjustmentCategory(it.kategori) }
        val points = mutableListOf<ChartPoint>()
        for (offset in -5..0) {
            val m = addMonths(ym, offset)
            val s = firstDayOfMonth(m)
            val e = lastDayOfMonth(m)
            val inRange = nonTransfer.filter { it.tanggal in s..e }
            val income = inRange.filter { it.tipe.equals("Pemasukan", true) }.sumOf { it.jumlah }
            val expense = inRange.filter { it.tipe.equals("Pengeluaran", true) }.sumOf { it.jumlah }
            val label = m.split("-").getOrNull(1)?.let { mm ->
                listOf("", "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
                    .getOrElse(mm.toInt()) { mm }
            } ?: m
            points.add(ChartPoint(label, income, expense))
        }
        return points
    }

    private fun formatMonthLabel(ym: String): String {
        val parts = ym.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: return ym
        val month = parts.getOrNull(1)?.toIntOrNull() ?: return ym
        val cal = Calendar.getInstance().apply { clear(); set(year, month - 1, 1) }
        val fmt = SimpleDateFormat("MMMM yyyy", Locale("in", "ID"))
        return fmt.format(cal.time).replaceFirstChar { it.uppercase() }
    }

    private fun chartPalette(): List<Color> = listOf(
        Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFFF59E0B),
        Color(0xFF10B981), Color(0xFF38BDF8), Color(0xFFFB7185),
        Color(0xFFC084FC), Color(0xFF84CC16), Color(0xFFFB923C)
    )

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                StatsViewModel(
                    container.repository,
                    container.budgetRepository,
                    container.goalRepository,
                    container.geminiClient,
                    container.settingsRepository
                ) as T
        }
    }
}
