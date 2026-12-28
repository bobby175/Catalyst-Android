package com.catalyst.ai.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.ui.components.ExportReportSheet
import com.catalyst.ai.data.GiftType
import com.catalyst.ai.data.ReceptionEnvelopeEntity
import com.catalyst.ai.data.ReceptionGiftEntity
import com.catalyst.ai.ui.CatalystSnackbarHost
import com.catalyst.ai.ui.EnvelopeUiState
import com.catalyst.ai.ui.EnvelopeViewModel
import com.catalyst.ai.ui.ReceptionSort
import com.catalyst.ai.ui.ReceptionTab
import com.catalyst.ai.ui.ReplyFilter
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Rose100
import com.catalyst.ai.ui.theme.brandHeaderBackground
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.nowHHmm
import com.catalyst.ai.util.parseIsoDate
import com.catalyst.ai.util.shortTanggalReadable
import com.catalyst.ai.util.todayIso
import java.text.SimpleDateFormat
import java.util.Locale

private val StatusEmerald = Color(0xFF10B981)
private val StatusPurple = Color(0xFFC026D3)
private val StatusAmber = Color(0xFFF59E0B)

/**
 * Layar Pencatatan Resepsi (terpisah total dari keuangan pribadi):
 * 1. Tab Amplop Masuk (mencatat tamu saat kita punya hajat + status Sudah/Belum dibalas)
 * 2. Tab Kasih Kado / Kondangan (mencatat pemberian ke manten/teman + auto-match balasan)
 * 3. Daftar padat 2 baris (Nama | Nominal di baris 1, Alamat | Tanggal di baris 2)
 * 4. Ikon panah atas-bawah polos di samping pencarian untuk Sort/Grup & Filter Status
 * 5. Mode Scan Buku Lama (Gemini Vision multi-baris).
 */
