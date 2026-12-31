package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UdharAccountEntity
import com.example.data.UdharEntryType
import com.example.ui.AppTab
import com.example.ui.MoneyManagerViewModel
import com.example.ui.components.AddEditTransactionSheet
import com.example.ui.components.AddEditUdharAccountSheet
import com.example.ui.components.RecordUdharPaymentSheet
import com.example.ui.screens.DailyAccountScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UdharDetailScreen
import com.example.ui.screens.UdharScreen
import com.example.ui.theme.MyMoneyManagerTheme
import com.example.ui.theme.ThemeMode
import com.example.util.DateUtils

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MoneyManagerViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MyMoneyManagerTheme(themeMode = uiState.themeMode) {
                MyMoneyManagerApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavItem(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavItem(AppTab.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavItem(AppTab.DAILY, R.string.nav_daily, Icons.Rounded.Today, Icons.Outlined.Today, "nav_daily"),
    NavItem(AppTab.REPORTS, R.string.nav_reports, Icons.Rounded.Assessment, Icons.Outlined.Assessment, "nav_reports"),
    NavItem(AppTab.UDHAR, R.string.nav_udhar, Icons.Rounded.Handshake, Icons.Outlined.Handshake, "nav_udhar"),
    NavItem(AppTab.HISTORY, R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History, "nav_history")
)

private data class TxSheetRequest(
    val existing: TransactionEntity? = null,
    val initialType: TransactionType = TransactionType.EXPENSE,
    val initialDateMillis: Long = System.currentTimeMillis()
)

private data class PaymentSheetRequest(
    val account: UdharAccountEntity,
    val entryType: UdharEntryType
)

@Composable
private fun MyMoneyManagerApp(viewModel: MoneyManagerViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestoreBackup.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var selectedUdharId by rememberSaveable { mutableStateOf<Long?>(null) }

    var txSheetRequest by remember { mutableStateOf<TxSheetRequest?>(null) }
    var showAddUdharSheet by remember { mutableStateOf(false) }
    var editingUdharAccount by remember { mutableStateOf<UdharAccountEntity?>(null) }
    var paymentSheetRequest by remember { mutableStateOf<PaymentSheetRequest?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // SAF Launchers for zero-permission Backup/Restore & CSV Export
    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.writeBackupToUri(context.contentResolver, it) }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.inspectRestoreUri(context.contentResolver, it) }
    }

    val exportAllCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { viewModel.writeTransactionsCsvToUri(context.contentResolver, it, monthlyOnly = false) }
    }

    val exportMonthlyCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { viewModel.writeTransactionsCsvToUri(context.contentResolver, it, monthlyOnly = true) }
    }

    val exportUdharCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { viewModel.writeUdharCsvToUri(context.contentResolver, it) }
    }

    val selectedUdharAccount = remember(selectedUdharId, uiState.udharAccounts) {
        selectedUdharId?.let { id -> uiState.udharAccounts.firstOrNull { it.id == id } }
    }

    // Navigate back from secondary tabs to Home
    if (!showSettings && selectedUdharAccount == null && activeTab != AppTab.HOME) {
        BackHandler { activeTab = AppTab.HOME }
    }

    val isDark = when (uiState.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val isTopLevel = !showSettings && selectedUdharAccount == null

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (isTopLevel && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = item.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (isTopLevel && activeTab != AppTab.REPORTS) {
                    when (activeTab) {
                        AppTab.UDHAR -> FloatingActionButton(
                            onClick = { showAddUdharSheet = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_udhar")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = stringResource(R.string.cd_add_udhar)
                            )
                        }
                        AppTab.DAILY -> FloatingActionButton(
                            onClick = {
                                txSheetRequest = TxSheetRequest(
                                    initialType = TransactionType.EXPENSE,
                                    initialDateMillis = uiState.dailyDateMillis
                                )
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_daily_tx")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_transaction)
                            )
                        }
                        else -> FloatingActionButton(
                            onClick = {
                                txSheetRequest = TxSheetRequest(
                                    initialType = TransactionType.EXPENSE,
                                    initialDateMillis = System.currentTimeMillis()
                                )
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_transaction")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_transaction)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { item ->
                            val selected = activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = item.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when {
                        showSettings -> {
                            SettingsScreen(
                                themeMode = uiState.themeMode,
                                transactionCount = uiState.transactions.size,
                                udharAccountCount = uiState.udharAccounts.size,
                                udharPaymentCount = uiState.udharPayments.size,
                                isBusy = isBusy,
                                pendingRestore = pendingRestore,
                                onBack = { showSettings = false },
                                onSelectTheme = { viewModel.setThemeMode(it) },
                                onBackupJson = {
                                    backupLauncher.launch("MyMoneyManager_Backup_${DateUtils.formatFileTimestamp()}.json")
                                },
                                onRestoreJson = {
                                    restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onConfirmRestore = { replace -> viewModel.confirmRestore(replace) },
                                onDismissRestore = { viewModel.dismissRestorePreview() },
                                onExportAllCsv = {
                                    exportAllCsvLauncher.launch("MyMoneyManager_All_${DateUtils.formatFileTimestamp()}.csv")
                                },
                                onExportMonthlyCsv = {
                                    val label = "${uiState.reportYear}_${uiState.reportMonthZeroBased + 1}"
                                    exportMonthlyCsvLauncher.launch("MyMoneyManager_Report_${label}.csv")
                                },
                                onExportUdharCsv = {
                                    exportUdharCsvLauncher.launch("MyMoneyManager_Udhar_${DateUtils.formatFileTimestamp()}.csv")
                                },
                                onClearAllData = { viewModel.clearAllData() }
                            )
                        }

                        selectedUdharAccount != null -> {
                            val accountPayments = remember(selectedUdharAccount.id, uiState.udharPayments) {
                                uiState.udharPayments.filter { it.accountId == selectedUdharAccount.id }
                            }
                            UdharDetailScreen(
                                account = selectedUdharAccount,
                                payments = accountPayments,
                                onBack = { selectedUdharId = null },
                                onCollectPayment = {
                                    paymentSheetRequest = PaymentSheetRequest(
                                        selectedUdharAccount,
                                        UdharEntryType.COLLECTED
                                    )
                                },
                                onAddMoreUdhar = {
                                    paymentSheetRequest = PaymentSheetRequest(
                                        selectedUdharAccount,
                                        UdharEntryType.ADDED_CREDIT
                                    )
                                },
                                onEditAccount = { editingUdharAccount = selectedUdharAccount },
                                onDeleteAccount = {
                                    viewModel.deleteUdharAccount(selectedUdharAccount)
                                    selectedUdharId = null
                                },
                                onDeletePayment = { payment -> viewModel.deleteUdharPayment(payment) }
                            )
                        }

                        else -> {
                            AnimatedContent(
                                targetState = activeTab,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "tab_content"
                            ) { tab ->
                                when (tab) {
                                    AppTab.HOME -> DashboardScreen(
                                        summary = uiState.dashboard,
                                        isDarkTheme = isDark,
                                        onToggleTheme = { viewModel.toggleLightDark() },
                                        onOpenSettings = { showSettings = true },
                                        onAddIncome = {
                                            txSheetRequest = TxSheetRequest(
                                                initialType = TransactionType.INCOME,
                                                initialDateMillis = System.currentTimeMillis()
                                            )
                                        },
                                        onAddExpense = {
                                            txSheetRequest = TxSheetRequest(
                                                initialType = TransactionType.EXPENSE,
                                                initialDateMillis = System.currentTimeMillis()
                                            )
                                        },
                                        onOpenDaily = { activeTab = AppTab.DAILY },
                                        onOpenReports = { activeTab = AppTab.REPORTS },
                                        onOpenUdhar = { activeTab = AppTab.UDHAR },
                                        onOpenHistory = { activeTab = AppTab.HISTORY },
                                        onEditTransaction = { tx ->
                                            txSheetRequest = TxSheetRequest(
                                                existing = tx,
                                                initialType = tx.type,
                                                initialDateMillis = tx.dateMillis
                                            )
                                        }
                                    )

                                    AppTab.DAILY -> DailyAccountScreen(
                                        dailySummary = uiState.dailySummary,
                                        onPreviousDay = { viewModel.shiftDailyDate(-1) },
                                        onNextDay = { viewModel.shiftDailyDate(1) },
                                        onSelectDate = { viewModel.selectDailyDate(it) },
                                        onJumpToToday = { viewModel.jumpToToday() },
                                        onAddTransactionForDay = { type, dateMillis ->
                                            txSheetRequest = TxSheetRequest(
                                                initialType = type,
                                                initialDateMillis = dateMillis
                                            )
                                        },
                                        onEditTransaction = { tx ->
                                            txSheetRequest = TxSheetRequest(
                                                existing = tx,
                                                initialType = tx.type,
                                                initialDateMillis = tx.dateMillis
                                            )
                                        }
                                    )

                                    AppTab.REPORTS -> ReportsScreen(
                                        report = uiState.monthlyReport,
                                        onPreviousMonth = { viewModel.shiftReportMonth(-1) },
                                        onNextMonth = { viewModel.shiftReportMonth(1) },
                                        onResetToCurrentMonth = { viewModel.resetReportMonthToCurrent() },
                                        onExportMonthlyCsv = {
                                            val label = "${uiState.reportYear}_${uiState.reportMonthZeroBased + 1}"
                                            exportMonthlyCsvLauncher.launch("MyMoneyManager_Report_${label}.csv")
                                        }
                                    )

                                    AppTab.UDHAR -> UdharScreen(
                                        accounts = uiState.udharAccounts,
                                        onAddAccount = { showAddUdharSheet = true },
                                        onOpenAccount = { acc -> selectedUdharId = acc.id },
                                        onQuickCollect = { acc ->
                                            paymentSheetRequest = PaymentSheetRequest(
                                                acc,
                                                UdharEntryType.COLLECTED
                                            )
                                        },
                                        onExportUdharCsv = {
                                            exportUdharCsvLauncher.launch("MyMoneyManager_Udhar_${DateUtils.formatFileTimestamp()}.csv")
                                        }
                                    )

                                    AppTab.HISTORY -> HistoryScreen(
                                        transactions = uiState.transactions,
                                        onEditTransaction = { tx ->
                                            txSheetRequest = TxSheetRequest(
                                                existing = tx,
                                                initialType = tx.type,
                                                initialDateMillis = tx.dateMillis
                                            )
                                        },
                                        onDeleteTransaction = { tx ->
                                            viewModel.deleteTransaction(tx)
                                        },
                                        onExportCsv = {
                                            exportAllCsvLauncher.launch("MyMoneyManager_All_${DateUtils.formatFileTimestamp()}.csv")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheets
    txSheetRequest?.let { req ->
        AddEditTransactionSheet(
            existing = req.existing,
            initialType = req.initialType,
            initialDateMillis = req.initialDateMillis,
            onSave = { type, amountPaise, category, dateMillis, note ->
                viewModel.saveTransaction(
                    existing = req.existing,
                    type = type,
                    amountPaise = amountPaise,
                    category = category,
                    dateMillis = dateMillis,
                    note = note
                )
                txSheetRequest = null
            },
            onDelete = { tx ->
                viewModel.deleteTransaction(tx)
                txSheetRequest = null
            },
            onDismiss = { txSheetRequest = null }
        )
    }

    if (showAddUdharSheet || editingUdharAccount != null) {
        AddEditUdharAccountSheet(
            existing = editingUdharAccount,
            onSaveNew = { name, phone, amountPaise, note, dueDateMillis ->
                viewModel.addUdharAccount(name, phone, amountPaise, note, dueDateMillis)
                showAddUdharSheet = false
            },
            onSaveEdit = { account, name, phone, note, dueDateMillis ->
                viewModel.updateUdharAccount(account, name, phone, note, dueDateMillis)
                editingUdharAccount = null
            },
            onDismiss = {
                showAddUdharSheet = false
                editingUdharAccount = null
            }
        )
    }

    paymentSheetRequest?.let { req ->
        RecordUdharPaymentSheet(
            account = req.account,
            entryType = req.entryType,
            onSave = { amountPaise, dateMillis, note, alsoRecordAsIncome ->
                viewModel.recordUdharPayment(
                    accountId = req.account.id,
                    amountPaise = amountPaise,
                    dateMillis = dateMillis,
                    note = note,
                    entryType = req.entryType,
                    alsoRecordAsIncome = alsoRecordAsIncome
                )
                paymentSheetRequest = null
            },
            onDismiss = { paymentSheetRequest = null }
        )
    }
}
