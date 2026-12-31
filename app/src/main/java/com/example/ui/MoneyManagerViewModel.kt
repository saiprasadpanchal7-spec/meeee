package com.example.ui

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackupData
import com.example.data.BackupSerializer
import com.example.data.MoneyManagerDatabase
import com.example.data.MoneyRepository
import com.example.data.ThemePreferences
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UdharAccountEntity
import com.example.data.UdharEntryType
import com.example.data.UdharPaymentEntity
import com.example.ui.theme.ThemeMode
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
    HOME,
    DAILY,
    REPORTS,
    UDHAR,
    HISTORY
}

enum class HistoryTypeFilter {
    ALL,
    INCOME,
    EXPENSE
}

enum class HistoryDateFilter {
    ALL,
    TODAY,
    THIS_MONTH,
    CUSTOM
}

enum class UdharFilter {
    ALL,
    PENDING,
    SETTLED
}

enum class ReportChartMode {
    DAILY,
    SIX_MONTH
}

data class DailySummary(
    val selectedDateMillis: Long,
    val openingBalancePaise: Long,
    val incomePaise: Long,
    val expensePaise: Long,
    val closingBalancePaise: Long,
    val transactions: List<TransactionEntity>
)

data class CategoryBreakdown(
    val category: String,
    val amountPaise: Long,
    val count: Int,
    val percentage: Float
)

data class ChartBarPoint(
    val label: String,
    val fullLabel: String,
    val incomePaise: Long,
    val expensePaise: Long
)

data class MonthlyReportState(
    val year: Int,
    val monthZeroBased: Int,
    val totalIncomePaise: Long,
    val totalExpensePaise: Long,
    val netSavingsPaise: Long,
    val savingsRatePercent: Int,
    val expenseByCategory: List<CategoryBreakdown>,
    val incomeByCategory: List<CategoryBreakdown>,
    val dailyTrend: List<ChartBarPoint>,
    val sixMonthTrend: List<ChartBarPoint>,
    val monthTransactions: List<TransactionEntity>
)

data class DashboardSummary(
    val totalIncomeAllTimePaise: Long,
    val totalExpenseAllTimePaise: Long,
    val totalAvailableBalancePaise: Long,
    val todayIncomePaise: Long,
    val todayExpensePaise: Long,
    val monthIncomePaise: Long,
    val monthExpensePaise: Long,
    val totalPendingUdharPaise: Long,
    val recentTransactions: List<TransactionEntity>
)

data class MoneyUiState(
    val transactions: List<TransactionEntity> = emptyList(),
    val udharAccounts: List<UdharAccountEntity> = emptyList(),
    val udharPayments: List<UdharPaymentEntity> = emptyList(),
    val dashboard: DashboardSummary = DashboardSummary(0, 0, 0, 0, 0, 0, 0, 0, emptyList()),
    val dailyDateMillis: Long = DateUtils.startOfDay(System.currentTimeMillis()),
    val dailySummary: DailySummary = DailySummary(
        DateUtils.startOfDay(System.currentTimeMillis()), 0, 0, 0, 0, emptyList()
    ),
    val reportYear: Int = DateUtils.yearMonthOf(System.currentTimeMillis()).first,
    val reportMonthZeroBased: Int = DateUtils.yearMonthOf(System.currentTimeMillis()).second,
    val monthlyReport: MonthlyReportState = MonthlyReportState(
        year = DateUtils.yearMonthOf(System.currentTimeMillis()).first,
        monthZeroBased = DateUtils.yearMonthOf(System.currentTimeMillis()).second,
        totalIncomePaise = 0,
        totalExpensePaise = 0,
        netSavingsPaise = 0,
        savingsRatePercent = 0,
        expenseByCategory = emptyList(),
        incomeByCategory = emptyList(),
        dailyTrend = emptyList(),
        sixMonthTrend = emptyList(),
        monthTransactions = emptyList()
    ),
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val isLoaded: Boolean = false
)

class MoneyManagerViewModel(application: Application) : AndroidViewModel(application) {
    private val database = MoneyManagerDatabase.getInstance(application)
    private val repository = MoneyRepository(database)
    private val themePreferences = ThemePreferences(application)

    private val _selectedDailyDate = MutableStateFlow(DateUtils.startOfDay(System.currentTimeMillis()))
    private val currentYM = DateUtils.yearMonthOf(System.currentTimeMillis())
    private val _selectedReportYearMonth = MutableStateFlow(currentYM)

