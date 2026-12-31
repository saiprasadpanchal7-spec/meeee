package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class TransactionType {
    INCOME,
    EXPENSE
}

enum class UdharEntryType {
    COLLECTED,
    ADDED_CREDIT
}

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["dateMillis"]),
        Index(value = ["type"]),
        Index(value = ["category"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: TransactionType,
    val amountPaise: Long,
    val category: String,
    val dateMillis: Long,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "udhar_accounts",
    indices = [Index(value = ["personName"])]
)
data class UdharAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val personName: String,
    val phone: String = "",
    val totalAmountPaise: Long,
    val paidAmountPaise: Long = 0L,
    val note: String = "",
    val dueDateMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val remainingPaise: Long
        get() = (totalAmountPaise - paidAmountPaise).coerceAtLeast(0L)

    val isSettled: Boolean
        get() = remainingPaise == 0L && totalAmountPaise > 0L
}

@Entity(
    tableName = "udhar_payments",
    foreignKeys = [
        ForeignKey(
            entity = UdharAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["paymentDateMillis"])
    ]
)
data class UdharPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: Long,
    val amountPaise: Long,
    val paymentDateMillis: Long,
    val note: String = "",
    val type: UdharEntryType = UdharEntryType.COLLECTED,
    val linkedTransactionId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

class MoneyTypeConverters {
    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType =
        TransactionType.entries.firstOrNull { it.name == value } ?: TransactionType.EXPENSE

    @TypeConverter
    fun fromUdharEntryType(type: UdharEntryType): String = type.name

    @TypeConverter
    fun toUdharEntryType(value: String): UdharEntryType =
        UdharEntryType.entries.firstOrNull { it.name == value } ?: UdharEntryType.COLLECTED
}
