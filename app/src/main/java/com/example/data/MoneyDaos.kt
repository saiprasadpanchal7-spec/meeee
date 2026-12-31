package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, createdAtMillis DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC, createdAtMillis DESC, id DESC")
    suspend fun getAllOnce(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TransactionEntity>)

    @Update
    suspend fun update(entity: TransactionEntity)

    @Delete
    suspend fun delete(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface UdharDao {
    @Query("SELECT * FROM udhar_accounts ORDER BY (totalAmountPaise - paidAmountPaise) DESC, updatedAtMillis DESC")
    fun observeAllAccounts(): Flow<List<UdharAccountEntity>>

    @Query("SELECT * FROM udhar_accounts")
    suspend fun getAllAccountsOnce(): List<UdharAccountEntity>

    @Query("SELECT * FROM udhar_accounts WHERE id = :accountId LIMIT 1")
    suspend fun getAccountById(accountId: Long): UdharAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: UdharAccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<UdharAccountEntity>)

    @Update
    suspend fun updateAccount(account: UdharAccountEntity)

    @Delete
    suspend fun deleteAccount(account: UdharAccountEntity)

    @Query("DELETE FROM udhar_accounts WHERE id = :accountId")
    suspend fun deleteAccountById(accountId: Long)

    @Query("DELETE FROM udhar_accounts")
    suspend fun deleteAllAccounts()

    @Query("SELECT * FROM udhar_payments ORDER BY paymentDateMillis DESC, createdAtMillis DESC, id DESC")
    fun observeAllPayments(): Flow<List<UdharPaymentEntity>>

    @Query("SELECT * FROM udhar_payments")
    suspend fun getAllPaymentsOnce(): List<UdharPaymentEntity>

    @Query("SELECT * FROM udhar_payments WHERE accountId = :accountId ORDER BY paymentDateMillis DESC, createdAtMillis DESC, id DESC")
    fun observePaymentsForAccount(accountId: Long): Flow<List<UdharPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: UdharPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<UdharPaymentEntity>)

    @Delete
    suspend fun deletePayment(payment: UdharPaymentEntity)

    @Query("DELETE FROM udhar_payments WHERE id = :paymentId")
    suspend fun deletePaymentById(paymentId: Long)

    @Query("DELETE FROM udhar_payments")
    suspend fun deleteAllPayments()
}