    private val _pendingRestoreBackup = MutableStateFlow<BackupData?>(null)
    val pendingRestoreBackup: StateFlow<BackupData?> = _pendingRestoreBackup.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val uiState: StateFlow<MoneyUiState> = combine(
        repository.transactions,
        repository.udharAccounts,
        repository.udharPayments,
        _selectedDailyDate,
        _selectedReportYearMonth
    ) { transactions, accounts, payments, dailyDate, reportYM ->
        val dashboard = buildDashboardSummary(transactions, accounts)
        val dailySummary = buildDailySummary(transactions, dailyDate)
        val monthlyReport = buildMonthlyReport(transactions, reportYM.first, reportYM.second)
        MoneyUiState(
            transactions = transactions,
            udharAccounts = accounts,
            udharPayments = payments,
            dashboard = dashboard,
            dailyDateMillis = dailyDate,
            dailySummary = dailySummary,
            reportYear = reportYM.first,
            reportMonthZeroBased = reportYM.second,
            monthlyReport = monthlyReport,
            isLoaded = true
        )
    }.combine(themePreferences.themeMode) { state, theme ->
        state.copy(themeMode = theme)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MoneyUiState()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            themePreferences.setThemeMode(mode)
        }
    }

    fun toggleLightDark() {
        val current = uiState.value.themeMode
        val next = if (current == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(next)
    }

    fun selectDailyDate(dateMillis: Long) {
        _selectedDailyDate.value = DateUtils.startOfDay(dateMillis)
    }

    fun shiftDailyDate(deltaDays: Int) {
        _selectedDailyDate.value = DateUtils.addDays(_selectedDailyDate.value, deltaDays)
    }

    fun jumpToToday() {
        _selectedDailyDate.value = DateUtils.startOfDay(System.currentTimeMillis())
    }

    fun shiftReportMonth(deltaMonths: Int) {
        val (y, m) = _selectedReportYearMonth.value
        _selectedReportYearMonth.value = DateUtils.shiftMonth(y, m, deltaMonths)
    }

    fun resetReportMonthToCurrent() {
        _selectedReportYearMonth.value = DateUtils.yearMonthOf(System.currentTimeMillis())
    }

    fun saveTransaction(
        existing: TransactionEntity?,
        type: TransactionType,
        amountPaise: Long,
        category: String,
        dateMillis: Long,
        note: String
    ) {
        viewModelScope.launch {
            if (existing == null) {
                repository.addTransaction(type, amountPaise, category, dateMillis, note)
                emitMessage(
                    if (type == TransactionType.INCOME) "Income added" else "Expense added"
                )
            } else {
                repository.updateTransaction(
                    existing.copy(
                        type = type,
                        amountPaise = amountPaise,
                        category = category,
                        dateMillis = dateMillis,
                        note = note
                    )
                )
                emitMessage("Entry updated")
            }
        }
    }

    fun deleteTransaction(entity: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(entity)
            emitMessage("Entry deleted")
        }
    }

    fun addUdharAccount(
        personName: String,
        phone: String,
        amountPaise: Long,
        note: String,
        dueDateMillis: Long?
    ) {
        viewModelScope.launch {
            repository.addUdharAccount(personName, phone, amountPaise, note, dueDateMillis)
            emitMessage("Udhar account added")
        }
    }

    fun updateUdharAccount(
        account: UdharAccountEntity,
        personName: String,
        phone: String,
        note: String,
        dueDateMillis: Long?
    ) {
        viewModelScope.launch {
            repository.updateUdharAccountDetails(account, personName, phone, note, dueDateMillis)
            emitMessage("Account updated")
        }
    }

    fun recordUdharPayment(
        accountId: Long,
        amountPaise: Long,
        dateMillis: Long,
        note: String,
        entryType: UdharEntryType,
        alsoRecordAsIncome: Boolean
    ) {
        viewModelScope.launch {
            repository.recordUdharPayment(
                accountId = accountId,
                amountPaise = amountPaise,
                dateMillis = dateMillis,
                note = note,
                entryType = entryType,
                alsoRecordAsIncome = alsoRecordAsIncome
            )
            emitMessage(
                if (entryType == UdharEntryType.COLLECTED) {
                    "Payment collected"
                } else {
                    "Udhar amount added"
                }
            )
        }
    }

    fun deleteUdharPayment(payment: UdharPaymentEntity) {
        viewModelScope.launch {
            repository.deleteUdharPayment(payment)
            emitMessage("Payment entry removed")
        }
    }

    fun deleteUdharAccount(account: UdharAccountEntity) {
        viewModelScope.launch {
            repository.deleteUdharAccount(account)
            emitMessage("Udhar account deleted")
        }
    }

    fun writeBackupToUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val json = withContext(Dispatchers.IO) { repository.exportBackupJson() }
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Unable to open selected file for writing.")
                }
                emitMessage("Backup saved successfully")
            } catch (e: Exception) {
                emitMessage("Backup failed: ${e.message ?: "Unknown error"}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun inspectRestoreUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val raw = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Unable to read backup file.")
                }
                val parsed = BackupSerializer.parseJsonString(raw)
                parsed.onSuccess { data ->
                    _pendingRestoreBackup.value = data
                }.onFailure { err ->
                    emitMessage("Invalid backup: ${err.message ?: "Unrecognized file"}")
                }
            } catch (e: Exception) {
                emitMessage("Restore failed: ${e.message ?: "Unable to read file"}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun dismissRestorePreview() {
        _pendingRestoreBackup.value = null
    }

    fun confirmRestore(replaceExisting: Boolean) {
        val backup = _pendingRestoreBackup.value ?: return
        _pendingRestoreBackup.value = null
        viewModelScope.launch {
            _isBusy.value = true
            try {
                withContext(Dispatchers.IO) {
                    repository.restoreFromBackup(backup, replaceExisting)
                }
                emitMessage(
                    if (replaceExisting) {
                        "Restored ${backup.transactions.size} entries & ${backup.udharAccounts.size} Udhar accounts"
                    } else {
                        "Merged ${backup.transactions.size} entries & ${backup.udharAccounts.size} Udhar accounts"
                    }
                )
            } catch (e: Exception) {
                emitMessage("Restore failed: ${e.message ?: "Database error"}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun writeTransactionsCsvToUri(
        contentResolver: ContentResolver,
        uri: Uri,
        monthlyOnly: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val state = uiState.value
                val (list, title) = if (monthlyOnly) {
                    state.monthlyReport.monthTransactions to
                        "Monthly Report ${DateUtils.formatMonthYear(state.reportYear, state.reportMonthZeroBased)}"
                } else {
                    state.transactions to "All Transactions"
                }
                val csv = withContext(Dispatchers.IO) {
                    repository.exportTransactionsCsv(list, title)
                }
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csv.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Unable to open file for export.")
                }
                emitMessage("CSV report exported")
            } catch (e: Exception) {
                emitMessage("Export failed: ${e.message ?: "Unknown error"}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun writeUdharCsvToUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val csv = withContext(Dispatchers.IO) { repository.exportUdharCsv() }
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csv.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Unable to open file for export.")
                }
                emitMessage("Udhar CSV exported")
            } catch (e: Exception) {
                emitMessage("Export failed: ${e.message ?: "Unknown error"}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            emitMessage("All data cleared")
        }
    }

    private fun emitMessage(message: String) {
        _messages.tryEmit(message)
    }

    private fun buildDashboardSummary(
        transactions: List<TransactionEntity>,
        accounts: List<UdharAccountEntity>
    ): DashboardSummary {
        val now = System.currentTimeMillis()
        val todayStart = DateUtils.startOfDay(now)
        val todayEnd = DateUtils.endOfDay(now)
        val (curYear, curMonth) = DateUtils.yearMonthOf(now)
        val monthStart = DateUtils.startOfMonth(curYear, curMonth)
        val monthEnd = DateUtils.endOfMonth(curYear, curMonth)

        var totalInc = 0L
        var totalExp = 0L
        var todayInc = 0L
        var todayExp = 0L
        var monthInc = 0L
        var monthExp = 0L

        for (tx in transactions) {
            if (tx.type == TransactionType.INCOME) {
                totalInc += tx.amountPaise
                if (tx.dateMillis in todayStart..todayEnd) todayInc += tx.amountPaise
                if (tx.dateMillis in monthStart..monthEnd) monthInc += tx.amountPaise
            } else {
                totalExp += tx.amountPaise
                if (tx.dateMillis in todayStart..todayEnd) todayExp += tx.amountPaise
                if (tx.dateMillis in monthStart..monthEnd) monthExp += tx.amountPaise
            }
        }

        val pendingUdhar = accounts.sumOf { it.remainingPaise }

        return DashboardSummary(
            totalIncomeAllTimePaise = totalInc,
            totalExpenseAllTimePaise = totalExp,
            totalAvailableBalancePaise = totalInc - totalExp,
            todayIncomePaise = todayInc,
            todayExpensePaise = todayExp,
            monthIncomePaise = monthInc,
            monthExpensePaise = monthExp,
            totalPendingUdharPaise = pendingUdhar,
            recentTransactions = transactions.take(8)
        )
    }

    private fun buildDailySummary(
        transactions: List<TransactionEntity>,
        selectedDayMillis: Long
    ): DailySummary {
        val start = DateUtils.startOfDay(selectedDayMillis)
        val end = DateUtils.endOfDay(selectedDayMillis)

        var openingIncome = 0L
        var openingExpense = 0L
        var dayIncome = 0L
        var dayExpense = 0L
        val dayList = mutableListOf<TransactionEntity>()

        for (tx in transactions) {
            when {
                tx.dateMillis < start -> {
                    if (tx.type == TransactionType.INCOME) openingIncome += tx.amountPaise
                    else openingExpense += tx.amountPaise
                }
                tx.dateMillis in start..end -> {
                    dayList.add(tx)
                    if (tx.type == TransactionType.INCOME) dayIncome += tx.amountPaise
                    else dayExpense += tx.amountPaise
                }
            }
        }

        val openingBalance = openingIncome - openingExpense
        val closingBalance = openingBalance + dayIncome - dayExpense

        return DailySummary(
            selectedDateMillis = start,
            openingBalancePaise = openingBalance,
            incomePaise = dayIncome,
            expensePaise = dayExpense,
            closingBalancePaise = closingBalance,
            transactions = dayList
        )
    }

    private fun buildMonthlyReport(
        transactions: List<TransactionEntity>,
        year: Int,
        monthZeroBased: Int
    ): MonthlyReportState {
        val start = DateUtils.startOfMonth(year, monthZeroBased)
        val end = DateUtils.endOfMonth(year, monthZeroBased)
        val monthTxs = transactions.filter { it.dateMillis in start..end }

        var totalInc = 0L
        var totalExp = 0L
        val expMap = mutableMapOf<String, Pair<Long, Int>>()
        val incMap = mutableMapOf<String, Pair<Long, Int>>()

        val daysCount = DateUtils.daysInMonth(year, monthZeroBased)
        val dailyIncome = LongArray(daysCount + 1)
        val dailyExpense = LongArray(daysCount + 1)

        for (tx in monthTxs) {
            val day = DateUtils.dayOfMonth(tx.dateMillis).coerceIn(1, daysCount)
            if (tx.type == TransactionType.INCOME) {
                totalInc += tx.amountPaise
                dailyIncome[day] += tx.amountPaise
                val cur = incMap[tx.category] ?: (0L to 0)
                incMap[tx.category] = (cur.first + tx.amountPaise) to (cur.second + 1)
            } else {
                totalExp += tx.amountPaise
                dailyExpense[day] += tx.amountPaise
                val cur = expMap[tx.category] ?: (0L to 0)
                expMap[tx.category] = (cur.first + tx.amountPaise) to (cur.second + 1)
            }
        }

        val netSavings = totalInc - totalExp
        val savingsRate = if (totalInc > 0L) {
            ((netSavings.toDouble() / totalInc.toDouble()) * 100.0).toInt().coerceIn(-100, 100)
        } else {
            0
        }

        val expenseBreakdown = expMap.entries
            .map { (cat, pair) ->
                val pct = if (totalExp > 0L) (pair.first.toFloat() / totalExp.toFloat()) * 100f else 0f
                CategoryBreakdown(cat, pair.first, pair.second, pct)
            }
            .sortedByDescending { it.amountPaise }

        val incomeBreakdown = incMap.entries
            .map { (cat, pair) ->
                val pct = if (totalInc > 0L) (pair.first.toFloat() / totalInc.toFloat()) * 100f else 0f
                CategoryBreakdown(cat, pair.first, pair.second, pct)
            }
            .sortedByDescending { it.amountPaise }

        val monthShort = DateUtils.formatShortMonth(year, monthZeroBased)
        val dailyTrend = (1..daysCount).map { day ->
            ChartBarPoint(
                label = day.toString(),
                fullLabel = "$day $monthShort $year",
                incomePaise = dailyIncome[day],
                expensePaise = dailyExpense[day]
            )
        }

        val sixMonthTrend = (-5..0).map { offset ->
            val (mYear, mIdx) = DateUtils.shiftMonth(year, monthZeroBased, offset)
            val mStart = DateUtils.startOfMonth(mYear, mIdx)
            val mEnd = DateUtils.endOfMonth(mYear, mIdx)
            var mInc = 0L
            var mExp = 0L
            for (tx in transactions) {
                if (tx.dateMillis in mStart..mEnd) {
                    if (tx.type == TransactionType.INCOME) mInc += tx.amountPaise
                    else mExp += tx.amountPaise
                }
            }
            ChartBarPoint(
                label = DateUtils.formatShortMonth(mYear, mIdx),
                fullLabel = DateUtils.formatMonthYear(mYear, mIdx),
                incomePaise = mInc,
                expensePaise = mExp
            )
        }

        return MonthlyReportState(
            year = year,
            monthZeroBased = monthZeroBased,
            totalIncomePaise = totalInc,
            totalExpensePaise = totalExp,
            netSavingsPaise = netSavings,
            savingsRatePercent = savingsRate,
            expenseByCategory = expenseBreakdown,
            incomeByCategory = incomeBreakdown,
            dailyTrend = dailyTrend,
            sixMonthTrend = sixMonthTrend,
            monthTransactions = monthTxs
        )
    }
}
