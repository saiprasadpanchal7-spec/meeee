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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UdharAccountEntity
import com.example.ui.UdharFilter
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.MoneyTheme
import com.example.ui.theme.SpaceGrotesk
import com.example.util.DateUtils
import com.example.util.IndianCurrencyFormatter

@Composable
fun UdharScreen(
    accounts: List<UdharAccountEntity>,
    onAddAccount: () -> Unit,
    onOpenAccount: (UdharAccountEntity) -> Unit,
    onQuickCollect: (UdharAccountEntity) -> Unit,
    onExportUdharCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val moneyColors = MoneyTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(UdharFilter.ALL) }

    val totalPending = remember(accounts) { accounts.sumOf { it.remainingPaise } }
    val totalCollected = remember(accounts) { accounts.sumOf { it.paidAmountPaise } }
    val pendingCount = remember(accounts) { accounts.count { !it.isSettled } }

    val filtered = remember(accounts, searchQuery, filter) {
        val q = searchQuery.trim().lowercase()
        accounts.filter { acc ->
            val filterOk = when (filter) {
                UdharFilter.ALL -> true
                UdharFilter.PENDING -> !acc.isSettled
                UdharFilter.SETTLED -> acc.isSettled
            }
            val searchOk = q.isEmpty() ||
                acc.personName.lowercase().contains(q) ||
                acc.phone.lowercase().contains(q) ||
                acc.note.lowercase().contains(q)
            filterOk && searchOk
        }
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
                            text = "Udhar & Collection",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Customer dues & payment ledger",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onExportUdharCsv,
                        modifier = Modifier.testTag("udhar_export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Export Udhar CSV",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("udhar_summary_card"),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Total Pending to Collect",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = IndianCurrencyFormatter.formatPaise(totalPending),
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (totalPending > 0) moneyColors.udhar else moneyColors.income
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = moneyColors.udharContainer
                            ) {
                                Text(
                                    text = "$pendingCount active",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = moneyColors.onUdharContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val totalIssued = (totalPending + totalCollected).coerceAtLeast(1L)
                        val progress = if (totalPending + totalCollected == 0L) 0f
                        else (totalCollected.toFloat() / totalIssued.toFloat()).coerceIn(0f, 1f)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(moneyColors.udharContainer)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(moneyColors.income)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Collected: ${IndianCurrencyFormatter.formatPaise(totalCollected)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = moneyColors.income
                            )
                            Text(
                                text = "Total Udhar: ${IndianCurrencyFormatter.formatPaise(totalPending + totalCollected)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = SpaceGrotesk
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (accounts.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("udhar_search_input"),
                        placeholder = { Text("Search customer or shopkeeper...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        Icons.Rounded.Close,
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UdharFilter.entries.forEach { uf ->
                            val label = when (uf) {
                                UdharFilter.ALL -> "All (${accounts.size})"
                                UdharFilter.PENDING -> "Pending ($pendingCount)"
                                UdharFilter.SETTLED -> "Settled (${accounts.size - pendingCount})"
                            }
                            FilterChip(
                                selected = filter == uf,
                                onClick = { filter = uf },
                                label = { Text(label) },
                                modifier = Modifier.testTag("udhar_filter_${uf.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Handshake,
                        title = if (accounts.isEmpty()) "No Udhar accounts yet" else "No matching accounts",
                        description = if (accounts.isEmpty()) {
                            "Add a customer or shopkeeper name with the pending amount to track collections and full payment history."
                        } else {
                            "Try switching the filter or clearing your search text."
                        },
                        actionLabel = if (accounts.isEmpty()) "Add Udhar Account" else null,
                        onAction = if (accounts.isEmpty()) onAddAccount else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { account ->
                    UdharAccountCard(
                        account = account,
                        onClick = { onOpenAccount(account) },
                        onCollect = { onQuickCollect(account) }
                    )
                }
            }
        }
    }
}

@Composable
private fun UdharAccountCard(
    account: UdharAccountEntity,
    onClick: () -> Unit,
    onCollect: () -> Unit
) {
    val moneyColors = MoneyTheme.colors
    val initials = account.personName.trim()
        .split(" ")
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("udhar_card_${account.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (account.isSettled) moneyColors.incomeContainer
                            else moneyColors.udharContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (account.isSettled) moneyColors.onIncomeContainer
                        else moneyColors.onUdharContainer
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = account.personName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (account.isSettled) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Settled",
                                tint = moneyColors.income,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    val subtitle = buildString {
                        if (account.phone.isNotBlank()) append(account.phone)
                        if (account.dueDateMillis != null && !account.isSettled) {
                            if (isNotEmpty()) append(" • ")
                            append("Due ${DateUtils.formatShortDate(account.dueDateMillis)}")
                        }
                        if (isEmpty() && account.note.isNotBlank()) {
                            append(account.note)
                        }
                    }
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (account.isSettled) "Settled" else "Remaining",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = IndianCurrencyFormatter.formatPaise(account.remainingPaise),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (account.isSettled) moneyColors.income else moneyColors.udhar
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val ratio = if (account.totalAmountPaise > 0L) {
                (account.paidAmountPaise.toFloat() / account.totalAmountPaise.toFloat()).coerceIn(0f, 1f)
            } else 0f

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(if (account.isSettled) moneyColors.income else MaterialTheme.colorScheme.primary)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Paid ${IndianCurrencyFormatter.formatPaise(account.paidAmountPaise)} of ${IndianCurrencyFormatter.formatPaise(account.totalAmountPaise)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!account.isSettled) {
                    Button(
                        onClick = onCollect,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = moneyColors.income,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("udhar_quick_collect_${account.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Collect", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    Text(
                        text = "View History",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
