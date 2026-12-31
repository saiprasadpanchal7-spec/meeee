package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.DailySummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncomeExpenseMiniCard
import com.example.ui.components.PeriodSelectorBar
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.MoneyTheme
import com.example.ui.theme.SpaceGrotesk
import com.example.util.DateUtils
import com.example.util.IndianCurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyAccountScreen(
    dailySummary: DailySummary,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectDate: (Long) -> Unit,
    onJumpToToday: () -> Unit,
    onAddTransactionForDay: (TransactionType, Long) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val isToday = DateUtils.isToday(dailySummary.selectedDateMillis)
    val moneyColors = MoneyTheme.colors

    val incomeList = remember(dailySummary.transactions) {
        dailySummary.transactions.filter { it.type == TransactionType.INCOME }
    }
    val expenseList = remember(dailySummary.transactions) {
        dailySummary.transactions.filter { it.type == TransactionType.EXPENSE }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Daily Account",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Daily ledger & closing balance",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.testTag("daily_pick_date_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = stringResource(R.string.cd_pick_date),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                PeriodSelectorBar(
                    label = DateUtils.formatFullDate(dailySummary.selectedDateMillis),
                    subLabel = when {
                        isToday -> "Today"
                        DateUtils.isYesterday(dailySummary.selectedDateMillis) -> "Yesterday"
                        else -> "Tap to change date"
                    },
                    onPrevious = onPreviousDay,
                    onNext = onNextDay,
                    onLabelClick = { showDatePicker = true },
                    trailingActionLabel = if (!isToday) "Today" else null,
                    onTrailingAction = if (!isToday) onJumpToToday else null
                )
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_closing_balance_card"),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Daily Closing Balance",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = IndianCurrencyFormatter.formatPaise(dailySummary.closingBalancePaise),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (dailySummary.closingBalancePaise >= 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                moneyColors.expense
                            }
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        ClosingFormulaRow(
                            label = "Opening Balance (previous days)",
                            amountPaise = dailySummary.openingBalancePaise,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ClosingFormulaRow(
                            label = "+ Income on this day",
                            amountPaise = dailySummary.incomePaise,
                            color = moneyColors.income,
                            prefix = "+"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ClosingFormulaRow(
                            label = "- Expense on this day",
                            amountPaise = dailySummary.expensePaise,
                            color = moneyColors.expense,
                            prefix = "-"
                        )
                        val dayNet = dailySummary.incomePaise - dailySummary.expensePaise
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        ClosingFormulaRow(
                            label = "Day Net Change",
                            amountPaise = dayNet,
                            color = if (dayNet >= 0) moneyColors.income else moneyColors.expense,
                            includeSign = true,
                            bold = true
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IncomeExpenseMiniCard(
                        label = "Income",
                        amountPaise = dailySummary.incomePaise,
                        isIncome = true,
                        subtitle = "${incomeList.size} entries",
                        modifier = Modifier.weight(1f)
                    )
                    IncomeExpenseMiniCard(
                        label = "Expense",
                        amountPaise = dailySummary.expensePaise,
                        isIncome = false,
                        subtitle = "${expenseList.size} entries",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onAddTransactionForDay(
                                TransactionType.INCOME,
                                dailySummary.selectedDateMillis
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("daily_add_income_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = moneyColors.income,
                            contentColor = Color.White
                        ),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Income")
                    }
                    Button(
                        onClick = {
                            onAddTransactionForDay(
                                TransactionType.EXPENSE,
                                dailySummary.selectedDateMillis
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("daily_add_expense_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = moneyColors.expense,
                            contentColor = Color.White
                        ),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Expense")
                    }
                }
            }

            if (dailySummary.transactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Today,
                        title = "No records for this date",
                        description = "Add an income or expense entry above to record your daily cashbook account."
                    )
                }
            } else {
                if (incomeList.isNotEmpty()) {
                    item {
                        Text(
                            text = "Income Records (${incomeList.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = moneyColors.income
                        )
                    }
                    items(incomeList, key = { "inc_${it.id}" }) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            showDate = false,
                            onClick = { onEditTransaction(tx) }
                        )
                    }
                }

                if (expenseList.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Expense Records (${expenseList.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = moneyColors.expense
                        )
                    }
                    items(expenseList, key = { "exp_${it.id}" }) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            showDate = false,
                            onClick = { onEditTransaction(tx) }
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localDayToPickerUtc(dailySummary.selectedDateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utc ->
                            onSelectDate(DateUtils.normalizePickerUtcToLocalDay(utc))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun ClosingFormulaRow(
    label: String,
    amountPaise: Long,
    color: Color,
    prefix: String = "",
    includeSign: Boolean = false,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        val formatted = if (includeSign) {
            IndianCurrencyFormatter.formatPaise(amountPaise, includeSign = true)
        } else {
            val p = if (amountPaise > 0L) prefix else ""
            "$p${IndianCurrencyFormatter.formatPaise(amountPaise)}"
        }
        Text(
            text = formatted,
            style = (if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall).copy(
                fontFamily = SpaceGrotesk,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = color
        )
    }
}
