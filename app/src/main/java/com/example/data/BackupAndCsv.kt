package com.example.data

import com.example.util.DateUtils
import com.example.util.IndianCurrencyFormatter
import org.json.JSONArray
import org.json.JSONObject

data class BackupData(
    val version: Int,
    val exportedAtMillis: Long,
    val transactions: List<TransactionEntity>,
    val udharAccounts: List<UdharAccountEntity>,
    val udharPayments: List<UdharPaymentEntity>
)

object BackupSerializer {
    private const val BACKUP_VERSION = 1

    fun toJsonString(
        transactions: List<TransactionEntity>,
        udharAccounts: List<UdharAccountEntity>,
        udharPayments: List<UdharPaymentEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "My Money Manager")
        root.put("version", BACKUP_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val txArray = JSONArray()
        transactions.forEach { tx ->
            txArray.put(JSONObject().apply {
                put("id", tx.id)
                put("type", tx.type.name)
                put("amountPaise", tx.amountPaise)
                put("category", tx.category)
                put("dateMillis", tx.dateMillis)
                put("note", tx.note)
                put("createdAtMillis", tx.createdAtMillis)
            })
        }
        root.put("transactions", txArray)

        val accountArray = JSONArray()
        udharAccounts.forEach { acc ->
            accountArray.put(JSONObject().apply {
                put("id", acc.id)
                put("personName", acc.personName)
                put("phone", acc.phone)
                put("totalAmountPaise", acc.totalAmountPaise)
                put("paidAmountPaise", acc.paidAmountPaise)
                put("note", acc.note)
                if (acc.dueDateMillis != null) {
                    put("dueDateMillis", acc.dueDateMillis)
                } else {
                    put("dueDateMillis", JSONObject.NULL)
                }
                put("createdAtMillis", acc.createdAtMillis)
                put("updatedAtMillis", acc.updatedAtMillis)
            })
        }
        root.put("udharAccounts", accountArray)

        val paymentArray = JSONArray()
        udharPayments.forEach { p ->
            paymentArray.put(JSONObject().apply {
                put("id", p.id)
                put("accountId", p.accountId)
                put("amountPaise", p.amountPaise)
                put("paymentDateMillis", p.paymentDateMillis)
                put("note", p.note)
                put("type", p.type.name)
                if (p.linkedTransactionId != null) {
                    put("linkedTransactionId", p.linkedTransactionId)
                } else {
                    put("linkedTransactionId", JSONObject.NULL)
                }
                put("createdAtMillis", p.createdAtMillis)
            })
        }
        root.put("udharPayments", paymentArray)

        return root.toString(2)
    }

