package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.HistoryDateFilter
import com.example.ui.HistoryTypeFilter
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.MoneyTheme
import com.example.ui.theme.SpaceGrotesk
import com.example.util.AppCategories
import com.example.util.DateUtils
import com.example.util.IndianCurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    transactions: List<TransactionEntity>,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf(HistoryTypeFilter.ALL) }
    var dateFilter by remember { mutableStateOf(HistoryDateFilter.ALL) }
    var customStartMillis by remember { mutableStateOf<Long?>(null) }
    var customEndMillis by remember { mutableStateOf<Long?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val availableCategories = remember(transactions, typeFilter) {
        val fromData = transactions
            .filter {
                when (typeFilter) {
                    HistoryTypeFilter.ALL -> true
                    HistoryTypeFilter.INCOME -> it.type == TransactionType.INCOME
                    HistoryTypeFilter.EXPENSE -> it.type == TransactionType.EXPENSE
                }
            }
            .map { it.category }
        val defaults = when (typeFilter) {
            HistoryTypeFilter.ALL -> AppCategories.allNames()
            HistoryTypeFilter.INCOME -> AppCategories.incomeSources.map { it.name }
            HistoryTypeFilter.EXPENSE -> AppCategories.expenseCategories.map { it.name }
        }
        (fromData + defaults).distinct().sorted()
    }

    val filtered = remember(
        transactions,
        searchQuery,
        typeFilter,
        dateFilter,
        customStartMillis,
        customEndMillis,
        selectedCategory
    ) {
        val now = System.currentTimeMillis()
        val todayStart = DateUtils.startOfDay(now)
        val todayEnd = DateUtils.endOfDay(now)
        val (y, m) = DateUtils.yearMonthOf(now)
        val monthStart = DateUtils.startOfMonth(y, m)
        val monthEnd = DateUtils.endOfMonth(y, m)
        val q = searchQuery.trim().lowercase()

        transactions.filter { tx ->
            val typeOk = when (typeFilter) {
                HistoryTypeFilter.ALL -> true
                HistoryTypeFilter.INCOME -> tx.type == TransactionType.INCOME
                HistoryTypeFilter.EXPENSE -> tx.type == TransactionType.EXPENSE
            }
            val dateOk = when (dateFilter) {
                HistoryDateFilter.ALL -> true
                HistoryDateFilter.TODAY -> tx.dateMillis in todayStart..todayEnd
                HistoryDateFilter.THIS_MONTH -> tx.dateMillis in monthStart..monthEnd
                HistoryDateFilter.CUSTOM -> {
                    val s = customStartMillis?.let { DateUtils.startOfDay(it) } ?: Long.MIN_VALUE
                    val e = customEndMillis?.let { DateUtils.endOfDay(it) } ?: Long.MAX_VALUE
                    tx.dateMillis in s..e
                }
            }
            val catOk = selectedCategory == null || tx.category.equals(selectedCategory, ignoreCase = true)
            val searchOk = q.isEmpty() ||
                tx.category.lowercase().contains(q) ||
                tx.note.lowercase().contains(q) ||
                IndianCurrencyFormatter.paiseToPlainRupees(tx.amountPaise).contains(q) ||
                IndianCurrencyFormatter.formatPaise(tx.amountPaise).lowercase().contains(q)
            typeOk && dateOk && catOk && searchOk
        }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { DateUtils.startOfDay(it.dateMillis) }
            .toSortedMap(compareByDescending { it })
    }

    val filteredIncome = remember(filtered) {
        filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaise }
    }
    val filteredExpense = remember(filtered) {
        filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }
    }
    val moneyColors = MoneyTheme.colors

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Transaction History",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${transactions.size} total entries stored locally",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onExportCsv,
                        modifier = Modifier.testTag("history_export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Export CSV",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input"),
                    placeholder = { Text("Search notes, category, or ₹ amount...") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HistoryTypeFilter.entries.forEach { tf ->
                        val label = when (tf) {
                            HistoryTypeFilter.ALL -> "All"
                            HistoryTypeFilter.INCOME -> "Income"
                            HistoryTypeFilter.EXPENSE -> "Expense"
                        }
                        FilterChip(
                            selected = typeFilter == tf,
                            onClick = {
                                typeFilter = tf
                                selectedCategory = null
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("history_type_chip_${tf.name.lowercase()}")
                        )
                    }

                    Box {
                        FilterChip(
                            selected = selectedCategory != null,
                            onClick = { showCategoryMenu = true },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.FilterList,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = { Text(selectedCategory ?: "Category") },
                            modifier = Modifier.testTag("history_category_filter_chip")
                        )
                        DropdownMenu(
                            expanded = showCategoryMenu,
                            onDismissRequest = { showCategoryMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Categories") },
                                onClick = {
                                    selectedCategory = null
                                    showCategoryMenu = false
                                }
                            )
                            availableCategories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        selectedCategory = cat
                                        showCategoryMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = dateFilter == HistoryDateFilter.ALL,
                        onClick = { dateFilter = HistoryDateFilter.ALL },
                        label = { Text("All Dates") }
                    )
                    FilterChip(
                        selected = dateFilter == HistoryDateFilter.TODAY,
                        onClick = { dateFilter = HistoryDateFilter.TODAY },
                        label = { Text("Today") }
                    )
                    FilterChip(
                        selected = dateFilter == HistoryDateFilter.THIS_MONTH,
                        onClick = { dateFilter = HistoryDateFilter.THIS_MONTH },
                        label = { Text("This Month") }
                    )
                    FilterChip(
                        selected = dateFilter == HistoryDateFilter.CUSTOM,
                        onClick = { showDateRangePicker = true },
                        label = {
                            val label = if (dateFilter == HistoryDateFilter.CUSTOM &&
                                customStartMillis != null && customEndMillis != null
                            ) {
                                "${DateUtils.formatShortDate(customStartMillis!!)} - ${DateUtils.formatShortDate(customEndMillis!!)}"
                            } else {
                                "Date Range"
                            }
                            Text(label)
                        },
                        modifier = Modifier.testTag("history_date_range_chip")
                    )
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SummaryStatTiny(
                            label = "Count",
                            value = "${filtered.size}",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SummaryStatTiny(
                            label = "Income",
                            value = IndianCurrencyFormatter.formatCompact(filteredIncome),
                            color = moneyColors.income
                        )
                        SummaryStatTiny(
                            label = "Expense",
                            value = IndianCurrencyFormatter.formatCompact(filteredExpense),
                            color = moneyColors.expense
                        )
                        val net = filteredIncome - filteredExpense
                        SummaryStatTiny(
                            label = "Net",
                            value = IndianCurrencyFormatter.formatCompact(net),
                            color = if (net >= 0) moneyColors.income else moneyColors.expense
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.SearchOff,
                        title = if (transactions.isEmpty()) "No transactions yet" else "No matching entries",
                        description = if (transactions.isEmpty()) {
                            "Add an income or expense entry to view and manage your complete transaction history."
                        } else {
                            "Try clearing your search or changing the date and category filters."
                        },
                        actionLabel = if (transactions.isNotEmpty()) "Clear Filters" else null,
                        onAction = if (transactions.isNotEmpty()) {
                            {
                                searchQuery = ""
                                typeFilter = HistoryTypeFilter.ALL
                                dateFilter = HistoryDateFilter.ALL
                                selectedCategory = null
                            }
                        } else null
                    )
                }
            } else {
                grouped.forEach { (dayStart, dayTxs) ->
                    item(key = "header_$dayStart") {
                        val dayNet = dayTxs.sumOf {
                            if (it.type == TransactionType.INCOME) it.amountPaise else -it.amountPaise
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, start = 2.dp, end = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = DateUtils.formatSmartDate(dayStart),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = IndianCurrencyFormatter.formatPaise(dayNet, includeSign = true),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (dayNet >= 0) moneyColors.income else moneyColors.expense
                            )
                        }
                    }
                    items(dayTxs, key = { "hist_${it.id}" }) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            showDate = false,
                            showActions = true,
                            onClick = { onEditTransaction(tx) },
                            onEdit = { onEditTransaction(tx) },
                            onDelete = { pendingDelete = tx }
                        )
                    }
                }
            }
        }
    }

    if (showDateRangePicker) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStartMillis?.let { DateUtils.localDayToPickerUtc(it) },
            initialSelectedEndDateMillis = customEndMillis?.let { DateUtils.localDayToPickerUtc(it) }
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = rangeState.selectedStartDateMillis
                        val e = rangeState.selectedEndDateMillis ?: s
                        if (s != null && e != null) {
                            customStartMillis = DateUtils.normalizePickerUtcToLocalDay(s)
                            customEndMillis = DateUtils.normalizePickerUtcToLocalDay(e)
                            dateFilter = HistoryDateFilter.CUSTOM
                        }
                        showDateRangePicker = false
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DateRangePicker(
                state = rangeState,
                modifier = Modifier.height(420.dp)
            )
        }
    }

    pendingDelete?.let { tx ->
        DeleteConfirmDialog(
            title = "Delete Transaction?",
            message = "Remove ${tx.category} (${IndianCurrencyFormatter.formatPaise(tx.amountPaise)})? This updates your balance immediately.",
            onConfirm = {
                onDeleteTransaction(tx)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun SummaryStatTiny(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = color
        )
    }
}
