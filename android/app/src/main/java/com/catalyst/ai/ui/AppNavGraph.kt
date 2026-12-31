package com.catalyst.ai.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.ui.screen.AddEditScreen
import com.catalyst.ai.ui.screen.HomeScreen
import com.catalyst.ai.ui.screen.ScanScreen
import com.catalyst.ai.ui.screen.StatsScreen
import com.catalyst.ai.ui.theme.Berry500
import com.catalyst.ai.ui.theme.Berry600
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Lavender600
import com.catalyst.ai.ui.theme.Mint700
import com.catalyst.ai.ui.theme.Night950
import com.catalyst.ai.ui.theme.Orchid500
import com.catalyst.ai.ui.theme.brandBrush
import kotlinx.coroutines.launch

object Routes {
    const val Main = "main"
    const val Add = "add?source={source}&prefill={prefill}&editId={editId}&akun={akun}"
    fun add(source: String = "manual", prefill: String = "", editId: String = "", akun: String = "") =
        "add?source=${android.net.Uri.encode(source)}&prefill=${android.net.Uri.encode(prefill)}&editId=${android.net.Uri.encode(editId)}&akun=${android.net.Uri.encode(akun)}"
    const val Scan = "scan"
    const val Voice = "voice"
    const val Transfer = "transfer?fromAkun={fromAkun}"
    fun transfer(fromAkun: String = "") = "transfer?fromAkun=${android.net.Uri.encode(fromAkun)}"
    const val AppsScriptCode = "apps-script-code"
    const val Budget = "budget?openAdd={openAdd}"
    fun budget(openAdd: Boolean = false) = "budget?openAdd=$openAdd"
    const val Goal = "goal?openAdd={openAdd}&tabungId={tabungId}"
    fun goal(openAdd: Boolean = false, tabungId: String = "") = "goal?openAdd=$openAdd&tabungId=$tabungId"
    const val Recurring = "recurring?openAdd={openAdd}"
    fun recurring(openAdd: Boolean = false) = "recurring?openAdd=$openAdd"
    const val Debt = "debt?type={type}&openAdd={openAdd}"
    fun debt(type: String = "HUTANG", openAdd: Boolean = false) = "debt?type=$type&openAdd=$openAdd"
    const val History = "history?akun={akun}"
    fun history(akun: String = "") = "history?akun=${android.net.Uri.encode(akun)}"
    const val AccountOrder = "account-order"
    const val QrShow = "qr-show"
    const val QrScan = "qr-scan"
    const val Settings = "settings" // dipakai untuk initialRoute onboarding
    const val AutoCapture = "auto-capture"
    const val BackendSettings = "backend-settings"
    const val Envelopes = "envelopes"
    const val Crypto = "crypto?mode={mode}"
    fun crypto(mode: String = "crypto") = "crypto?mode=${android.net.Uri.encode(mode)}"
    const val CryptoDetail = "crypto-detail/{coinId}"
    fun cryptoDetail(coinId: String) = "crypto-detail/${android.net.Uri.encode(coinId)}"
    const val BankVault = "bank-vault?bank={bank}"
    fun bankVault(bank: String = "") = "bank-vault?bank=${android.net.Uri.encode(bank)}"
    const val Business = "business?openAdd={openAdd}"
    fun business(openAdd: Boolean = false) = "business?openAdd=$openAdd"
    const val AiFinance = "ai-finance"
    const val CreditCards = "credit-cards"
}

