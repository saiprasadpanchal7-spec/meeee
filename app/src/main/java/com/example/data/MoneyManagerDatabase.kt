package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        TransactionEntity::class,
        UdharAccountEntity::class,
        UdharPaymentEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(MoneyTypeConverters::class)
abstract class MoneyManagerDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun udharDao(): UdharDao

    companion object {
        @Volatile
        private var INSTANCE: MoneyManagerDatabase? = null

        fun getInstance(context: Context): MoneyManagerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MoneyManagerDatabase::class.java,
                    "my_money_manager.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
