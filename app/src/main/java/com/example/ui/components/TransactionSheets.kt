package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.theme.MoneyTheme
import com.example.ui.theme.SpaceGrotesk
import com.example.util.AppCategories
import com.example.util.DateUtils
import com.example.util.IndianCurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionSheet(
    existing: TransactionEntity?,
    initialType: TransactionType,
    initialDateMillis: Long,
    onSave: (TransactionType, Long, String, Long, String) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val moneyColors = MoneyTheme.colors

    var type by remember(existing, initialType) {
        mutableStateOf(existing?.type ?: initialType)
    }
    var amountText by remember(existing) {
        mutableStateOf(
            existing?.let { IndianCurrencyFormatter.paiseToPlainRupees(it.amountPaise) } ?: ""
        )
    }
    var category by remember(existing, initialType) {
        mutableStateOf(
            existing?.category ?: AppCategories.listFor(initialType).first().name
        )
    }
    var dateMillis by remember(existing, initialDateMillis) {
        mutableLongStateOf(existing?.dateMillis ?: initialDateMillis)
    }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var amountError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val accentColor = if (type == TransactionType.INCOME) moneyColors.income else moneyColors.expense
    val accentBg = if (type == TransactionType.INCOME) moneyColors.incomeContainer else moneyColors.expenseContainer
    val categories = AppCategories.listFor(type)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        existing != null -> "Edit Transaction"
                        type == TransactionType.INCOME -> "Add Income"
                        else -> "Add Expense"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (existing != null && onDelete != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("sheet_delete_transaction_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_entry),
                            tint = moneyColors.expense
                        )
                    }
                }
            }

            // Segmented Income / Expense toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TypeToggleButton(
                    label = "Income",
                    selected = type == TransactionType.INCOME,
                    activeColor = moneyColors.income,
                    onClick = {
                        if (type != TransactionType.INCOME) {
                            type = TransactionType.INCOME
                            category = AppCategories.incomeSources.first().name
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_type_income")
                )
                TypeToggleButton(
                    label = "Expense",
                    selected = type == TransactionType.EXPENSE,
                    activeColor = moneyColors.expense,
                    onClick = {
                        if (type != TransactionType.EXPENSE) {
                            type = TransactionType.EXPENSE
                            category = AppCategories.expenseCategories.first().name
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_type_expense")
                )
            }

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = IndianCurrencyFormatter.sanitizeAmountInput(it)
                    amountError = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction_amount_input"),
                label = { Text("Amount (₹)") },
                prefix = {
                    Text(
                        text = "₹ ",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentColor
                    )
                },
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                ),
                isError = amountError != null,
                supportingText = amountError?.let { msg -> { Text(msg) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.medium
            )

            // Quick amount add chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(100, 500, 1000, 5000).forEach { delta ->
                    OutlinedButton(
                        onClick = {
                            val currentPaise = IndianCurrencyFormatter.parseRupeesToPaise(amountText) ?: 0L
                            amountText = IndianCurrencyFormatter.paiseToPlainRupees(currentPaise + delta * 100L)
                            amountError = null
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 8.dp,
                            vertical = 6.dp
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "+₹$delta",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            // Category / Income Source Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (type == TransactionType.INCOME) "Income Source" else "Expense Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categories.forEach { meta ->
                        val isSelected = category.equals(meta.name, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { category = meta.name },
                            leadingIcon = {
                                Icon(
                                    imageVector = meta.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(meta.name, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentBg,
                                selectedLabelColor = accentColor,
                                selectedLeadingIconColor = accentColor
                            )
                        )
                    }
                }
            }

            // Date selector
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { showDatePicker = true }
                    .testTag("transaction_date_picker_row"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = accentColor
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Date",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = DateUtils.formatFullDate(dateMillis),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor
                    )
                }
            }

            // Optional Notes
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction_note_input"),
                label = { Text("Notes (optional)") },
                placeholder = { Text("Add details, shop name, or reference...") },
                maxLines = 3,
                shape = MaterialTheme.shapes.medium
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val paise = IndianCurrencyFormatter.parseRupeesToPaise(amountText)
                    if (paise == null || paise <= 0L) {
                        amountError = "Enter a valid amount greater than ₹0"
                        return@Button
                    }
                    onSave(type, paise, category, dateMillis, note)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_transaction_button")
            ) {
                Text(
                    text = if (existing != null) "Update Entry" else "Save ${if (type == TransactionType.INCOME) "Income" else "Expense"}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.localDayToPickerUtc(dateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utc ->
                            dateMillis = DateUtils.normalizePickerUtcToLocalDay(utc)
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

    if (showDeleteConfirm && existing != null && onDelete != null) {
        DeleteConfirmDialog(
            title = "Delete Transaction?",
            message = "Delete this ${existing.category} entry (${IndianCurrencyFormatter.formatPaise(existing.amountPaise)})?",
            onConfirm = {
                showDeleteConfirm = false
                onDelete(existing)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun TypeToggleButton(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) activeColor else Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