private data class TabItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val MainTabs = listOf(
    TabItem("Home", Icons.Filled.Home, Icons.Outlined.Home),
    TabItem("Statistik", Icons.Filled.PieChart, Icons.Outlined.PieChart),
    TabItem("Money", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    TabItem("Pengaturan", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun AppNavGraph(initialRoute: String = Routes.Main) {
    val nav = rememberNavController()
    val app = LocalContext.current.applicationContext as CatalystApp
    val pendingShared by com.catalyst.ai.data.SharedContentHolder.pending.collectAsState()
    val pendingWidgetTarget by com.catalyst.ai.data.WidgetNavigationHolder.pending.collectAsState()
    var widgetTabEvent by remember { mutableStateOf<Pair<Int, Long>?>(null) }

    // Jika menerima bukti transfer yang dibagikan dari M-Banking, langsung buka mode Scan
    LaunchedEffect(pendingShared) {
        if (pendingShared != null) {
            nav.navigate(Routes.Scan) {
                launchSingleTop = true
            }
        }
    }

    // Jika dibuka dari shortcut / tombol Widget Layar Utama
    LaunchedEffect(pendingWidgetTarget) {
        val target = com.catalyst.ai.data.WidgetNavigationHolder.take() ?: return@LaunchedEffect
        nav.popBackStack(Routes.Main, inclusive = false)
        val now = System.currentTimeMillis()
        when {
            target == "home" -> widgetTabEvent = 0 to now
            target == "stats" -> widgetTabEvent = 1 to now
            target == "money" -> widgetTabEvent = 2 to now
            target == "settings" -> widgetTabEvent = 3 to now
            target == "history" -> nav.navigate(Routes.history()) { launchSingleTop = true }
            target.startsWith("history:") -> nav.navigate(Routes.history(akun = target.removePrefix("history:")))
            target == "voice" -> nav.navigate(Routes.Voice) { launchSingleTop = true }
            target == "scan" -> nav.navigate(Routes.Scan) { launchSingleTop = true }
            target == "add" -> nav.navigate(Routes.add())
            target.startsWith("add:") -> nav.navigate(Routes.add(akun = target.removePrefix("add:")))
            target == "transfer" -> nav.navigate(Routes.transfer())
            target.startsWith("transfer:") -> nav.navigate(Routes.transfer(fromAkun = target.removePrefix("transfer:")))
            target == "budget" -> nav.navigate(Routes.budget())
            target == "budget_add" -> nav.navigate(Routes.budget(openAdd = true))
            target == "goal" -> nav.navigate(Routes.goal())
            target == "goal_add" -> nav.navigate(Routes.goal(openAdd = true))
            target == "recurring" -> nav.navigate(Routes.recurring())
            target == "recurring_add" -> nav.navigate(Routes.recurring(openAdd = true))
            target == "debt:HUTANG" -> nav.navigate(Routes.debt(type = "HUTANG"))
            target == "debt:PIUTANG" -> nav.navigate(Routes.debt(type = "PIUTANG"))
            target == "debt_add" -> nav.navigate(Routes.debt(type = "HUTANG", openAdd = true))
            target == "vault" -> nav.navigate(Routes.bankVault())
            target.startsWith("vault:") -> nav.navigate(Routes.bankVault(bank = target.removePrefix("vault:")))
            target == "crypto" -> nav.navigate(Routes.crypto("crypto")) { launchSingleTop = true }
            target == "non_crypto" -> nav.navigate(Routes.crypto("non_crypto")) { launchSingleTop = true }
            target.startsWith("crypto:") -> nav.navigate(Routes.cryptoDetail(target.removePrefix("crypto:")))
            target == "envelopes" -> nav.navigate(Routes.Envelopes) { launchSingleTop = true }
            target == "business" -> nav.navigate(Routes.business(openAdd = false)) { launchSingleTop = true }
            target == "business_add" -> nav.navigate(Routes.business(openAdd = true))
            target == "auto-capture" -> nav.navigate(Routes.AutoCapture) { launchSingleTop = true }
        }
    }

    // initialRoute "settings" → buka Main langsung di tab Pengaturan (index 3)
    val startTab = if (initialRoute == Routes.Settings) 3 else 0

    NavHost(
        navController = nav,
        startDestination = Routes.Main
    ) {
        composable(Routes.Main) {
            MainTabsScreen(
                app = app,
                startTab = startTab,
                widgetTabEvent = widgetTabEvent,
                onAdd = { nav.navigate(Routes.add()) },
                onScan = { nav.navigate(Routes.Scan) },
                onVoice = { nav.navigate(Routes.Voice) },
                onTransferFromAccount = { akun -> nav.navigate(Routes.transfer(fromAkun = akun)) },
                onAddForAccount = { akun -> nav.navigate(Routes.add(akun = akun)) },
                onEditTransaction = { id -> nav.navigate(Routes.add(editId = id)) },
                onOpenCode = { nav.navigate(Routes.AppsScriptCode) },
                onOpenBudget = { nav.navigate(Routes.budget()) },
                onOpenGoal = { nav.navigate(Routes.goal()) },
                onOpenRecurring = { nav.navigate(Routes.recurring()) },
                onOpenDebt = { type -> nav.navigate(Routes.debt(type = type)) },
                onAddBudget = { nav.navigate(Routes.budget(openAdd = true)) },
                onAddGoal = { nav.navigate(Routes.goal(openAdd = true)) },
                onAddRecurring = { nav.navigate(Routes.recurring(openAdd = true)) },
                onAddDebt = { type -> nav.navigate(Routes.debt(type = type, openAdd = true)) },
                onTabungGoal = { id -> nav.navigate(Routes.goal(tabungId = id)) },
                onSeeAllHistory = { akun -> nav.navigate(Routes.history(akun = akun.orEmpty())) },
                onEditAccounts = { nav.navigate(Routes.AccountOrder) },
                onShowQr = { nav.navigate(Routes.QrShow) },
                onOpenAutoCapture = { nav.navigate(Routes.AutoCapture) },
                onOpenBackendSettings = { nav.navigate(Routes.BackendSettings) },
                onOpenEnvelopes = { nav.navigate(Routes.Envelopes) },
                onOpenCrypto = { mode -> nav.navigate(Routes.crypto(mode)) },
                onOpenBankVault = { bank -> nav.navigate(Routes.bankVault(bank)) },
                onOpenAiFinance = { nav.navigate(Routes.AiFinance) },
                onOpenCreditCards = { nav.navigate(Routes.CreditCards) }
            )
        }
        composable(Routes.AiFinance) {
            val vm: AiFinanceViewModel = viewModel(factory = AiFinanceViewModel.factory(app.container))
            com.catalyst.ai.ui.screen.AiFinanceScreen(
                vm = vm,
                onBack = { nav.popBackStack() }
            )
        }
        composable(Routes.CreditCards) {
            val vm: CreditCardViewModel = viewModel(factory = CreditCardViewModel.factory(app.container))
            com.catalyst.ai.ui.screen.CreditCardScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onAddTransactionForCard = { akun -> nav.navigate(Routes.add(akun = akun)) },
                onOpenHistoryForCard = { akun -> nav.navigate(Routes.history(akun = akun)) }
            )
        }
        composable(Routes.BackendSettings) {
            val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(app.container))
            com.catalyst.ai.ui.screen.BackendSettingsScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onOpenCode = { nav.navigate(Routes.AppsScriptCode) },
                onShowQr = { nav.navigate(Routes.QrShow) }
            )
        }
        composable(Routes.AccountOrder) {
            val vm: AccountOrderViewModel = viewModel(factory = AccountOrderViewModel.factory(app.container))
            com.catalyst.ai.ui.screen.AccountOrderScreen(
                vm = vm,
                onBack = { nav.popBackStack() }
            )
        }
        composable(
            Routes.History,
            arguments = listOf(navArgument("akun") { defaultValue = "" })
        ) { entry ->
            val initialAkun = entry.arguments?.getString("akun")?.trim().orEmpty().takeIf { it.isNotBlank() }
            val vm: HistoryViewModel = viewModel(factory = HistoryViewModel.factory(app.container))
            com.catalyst.ai.ui.screen.HistoryScreen(
                vm = vm,
                initialAkun = initialAkun,
                onBack = { nav.popBackStack() },
                onEditTransaction = { id -> nav.navigate(Routes.add(editId = id)) }
            )
        }
        composable(Routes.Envelopes) {
            val vm: EnvelopeViewModel = viewModel(factory = EnvelopeViewModel.factory(app.container))
            com.catalyst.ai.ui.screen.ReceptionScreen(
                vm = vm,
                isReceptionMode = false,
                onOpenSettings = { nav.navigate(Routes.AppsScriptCode) },
                onBack = { nav.popBackStack() }
            )
        }
        composable(
            Routes.Crypto,
            arguments = listOf(navArgument("mode") { defaultValue = "crypto" })
        ) { entry ->
            val initialMode = com.catalyst.ai.network.InvestmentMarketMode.fromId(entry.arguments?.getString("mode"))
            val vm: CryptoViewModel = viewModel(factory = CryptoViewModel.factory(app.container, app))
            com.catalyst.ai.ui.screen.CryptoScreen(
                vm = vm,
                initialMode = initialMode,
                onBack = { nav.popBackStack() },
                onOpenDetail = { coinId -> nav.navigate(Routes.cryptoDetail(coinId)) }
            )
        }
        composable(Routes.CryptoDetail) { entry ->
            val coinId = entry.arguments?.getString("coinId").orEmpty()
            val vm: CryptoViewModel = viewModel(factory = CryptoViewModel.factory(app.container, app))
            com.catalyst.ai.ui.screen.CryptoDetailScreen(
                coinId = coinId,
                vm = vm,
                onBack = { nav.popBackStack() }
            )
        }
        composable(
            Routes.BankVault,
            arguments = listOf(navArgument("bank") { defaultValue = "" })
        ) { entry ->
            val bank = entry.arguments?.getString("bank").orEmpty()
            val vm: BankVaultViewModel = viewModel(factory = BankVaultViewModel.factory(app.container, bank))
            com.catalyst.ai.ui.screen.BankVaultScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onOpenHistory = { akun -> nav.navigate(Routes.history(akun = akun)) }
            )
        }
        composable(Routes.QrShow) {
            com.catalyst.ai.ui.screen.QrShowScreen(
                configJson = app.container.configShareManager.buildConfigJson(),
                onBack = { nav.popBackStack() }
            )
        }
        composable(Routes.QrScan) {
            com.catalyst.ai.ui.screen.QrScanScreen(
                onBack = { nav.popBackStack() },
                onResult = { value ->
                    val res = app.container.configShareManager.importFromJson(value)
                    if (res.isSuccess) {
                        // Jalankan di appScope (AppContainer) agar tidak ter-cancel saat popBackStack().
                        app.container.launchReloadAllFromCloud(clearLocalFirst = true, pushPendingFirst = false)
                        nav.popBackStack()
                    }
                }
            )
        }
        composable(Routes.AppsScriptCode) {
            com.catalyst.ai.ui.screen.AppsScriptCodeScreen(onBack = { nav.popBackStack() })
        }
        composable(
            Routes.Budget,
            arguments = listOf(navArgument("openAdd") { defaultValue = "false" })
        ) { entry ->
            val openAdd = entry.arguments?.getString("openAdd") == "true"
            val vm: BudgetViewModel = viewModel(factory = BudgetViewModel.factory(app.container))
            com.catalyst.ai.ui.screen.BudgetScreen(vm = vm, onBack = { nav.popBackStack() }, openAdd = openAdd)
        }
        composable(
            Routes.Goal,
            arguments = listOf(
                navArgument("openAdd") { defaultValue = "false" },
                navArgument("tabungId") { defaultValue = "" }
            )
        ) { entry ->
            val openAdd = entry.arguments?.getString("openAdd") == "true"
            val tabungId = entry.arguments?.getString("tabungId").orEmpty().ifBlank { null }
            val vm: GoalViewModel = viewModel(factory = GoalViewModel.factory(app.container))
            com.catalyst.ai.ui.screen.GoalScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                openAdd = openAdd,
                tabungGoalId = tabungId
            )
        }
        composable(
            Routes.Recurring,
            arguments = listOf(navArgument("openAdd") { defaultValue = "false" })
        ) { entry ->
            val openAdd = entry.arguments?.getString("openAdd") == "true"
            val vm: RecurringViewModel = viewModel(factory = RecurringViewModel.factory(app.container))
            com.catalyst.ai.ui.screen.RecurringScreen(vm = vm, onBack = { nav.popBackStack() }, openAdd = openAdd)
        }
        composable(
            Routes.Debt,
            arguments = listOf(
                navArgument("type") { defaultValue = "HUTANG" },
                navArgument("openAdd") { defaultValue = "false" }
            )
        ) { entry ->
            val type = entry.arguments?.getString("type") ?: "HUTANG"
            val openAdd = entry.arguments?.getString("openAdd") == "true"
            val vm: DebtViewModel = viewModel(factory = DebtViewModel.factory(app.container))
            com.catalyst.ai.ui.screen.DebtScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                initialType = type,
                openAdd = openAdd
            )
        }
        composable(Routes.Scan) {
            val vm: ScanViewModel = viewModel(factory = ScanViewModel.factory(app.container))
            ScanScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onParsed = { json ->
                    nav.navigate(Routes.add(source = "scan", prefill = json)) {
                        popUpTo(Routes.Main)
                    }
                }
            )
        }
        composable(Routes.Voice) {
            val vm: VoiceViewModel = viewModel(factory = VoiceViewModel.factory(app.container))
            com.catalyst.ai.ui.screen.VoiceScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onEditFull = { json ->
                    nav.navigate(Routes.add(source = "voice", prefill = json)) {
                        popUpTo(Routes.Main)
                    }
                }
            )
        }
        composable(
            Routes.Add,
            arguments = listOf(
                navArgument("source") { defaultValue = "manual" },
                navArgument("prefill") { defaultValue = "" },
                navArgument("editId") { defaultValue = "" },
                navArgument("akun") { defaultValue = "" }
            )
        ) { entry ->
            val source = entry.arguments?.getString("source") ?: "manual"
            val prefill = entry.arguments?.getString("prefill").orEmpty()
            val editId = entry.arguments?.getString("editId").orEmpty().ifBlank { null }
            val akun = entry.arguments?.getString("akun").orEmpty().ifBlank { null }
            val vm: AddEditViewModel = viewModel(
                factory = AddEditViewModel.factory(app.container, source, prefill, editId, akun)
            )
            AddEditScreen(vm = vm, onDone = { nav.popBackStack() })
        }
        composable(
            Routes.Transfer,
            arguments = listOf(navArgument("fromAkun") { defaultValue = "" })
        ) { entry ->
            val fromAkun = entry.arguments?.getString("fromAkun").orEmpty().ifBlank { null }
            val vm: TransferViewModel = viewModel(factory = TransferViewModel.factory(app.container, fromAkun))
            com.catalyst.ai.ui.screen.TransferScreen(vm = vm, onDone = { nav.popBackStack() })
        }
        composable(Routes.AutoCapture) {
            val vm: AutoCaptureViewModel = viewModel(
                factory = AutoCaptureViewModel.factory(app.container, app)
            )
            com.catalyst.ai.ui.screen.AutoCaptureScreen(
                vm = vm,
                onBack = { nav.popBackStack() }
            )
        }
        composable(
            Routes.Business,
            arguments = listOf(navArgument("openAdd") { defaultValue = "false" })
        ) { entry ->
            val openAdd = entry.arguments?.getString("openAdd") == "true"
            val bizVm: BusinessViewModel = viewModel(factory = BusinessViewModel.factory(app.container))
            val settingsVm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(app.container))
            com.catalyst.ai.ui.screen.BusinessScreen(
                vm = bizVm,
                settingsVm = settingsVm,
                openAddTrigger = if (openAdd) 1 else 0,
                onOpenCode = { nav.navigate(Routes.AppsScriptCode) },
                onOpenSettings = {
                    nav.popBackStack(Routes.Main, inclusive = false)
                    widgetTabEvent = 3 to System.currentTimeMillis()
                },
                onBack = { nav.popBackStack() }
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun MainTabsScreen(
    app: CatalystApp,
    startTab: Int,
    widgetTabEvent: Pair<Int, Long>? = null,
    onAdd: () -> Unit,
    onScan: () -> Unit,
    onVoice: () -> Unit,
    onTransferFromAccount: (String) -> Unit,
    onAddForAccount: (String) -> Unit,
    onEditTransaction: (String) -> Unit,
    onOpenCode: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenGoal: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenDebt: (String) -> Unit,
    onAddBudget: () -> Unit,
    onAddGoal: () -> Unit,
    onAddRecurring: () -> Unit,
    onAddDebt: (String) -> Unit,
    onTabungGoal: (String) -> Unit,
    onSeeAllHistory: (String?) -> Unit,
    onEditAccounts: () -> Unit,
    onShowQr: () -> Unit,
    onOpenAutoCapture: () -> Unit,
    onOpenBackendSettings: () -> Unit,
    onOpenEnvelopes: () -> Unit,
    onOpenCrypto: (String) -> Unit,
    onOpenBankVault: (String) -> Unit,
    onOpenAiFinance: () -> Unit,
    onOpenCreditCards: () -> Unit
) {
    val appSettings by app.container.settingsRepository.settings.collectAsState()
    val isBusinessMode = appSettings.businessModeEnabled
    val scope = rememberCoroutineScope()
    var stayOnSettingsAfterModeToggle by remember { mutableStateOf(false) }

    // Android 13+: minta izin notifikasi sekali agar notifikasi "pencatatan berhasil" bisa tampil
    com.catalyst.ai.notification.AskNotificationPermissionOnce(app.container.settingsRepository)

    if (isBusinessMode) {
        val bizInitial = if (stayOnSettingsAfterModeToggle || startTab == 3) 1 else 0
        val bizPagerState = rememberPagerState(
            initialPage = bizInitial,
            pageCount = { 2 }
        )
        var openBusinessAddTrigger by remember { mutableStateOf(0) }

        LaunchedEffect(isBusinessMode) {
            if (stayOnSettingsAfterModeToggle) {
                stayOnSettingsAfterModeToggle = false
                bizPagerState.scrollToPage(1)
            }
        }

        Box(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = bizPagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1
            ) { page ->
                when (page) {
                    0 -> {
                        val bizVm: BusinessViewModel = viewModel(factory = BusinessViewModel.factory(app.container))
                        val settingsVm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(app.container))
                        com.catalyst.ai.ui.screen.BusinessScreen(
                            vm = bizVm,
                            settingsVm = settingsVm,
                            openAddTrigger = openBusinessAddTrigger,
                            onOpenCode = onOpenCode,
                            onOpenSettings = { scope.launch { bizPagerState.animateScrollToPage(1) } }
                        )
                    }
                    else -> {
                        val settingsVm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(app.container))
                        com.catalyst.ai.ui.screen.SettingsScreen(
                            vm = settingsVm,
                            onOpenCode = onOpenCode,
                            onShowQr = onShowQr,
                            onOpenAutoCapture = onOpenAutoCapture,
                            onOpenBackendSettings = onOpenBackendSettings,
                            onOpenBusiness = { scope.launch { bizPagerState.animateScrollToPage(0) } },
                            onBeforeModeToggle = { stayOnSettingsAfterModeToggle = true }
                        )
                    }
                }
            }

            BusinessFloatingBottomBar(
                currentPage = bizPagerState.currentPage,
                onSelect = { idx -> scope.launch { bizPagerState.animateScrollToPage(idx) } },
                onAdd = {
                    scope.launch {
                        if (bizPagerState.currentPage != 0) {
                            bizPagerState.animateScrollToPage(0)
                        }
                        openBusinessAddTrigger++
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = if (stayOnSettingsAfterModeToggle) 3 else startTab,
        pageCount = { MainTabs.size }
    )
    LaunchedEffect(widgetTabEvent) {
        val targetTab = widgetTabEvent?.first ?: return@LaunchedEffect
        val safeTab = targetTab.coerceIn(0, MainTabs.lastIndex)
        if (pagerState.currentPage != safeTab) {
            pagerState.scrollToPage(safeTab)
        }
    }
    LaunchedEffect(isBusinessMode) {
        if (stayOnSettingsAfterModeToggle) {
            stayOnSettingsAfterModeToggle = false
            pagerState.scrollToPage(3)
        }
    }
    var showAddMenu by remember { mutableStateOf(false) }

    val menuProgress by animateFloatAsState(
        targetValue = if (showAddMenu) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "radialMenuProgress"
    )

    BackHandler(enabled = showAddMenu) {
        showAddMenu = false
    }

    Box(Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1
        ) { page ->
            when (page) {
                0 -> {
                    val vm: HomeViewModel = viewModel(factory = HomeViewModel.factory(app.container))
                    val cryptoVm: CryptoViewModel = viewModel(factory = CryptoViewModel.factory(app.container, app))
                    val cryptoUi by cryptoVm.uiState.collectAsState()
                    HomeScreen(
                        vm = vm,
                        onEditTransaction = onEditTransaction,
                        onSeeAllHistory = onSeeAllHistory,
                        onEditAccounts = onEditAccounts,
                        onTransferFromAccount = onTransferFromAccount,
                        onAddForAccount = onAddForAccount,
                        cryptoUi = cryptoUi,
                        onOpenCrypto = onOpenCrypto,
                        onToggleTickerMode = { cryptoVm.toggleHomeTickerMode() },
                        onRefreshCrypto = { cryptoVm.refreshPrices(force = false) },
                        onOpenBankVault = onOpenBankVault
                    )
                }
                1 -> {
                    val vm: StatsViewModel = viewModel(factory = StatsViewModel.factory(app.container))
                    StatsScreen(
                        vm = vm,
                        onTabungGoal = onTabungGoal,
                        onOpenAiFinance = onOpenAiFinance
                    )
                }
                2 -> {
                    com.catalyst.ai.ui.screen.MoneyHubScreen(
                        app = app,
                        onOpenBudget = onOpenBudget,
                        onOpenGoal = onOpenGoal,
                        onOpenRecurring = onOpenRecurring,
                        onOpenDebt = onOpenDebt,
                        onAddBudget = onAddBudget,
                        onAddGoal = onAddGoal,
                        onAddRecurring = onAddRecurring,
                        onAddDebt = onAddDebt,
                        onTabungGoal = onTabungGoal,
                        onOpenEnvelopes = onOpenEnvelopes,
                        onOpenCrypto = onOpenCrypto,
                        onOpenBankVault = onOpenBankVault,
                        onOpenCreditCards = onOpenCreditCards,
                        onOpenAiFinance = onOpenAiFinance
                    )
                }
                3 -> {
                    val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(app.container))
                    com.catalyst.ai.ui.screen.SettingsScreen(
                        vm = vm,
                        onOpenCode = onOpenCode,
                        onShowQr = onShowQr,
                        onOpenAutoCapture = onOpenAutoCapture,
                        onOpenBackendSettings = onOpenBackendSettings,
                        onOpenEnvelopes = onOpenEnvelopes,
                        onBeforeModeToggle = { stayOnSettingsAfterModeToggle = true }
                    )
                }
            }
        }

        if (showAddMenu || menuProgress > 0.01f) {
            RadialAddMenuOverlay(
                progress = menuProgress,
                expanded = showAddMenu,
                onDismiss = { showAddMenu = false },
                onScan = { showAddMenu = false; onScan() },
                onManual = { showAddMenu = false; onAdd() },
                onVoice = { showAddMenu = false; onVoice() }
            )
        }

        FloatingBottomBar(
            currentPage = pagerState.currentPage,
            menuProgress = menuProgress,
            onSelect = { idx ->
                showAddMenu = false
                scope.launch { pagerState.animateScrollToPage(idx) }
            },
            onAdd = { showAddMenu = !showAddMenu },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        val homeAiVm: AiFinanceViewModel = viewModel(factory = AiFinanceViewModel.factory(app.container))
        com.catalyst.ai.ui.screen.FloatingAiChatOverlay(
            vm = homeAiVm,
            visible = pagerState.currentPage == 0 && !showAddMenu,
            onExpandFullScreen = onOpenAiFinance
        )
    }
}

@Composable
private fun LiquidGlassDockContainer(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 8.dp,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val dockShape = RoundedCornerShape(32.dp)
    val primaryTint = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val glassFill = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                surfaceColor.copy(alpha = 0.86f),
                surfaceColor.copy(alpha = 0.72f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.86f),
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.70f)
            )
        )
    }
    val specularRim = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.08f),
                primaryTint.copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                Color.White.copy(alpha = 0.60f),
                primaryTint.copy(alpha = 0.18f)
            )
        )
    }
    val topSheen = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.12f else 0.42f),
            Color.Transparent
        )
    )
    val shadowColor = if (isDark) Color(0x99000000) else Color(0x38401438)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .shadow(
                elevation = 14.dp,
                shape = dockShape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(dockShape)
            .background(glassFill)
            .border(
                width = 1.25.dp,
                brush = specularRim,
                shape = dockShape
            )
    ) {
        // Kilau specular kaca lembut di tepi atas kapsul (gaya iPhone Liquid Glass)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .background(topSheen)
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
private fun GlassCenterFab(
    rotationZ: Float,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassRing = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.16f))
        } else {
            listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.58f))
        }
    )
    Box(
        modifier = modifier
            .offset(y = (-16).dp)
            .size(58.dp)
            .shadow(
                elevation = 12.dp,
                shape = CircleShape,
                ambientColor = MaterialTheme.colorScheme.primary,
                spotColor = MaterialTheme.colorScheme.primary
            )
            .clip(CircleShape)
            .background(brandBrush())
            .border(
                width = 2.5.dp,
                brush = glassRing,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.Add,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier
                .size(27.dp)
                .graphicsLayer { this.rotationZ = rotationZ }
        )
    }
}

