package com.catalyst.ai.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.catalyst.ai.data.AppContainer
import com.catalyst.ai.data.EnvelopeRepository
import com.catalyst.ai.data.GiftType
import com.catalyst.ai.data.ReceptionEnvelopeEntity
import com.catalyst.ai.data.ReceptionGiftEntity
import com.catalyst.ai.data.SettingsRepository
import com.catalyst.ai.network.GeminiClient
import com.catalyst.ai.network.ScannedReceptionRow
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.todayIso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

enum class ReceptionTab { IN, OUT }

enum class ReceptionSort(val label: String) {
    NEWEST("Terbaru"),
    ADDRESS("Per Alamat"),
    NAME_AZ("Nama (A–Z)"),
    AMOUNT_DESC("Nominal Terbesar")
}

enum class ReplyFilter(val label: String) {
    ALL("Semua"),
    REPLIED("Sudah"),
    UNREPLIED("Belum")
}

data class ReceptionGroup<T>(
    val header: String?,
    val count: Int,
    val totalAmount: Double,
    val items: List<T>
)

data class ScanBookState(
    val loading: Boolean = false,
    val error: String? = null,
    val rows: List<ScannedReceptionRow> = emptyList(),
    val targetIsGift: Boolean = false
)

data class EnvelopeUiState(
    val tab: ReceptionTab = ReceptionTab.IN,
    val sort: ReceptionSort = ReceptionSort.NEWEST,
    val replyFilter: ReplyFilter = ReplyFilter.ALL,
    val query: String = "",
    // Dipertahankan untuk kompatibilitas MoneyHubScreen
    val allItems: List<ReceptionEnvelopeEntity> = emptyList(),
    val items: List<ReceptionEnvelopeEntity> = emptyList(),
    val envelopeGroups: List<ReceptionGroup<ReceptionEnvelopeEntity>> = emptyList(),
    val totalAllAmount: Double = 0.0,
    val repliedEnvelopeCount: Int = 0,
    // Tab Kasih Kado ke manten / teman
    val allGifts: List<ReceptionGiftEntity> = emptyList(),
    val visibleGifts: List<ReceptionGiftEntity> = emptyList(),
    val giftGroups: List<ReceptionGroup<ReceptionGiftEntity>> = emptyList(),
    val totalGiftAmount: Double = 0.0,
    val repliedGiftCount: Int = 0,
    // Agregat tab aktif
    val filteredAmount: Double = 0.0,
    val filteredCount: Int = 0,
    val isCloudConfigured: Boolean = false,
    val usingCustomBackend: Boolean = false,
    val hideBalance: Boolean = false,
    val hasGeminiKey: Boolean = false
)

private data class FilterCriteria(
    val tab: ReceptionTab = ReceptionTab.IN,
    val sort: ReceptionSort = ReceptionSort.NEWEST,
    val replyFilter: ReplyFilter = ReplyFilter.ALL,
    val query: String = ""
)

