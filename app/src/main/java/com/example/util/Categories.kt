package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.TransactionType
import com.example.ui.theme.ChartPalette

data class CategoryMeta(
    val name: String,
    val icon: ImageVector,
    val color: Color,
    val type: TransactionType
)

object AppCategories {
    val incomeSources: List<CategoryMeta> = listOf(
        CategoryMeta("Salary", Icons.Rounded.WorkOutline, ChartPalette[0], TransactionType.INCOME),
        CategoryMeta("Business", Icons.Rounded.Storefront, ChartPalette[2], TransactionType.INCOME),
        CategoryMeta("Freelance", Icons.Rounded.LaptopMac, ChartPalette[4], TransactionType.INCOME),
        CategoryMeta("Investment", Icons.Rounded.TrendingUp, ChartPalette[6], TransactionType.INCOME),
        CategoryMeta("Rental", Icons.Rounded.Home, ChartPalette[3], TransactionType.INCOME),
        CategoryMeta("Udhar Collected", Icons.Rounded.Payments, ChartPalette[7], TransactionType.INCOME),
        CategoryMeta("Bonus", Icons.Rounded.AccountBalance, ChartPalette[1], TransactionType.INCOME),
        CategoryMeta("Gift", Icons.Rounded.CardGiftcard, ChartPalette[5], TransactionType.INCOME),
        CategoryMeta("Refund", Icons.Rounded.Replay, ChartPalette[9], TransactionType.INCOME),
        CategoryMeta("Other", Icons.Rounded.AccountBalanceWallet, ChartPalette[11], TransactionType.INCOME)
    )

    val expenseCategories: List<CategoryMeta> = listOf(
        CategoryMeta("Food & Dining", Icons.Rounded.Restaurant, ChartPalette[1], TransactionType.EXPENSE),
        CategoryMeta("Groceries", Icons.Rounded.LocalGroceryStore, ChartPalette[0], TransactionType.EXPENSE),
        CategoryMeta("Transport", Icons.Rounded.DirectionsCar, ChartPalette[2], TransactionType.EXPENSE),
        CategoryMeta("Bills & Utilities", Icons.Rounded.Bolt, ChartPalette[3], TransactionType.EXPENSE),
        CategoryMeta("Shopping", Icons.Rounded.ShoppingBag, ChartPalette[5], TransactionType.EXPENSE),
        CategoryMeta("Health", Icons.Rounded.MedicalServices, ChartPalette[6], TransactionType.EXPENSE),
        CategoryMeta("Education", Icons.Rounded.School, ChartPalette[4], TransactionType.EXPENSE),
        CategoryMeta("Rent", Icons.Rounded.Home, ChartPalette[8], TransactionType.EXPENSE),
        CategoryMeta("Entertainment", Icons.Rounded.Movie, ChartPalette[10], TransactionType.EXPENSE),
        CategoryMeta("Travel", Icons.Rounded.Flight, ChartPalette[9], TransactionType.EXPENSE),
        CategoryMeta("Recharge", Icons.Rounded.PhoneAndroid, ChartPalette[7], TransactionType.EXPENSE),
        CategoryMeta("Family", Icons.Rounded.FamilyRestroom, ChartPalette[11], TransactionType.EXPENSE),
        CategoryMeta("Other", Icons.Rounded.Category, Color(0xFF6B7B75), TransactionType.EXPENSE)
    )

    fun listFor(type: TransactionType): List<CategoryMeta> =
        if (type == TransactionType.INCOME) incomeSources else expenseCategories

    fun resolve(name: String, type: TransactionType): CategoryMeta {
        val list = listFor(type)
        return list.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: CategoryMeta(
                name = name.ifBlank { "Other" },
                icon = if (type == TransactionType.INCOME) {
                    Icons.Rounded.AccountBalanceWallet
                } else {
                    Icons.Rounded.Category
                },
                color = ChartPalette[kotlin.math.abs(name.hashCode()) % ChartPalette.size],
                type = type
            )
    }

    fun allNames(): List<String> =
        (expenseCategories.map { it.name } + incomeSources.map { it.name }).distinct()
}