    fun parseJsonString(rawJson: String): Result<BackupData> = runCatching {
        val root = JSONObject(rawJson)
        val version = root.optInt("version", 0)
        if (version <= 0) {
            throw IllegalArgumentException("Invalid backup file format.")
        }
        if (!root.has("transactions") && !root.has("udharAccounts")) {
            throw IllegalArgumentException("Backup file contains no recognizable records.")
        }

        val txList = mutableListOf<TransactionEntity>()
        val txArray = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until txArray.length()) {
            val obj = txArray.getJSONObject(i)
            val typeStr = obj.getString("type")
            val type = TransactionType.entries.firstOrNull { it.name == typeStr }
                ?: throw IllegalArgumentException("Unknown transaction type: $typeStr")
            val amount = obj.getLong("amountPaise")
            if (amount <= 0L) continue
            txList.add(
                TransactionEntity(
                    id = obj.optLong("id", 0L),
                    type = type,
                    amountPaise = amount,
                    category = obj.optString("category", "Other"),
                    dateMillis = obj.getLong("dateMillis"),
                    note = obj.optString("note", ""),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
        }

        val accList = mutableListOf<UdharAccountEntity>()
        val accArray = root.optJSONArray("udharAccounts") ?: JSONArray()
        for (i in 0 until accArray.length()) {
            val obj = accArray.getJSONObject(i)
            val dueDate = if (obj.isNull("dueDateMillis")) null else obj.optLong("dueDateMillis")
            accList.add(
                UdharAccountEntity(
                    id = obj.getLong("id"),
                    personName = obj.getString("personName").trim(),
                    phone = obj.optString("phone", ""),
                    totalAmountPaise = obj.getLong("totalAmountPaise").coerceAtLeast(0L),
                    paidAmountPaise = obj.optLong("paidAmountPaise", 0L).coerceAtLeast(0L),
                    note = obj.optString("note", ""),
                    dueDateMillis = dueDate,
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            )
        }

        val validAccountIds = accList.map { it.id }.toSet()
        val payList = mutableListOf<UdharPaymentEntity>()
        val payArray = root.optJSONArray("udharPayments") ?: JSONArray()
        for (i in 0 until payArray.length()) {
            val obj = payArray.getJSONObject(i)
            val accountId = obj.getLong("accountId")
            if (accountId !in validAccountIds) continue
            val typeStr = obj.optString("type", UdharEntryType.COLLECTED.name)
            val type = UdharEntryType.entries.firstOrNull { it.name == typeStr }
                ?: UdharEntryType.COLLECTED
            val linkedTx = if (obj.isNull("linkedTransactionId")) {
                null
            } else {
                obj.optLong("linkedTransactionId")
            }
            payList.add(
                UdharPaymentEntity(
                    id = obj.optLong("id", 0L),
                    accountId = accountId,
                    amountPaise = obj.getLong("amountPaise").coerceAtLeast(0L),
                    paymentDateMillis = obj.getLong("paymentDateMillis"),
                    note = obj.optString("note", ""),
                    type = type,
                    linkedTransactionId = linkedTx,
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
        }

        BackupData(
            version = version,
            exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis()),
            transactions = txList,
            udharAccounts = accList,
            udharPayments = payList
        )
    }
}

object CsvExporter {
    private const val UTF8_BOM = "\uFEFF"

    fun transactionsToCsv(
        transactions: List<TransactionEntity>,
        titleNote: String = "Transactions Report"
    ): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.appendLine("# My Money Manager - ${escape(titleNote)}")
        sb.appendLine("Date,Type,Category/Source,Amount (INR),Formatted Amount,Notes")

        var totalIncome = 0L
        var totalExpense = 0L
        transactions.sortedByDescending { it.dateMillis }.forEach { tx ->
            if (tx.type == TransactionType.INCOME) totalIncome += tx.amountPaise
            else totalExpense += tx.amountPaise
            val row = listOf(
                DateUtils.formatIsoDate(tx.dateMillis),
                tx.type.name,
                tx.category,
                IndianCurrencyFormatter.paiseToPlainRupees(tx.amountPaise),
                IndianCurrencyFormatter.formatPaise(tx.amountPaise),
                tx.note
            ).joinToString(",") { escape(it) }
            sb.appendLine(row)
        }

        sb.appendLine()
        sb.appendLine("Summary,Total Income,${escape(IndianCurrencyFormatter.paiseToPlainRupees(totalIncome))},${escape(IndianCurrencyFormatter.formatPaise(totalIncome))}")
        sb.appendLine("Summary,Total Expense,${escape(IndianCurrencyFormatter.paiseToPlainRupees(totalExpense))},${escape(IndianCurrencyFormatter.formatPaise(totalExpense))}")
        val net = totalIncome - totalExpense
        sb.appendLine("Summary,Net Balance,${escape(IndianCurrencyFormatter.paiseToPlainRupees(net))},${escape(IndianCurrencyFormatter.formatPaise(net))}")
        return sb.toString()
    }

    fun udharToCsv(
        accounts: List<UdharAccountEntity>,
        payments: List<UdharPaymentEntity>
    ): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.appendLine("# My Money Manager - Udhar & Collection Ledger")
        sb.appendLine("Account Name,Phone,Total Udhar (INR),Collected (INR),Remaining (INR),Status,Due Date,Notes")

        var totalPending = 0L
        var totalCollected = 0L
        accounts.forEach { acc ->
            totalPending += acc.remainingPaise
            totalCollected += acc.paidAmountPaise
            val status = if (acc.isSettled) "Settled" else "Pending"
            val due = acc.dueDateMillis?.let { DateUtils.formatIsoDate(it) } ?: ""
            sb.appendLine(
                listOf(
                    acc.personName,
                    acc.phone,
                    IndianCurrencyFormatter.paiseToPlainRupees(acc.totalAmountPaise),
                    IndianCurrencyFormatter.paiseToPlainRupees(acc.paidAmountPaise),
                    IndianCurrencyFormatter.paiseToPlainRupees(acc.remainingPaise),
                    status,
                    due,
                    acc.note
                ).joinToString(",") { escape(it) }
            )
        }

        sb.appendLine()
        sb.appendLine("Summary,Total Collected,${escape(IndianCurrencyFormatter.paiseToPlainRupees(totalCollected))},${escape(IndianCurrencyFormatter.formatPaise(totalCollected))}")
        sb.appendLine("Summary,Total Pending,${escape(IndianCurrencyFormatter.paiseToPlainRupees(totalPending))},${escape(IndianCurrencyFormatter.formatPaise(totalPending))}")

        sb.appendLine()
        sb.appendLine("# Payment History")
        sb.appendLine("Date,Account Name,Entry Type,Amount (INR),Notes")
        val accountMap = accounts.associateBy { it.id }
        payments.sortedByDescending { it.paymentDateMillis }.forEach { pay ->
            val name = accountMap[pay.accountId]?.personName ?: "Unknown"
            val label = if (pay.type == UdharEntryType.COLLECTED) "Collected" else "Added Udhar"
            sb.appendLine(
                listOf(
                    DateUtils.formatIsoDate(pay.paymentDateMillis),
                    name,
                    label,
                    IndianCurrencyFormatter.paiseToPlainRupees(pay.amountPaise),
                    pay.note
                ).joinToString(",") { escape(it) }
            )
        }
        return sb.toString()
    }

    private fun escape(value: String): String {
        val clean = value.replace("\r\n", " ").replace("\n", " ").replace("\r", " ")
        return if (clean.contains(",") || clean.contains("\"") || clean.contains(";")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
