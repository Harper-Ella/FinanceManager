package com.example.financemanager.data.db

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import com.example.financemanager.data.model.Budget
import com.example.financemanager.data.model.Record
import com.example.financemanager.data.db.dao.BudgetDao
import com.example.financemanager.data.db.dao.CategoryDao
import com.example.financemanager.data.db.dao.RecordDao

// 数据库版本号，更新时递增
@Database(entities = [Record::class, Budget::class], version = 1, exportSchema = false)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun recordDao(): RecordDao
    abstract fun budgetDao(): BudgetDao
    abstract fun categoryDao(): CategoryDao

    // 单例模式
    companion object {
        @Volatile
        private var INSTANCE: FinanceDatabase? = null

        fun getDatabase(context: Context): FinanceDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FinanceDatabase::class.java,
                    "finance_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}