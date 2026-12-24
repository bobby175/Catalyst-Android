package com.catalyst.ai.widget

import android.appwidget.AppWidgetProvider
import androidx.annotation.DrawableRes
import com.catalyst.ai.R

enum class WidgetGroup(val label: String) {
    CORE("Utama & Catat Cepat"),
    MONEY("Dompet, Investasi & Perencanaan"),
    SPECIAL("Mode Khusus & Otomasi")
}

data class CatalystWidgetSpec(
    val id: String,
    val providerClass: Class<out AppWidgetProvider>,
    val title: String,
    val description: String,
    val cellSize: String,
    val group: WidgetGroup,
    @DrawableRes val iconRes: Int,
    val targetRoute: String
)

object WidgetCatalog {
    val all: List<CatalystWidgetSpec> = listOf(
        CatalystWidgetSpec(
            id = "dashboard",
            providerClass = DashboardWidgetProvider::class.java,
            title = "Total Aset & Aksi Cepat",
            description = "Total Aset, pertumbuhan bulan ini, Api Streak, pemasukan/pengeluaran, dan 4 aksi cepat.",
            cellSize = "4×2",
            group = WidgetGroup.CORE,
            iconRes = R.drawable.ic_widget_dashboard,
            targetRoute = "home"
        ),
        CatalystWidgetSpec(
            id = "quick",
            providerClass = QuickActionsWidgetProvider::class.java,
            title = "Catat Cepat AI",
            description = "Baris shortcut ringkas 1-tap untuk Suara AI, Scan Struk, Manual, dan Transfer.",
            cellSize = "4×1",
            group = WidgetGroup.CORE,
            iconRes = R.drawable.ic_widget_quick,
            targetRoute = "add"
        ),
        CatalystWidgetSpec(
            id = "wallet",
            providerClass = WalletWidgetProvider::class.java,
            title = "Dompet & Akun",
            description = "Daftar saldo dompet teratas lengkap dengan logo bank/e-wallet resmi & tombol Pindah.",
            cellSize = "4×2",
            group = WidgetGroup.CORE,
            iconRes = R.drawable.ic_widget_wallet,
            targetRoute = "home"
        ),
        CatalystWidgetSpec(
            id = "streak",
            providerClass = StreakWidgetProvider::class.java,
            title = "Api Streak & Hari Hemat",
            description = "Pantau level Api Streak, 7 hari minggu ini, perisai, dan tombol 1-klik check-in Hari Hemat.",
            cellSize = "4×2",
            group = WidgetGroup.CORE,
            iconRes = R.drawable.ic_widget_streak,
            targetRoute = "home"
        ),
        CatalystWidgetSpec(
            id = "stats",
            providerClass = StatsWidgetProvider::class.java,
            title = "Statistik Bulanan",
            description = "Arus kas bersih, rasio tabungan bulan ini, dan 3 kategori pengeluaran terbesar.",
            cellSize = "4×2",
            group = WidgetGroup.CORE,
            iconRes = R.drawable.ic_widget_stats,
            targetRoute = "stats"
        ),
        CatalystWidgetSpec(
            id = "vault",
            providerClass = BankVaultWidgetProvider::class.java,
            title = "Kantong Bank & Deposito",
            description = "Total saldo kantong bank digital (Krom/dll), estimasi bunga tgl 28, dan Deposito aktif.",
            cellSize = "4×2",
            group = WidgetGroup.MONEY,
            iconRes = R.drawable.ic_widget_vault,
            targetRoute = "vault"
        ),
        CatalystWidgetSpec(
            id = "crypto",
            providerClass = CryptoWidgetProvider::class.java,
            title = "Portofolio Crypto",
            description = "Total aset crypto IDR, profit/loss, dan harga 3 koin teratas dengan perubahan 24 jam.",
            cellSize = "4×2",
            group = WidgetGroup.MONEY,
            iconRes = R.drawable.ic_widget_crypto,
            targetRoute = "crypto"
        ),
        CatalystWidgetSpec(
            id = "money",
            providerClass = MoneyTrackerWidgetProvider::class.java,
            title = "Budget & Goal Tabungan",
            description = "Progress bar pemakaian Budget Bulanan dan pencapaian Goal Tabungan aktif.",
            cellSize = "4×2",
            group = WidgetGroup.MONEY,
            iconRes = R.drawable.ic_widget_budget_goal,
            targetRoute = "budget"
        ),
        CatalystWidgetSpec(
            id = "debt",
            providerClass = DebtWidgetProvider::class.java,
            title = "Hutang & Piutang",
            description = "Ringkasan Hutang Saya & Hutang Orang yang belum lunas beserta jatuh tempo terdekat.",
            cellSize = "4×2",
            group = WidgetGroup.MONEY,
            iconRes = R.drawable.ic_widget_debt,
            targetRoute = "debt:HUTANG"
        ),
        CatalystWidgetSpec(
            id = "recurring",
            providerClass = RecurringWidgetProvider::class.java,
            title = "Transaksi Berulang",
            description = "3 jadwal rutin terdekat (gaji, cicilan, langganan) beserta tombol + Jadwal.",
            cellSize = "4×2",
            group = WidgetGroup.MONEY,
            iconRes = R.drawable.ic_widget_recurring,
            targetRoute = "recurring"
        ),
        CatalystWidgetSpec(
            id = "business",
            providerClass = BusinessWidgetProvider::class.java,
            title = "Mode Bisnis & Laba Rugi",
            description = "Laba Bersih, Margin %, Omzet, Biaya/HPP, dan Saldo Kas Usaha bulan berjalan.",
            cellSize = "4×2",
            group = WidgetGroup.SPECIAL,
            iconRes = R.drawable.ic_widget_business,
            targetRoute = "business"
        ),
        CatalystWidgetSpec(
            id = "reception",
            providerClass = ReceptionWidgetProvider::class.java,
            title = "Amplop & Kado Resepsi",
            description = "Total Amplop Masuk, Kado Kondangan Diberikan, dan status balasan (terpisah dari saldo).",
            cellSize = "4×2",
            group = WidgetGroup.SPECIAL,
            iconRes = R.drawable.ic_widget_reception,
            targetRoute = "envelopes"
        ),
        CatalystWidgetSpec(
            id = "autocapture",
            providerClass = AutoCaptureWidgetProvider::class.java,
            title = "Catat Otomatis & Riwayat",
            description = "Status log MacroDroid otomatis dan 3 transaksi terbaru langsung di layar utama.",
            cellSize = "4×2",
            group = WidgetGroup.SPECIAL,
            iconRes = R.drawable.ic_widget_autocapture,
            targetRoute = "auto-capture"
        )
    )
}