@Composable
private fun BusinessFloatingBottomBar(
    currentPage: Int,
    onSelect: (Int) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navBars = WindowInsets.navigationBars.asPaddingValues()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 16.dp,
                bottom = navBars.calculateBottomPadding() + 10.dp
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        LiquidGlassDockContainer(horizontalPadding = 16.dp) {
            BarTab(
                TabItem("Bisnis", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
                currentPage == 0,
                Modifier.weight(1f)
            ) { onSelect(0) }
            Spacer(Modifier.width(72.dp))
            BarTab(
                TabItem("Pengaturan", Icons.Filled.Settings, Icons.Outlined.Settings),
                currentPage == 1,
                Modifier.weight(1f)
            ) { onSelect(1) }
        }

        GlassCenterFab(
            rotationZ = 0f,
            contentDescription = "Buka Bisnis",
            onClick = onAdd,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

/**
 * SnackbarHost yang terangkat di atas FloatingBottomBar (78dp bar + 18dp tombol "+"),
 * agar notifikasi error/sukses tidak tertutup oleh menu bar bawah.
 */
@Composable
internal fun CatalystSnackbarHost(
    hostState: SnackbarHostState,
    aboveFloatingBar: Boolean = true
) {
    SnackbarHost(
        hostState = hostState,
        modifier = if (aboveFloatingBar) Modifier.padding(bottom = 100.dp) else Modifier
    )
}

/**
 * Bottom bar mengambang gaya iPhone Liquid Glass (Opsi 1):
 * kapsul kaca translusen berkilau dengan tombol "+" menonjol di tengah.
 * Menu aktif hanya mengubah warna & gaya ikon (filled) + label — tanpa kotak/pil latar.
 */
@Composable
private fun FloatingBottomBar(
    currentPage: Int,
    menuProgress: Float,
    onSelect: (Int) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navBars = WindowInsets.navigationBars.asPaddingValues()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 16.dp,
                bottom = navBars.calculateBottomPadding() + 10.dp
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        LiquidGlassDockContainer(horizontalPadding = 8.dp) {
            BarTab(MainTabs[0], currentPage == 0, Modifier.weight(1f)) { onSelect(0) }
            BarTab(MainTabs[1], currentPage == 1, Modifier.weight(1f)) { onSelect(1) }
            Spacer(Modifier.width(64.dp))
            BarTab(MainTabs[2], currentPage == 2, Modifier.weight(1f)) { onSelect(2) }
            BarTab(MainTabs[3], currentPage == 3, Modifier.weight(1f)) { onSelect(3) }
        }

        GlassCenterFab(
            rotationZ = 45f * menuProgress,
            contentDescription = if (menuProgress > 0.5f) "Tutup" else "Tambah",
            onClick = onAdd,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun BarTab(
    tab: TabItem,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val unselectedColor = if (isDark) Color(0x99EBD8F2) else Color(0xFF705C72)
    val targetColor = if (selected) MaterialTheme.colorScheme.primary else unselectedColor
    val color by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 160),
        label = "tabColor"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "tabIconScale"
    )
    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.label,
            tint = color,
            modifier = Modifier
                .size(23.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(Modifier.height(3.dp))
        Text(
            tab.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = color,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

/**
 * Menu bulatan melayang kompak (Scan, Manual, Suara AI) yang muncul
 * membentuk lengkungan simetris di atas tombol + saat ditekan.
 */
@Composable
private fun RadialAddMenuOverlay(
    progress: Float,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onScan: () -> Unit,
    onManual: () -> Unit,
    onVoice: () -> Unit
) {
    val navBars = WindowInsets.navigationBars.asPaddingValues()
    val alpha = progress.coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        // Latar redup di belakang menu; tap area kosong untuk menutup
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Night950.copy(alpha = 0.42f * alpha))
                .clickable(
                    enabled = expanded,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        // Anchor tepat di bagian bawah sejajar FloatingBottomBar
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = navBars.calculateBottomPadding() + 10.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // 1. Kiri: Scan
            RadialCircleAction(
                icon = Icons.Default.CameraAlt,
                label = "Scan",
                brush = Brush.linearGradient(listOf(Berry500, Berry600)),
                glowColor = Berry500,
                targetX = (-80).dp,
                targetY = (-88).dp,
                progress = progress,
                enabled = expanded,
                onClick = onScan
            )

            // 2. Tengah Atas: Manual
            RadialCircleAction(
                icon = Icons.Default.Edit,
                label = "Manual",
                brush = Brush.linearGradient(listOf(Orchid500, Lavender600)),
                glowColor = Orchid500,
                targetX = 0.dp,
                targetY = (-128).dp,
                progress = progress,
                enabled = expanded,
                onClick = onManual
            )

            // 3. Kanan: Suara AI (Catat via Voice terintegrasi AI)
            RadialCircleAction(
                icon = Icons.Default.Mic,
                label = "Suara AI",
                brush = Brush.linearGradient(listOf(Emerald500, Mint700)),
                glowColor = Mint700,
                targetX = 80.dp,
                targetY = (-88).dp,
                progress = progress,
                enabled = expanded,
                onClick = onVoice
            )
        }
    }
}

@Composable
private fun RadialCircleAction(
    icon: ImageVector,
    label: String,
    brush: Brush,
    glowColor: Color,
    targetX: Dp,
    targetY: Dp,
    progress: Float,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val startY = (-34).dp
    val currentX = targetX * progress
    val currentY = startY + (targetY - startY) * progress
    val scale = (0.35f + 0.65f * progress).coerceAtLeast(0.01f)
    val alpha = progress.coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .offset(x = currentX, y = currentY)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    ambientColor = glowColor,
                    spotColor = glowColor
                )
                .clip(CircleShape)
                .background(brush)
                .border(
                    width = 1.5.dp,
                    color = Color.White.copy(alpha = 0.85f),
                    shape = CircleShape
                )
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.86f))
                .border(
                    width = 0.9.dp,
                    color = Color.White.copy(alpha = 0.48f),
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 11.sp,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
