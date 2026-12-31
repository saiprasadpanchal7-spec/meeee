package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

class MoneyRepository(
    private val database: MoneyManagerDatabase
) {
    private val txDao = database.transactionDao()
    private val udharDao = database.udharDao()

    val transactions: Flow<List<TransactionEntity>> = txDao.observeAll()
    val udharAccounts: Flow<List<UdharAccountEntity>> = udharDao.observeAllAccounts()
    val udharPayments: Flow<List<UdharPaymentEntity>> = udharDao.observeAllPayments()

    suspend fun addTransaction(
        type: TransactionType,
        amountPaise: Long,
        category: String,
        dateMillis: Long,
        note: String
    ): Long {
        return txDao.insert(
            TransactionEntity(
                type = type,
                amountPaise = amountPaise,
                category = category.trim().ifEmpty { "Other" },
                dateMillis = dateMillis,
                note = note.trim()
            )
        )
    }

    suspend fun updateTransaction(entity: TransactionEntity) {
        txDao.update(entity.copy(category = entity.category.trim().ifEmpty { "Other" }, note = entity.note.trim()))
    }

    suspend fun deleteTransaction(entity: TransactionEntity) {
        txDao.delete(entity)
    }

    suspend fun addUdharAccount(
        personName: String,
        phone: String,
        initialAmountPaise: Long,
        note: String,
        dueDateMillis: Long?
    ): Long = database.withTransaction {
        val now = System.currentTimeMillis()
        val accountId = udharDao.insertAccount(
            UdharAccountEntity(
                personName = personName.trim(),
                phone = phone.trim(),
                totalAmountPaise = initialAmountPaise,
                paidAmountPaise = 0L,
                note = note.trim(),
                dueDateMillis = dueDateMillis,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        udharDao.insertPayment(
            UdharPaymentEntity(
                accountId = accountId,
                amountPaise = initialAmountPaise,
                paymentDateMillis = now,
                note = note.trim().ifEmpty { "Initial pending balance" },
                type = UdharEntryType.ADDED_CREDIT
            )
        )
        accountId
    }

    suspend fun updateUdharAccountDetails(
        account: UdharAccountEntity,
        personName: String,
        phone: String,
        note: String,
        dueDateMillis: Long?
    ) {
        udharDao.updateAccount(
            account.copy(
                personName = personName.trim(),
                phone = phone.trim(),
                note = note.trim(),
                dueDateMillis = dueDateMillis,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordUdharPayment(
        accountId: Long,
        amountPaise: Long,
        dateMillis: Long,
        note: String,
        entryType: UdharEntryType,
        alsoRecordAsIncome: Boolean
    ) = database.withTransaction {
        val account = udharDao.getAccountById(accountId) ?: return@withTransaction
        val now = System.currentTimeMillis()
        val cleanNote = note.trim()

        if (entryType == UdharEntryType.COLLECTED) {
            val newPaid = (account.paidAmountPaise + amountPaise).coerceAtMost(account.totalAmountPaise)
            val actualCollected = newPaid - account.paidAmountPaise
            if (actualCollected <= 0L) return@withTransaction

            val linkedTxId = if (alsoRecordAsIncome) {
                txDao.insert(
                    TransactionEntity(
                        type = TransactionType.INCOME,
                        amountPaise = actualCollected,
                        category = "Udhar Collected",
                        dateMillis = dateMillis,
                        note = if (cleanNote.isEmpty()) {
                            "Collected from ${account.personName}"
                        } else {
                            "${account.personName}: $cleanNote"
                        }
                    )
                )
            } else {
                null
            }

            udharDao.insertPayment(
                UdharPaymentEntity(
                    accountId = accountId,
                    amountPaise = actualCollected,
                    paymentDateMillis = dateMillis,
                    note = cleanNote.ifEmpty { "Payment collected" },
                    type = UdharEntryType.COLLECTED,
                    linkedTransactionId = linkedTxId,
                    createdAtMillis = now
                )
            )

            udharDao.updateAccount(
                account.copy(
                    paidAmountPaise = newPaid,
                    updatedAtMillis = now
                )
            )
        } else {
            val newTotal = account.totalAmountPaise + amountPaise
            udharDao.insertPayment(
                UdharPaymentEntity(
                    accountId = accountId,
                    amountPaise = amountPaise,
                    paymentDateMillis = dateMillis,
                    note = cleanNote.ifEmpty { "Added Udhar amount" },
                    type = UdharEntryType.ADDED_CREDIT,
                    createdAtMillis = now
                )
            )
            udharDao.updateAccount(
                account.copy(
                    totalAmountPaise = newTotal,
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun deleteUdharPayment(payment: UdharPaymentEntity) = database.withTransaction {
        val account = udharDao.getAccountById(payment.accountId) ?: return@withTransaction
        val updatedAccount = when (payment.type) {
            UdharEntryType.COLLECTED -> account.copy(
                paidAmountPaise = (account.paidAmountPaise - payment.amountPaise).coerceAtLeast(0L),
                updatedAtMillis = System.currentTimeMillis()
            )
            UdharEntryType.ADDED_CREDIT -> {
                val newTotal = (account.totalAmountPaise - payment.amountPaise).coerceAtLeast(0L)
                account.copy(
                    totalAmountPaise = newTotal,
                    paidAmountPaise = account.paidAmountPaise.coerceAtMost(newTotal),
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
        }
        udharDao.deletePayment(payment)
        udharDao.updateAccount(updatedAccount)
        payment.linkedTransactionId?.let { txId ->
            txDao.deleteById(txId)
        }
    }

    suspend fun deleteUdharAccount(account: UdharAccountEntity) {
        udharDao.deleteAccount(account)
    }

    suspend fun exportBackupJson(): String {
        val txs = txDao.getAllOnce()
        val accounts = udharDao.getAllAccountsOnce()
        val payments = udharDao.getAllPaymentsOnce()
        return BackupSerializer.toJsonString(txs, accounts, payments)
    }

    suspend fun restoreFromBackup(data: BackupData, replaceExisting: Boolean) =
        database.withTransaction {
            if (replaceExisting) {
                udharDao.deleteAllPayments()
                udharDao.deleteAllAccounts()
                txDao.deleteAll()
            }

            if (replaceExisting) {
                txDao.insertAll(data.transactions)
                udharDao.insertAccounts(data.udharAccounts)
                udharDao.insertPayments(data.udharPayments)
            } else {
                // Merge without overwriting existing IDs
                val newTxs = data.transactions.map { it.copy(id = 0L) }
                txDao.insertAll(newTxs)

                val idMap = mutableMapOf<Long, Long>()
                data.udharAccounts.forEach { acc ->
                    val newId = udharDao.insertAccount(acc.copy(id = 0L))
                    idMap[acc.id] = newId
                }
                val newPayments = data.udharPayments.mapNotNull { pay ->
                    val mappedId = idMap[pay.accountId] ?: return@mapNotNull null
                    pay.copy(id = 0L, accountId = mappedId, linkedTransactionId = null)
                }
                udharDao.insertPayments(newPayments)
            }
        }

    suspend fun exportTransactionsCsv(
        filtered: List<TransactionEntity>? = null,
        titleNote: String = "All Transactions"
    ): String {
        val source = filtered ?: txDao.getAllOnce()
        return CsvExporter.transactionsToCsv(source, titleNote)
    }

    suspend fun exportUdharCsv(): String {
        val accounts = udharDao.getAllAccountsOnce()
        val payments = udharDao.getAllPaymentsOnce()
        return CsvExporter.udharToCsv(accounts, payments)
    }

    suspend fun clearAllData() = database.withTransaction {
        udharDao.deleteAllPayments()
        udharDao.deleteAllAccounts()
        txDao.deleteAll()
    }
}