@Composable
fun ReceptionScreen(
    vm: EnvelopeViewModel,
    isReceptionMode: Boolean,
    openAddTrigger: Int = 0,
    onOpenSettings: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val state by vm.uiState.collectAsState()
    val syncing by vm.syncing.collectAsState()
    val message by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val ctx = LocalContext.current
    val app = ctx.applicationContext as CatalystApp

    var showAddEnvelopeSheet by remember { mutableStateOf(false) }
    var showAddGiftSheet by remember { mutableStateOf(false) }
    var giftPrefill by remember { mutableStateOf<ReceptionGiftEntity?>(null) }

    var detailEnvelope by remember { mutableStateOf<ReceptionEnvelopeEntity?>(null) }
    var editEnvelope by remember { mutableStateOf<ReceptionEnvelopeEntity?>(null) }
    var deleteEnvelope by remember { mutableStateOf<ReceptionEnvelopeEntity?>(null) }

    var detailGift by remember { mutableStateOf<ReceptionGiftEntity?>(null) }
    var editGift by remember { mutableStateOf<ReceptionGiftEntity?>(null) }
    var deleteGift by remember { mutableStateOf<ReceptionGiftEntity?>(null) }

    var showScanBookDialog by remember { mutableStateOf(false) }
    var showLinkSettingsSheet by remember { mutableStateOf(false) }
    var exportMenuOpen by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                vm.refreshSilently()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(openAddTrigger) {
        if (openAddTrigger > 0) {
            if (state.tab == ReceptionTab.IN) {
                showAddEnvelopeSheet = true
            } else {
                giftPrefill = null
                showAddGiftSheet = true
            }
        }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { CatalystSnackbarHost(snackbar, aboveFloatingBar = isReceptionMode) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            ReceptionHero(
                state = state,
                syncing = syncing,
                isReceptionMode = isReceptionMode,
                exportMenuOpen = exportMenuOpen,
                onExportMenuChange = { exportMenuOpen = it },
                onSelectTab = vm::setTab,
                onOpenScan = {
                    vm.initScanTarget(state.tab == ReceptionTab.OUT)
                    showScanBookDialog = true
                },
                onExportPdf = { exportMenuOpen = true },
                onExportCsv = { exportMenuOpen = true },
                onToggleHide = vm::toggleHideBalance,
                onSync = vm::syncNow,
                onOpenSettings = { showLinkSettingsSheet = true },
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 10.dp,
                    bottom = if (isReceptionMode) 118.dp else 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = "search-and-sort") {
                    Column(Modifier.padding(bottom = 4.dp)) {
                        ReceptionSearchAndSortRow(
                            query = state.query,
                            isGiftTab = state.tab == ReceptionTab.OUT,
                            sort = state.sort,
                            replyFilter = state.replyFilter,
                            sortMenuOpen = sortMenuOpen,
                            onSortMenuChange = { sortMenuOpen = it },
                            onQueryChange = vm::setQuery,
                            onSelectSort = vm::setSort,
                            onSelectReplyFilter = vm::setReplyFilter,
                            showInlineAdd = !isReceptionMode,
                            onAddClick = {
                                if (state.tab == ReceptionTab.IN) showAddEnvelopeSheet = true
                                else {
                                    giftPrefill = null
                                    showAddGiftSheet = true
                                }
                            }
                        )

                        if (state.query.isNotBlank() || state.replyFilter != ReplyFilter.ALL || state.sort != ReceptionSort.NEWEST) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = buildString {
                                    append("${state.filteredCount} data")
                                    if (state.replyFilter != ReplyFilter.ALL) append(" · Status: ${state.replyFilter.label}")
                                    if (state.sort != ReceptionSort.NEWEST) append(" · ${state.sort.label}")
                                    append(" · ${if (state.hideBalance) "Rp ••••••" else formatRupiah(state.filteredAmount)}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }

                if (state.tab == ReceptionTab.IN) {
                    if (state.items.isEmpty()) {
                        item(key = "empty-in") {
                            ReceptionEmptyCard(
                                isGiftTab = false,
                                hasFilter = state.query.isNotBlank() || state.replyFilter != ReplyFilter.ALL,
                                onClearFilter = {
                                    vm.setQuery("")
                                    vm.setReplyFilter(ReplyFilter.ALL)
                                },
                                onAdd = { showAddEnvelopeSheet = true },
                                onScan = {
                                    vm.initScanTarget(false)
                                    showScanBookDialog = true
                                }
                            )
                        }
                    } else {
                        state.envelopeGroups.forEachIndexed { gIdx, group ->
                            group.header?.let { title ->
                                item(key = "gh-in-$gIdx-$title") {
                                    CompactGroupHeader(
                                        title = title,
                                        count = group.count,
                                        totalAmount = group.totalAmount,
                                        hideBalance = state.hideBalance
                                    )
                                }
                            }
                            items(group.items, key = { it.id }) { env ->
                                val stripeColor = if (env.isReplied) StatusEmerald else StatusPurple
                                CompactReceptionRow(
                                    name = env.personName,
                                    amountText = if (state.hideBalance) "••••" else formatRupiah(env.amount),
                                    address = env.address.ifBlank { env.catatan.ifBlank { "-" } },
                                    dateText = formatCompactDate(env.tanggal),
                                    stripeColor = stripeColor,
                                    isReplied = env.isReplied,
                                    onClick = { detailEnvelope = env }
                                )
                            }
                        }
                    }
                } else {
                    if (state.visibleGifts.isEmpty()) {
                        item(key = "empty-out") {
                            ReceptionEmptyCard(
                                isGiftTab = true,
                                hasFilter = state.query.isNotBlank() || state.replyFilter != ReplyFilter.ALL,
                                onClearFilter = {
                                    vm.setQuery("")
                                    vm.setReplyFilter(ReplyFilter.ALL)
                                },
                                onAdd = {
                                    giftPrefill = null
                                    showAddGiftSheet = true
                                },
                                onScan = {
                                    vm.initScanTarget(true)
                                    showScanBookDialog = true
                                }
                            )
                        }
                    } else {
                        state.giftGroups.forEachIndexed { gIdx, group ->
                            group.header?.let { title ->
                                item(key = "gh-out-$gIdx-$title") {
                                    CompactGroupHeader(
                                        title = title,
                                        count = group.count,
                                        totalAmount = group.totalAmount,
                                        hideBalance = state.hideBalance
                                    )
                                }
                            }
                            items(group.items, key = { it.id }) { gift ->
                                val stripeColor = if (gift.isReply) StatusEmerald else StatusAmber
                                val amtLabel = when {
                                    state.hideBalance && gift.amount > 0 -> "••••"
                                    gift.amount > 0 -> formatRupiah(gift.amount)
                                    gift.giftDetail.isNotBlank() -> gift.giftDetail
                                    else -> GiftType.label(gift.giftType)
                                }
                                val leftSub = listOfNotNull(
                                    gift.address.takeIf { it.isNotBlank() },
                                    gift.giftDetail.takeIf { gift.amount > 0 && it.isNotBlank() },
                                    gift.eventName.takeIf { gift.address.isBlank() && it.isNotBlank() }
                                ).joinToString(" · ").ifBlank { gift.eventName.ifBlank { "-" } }

                                CompactReceptionRow(
                                    name = gift.recipientName,
                                    amountText = amtLabel,
                                    address = leftSub,
                                    dateText = formatCompactDate(gift.tanggal),
                                    stripeColor = stripeColor,
                                    isReplied = gift.isReply,
                                    onClick = { detailGift = gift }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ---------- Sheets Amplop Masuk ----------

    if (exportMenuOpen) {
        val isInTab = state.tab == ReceptionTab.IN
        ExportReportSheet(
            title = if (isInTab) "Ekspor Rekap Amplop Masuk" else "Ekspor Rekap Kasih Kado",
            subtitle = if (isInTab) "${state.allItems.size} tamu · PDF Buku Tamu, Excel (.xlsx), atau CSV" else "${state.allGifts.size} catatan · PDF, Excel (.xlsx), atau CSV",
            initialOptions = app.container.statsExporter.loadSavedOptions(),
            onExportPdf = { opts ->
                app.container.statsExporter.saveOptions(opts)
                val intent = if (isInTab) {
                    app.container.statsExporter.exportEnvelopesPdf(state.allItems, opts)
                } else {
                    app.container.statsExporter.exportGiftsPdf(state.allGifts, opts)
                }
                ctx.startActivity(intent)
            },
            onExportXlsx = {
                val intent = if (isInTab) {
                    app.container.statsExporter.exportEnvelopesXlsx(state.allItems)
                } else {
                    app.container.statsExporter.exportGiftsXlsx(state.allGifts)
                }
                ctx.startActivity(intent)
            },
            onExportCsv = {
                val intent = if (isInTab) {
                    app.container.statsExporter.exportEnvelopesCsv(state.allItems)
                } else {
                    app.container.statsExporter.exportGiftsCsv(state.allGifts)
                }
                ctx.startActivity(intent)
            },
            onDismiss = { exportMenuOpen = false }
        )
    }

    if (showAddEnvelopeSheet) {
        EnvelopeFormSheet(
            initial = null,
            onDismiss = { showAddEnvelopeSheet = false },
            onOpenScanBook = {
                showAddEnvelopeSheet = false
                vm.initScanTarget(false)
                showScanBookDialog = true
            },
            onSave = { item, keepAdding ->
                vm.save(item)
                if (!keepAdding) showAddEnvelopeSheet = false
            }
        )
    }

    detailEnvelope?.let { target ->
        EnvelopeDetailSheet(
            item = target,
            hideBalance = state.hideBalance,
            onDismiss = { detailEnvelope = null },
            onToggleReplied = {
                vm.toggleEnvelopeReplied(target)
                detailEnvelope = target.copy(isReplied = !target.isReplied)
            },
            onCreateReplyGift = {
                detailEnvelope = null
                giftPrefill = ReceptionGiftEntity(
                    recipientName = target.personName,
                    address = target.address,
                    eventName = "Pernikahan",
                    giftType = GiftType.MONEY,
                    amount = target.amount,
                    isReply = true,
                    linkedEnvelopeId = target.id,
                    catatan = "Balas amplop tgl ${shortTanggalReadable(target.tanggal)}"
                )
                vm.setTab(ReceptionTab.OUT)
                showAddGiftSheet = true
            },
            onEdit = {
                detailEnvelope = null
                editEnvelope = target
            },
            onDelete = {
                detailEnvelope = null
                deleteEnvelope = target
            }
        )
    }

    editEnvelope?.let { target ->
        EnvelopeFormSheet(
            initial = target,
            onDismiss = { editEnvelope = null },
            onOpenScanBook = null,
            onSave = { updated, _ ->
                vm.save(updated)
                editEnvelope = null
            },
            onDelete = {
                editEnvelope = null
                deleteEnvelope = target
            }
        )
    }

    deleteEnvelope?.let { target ->
        WebSheetDeleteConfirm(
            title = "Hapus catatan amplop?",
            message = "Amplop dari \"${target.personName}\" (${formatRupiah(target.amount)}) akan dihapus.",
            onDismiss = { deleteEnvelope = null },
            onConfirm = {
                vm.delete(target.id)
                deleteEnvelope = null
            }
        )
    }

    // ---------- Sheets Kasih Kado ----------

    if (showAddGiftSheet) {
        GiftFormSheet(
            initial = giftPrefill,
            isNew = true,
            findMatches = vm::findMatchingEnvelopes,
            onDismiss = {
                showAddGiftSheet = false
                giftPrefill = null
            },
            onOpenScanBook = {
                showAddGiftSheet = false
                giftPrefill = null
                vm.initScanTarget(true)
                showScanBookDialog = true
            },
            onSave = { item, keepAdding ->
                vm.saveGift(item)
                if (!keepAdding) {
                    showAddGiftSheet = false
                    giftPrefill = null
                }
            }
        )
    }

    detailGift?.let { target ->
        GiftDetailSheet(
            item = target,
            hideBalance = state.hideBalance,
            onDismiss = { detailGift = null },
            onEdit = {
                detailGift = null
                editGift = target
            },
            onDelete = {
                detailGift = null
                deleteGift = target
            }
        )
    }

    editGift?.let { target ->
        GiftFormSheet(
            initial = target,
            isNew = false,
            findMatches = vm::findMatchingEnvelopes,
            onDismiss = { editGift = null },
            onOpenScanBook = null,
            onSave = { updated, _ ->
                vm.saveGift(updated)
                editGift = null
            },
            onDelete = {
                editGift = null
                deleteGift = target
            }
        )
    }

    deleteGift?.let { target ->
        WebSheetDeleteConfirm(
            title = "Hapus catatan kado?",
            message = "Catatan pemberian untuk \"${target.recipientName}\" akan dihapus.",
            onDismiss = { deleteGift = null },
            onConfirm = {
                vm.deleteGift(target.id)
                deleteGift = null
            }
        )
    }

    // ---------- Scan Buku Lama ----------

    if (showScanBookDialog) {
        ReceptionScanBookDialog(
            vm = vm,
            hasGeminiKey = state.hasGeminiKey,
            initialIsGift = state.tab == ReceptionTab.OUT,
            onOpenSettings = { showLinkSettingsSheet = true },
            onDismiss = { showScanBookDialog = false }
        )
    }

    if (showLinkSettingsSheet) {
        ReceptionLinkConfigSheet(
            app = app,
            onDismiss = { showLinkSettingsSheet = false },
            onOpenCode = onOpenSettings
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReceptionLinkConfigSheet(
    app: CatalystApp,
    onDismiss: () -> Unit,
    onOpenCode: () -> Unit
) {
    val settingsVm: com.catalyst.ai.ui.SettingsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
        factory = com.catalyst.ai.ui.SettingsViewModel.factory(app.container)
    )
    val settingsState by settingsVm.state.collectAsState()
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    LaunchedEffect(Unit) { settingsVm.refreshFromRepo() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Link Spreadsheet Amplop Resepsi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            ReceptionLinkSettingsCard(
                state = settingsState,
                vm = settingsVm,
                clipboard = clipboard,
                onOpenCode = {
                    onDismiss()
                    onOpenCode()
                },
                onOpenEnvelopes = onDismiss
            )
        }
    }
}

@Composable
private fun ReceptionHero(
    state: EnvelopeUiState,
    syncing: Boolean,
    isReceptionMode: Boolean,
    exportMenuOpen: Boolean,
    onExportMenuChange: (Boolean) -> Unit,
    onSelectTab: (ReceptionTab) -> Unit,
    onOpenScan: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onToggleHide: () -> Unit,
    onSync: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)?
) {
    val statusBars = WindowInsets.statusBars.asPaddingValues()
    val isInTab = state.tab == ReceptionTab.IN
    val totalAmt = if (isInTab) state.totalAllAmount else state.totalGiftAmount
    val totalCount = if (isInTab) state.allItems.size else state.allGifts.size
    val repliedCount = if (isInTab) state.repliedEnvelopeCount else state.repliedGiftCount
    val sourceLabel = when {
        state.usingCustomBackend -> "Sheet Khusus Resepsi"
        state.isCloudConfigured -> if (isInTab) "Tab AmplopResepsi" else "Tab KadoDiberikan"
        else -> "Lokal di HP"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .brandHeaderBackground(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .padding(top = statusBars.calculateTopPadding())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 14.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null && !isReceptionMode) {
                    IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                    Spacer(Modifier.width(2.dp))
                }
                Text(
                    if (isReceptionMode) "💌 Buku Resepsi" else "💌 Amplop & Kado",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onOpenScan, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Default.PhotoCamera,
                        contentDescription = "Scan Buku Lama",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onToggleHide, modifier = Modifier.size(34.dp)) {
                    Icon(
                        if (state.hideBalance) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Sembunyikan nominal",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (state.isCloudConfigured) {
                    IconButton(onClick = onSync, enabled = !syncing, modifier = Modifier.size(34.dp)) {
                        if (syncing) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(17.dp))
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync", tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                    }
                }
                IconButton(
                    onClick = { onExportMenuChange(true) },
                    enabled = totalCount > 0,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = "Ekspor", tint = Color.White, modifier = Modifier.size(19.dp))
                }
                if (!isReceptionMode) {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Settings, contentDescription = "Pengaturan", tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 2-Tab Switcher: Amplop Masuk vs Kasih Kado
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.22f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf(
                    ReceptionTab.IN to "📥 Amplop Masuk",
                    ReceptionTab.OUT to "🎁 Kasih Kado"
                ).forEach { (tab, label) ->
                    val selected = state.tab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) Color.White.copy(alpha = 0.26f) else Color.Transparent)
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (isInTab) "Total Diterima" else "Total Diberikan",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = if (state.hideBalance) "Rp ••••••" else formatRupiah(totalAmt),
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (isInTab) "$totalCount tamu · $repliedCount sudah" else "$totalCount acara · $repliedCount balas",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        sourceLabel,
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceptionSearchAndSortRow(
    query: String,
    isGiftTab: Boolean,
    sort: ReceptionSort,
    replyFilter: ReplyFilter,
    sortMenuOpen: Boolean,
    onSortMenuChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectSort: (ReceptionSort) -> Unit,
    onSelectReplyFilter: (ReplyFilter) -> Unit,
    showInlineAdd: Boolean,
    onAddClick: () -> Unit
) {
    val unRepliedColor = if (isGiftTab) StatusAmber else StatusPurple
    val filterDotColor = when (replyFilter) {
        ReplyFilter.ALL -> null
        ReplyFilter.REPLIED -> StatusEmerald
        ReplyFilter.UNREPLIED -> unRepliedColor
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftSearchPill(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = if (isGiftTab) "Cari nama manten / alamat..." else "Cari nama tamu / alamat...",
            showClear = query.isNotEmpty(),
            onClear = { onQueryChange("") },
            modifier = Modifier.weight(1f)
        )

        // Ikon panah atas-bawah polos TANPA tulisan dan TANPA kontainer kotak
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clickable { onSortMenuChange(true) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = "Urutkan & Filter",
                    tint = if (sort != ReceptionSort.NEWEST || replyFilter != ReplyFilter.ALL) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(24.dp)
                )
                filterDotColor?.let { dot ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dot)
                    )
                }
            }

            DropdownMenu(
                expanded = sortMenuOpen,
                onDismissRequest = { onSortMenuChange(false) }
            ) {
                Text(
                    "Urut & Golongkan",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
                ReceptionSort.entries.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                option.label,
                                fontWeight = if (sort == option) FontWeight.ExtraBold else FontWeight.Normal
                            )
                        },
                        leadingIcon = {
                            if (sort == option) {
                                Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            } else {
                                Spacer(Modifier.size(18.dp))
                            }
                        },
                        onClick = {
                            onSelectSort(option)
                            onSortMenuChange(false)
                        }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    "Status",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
                ReplyFilter.entries.forEach { rf ->
                    val dot = when (rf) {
                        ReplyFilter.ALL -> null
                        ReplyFilter.REPLIED -> StatusEmerald
                        ReplyFilter.UNREPLIED -> unRepliedColor
                    }
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (dot != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dot)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    rf.label,
                                    fontWeight = if (replyFilter == rf) FontWeight.ExtraBold else FontWeight.Normal
                                )
                            }
                        },
                        leadingIcon = {
                            if (replyFilter == rf) {
                                Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            } else {
                                Spacer(Modifier.size(18.dp))
                            }
                        },
                        onClick = {
                            onSelectReplyFilter(rf)
                            onSortMenuChange(false)
                        }
                    )
                }
            }
        }

        if (showInlineAdd) {
            IconButton(
                onClick = onAddClick,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun CompactGroupHeader(
    title: String,
    count: Int,
    totalAmount: Double,
    hideBalance: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Text(
            text = "$count · ${if (hideBalance) "••••" else formatRupiah(totalAmount)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Kontainer tabel ultra-rapat 2 baris:
 * Baris 1: Nama (kiri)           | Nominal (kanan)
 * Baris 2: Alamat (kiri)         | Tanggal (kanan)
 * Dengan strip warna status di tepi kiri agar status Sudah/Belum langsung terlihat.
 */
@Composable
private fun CompactReceptionRow(
    name: String,
    amountText: String,
    address: String,
    dateText: String,
    stripeColor: Color,
    isReplied: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = stripeColor.copy(alpha = 0.11f),
        border = BorderStroke(0.8.dp, stripeColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(stripeColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isReplied) "$name ✓" else name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        text = amountText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isReplied) StatusEmerald else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(1.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = address,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceptionEmptyCard(
    isGiftTab: Boolean,
    hasFilter: Boolean,
    onClearFilter: () -> Unit,
    onAdd: () -> Unit,
    onScan: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp, horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(if (hasFilter) "🔍" else if (isGiftTab) "🎁" else "💌", fontSize = 36.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = when {
                    hasFilter -> "Tidak ada catatan yang cocok."
                    isGiftTab -> "Belum ada catatan kado / kondangan."
                    else -> "Belum ada catatan amplop resepsi."
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (hasFilter) "Coba ubah kata pencarian atau filter status di tombol ⇅."
                else "Catat manual lewat tombol + atau foto buku tamu lama lewat Scan AI.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            if (hasFilter) {
                OutlinedButton(onClick = onClearFilter, shape = CircleShape) {
                    Text("Reset Pencarian & Filter")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onScan, shape = CircleShape) {
                        Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Scan Buku")
                    }
                    Button(onClick = onAdd, shape = CircleShape) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Catat Baru", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ---------------- Detail & Form: Amplop Masuk ----------------

@Composable
private fun EnvelopeDetailSheet(
    item: ReceptionEnvelopeEntity,
    hideBalance: Boolean,
    onDismiss: () -> Unit,
    onToggleReplied: () -> Unit,
    onCreateReplyGift: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    MoneyFormBottomSheet(title = "Detail Amplop Masuk 💌", onDismiss = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = (if (item.isReplied) StatusEmerald else StatusPurple).copy(alpha = 0.14f)
            ),
            border = BorderStroke(1.dp, (if (item.isReplied) StatusEmerald else StatusPurple).copy(alpha = 0.4f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (hideBalance) "Rp ••••••" else formatRupiah(item.amount),
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                    fontWeight = FontWeight.Black,
                    color = if (item.isReplied) StatusEmerald else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    item.personName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background((if (item.isReplied) StatusEmerald else StatusPurple).copy(alpha = 0.22f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (item.isReplied) "✓ Sudah Dibalas" else "Belum Dibalas",
                        color = if (item.isReplied) StatusEmerald else StatusPurple,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onToggleReplied,
                modifier = Modifier.weight(1f),
                shape = CircleShape
            ) {
                Text(
                    if (item.isReplied) "Tandai Belum" else "✓ Tandai Sudah",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (!item.isReplied) {
                Button(
                    onClick = onCreateReplyGift,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape
                ) {
                    Text(
                        "🎁 Catat Balasan",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                EnvelopeDetailRow("Nama", item.personName)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                EnvelopeDetailRow("Alamat", item.address.ifBlank { "-" })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                EnvelopeDetailRow(
                    "Waktu Catat",
                    "${shortTanggalReadable(item.tanggal)}${if (item.jam.isNotBlank()) " · ${item.jam.take(5)}" else ""}"
                )
                if (item.isReplied && item.repliedAt.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    EnvelopeDetailRow("Tanggal Dibalas", shortTanggalReadable(item.repliedAt))
                }
                if (item.catatan.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    EnvelopeDetailRow("Catatan", item.catatan)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onDelete,
                shape = CircleShape,
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    containerColor = Rose100.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) { Text("Hapus", fontWeight = FontWeight.Bold) }
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = CircleShape) {
                Text("Tutup", fontWeight = FontWeight.Bold)
            }
            Button(onClick = onEdit, modifier = Modifier.weight(1f), shape = CircleShape) {
                Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun EnvelopeDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun EnvelopeFormSheet(
    initial: ReceptionEnvelopeEntity?,
    onDismiss: () -> Unit,
    onOpenScanBook: (() -> Unit)?,
    onSave: (ReceptionEnvelopeEntity, Boolean) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val isEdit = initial != null
    var personName by remember(initial?.id) { mutableStateOf(initial?.personName.orEmpty()) }
    var address by remember(initial?.id) { mutableStateOf(initial?.address.orEmpty()) }
    var amountDigits by remember(initial?.id) {
        mutableStateOf(if (initial != null && initial.amount > 0) initial.amount.toLong().toString() else "")
    }
    var tanggal by remember(initial?.id) { mutableStateOf(initial?.tanggal?.ifBlank { todayIso() } ?: todayIso()) }
    var catatan by remember(initial?.id) { mutableStateOf(initial?.catatan.orEmpty()) }
    var isReplied by remember(initial?.id) { mutableStateOf(initial?.isReplied ?: false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun submit(keepAdding: Boolean) {
        val nominal = amountDigits.toDoubleOrNull() ?: 0.0
        when {
            personName.isBlank() -> error = "Nama pemberi wajib diisi"
            nominal <= 0 -> error = "Nominal harus lebih dari 0"
            else -> {
                val cleanDate = tanggal.trim().ifBlank { todayIso() }
                val entity = initial?.copy(
                    personName = personName.trim(),
                    address = address.trim(),
                    amount = nominal,
                    tanggal = cleanDate,
                    catatan = catatan.trim(),
                    isReplied = isReplied,
                    repliedAt = if (isReplied) initial.repliedAt.ifBlank { todayIso() } else "",
                    updatedAt = System.currentTimeMillis()
                ) ?: ReceptionEnvelopeEntity(
                    personName = personName.trim(),
                    address = address.trim(),
                    amount = nominal,
                    tanggal = cleanDate,
                    jam = nowHHmm(),
                    catatan = catatan.trim(),
                    isReplied = isReplied,
                    repliedAt = if (isReplied) todayIso() else ""
                )
                onSave(entity, keepAdding)
                if (keepAdding && !isEdit) {
                    personName = ""
                    address = ""
                    amountDigits = ""
                    catatan = ""
                    isReplied = false
                    error = null
                }
            }
        }
    }

    MoneyFormBottomSheet(
        title = if (isEdit) "Edit Amplop Masuk 💌" else "Catat Amplop Masuk 💌",
        onDismiss = onDismiss
    ) {
        if (!isEdit && onOpenScanBook != null) {
            OutlinedButton(
                onClick = onOpenScanBook,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Scan Banyak Baris dari Buku Lama (AI)", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
        }

        WebSheetTextField(
            label = "Nama Pemberi / Tamu",
            value = personName,
            onValueChange = { personName = it; error = null },
            placeholder = "mis. Bpk. Ahmad & Ibu Sari"
        )
        Spacer(Modifier.height(8.dp))
        WebSheetTextField(
            label = "Alamat / Daerah",
            value = address,
            onValueChange = { address = it; error = null },
            placeholder = "mis. Jl. Melati No. 12 / Pasuruan"
        )
        Spacer(Modifier.height(8.dp))
        WebSheetAmountField(
            label = "Nominal Amplop",
            digits = amountDigits,
            onDigitsChange = { amountDigits = it; error = null }
        )
        Spacer(Modifier.height(8.dp))
        WebSheetTextField(
            label = "Tanggal & Catatan (opsional)",
            value = catatan,
            onValueChange = { catatan = it },
            placeholder = "mis. Teman kantor / keluarga"
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isReplied) StatusEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                .clickable { isReplied = !isReplied }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Sudah Pernah Dibalas ✓", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    if (isReplied) "Kartu ditandai Hijau (Sudah)" else "Belum dibalas (Ungu)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = isReplied, onCheckedChange = { isReplied = it })
        }

        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(12.dp))
        if (!isEdit) {
            OutlinedButton(
                onClick = { submit(keepAdding = true) },
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape
            ) { Text("Simpan & Tambah Lagi ✨", fontWeight = FontWeight.ExtraBold) }
            Spacer(Modifier.height(8.dp))
        }

        WebSheetActions(
            primaryLabel = if (isEdit) "Simpan Perubahan" else "Simpan 💌",
            onPrimary = { submit(keepAdding = false) },
            onDelete = if (isEdit && onDelete != null) {
                { confirmDelete = true }
            } else null
        )
    }

    if (confirmDelete && initial != null && onDelete != null) {
        WebSheetDeleteConfirm(
            title = "Hapus catatan?",
            message = "Amplop dari \"${initial.personName}\" akan dihapus.",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }
}

// ---------------- Detail & Form: Kasih Kado ke Manten / Teman ----------------

@Composable
private fun GiftDetailSheet(
    item: ReceptionGiftEntity,
    hideBalance: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = if (item.isReply) StatusEmerald else StatusAmber
    val headline = when {
        item.amount > 0 -> if (hideBalance) "Rp ••••••" else formatRupiah(item.amount)
        item.giftDetail.isNotBlank() -> item.giftDetail
        else -> GiftType.label(item.giftType)
    }

    MoneyFormBottomSheet(title = "Detail Kasih Kado 🎁", onDismiss = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.14f)),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    headline,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                    fontWeight = FontWeight.Black,
                    color = accent,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    item.recipientName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (item.isReply) "✓ Sudah (Membalas Amplop Dulu)" else "🎁 Pemberian Baru",
                        color = accent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                EnvelopeDetailRow("Manten / Teman", item.recipientName)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                EnvelopeDetailRow("Acara & Bentuk", "${item.eventName} · ${GiftType.label(item.giftType)}")
                if (item.giftDetail.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    EnvelopeDetailRow("Detail Kado", item.giftDetail)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                EnvelopeDetailRow("Alamat", item.address.ifBlank { "-" })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                EnvelopeDetailRow("Tanggal", shortTanggalReadable(item.tanggal))
                if (item.catatan.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    EnvelopeDetailRow("Catatan", item.catatan)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onDelete,
                shape = CircleShape,
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    containerColor = Rose100.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) { Text("Hapus", fontWeight = FontWeight.Bold) }
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = CircleShape) {
                Text("Tutup", fontWeight = FontWeight.Bold)
            }
            Button(onClick = onEdit, modifier = Modifier.weight(1f), shape = CircleShape) {
                Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun GiftFormSheet(
    initial: ReceptionGiftEntity?,
    isNew: Boolean,
    findMatches: (String) -> List<ReceptionEnvelopeEntity>,
    onDismiss: () -> Unit,
    onOpenScanBook: (() -> Unit)?,
    onSave: (ReceptionGiftEntity, Boolean) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val isEdit = initial != null && !isNew
    var recipientName by remember(initial?.id) { mutableStateOf(initial?.recipientName.orEmpty()) }
    var address by remember(initial?.id) { mutableStateOf(initial?.address.orEmpty()) }
    var eventName by remember(initial?.id) { mutableStateOf(initial?.eventName?.ifBlank { "Pernikahan" } ?: "Pernikahan") }
    var giftType by remember(initial?.id) { mutableStateOf(initial?.giftType ?: GiftType.MONEY) }
    var amountDigits by remember(initial?.id) {
        mutableStateOf(if (initial != null && initial.amount > 0) initial.amount.toLong().toString() else "")
    }
    var giftDetail by remember(initial?.id) { mutableStateOf(initial?.giftDetail.orEmpty()) }
    var tanggal by remember(initial?.id) { mutableStateOf(initial?.tanggal?.ifBlank { todayIso() } ?: todayIso()) }
    var catatan by remember(initial?.id) { mutableStateOf(initial?.catatan.orEmpty()) }
    var isReply by remember(initial?.id) { mutableStateOf(initial?.isReply ?: false) }
    var linkedEnvelopeId by remember(initial?.id) { mutableStateOf(initial?.linkedEnvelopeId.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val suggestions = remember(recipientName, linkedEnvelopeId) {
        if (linkedEnvelopeId.isNotBlank()) emptyList() else findMatches(recipientName)
    }

    fun submit(keepAdding: Boolean) {
        val nominal = amountDigits.toDoubleOrNull() ?: 0.0
        val needsMoney = giftType != GiftType.GIFT
        val needsGiftText = giftType != GiftType.MONEY
        when {
            recipientName.isBlank() -> error = "Nama manten / teman wajib diisi"
            needsMoney && nominal <= 0 && !needsGiftText -> error = "Nominal harus lebih dari 0"
            needsGiftText && giftDetail.isBlank() && nominal <= 0 -> error = "Isi keterangan kado atau nominal"
            else -> {
                val entity = (if (isEdit) initial else null)?.copy(
                    recipientName = recipientName.trim(),
                    address = address.trim(),
                    eventName = eventName.trim().ifBlank { "Pernikahan" },
                    giftType = giftType,
                    amount = nominal,
                    giftDetail = giftDetail.trim(),
                    tanggal = tanggal.trim().ifBlank { todayIso() },
                    catatan = catatan.trim(),
                    isReply = isReply,
                    linkedEnvelopeId = if (isReply) linkedEnvelopeId else "",
                    updatedAt = System.currentTimeMillis()
                ) ?: ReceptionGiftEntity(
                    recipientName = recipientName.trim(),
                    address = address.trim(),
                    eventName = eventName.trim().ifBlank { "Pernikahan" },
                    giftType = giftType,
                    amount = nominal,
                    giftDetail = giftDetail.trim(),
                    tanggal = tanggal.trim().ifBlank { todayIso() },
                    jam = nowHHmm(),
                    catatan = catatan.trim(),
                    isReply = isReply,
                    linkedEnvelopeId = if (isReply) linkedEnvelopeId else ""
                )
                onSave(entity, keepAdding)
                if (keepAdding && !isEdit) {
                    recipientName = ""
                    address = ""
                    amountDigits = ""
                    giftDetail = ""
                    catatan = ""
                    isReply = false
                    linkedEnvelopeId = ""
                    error = null
                }
            }
        }
    }

    MoneyFormBottomSheet(
        title = if (isEdit) "Edit Catatan Kado 🎁" else "Catat Kasih Kado / Kondangan 🎁",
        onDismiss = onDismiss
    ) {
        if (!isEdit && onOpenScanBook != null) {
            OutlinedButton(
                onClick = onOpenScanBook,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Scan Banyak Baris dari Buku Lama (AI)", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
        }

        WebSheetTextField(
            label = "Nama Manten / Teman",
            value = recipientName,
            onValueChange = { recipientName = it; error = null },
            placeholder = "mis. Pernikahan Budi & Ani"
        )

        if (suggestions.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            suggestions.forEach { match ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusEmerald.copy(alpha = 0.14f)),
                    border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.45f)),
                    onClick = {
                        linkedEnvelopeId = match.id
                        isReply = true
                        if (address.isBlank()) address = match.address
                        if (catatan.isBlank()) catatan = "Balas amplop ${shortTanggalReadable(match.tanggal)}"
                    }
                ) {
                    Text(
                        text = "💡 Dulu ${match.personName} memberi ${formatRupiah(match.amount)} — Ketuk untuk kaitkan sebagai Balasan ✓",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusEmerald,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        WebSheetTextField(
            label = "Alamat / Lokasi",
            value = address,
            onValueChange = { address = it },
            placeholder = "mis. Pasuruan / Malang"
        )
        Spacer(Modifier.height(8.dp))

        // Bentuk Pemberian
        Text("Bentuk Pemberian", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(GiftType.MONEY, GiftType.GIFT, GiftType.BOTH).forEach { code ->
                val active = giftType == code
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { giftType = code; error = null }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        GiftType.label(code),
                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        if (giftType != GiftType.GIFT) {
            Spacer(Modifier.height(8.dp))
            WebSheetAmountField(
                label = "Nominal Uang (Rp)",
                digits = amountDigits,
                onDigitsChange = { amountDigits = it; error = null }
            )
        }
        if (giftType != GiftType.MONEY) {
            Spacer(Modifier.height(8.dp))
            WebSheetTextField(
                label = "Detail Kado / Barang",
                value = giftDetail,
                onValueChange = { giftDetail = it; error = null },
                placeholder = "mis. Set piring / blender"
            )
        }
        Spacer(Modifier.height(8.dp))
        WebSheetTextField(
            label = "Acara",
            value = eventName,
            onValueChange = { eventName = it },
            placeholder = "Pernikahan / Khitanan / Syukuran"
        )
        Spacer(Modifier.height(8.dp))
        WebSheetTextField(
            label = "Catatan (opsional)",
            value = catatan,
            onValueChange = { catatan = it },
            placeholder = "Keterangan tambahan"
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isReply) StatusEmerald.copy(alpha = 0.14f) else StatusAmber.copy(alpha = 0.12f))
                .clickable { isReply = !isReply }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Membalas Amplop Dulu ✓", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    if (isReply) "Ditandai Hijau (Sudah Balas)" else "Ditandai Amber (Pemberian Baru)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = isReply, onCheckedChange = { isReply = it })
        }

        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(12.dp))
        if (!isEdit) {
            OutlinedButton(
                onClick = { submit(keepAdding = true) },
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape
            ) { Text("Simpan & Tambah Lagi ✨", fontWeight = FontWeight.ExtraBold) }
            Spacer(Modifier.height(8.dp))
        }

        WebSheetActions(
            primaryLabel = if (isEdit) "Simpan Perubahan" else "Simpan 🎁",
            onPrimary = { submit(keepAdding = false) },
            onDelete = if (isEdit && onDelete != null) {
                { confirmDelete = true }
            } else null
        )
    }

    if (confirmDelete && initial != null && onDelete != null) {
        WebSheetDeleteConfirm(
            title = "Hapus catatan?",
            message = "Kado untuk \"${initial.recipientName}\" akan dihapus.",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            }
        )
    }
}

private fun formatCompactDate(isoDate: String): String {
    val parsed = parseIsoDate(isoDate) ?: return isoDate
    val fmt = SimpleDateFormat("dd MMM yy", Locale("in", "ID"))
    return fmt.format(parsed)
}