class EnvelopeViewModel(
    private val container: AppContainer,
    private val repo: EnvelopeRepository,
    private val settings: SettingsRepository,
    private val gemini: GeminiClient
) : ViewModel() {

    private val _criteria = MutableStateFlow(FilterCriteria())
    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    fun consumeMessage() { _message.value = null }

    private val _scanState = MutableStateFlow(ScanBookState())
    val scanState: StateFlow<ScanBookState> = _scanState

    init {
        refreshSilently()
    }

    fun refreshSilently() {
        if (_syncing.value || !settings.get().isEnvelopeCloudConfigured) return
        viewModelScope.launch {
            _syncing.value = true
            runCatching { container.launchReloadEnvelopeFromCloud(clearLocalFirst = false).await() }
            _syncing.value = false
        }
    }

    val uiState: StateFlow<EnvelopeUiState> = combine(
        repo.observeAll(),
        repo.observeGifts(),
        _criteria,
        settings.settings
    ) { allEnvelopes, allGifts, criteria, cfg ->
        val q = criteria.query.trim()

        val filteredEnvelopes = allEnvelopes.filter { item ->
            val matchQuery = q.isBlank() ||
                item.personName.contains(q, ignoreCase = true) ||
                item.address.contains(q, ignoreCase = true) ||
                item.catatan.contains(q, ignoreCase = true)
            val matchReply = when (criteria.replyFilter) {
                ReplyFilter.ALL -> true
                ReplyFilter.REPLIED -> item.isReplied
                ReplyFilter.UNREPLIED -> !item.isReplied
            }
            matchQuery && matchReply
        }

        val filteredGifts = allGifts.filter { item ->
            val matchQuery = q.isBlank() ||
                item.recipientName.contains(q, ignoreCase = true) ||
                item.address.contains(q, ignoreCase = true) ||
                item.eventName.contains(q, ignoreCase = true) ||
                item.giftDetail.contains(q, ignoreCase = true) ||
                item.catatan.contains(q, ignoreCase = true)
            val matchReply = when (criteria.replyFilter) {
                ReplyFilter.ALL -> true
                ReplyFilter.REPLIED -> item.isReply
                ReplyFilter.UNREPLIED -> !item.isReply
            }
            matchQuery && matchReply
        }

        val envGroups = buildGroups(
            items = filteredEnvelopes,
            sort = criteria.sort,
            nameOf = { it.personName },
            addressOf = { it.address },
            dateOf = { "${it.tanggal} ${it.jam}" },
            amountOf = { it.amount },
            prefixAddress = "📍 ",
            unitLabel = "tamu"
        )
        val giftGroups = buildGroups(
            items = filteredGifts,
            sort = criteria.sort,
            nameOf = { it.recipientName },
            addressOf = { it.address },
            dateOf = { "${it.tanggal} ${it.jam}" },
            amountOf = { it.amount },
            prefixAddress = "📍 ",
            unitLabel = "acara"
        )

        EnvelopeUiState(
            tab = criteria.tab,
            sort = criteria.sort,
            replyFilter = criteria.replyFilter,
            query = criteria.query,
            allItems = allEnvelopes,
            items = filteredEnvelopes,
            envelopeGroups = envGroups,
            totalAllAmount = allEnvelopes.sumOf { it.amount },
            repliedEnvelopeCount = allEnvelopes.count { it.isReplied },
            allGifts = allGifts,
            visibleGifts = filteredGifts,
            giftGroups = giftGroups,
            totalGiftAmount = allGifts.sumOf { it.amount },
            repliedGiftCount = allGifts.count { it.isReply },
            filteredAmount = if (criteria.tab == ReceptionTab.IN) {
                filteredEnvelopes.sumOf { it.amount }
            } else {
                filteredGifts.sumOf { it.amount }
            },
            filteredCount = if (criteria.tab == ReceptionTab.IN) filteredEnvelopes.size else filteredGifts.size,
            isCloudConfigured = cfg.isEnvelopeCloudConfigured,
            usingCustomBackend = cfg.hasCustomEnvelopeBackend,
            hideBalance = cfg.hideBalance,
            hasGeminiKey = cfg.geminiKey.isNotBlank()
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, EnvelopeUiState())

    fun setTab(tab: ReceptionTab) {
        _criteria.value = _criteria.value.copy(tab = tab)
    }

    fun setSort(sort: ReceptionSort) {
        _criteria.value = _criteria.value.copy(sort = sort)
    }

    fun setReplyFilter(filter: ReplyFilter) {
        _criteria.value = _criteria.value.copy(replyFilter = filter)
    }

    fun setQuery(q: String) {
        _criteria.value = _criteria.value.copy(query = q)
    }

    fun toggleHideBalance() {
        settings.setHideBalance(!settings.get().hideBalance)
    }

    fun findMatchingEnvelopes(queryName: String): List<ReceptionEnvelopeEntity> {
        val clean = queryName.trim()
        if (clean.length < 2) return emptyList()
        return uiState.value.allItems
            .filter { env ->
                !env.isReplied && (
                    env.personName.contains(clean, ignoreCase = true) ||
                        clean.contains(env.personName, ignoreCase = true)
                    )
            }
            .take(3)
    }

    fun save(item: ReceptionEnvelopeEntity) {
        viewModelScope.launch {
            val cloudActive = settings.get().isEnvelopeCloudConfigured
            runCatching { repo.upsert(item) }
                .onSuccess { synced ->
                    _message.value = when {
                        !cloudActive -> "Amplop ${item.personName.trim()} tersimpan di HP ✨"
                        synced -> "Amplop ${item.personName.trim()} tersimpan & masuk Sheet ✨"
                        else -> "Amplop ${item.personName.trim()} tersimpan di HP (antri sync ke Sheet)"
                    }
                }
                .onFailure { _message.value = "Gagal menyimpan: ${it.message}" }
        }
    }

    fun toggleEnvelopeReplied(item: ReceptionEnvelopeEntity) {
        viewModelScope.launch {
            val next = !item.isReplied
            runCatching { repo.setReplied(item.id, next) }
                .onSuccess {
                    _message.value = if (next) {
                        "Ditandai sudah dibalas ✓"
                    } else {
                        "Status kembali menjadi belum dibalas"
                    }
                }
                .onFailure { _message.value = "Gagal mengubah status: ${it.message}" }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            runCatching { repo.delete(id) }
                .onSuccess { _message.value = "Catatan amplop dihapus" }
                .onFailure { _message.value = "Gagal menghapus: ${it.message}" }
        }
    }

    fun saveGift(item: ReceptionGiftEntity) {
        viewModelScope.launch {
            val cloudActive = settings.get().isEnvelopeCloudConfigured
            runCatching { repo.upsertGift(item) }
                .onSuccess { synced ->
                    _message.value = when {
                        !cloudActive && item.isReply -> "Kado ${item.recipientName.trim()} tersimpan di HP & ditandai balas ✓"
                        !cloudActive -> "Catatan kado ${item.recipientName.trim()} tersimpan di HP 🎁"
                        synced && item.isReply -> "Kado ${item.recipientName.trim()} masuk Sheet & ditandai balas ✓"
                        synced -> "Catatan kado ${item.recipientName.trim()} tersimpan & masuk Sheet 🎁"
                        else -> "Kado ${item.recipientName.trim()} tersimpan di HP (antri sync ke Sheet)"
                    }
                }
                .onFailure { _message.value = "Gagal menyimpan kado: ${it.message}" }
        }
    }

    fun deleteGift(id: String) {
        viewModelScope.launch {
            runCatching { repo.deleteGift(id) }
                .onSuccess { _message.value = "Catatan kado dihapus" }
                .onFailure { _message.value = "Gagal menghapus: ${it.message}" }
        }
    }

    // ---------------- Mode Scan Buku Lama (Multi-Baris AI) ----------------

    fun initScanTarget(isGift: Boolean) {
        _scanState.value = _scanState.value.copy(targetIsGift = isGift, error = null)
    }

    fun scanBookImage(imageBytes: ByteArray, isGiftMode: Boolean, append: Boolean = true) {
        viewModelScope.launch {
            _scanState.value = _scanState.value.copy(loading = true, error = null, targetIsGift = isGiftMode)
            runCatching { gemini.parseReceptionBook(imageBytes, isGiftMode) }
                .onSuccess { parsed ->
                    val current = if (append) _scanState.value.rows else emptyList()
                    val merged = current + parsed
                    _scanState.value = _scanState.value.copy(
                        loading = false,
                        rows = merged,
                        error = if (parsed.isEmpty()) "Tidak ada baris nama/nominal yang terbaca di foto." else null
                    )
                }
                .onFailure { err ->
                    _scanState.value = _scanState.value.copy(
                        loading = false,
                        error = err.message ?: "Gagal membaca foto buku."
                    )
                }
        }
    }

    fun updateScannedRow(id: String, transform: (ScannedReceptionRow) -> ScannedReceptionRow) {
        _scanState.value = _scanState.value.copy(
            rows = _scanState.value.rows.map { if (it.id == id) transform(it) else it }
        )
    }

    fun removeScannedRow(id: String) {
        _scanState.value = _scanState.value.copy(
            rows = _scanState.value.rows.filterNot { it.id == id }
        )
    }

    fun clearScanState() {
        _scanState.value = ScanBookState()
    }

    fun saveScannedBatch(isGiftMode: Boolean, defaultDate: String, markAsReplied: Boolean, onDone: () -> Unit) {
        val selected = _scanState.value.rows.filter { it.selected && it.name.isNotBlank() }
        if (selected.isEmpty()) {
            _message.value = "Pilih minimal 1 baris yang valid."
            return
        }
        val cleanDefaultDate = defaultDate.trim().ifBlank { todayIso() }
        viewModelScope.launch {
            runCatching {
                if (isGiftMode) {
                    val items = selected.map { row ->
                        val gType = when {
                            row.amount > 0 && row.detailKado.isNotBlank() -> GiftType.BOTH
                            row.detailKado.isNotBlank() -> GiftType.GIFT
                            else -> GiftType.MONEY
                        }
                        ReceptionGiftEntity(
                            recipientName = row.name.trim(),
                            address = row.address.trim(),
                            eventName = row.eventName.trim().ifBlank { "Pernikahan" },
                            giftType = gType,
                            amount = row.amount,
                            giftDetail = row.detailKado.trim(),
                            tanggal = row.tanggal.ifBlank { cleanDefaultDate },
                            jam = nowHHmm(),
                            catatan = row.catatan.trim(),
                            isReply = markAsReplied
                        )
                    }
                    repo.upsertGiftsBatch(items)
                } else {
                    val items = selected.map { row ->
                        val note = listOfNotNull(
                            row.detailKado.takeIf { it.isNotBlank() }?.let { "Kado: $it" },
                            row.catatan.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        ReceptionEnvelopeEntity(
                            personName = row.name.trim(),
                            address = row.address.trim(),
                            amount = row.amount,
                            tanggal = row.tanggal.ifBlank { cleanDefaultDate },
                            jam = nowHHmm(),
                            catatan = note,
                            isReplied = markAsReplied,
                            repliedAt = if (markAsReplied) cleanDefaultDate else ""
                        )
                    }
                    repo.upsertBatch(items)
                }
            }.onSuccess { synced ->
                val cloudActive = settings.get().isEnvelopeCloudConfigured
                _message.value = when {
                    !cloudActive -> "${selected.size} catatan dari hasil scan tersimpan di HP ✨"
                    synced -> "${selected.size} catatan hasil scan tersimpan & masuk Sheet ✨"
                    else -> "${selected.size} catatan tersimpan di HP (antri sync ke Sheet)"
                }
                _criteria.value = _criteria.value.copy(tab = if (isGiftMode) ReceptionTab.OUT else ReceptionTab.IN)
                clearScanState()
                onDone()
            }.onFailure { err ->
                _message.value = "Gagal menyimpan batch: ${err.message}"
            }
        }
    }

    fun syncNow() {
        if (!settings.get().isEnvelopeCloudConfigured) {
            _message.value = "Mode Lokal — belum terhubung Google Sheet."
            return
        }
        viewModelScope.launch {
            _syncing.value = true
            runCatching { repo.pullFromCloud() }
                .onSuccess { count ->
                    _message.value = if (count > 0) "$count catatan resepsi diunduh" else "Data resepsi tersinkron ✓"
                }
                .onFailure { _message.value = "Sync gagal: ${it.message}" }
            _syncing.value = false
        }
    }

    private fun <T> buildGroups(
        items: List<T>,
        sort: ReceptionSort,
        nameOf: (T) -> String,
        addressOf: (T) -> String,
        dateOf: (T) -> String,
        amountOf: (T) -> Double,
        prefixAddress: String,
        unitLabel: String
    ): List<ReceptionGroup<T>> {
        if (items.isEmpty()) return emptyList()
        val idLocale = Locale("id", "ID")
        return when (sort) {
            ReceptionSort.NEWEST -> listOf(
                ReceptionGroup(
                    header = null,
                    count = items.size,
                    totalAmount = items.sumOf(amountOf),
                    items = items.sortedByDescending(dateOf)
                )
            )
            ReceptionSort.AMOUNT_DESC -> listOf(
                ReceptionGroup(
                    header = null,
                    count = items.size,
                    totalAmount = items.sumOf(amountOf),
                    items = items.sortedByDescending(amountOf)
                )
            )
            ReceptionSort.NAME_AZ -> {
                val sorted = items.sortedBy { nameOf(it).trim().lowercase(idLocale) }
                sorted.groupBy { item ->
                    val first = nameOf(item).trim().firstOrNull()?.uppercaseChar()
                    if (first != null && first.isLetter()) first.toString() else "#"
                }.map { (letter, groupList) ->
                    ReceptionGroup(
                        header = letter,
                        count = groupList.size,
                        totalAmount = groupList.sumOf(amountOf),
                        items = groupList
                    )
                }
            }
            ReceptionSort.ADDRESS -> {
                val groups = items.groupBy { item ->
                    val raw = addressOf(item).trim()
                    if (raw.isBlank()) "" else raw.lowercase(idLocale)
                }
                groups.entries
                    .sortedWith(compareBy<Map.Entry<String, List<T>>> { it.key.isBlank() }.thenBy { it.key })
                    .map { (_, groupList) ->
                        val displayAddr = addressOf(groupList.first()).trim().ifBlank { "Tanpa Alamat" }
                        ReceptionGroup(
                            header = "$prefixAddress$displayAddr",
                            count = groupList.size,
                            totalAmount = groupList.sumOf(amountOf),
                            items = groupList.sortedBy { nameOf(it).trim().lowercase(idLocale) }
                        )
                    }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                EnvelopeViewModel(
                    container = container,
                    repo = container.envelopeRepository,
                    settings = container.settingsRepository,
                    gemini = container.geminiClient
                ) as T
        }
    }
}
