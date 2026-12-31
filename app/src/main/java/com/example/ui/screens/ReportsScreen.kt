package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TransactionType
import com.example.ui.MonthlyReportState
import com.example.ui.ReportChartMode
import com.example.ui.components.BalanceProportionBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncomeExpenseMiniCard
import com.example.ui.components.InteractiveDonutChart
import com.example.ui.components.InteractiveIncomeExpenseBarChart
import com.example.ui.components.PeriodSelectorBar
import com.example.ui.theme.MoneyTheme
import com.example.ui.theme.SpaceGrotesk
import com.example.util.AppCategories
import com.example.util.DateUtils
import com.example.util.IndianCurrencyFormatter

@Composable
fun ReportsScreen(
    report: MonthlyReportState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetToCurrentMonth: () -> Unit,
    onExportMonthlyCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val moneyColors = MoneyTheme.colors
    var chartMode by remember { mutableStateOf(ReportChartMode.SIX_MONTH) }
    var donutType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var selectedCategoryIndex by remember(report.year, report.monthZeroBased, donutType) {
        mutableStateOf<Int?>(null)
    }

    val currentYM = DateUtils.yearMonthOf(System.currentTimeMillis())
    val isCurrentMonth = report.year == currentYM.first && report.monthZeroBased == currentYM.second
    val activeBreakdown = if (donutType == TransactionType.EXPENSE) {
        report.expenseByCategory
    } else {
        report.incomeByCategory
    }
    val activeTotal = if (donutType == TransactionType.EXPENSE) {
        report.totalExpensePaise
    } else {
        report.totalIncomePaise
    }
    val activeColors = remember(activeBreakdown, donutType) {
        activeBreakdown.map { AppCategories.resolve(it.category, donutType).color }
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
                            text = "Monthly Reports",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Interactive summaries & category insights",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onExportMonthlyCsv,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("reports_export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CSV", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item {
                PeriodSelectorBar(
                    label = DateUtils.formatMonthYear(report.year, report.monthZeroBased),
                    subLabel = if (isCurrentMonth) "Current Month" else "Tap to jump to current",
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    onLabelClick = onResetToCurrentMonth
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IncomeExpenseMiniCard(
                        label = "Income",
                        amountPaise = report.totalIncomePaise,
                        isIncome = true,
                        modifier = Modifier.weight(1f)
                    )
                    IncomeExpenseMiniCard(
                        label = "Expense",
                        amountPaise = report.totalExpensePaise,
                        isIncome = false,
                        modifier = Modifier.weight(1f)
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
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Net Monthly Savings",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = IndianCurrencyFormatter.formatPaise(
                                        report.netSavingsPaise,
                                        includeSign = true
                                    ),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (report.netSavingsPaise >= 0) moneyColors.income else moneyColors.expense
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (report.netSavingsPaise >= 0) {
                                    moneyColors.incomeContainer
                                } else {
                                    moneyColors.expenseContainer
                                }
                            ) {
                                Text(
                                    text = if (report.totalIncomePaise > 0) {
                                        "${report.savingsRatePercent}% saved"
                                    } else {
                                        "No income"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (report.netSavingsPaise >= 0) {
                                        moneyColors.onIncomeContainer
                                    } else {
                                        moneyColors.onExpenseContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        BalanceProportionBar(
                            incomePaise = report.totalIncomePaise,
                            expensePaise = report.totalExpensePaise
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Assessment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Cash Flow Chart",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = chartMode == ReportChartMode.SIX_MONTH,
                                onClick = { chartMode = ReportChartMode.SIX_MONTH },
                                label = { Text("6-Month Trend") },
                                modifier = Modifier.testTag("chart_mode_six_month_chip")
                            )
                            FilterChip(
                                selected = chartMode == ReportChartMode.DAILY,
                                onClick = { chartMode = ReportChartMode.DAILY },
                                label = { Text("Daily Bars") },
                                modifier = Modifier.testTag("chart_mode_daily_chip")
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        InteractiveIncomeExpenseBarChart(
                            points = if (chartMode == ReportChartMode.SIX_MONTH) {
                                report.sixMonthTrend
                            } else {
                                report.dailyTrend
                            }
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.PieChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Category Breakdown",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = donutType == TransactionType.EXPENSE,
                                onClick = { donutType = TransactionType.EXPENSE },
                                label = { Text("Expenses") },
                                modifier = Modifier.testTag("donut_expense_chip")
                            )
                            FilterChip(
                                selected = donutType == TransactionType.INCOME,
                                onClick = { donutType = TransactionType.INCOME },
                                label = { Text("Income Sources") },
                                modifier = Modifier.testTag("donut_income_chip")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (activeBreakdown.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Rounded.PieChart,
                                title = if (donutType == TransactionType.EXPENSE) {
                                    "No expenses this month"
                                } else {
                                    "No income recorded this month"
                                },
                                description = "Add transactions in this month to see interactive category-wise charts."
                            )
                        } else {
                            InteractiveDonutChart(
                                items = activeBreakdown,
                                colors = activeColors,
                                totalPaise = activeTotal,
                                centerTitle = if (donutType == TransactionType.EXPENSE) {
                                    "Total Expense"
                                } else {
                                    "Total Income"
                                },
                                selectedIndex = selectedCategoryIndex,
                                onSelectIndex = { selectedCategoryIndex = it }
                            )
                        }
                    }
                }
            }

            if (activeBreakdown.isNotEmpty()) {
                item {
                    Text(
                        text = if (donutType == TransactionType.EXPENSE) {
                            "Category-wise Expenses"
                        } else {
                            "Source-wise Income"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                itemsIndexed(
                    items = activeBreakdown,
                    key = { _, item -> "${donutType.name}_${item.category}" }
                ) { idx, item ->
                    val meta = AppCategories.resolve(item.category, donutType)
                    val isSelected = selectedCategoryIndex == idx
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable {
                                selectedCategoryIndex = if (isSelected) null else idx
                            },
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) meta.color else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(meta.color.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = meta.icon,
                                        contentDescription = item.category,
                                        tint = meta.color,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.category,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.count} ${if (item.count == 1) "entry" else "entries"} • %.1f%%".format(item.percentage),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = IndianCurrencyFormatter.formatPaise(item.amountPaise),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (donutType == TransactionType.EXPENSE) {
                                        moneyColors.expense
                                    } else {
                                        moneyColors.income
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((item.percentage / 100f).coerceIn(0.02f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(meta.color)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
