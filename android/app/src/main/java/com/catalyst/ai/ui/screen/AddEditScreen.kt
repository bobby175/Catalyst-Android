package com.catalyst.ai.ui.screen

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.data.TransactionType
import com.catalyst.ai.ui.AccountLogoBadge
import com.catalyst.ai.ui.AddEditViewModel
import com.catalyst.ai.ui.CategoryIcon
import com.catalyst.ai.ui.CategoryList
import com.catalyst.ai.ui.rememberCategoryOptions
import com.catalyst.ai.ui.convertedUsd
import com.catalyst.ai.ui.jumlahIdr
import com.catalyst.ai.ui.rememberActiveAccountOptions
import com.catalyst.ai.ui.styleForAccount
import com.catalyst.ai.ui.styleForCategory
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Rose100
import com.catalyst.ai.ui.theme.Rose500
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.util.formatRupiah
import java.text.NumberFormat
import java.util.Locale

private val QUICK_NOMINAL_STEPS: List<Pair<Long, String>> = listOf(
    10_000L to "+10rb",
    25_000L to "+25rb",
    50_000L to "+50rb",
    100_000L to "+100rb",
    500_000L to "+500rb"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(
    vm: AddEditViewModel,
    onDone: () -> Unit
) {
    val state by vm.state.collectAsState()
    val selectedBalance by vm.selectedBalance.collectAsState()
    val isIncome = state.tipe == TransactionType.PEMASUKAN
    val ctaColor by animateColorAsState(
        targetValue = if (isIncome) Emerald700 else MaterialTheme.colorScheme.primary,
        label = "ctaSaveColor"
    )

    LaunchedEffect(state.saved) { if (state.saved) onDone() }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        if (state.isEdit) "Edit Transaksi" else "Tambah Transaksi",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (state.isEdit) {
                        var showConfirm by remember { mutableStateOf(false) }
                        IconButton(onClick = { showConfirm = true }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Hapus",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        if (showConfirm) {
                            AlertDialog(
                                onDismissRequest = { showConfirm = false },
                                title = { Text("Hapus transaksi?") },
                                text = { Text("Transaksi akan dihapus dari daftar dan dari spreadsheet. Tindakan ini tidak bisa dibatalkan.") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        showConfirm = false
                                        vm.delete()
                                    }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showConfirm = false }) { Text("Batal") }
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                    Button(
                        onClick = vm::save,
                        enabled = !state.saving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .height(52.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ctaColor,
                            contentColor = Color.White
                        )
                    ) {
                        if (state.saving) {
                            Text("Menyimpan...", fontWeight = FontWeight.SemiBold)
                        } else {
                            Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (state.isEdit) "Simpan Perubahan" else "Simpan Transaksi",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TypeSelector(
                selected = state.tipe,
                onChange = { t -> vm.update { it.copy(tipe = t) } }
            )

            AmountInput(
                jumlahText = state.jumlahText,
                currency = state.currency,
                usdToIdrRate = state.usdToIdrRate,
                exchangeRateLoading = state.exchangeRateLoading,
                exchangeRateError = state.exchangeRateError,
                exchangeRateDate = state.exchangeRateDate,
                convertedIdr = state.jumlahIdr(),
                convertedUsd = state.convertedUsd(),
                isIncome = isIncome,
                onCurrencyChange = vm::setCurrency,
                onRefreshRate = vm::refreshExchangeRate,
                onAddQuickNominal = { addValue ->
                    val current = state.jumlahText.toLongOrNull() ?: 0L
                    vm.update { it.copy(jumlahText = (current + addValue).toString()) }
                },
                onResetNominal = { vm.update { it.copy(jumlahText = "") } },
                onChange = { v ->
                    vm.update {
                        it.copy(
                            jumlahText = when (it.currency) {
                                AddEditViewModel.Currency.IDR -> v.filter { c -> c.isDigit() }
                                AddEditViewModel.Currency.USD -> sanitizeUsdInput(v)
                            }
                        )
                    }
                }
            )

            SoftFormSection(title = "Kategori") {
                CategoryRow(
                    selected = state.kategori,
                    onSelect = { c -> vm.setKategori(c) }
                )
            }

            SoftFormSection(
                title = "Akun / Dompet",
                trailing = {
                    IntegratedBalancePill(
                        saldo = selectedBalance,
                        isExpense = !isIncome
                    )
                }
            ) {
                AccountRow(
                    selected = state.akun,
                    onSelect = { a -> vm.update { it.copy(akun = a) } }
                )
            }

            SoftFormSection(title = "Detail Transaksi") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DateField(
                        value = state.tanggal,
                        onChange = { v -> vm.update { it.copy(tanggal = v) } },
                        label = "Tanggal",
                        modifier = Modifier.weight(1f)
                    )
                    TimeField(
                        value = state.jam,
                        onChange = { v -> vm.update { it.copy(jam = v) } },
                        label = "Jam",
                        withSeconds = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                SoftFormTextField(
                    value = state.merchant,
                    onValueChange = { v -> vm.update { it.copy(merchant = v) } },
                    placeholder = "Merchant / sumber (mis. Indomaret, Gaji)",
                    icon = Icons.Filled.Storefront,
                    singleLine = true
                )
                SoftFormTextField(
                    value = state.deskripsi,
                    onValueChange = { v -> vm.update { it.copy(deskripsi = v) } },
                    placeholder = "Catatan tambahan (opsional)",
                    icon = Icons.AutoMirrored.Filled.Notes,
                    singleLine = false,
                    minLines = 2
                )
            }

            ReceiptAttachmentSection(
                localPath = state.receiptLocalPath,
                cloudId = state.receiptCloudId,
                loading = state.receiptLoading,
                isCloudMode = state.isCloudPhotoMode,
                onPickUri = vm::attachReceiptFromUri,
                onRemove = vm::removeReceiptPhoto
            )

            state.error?.let {
                StatusCard(message = it, isError = true)
            }
            state.syncWarning?.let {
                StatusCard(message = it, isError = false)
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun TypeSelector(
    selected: TransactionType,
    onChange: (TransactionType) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TypePill(
            modifier = Modifier.weight(1f),
            label = "Pemasukan",
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            active = selected == TransactionType.PEMASUKAN,
            activeBg = Emerald100,
            activeFg = Emerald700,
            onClick = { onChange(TransactionType.PEMASUKAN) }
        )
        TypePill(
            modifier = Modifier.weight(1f),
            label = "Pengeluaran",
            icon = Icons.AutoMirrored.Filled.TrendingDown,
            active = selected == TransactionType.PENGELUARAN,
            activeBg = Rose100,
            activeFg = Rose700,
            onClick = { onChange(TransactionType.PENGELUARAN) }
        )
    }
}

@Composable
private fun TypePill(
    modifier: Modifier,
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeBg: Color,
    activeFg: Color,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (active) activeBg else Color.Transparent,
        label = "typePillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (active) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "typePillFg"
    )
    Row(
        modifier
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(
            label,
            color = fg,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun SoftFormSection(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                trailing?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun AmountInput(
    jumlahText: String,
    currency: AddEditViewModel.Currency,
    usdToIdrRate: Double?,
    exchangeRateLoading: Boolean,
    exchangeRateError: String?,
    exchangeRateDate: String,
    convertedIdr: Double?,
    convertedUsd: Double?,
    isIncome: Boolean,
    onCurrencyChange: (AddEditViewModel.Currency) -> Unit,
    onRefreshRate: () -> Unit,
    onAddQuickNominal: (Long) -> Unit,
    onResetNominal: () -> Unit,
    onChange: (String) -> Unit
) {
    val accent = if (isIncome) Emerald500 else Rose500
    val accentDark = if (isIncome) Emerald700 else Rose700
    val borderTint by animateColorAsState(
        targetValue = accent.copy(alpha = 0.30f),
        label = "amountBorderTint"
    )
    val heroFill by animateColorAsState(
        targetValue = accent.copy(alpha = 0.08f),
        label = "amountHeroFill"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderTint)
    ) {
        Column(
            Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isIncome) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                        contentDescription = null,
                        tint = accentDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isIncome) "Nominal Pemasukan" else "Nominal Pengeluaran",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                CurrencySelector(
                    selected = currency,
                    onSelect = onCurrencyChange
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(heroFill)
                    .border(
                        width = 1.dp,
                        color = accent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (currency == AddEditViewModel.Currency.IDR) "Rp" else "\$",
                    style = MaterialTheme.typography.titleLarge,
                    color = accentDark,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(end = 10.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = jumlahText,
                        onValueChange = onChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 32.sp,
                            lineHeight = 36.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        cursorBrush = SolidColor(accentDark),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (currency == AddEditViewModel.Currency.IDR) {
                                KeyboardType.Number
                            } else {
                                KeyboardType.Decimal
                            }
                        ),
                        visualTransformation = if (currency == AddEditViewModel.Currency.IDR) {
                            RupiahVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { innerTextField ->
                            if (jumlahText.isEmpty()) {
                                Text(
                                    text = "0",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 32.sp,
                                        lineHeight = 36.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                            }
                            innerTextField()
                        }
                    )
                }
            }

            if (currency == AddEditViewModel.Currency.IDR) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(QUICK_NOMINAL_STEPS, key = { it.first }) { (step, label) ->
                        Surface(
                            onClick = { onAddQuickNominal(step) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (jumlahText.isNotEmpty()) {
                        item(key = "reset-nominal") {
                            Surface(
                                onClick = onResetNominal,
                                shape = CircleShape,
                                color = Rose100.copy(alpha = 0.75f)
                            ) {
                                Text(
                                    text = "Reset",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Rose700,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            ExchangeRateInfo(
                currency = currency,
                usdToIdrRate = usdToIdrRate,
                loading = exchangeRateLoading,
                error = exchangeRateError,
                date = exchangeRateDate,
                convertedIdr = convertedIdr,
                convertedUsd = convertedUsd,
                onRefresh = onRefreshRate
            )
        }
    }
}

@Composable
private fun CurrencySelector(
    selected: AddEditViewModel.Currency,
    onSelect: (AddEditViewModel.Currency) -> Unit
) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        CurrencyPill(
            label = "IDR",
            selected = selected == AddEditViewModel.Currency.IDR,
            onClick = { onSelect(AddEditViewModel.Currency.IDR) }
        )
        CurrencyPill(
            label = "USD",
            selected = selected == AddEditViewModel.Currency.USD,
            onClick = { onSelect(AddEditViewModel.Currency.USD) }
        )
    }
}

@Composable
private fun CurrencyPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "currencyPillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "currencyPillFg"
    )
    Box(
        Modifier
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = fg,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun ExchangeRateInfo(
    currency: AddEditViewModel.Currency,
    usdToIdrRate: Double?,
    loading: Boolean,
    error: String?,
    date: String,
    convertedIdr: Double?,
    convertedUsd: Double?,
    onRefresh: () -> Unit
) {
    if (currency == AddEditViewModel.Currency.IDR) {
        val showUsd = convertedUsd != null && convertedUsd > 0.0
        if (!showUsd && !loading && error == null) return
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when {
                    showUsd -> "≈ ${formatUsd(convertedUsd!!)}" +
                        (usdToIdrRate?.let { " · 1 USD = ${formatRupiah(it)}" } ?: "")
                    loading -> "Memuat kurs USD/IDR..."
                    else -> "Kurs USD tidak tersedia ($error)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (error != null && !showUsd) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onRefresh,
                enabled = !loading,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = "Refresh kurs",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val idrText = convertedIdr?.let { formatRupiah(it) } ?: "-"
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (usdToIdrRate != null) "Setara $idrText"
                    else if (loading) "Mengambil kurs USD/IDR..."
                    else "Kurs USD/IDR belum tersedia",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        usdToIdrRate != null -> "1 USD = ${formatRupiah(usdToIdrRate)}" +
                            (if (date.isNotBlank()) " · terbaru" else "")
                        error != null -> "Gagal ambil kurs: $error"
                        else -> "Tap refresh untuk ambil kurs"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (error == null) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.error
                )
            }
            IconButton(
                onClick = onRefresh,
                enabled = !loading,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = "Refresh kurs",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SoftFormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    singleLine: Boolean,
    minLines: Int = 1,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        },
        label = "softFieldBorder"
    )
    val iconBg by animateColorAsState(
        targetValue = if (focused) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        },
        label = "softFieldIconBg"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(if (focused) 1.3.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = if (singleLine) 0.dp else 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    minLines = minLines,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                    decorationBox = { innerTextField ->
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                                maxLines = if (singleLine) 1 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                )
            }
        }
    }
}

private fun formatUsd(value: Double): String =
    NumberFormat.getCurrencyInstance(Locale.US).format(value)

private fun sanitizeUsdInput(value: String): String {
    val out = StringBuilder()
    var hasDecimal = false
    value.forEach { c ->
        when {
            c.isDigit() -> out.append(c)
            (c == '.' || c == ',') && !hasDecimal -> {
                out.append('.')
                hasDecimal = true
            }
        }
    }
    return out.toString()
}

@Composable
private fun CategoryRow(selected: String, onSelect: (String) -> Unit) {
    val categoryOptions = rememberCategoryOptions()
    val displayList = remember(categoryOptions, selected) {
        if (selected.isNotBlank() && categoryOptions.none { it.equals(selected, ignoreCase = true) }) {
            listOf(selected) + categoryOptions
        } else {
            categoryOptions
        }
    }
    var showAddCategory by remember { mutableStateOf(false) }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(displayList, key = { it.lowercase() }) { name ->
            val style = styleForCategory(name)
            val active = name.equals(selected, ignoreCase = true)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelect(name) }
                    .padding(horizontal = 3.dp, vertical = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) style.tint else style.background)
                        .then(
                            if (active) Modifier.border(
                                width = 2.dp,
                                color = style.tint.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(16.dp)
                            ) else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    CategoryIcon(
                        style = style,
                        tint = if (active) Color.White else style.tint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
        item(key = "__add_custom_category__") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showAddCategory = true }
                    .padding(horizontal = 3.dp, vertical = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .border(
                            width = 1.2.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Tambah kategori custom",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tambah",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }

    if (showAddCategory) {
        AddCustomCategorySheet(
            onDismiss = { showAddCategory = false },
            onCategorySelected = { created ->
                onSelect(created)
                showAddCategory = false
            }
        )
    }
}

@Composable
private fun AccountRow(selected: String, onSelect: (String) -> Unit) {
    val activeOptions = rememberActiveAccountOptions()
    val options = remember(activeOptions, selected) {
        if (selected.isNotBlank() && activeOptions.none { it.equals(selected, true) }) {
            listOf(selected) + activeOptions
        } else {
            activeOptions
        }
    }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(options, key = { it }) { name ->
            val style = styleForAccount(name)
            val active = name.equals(selected, ignoreCase = true)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(if (active) style.tint else style.background.copy(alpha = 0.8f))
                    .border(
                        width = if (active) 0.dp else 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(name) }
                    .padding(horizontal = 10.dp)
            ) {
                AccountLogoBadge(
                    accountName = name,
                    size = 24.dp,
                    cornerRadius = 7.dp
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) Color.White else style.tint,
                    maxLines = 1
                )
            }
        }
        item(key = "add-inline-account") {
            AddAccountInlineChip(
                onAccountAdded = onSelect,
                compactPlusOnly = true
            )
        }
    }
}

@Composable
private fun IntegratedBalancePill(saldo: Double, isExpense: Boolean) {
    val warn = isExpense && saldo <= 0.0
    val bg = if (warn) Rose100 else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val fg = if (warn) Rose700 else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = CircleShape,
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.AccountBalanceWallet,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = formatRupiah(saldo) + if (warn) " · Kosong" else "",
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatusCard(message: String, isError: Boolean) {
    val bg = if (isError) Rose100 else MaterialTheme.colorScheme.primaryContainer
    val fg = if (isError) Rose700 else MaterialTheme.colorScheme.onPrimaryContainer
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bg)
    ) {
        Text(
            message,
            modifier = Modifier.padding(14.dp),
            color = fg,
            style = MaterialTheme.typography.bodySmall
        )
    }
}


@Composable
private fun ReceiptAttachmentSection(
    localPath: String,
    cloudId: String,
    loading: Boolean,
    isCloudMode: Boolean,
    onPickUri: (android.net.Uri) -> Unit,
    onRemove: () -> Unit
) {
    val ctx = LocalContext.current
    val container = (ctx.applicationContext as? com.catalyst.ai.CatalystApp)?.container
    var bitmap by remember(localPath) { mutableStateOf<Bitmap?>(null) }
    var showFull by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onPickUri(uri)
    }

    LaunchedEffect(localPath) {
        bitmap = if (localPath.isNotBlank() && container != null) {
            container.receiptPhotoStore.decodeBitmap(localPath, 960)
        } else {
            null
        }
    }

    val storageHint = when {
        cloudId.isNotBlank() -> "Google Drive"
        isCloudMode -> "Akan diunggah ke Google Drive"
        else -> "Tersimpan lokal di HP"
    }

    SoftFormSection(
        title = "Foto Struk / Bukti (Opsional)",
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    if (isCloudMode || cloudId.isNotBlank()) Icons.Filled.CloudDone else Icons.Filled.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    storageHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) {
        when {
            loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Memproses foto struk...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            bitmap != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showFull = true }
                ) {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = "Lampiran foto struk",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.58f),
                            onClick = { picker.launch("image/*") }
                        ) {
                            Icon(
                                Icons.Filled.Image,
                                contentDescription = "Ganti foto",
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(7.dp)
                                    .size(16.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.58f),
                            onClick = onRemove
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Hapus foto",
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(7.dp)
                                    .size(16.dp)
                            )
                        }
                    }
                }
            }
            else -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    onClick = { picker.launch("image/*") }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Lampirkan Foto Struk / Bukti", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (isCloudMode) "Otomatis terkompresi & tersimpan di Google Drive (folder Catalyst Struk)"
                                else "Otomatis terkompresi & tersimpan lokal di perangkat ini",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFull && bitmap != null) {
        Dialog(
            onDismissRequest = { showFull = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { showFull = false },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = "Foto struk penuh",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { showFull = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = Color.White)
                }
            }
        }
    }
}
