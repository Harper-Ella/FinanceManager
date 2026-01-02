package com.example.financemanager.data.db

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import android.content.Context
import com.example.financemanager.data.model.Budget
import com.example.financemanager.data.model.Record
import com.example.financemanager.data.model.Category // 新增：导入 Category 实体
import com.example.financemanager.data.db.dao.BudgetDao
import com.example.financemanager.data.db.dao.CategoryDao
import com.example.financemanager.data.db.dao.RecordDao
import com.example.financemanager.data.db.DateConverter
// 核心修改：entities 列表添加 Category::class
@Database(entities = [Record::class, Budget::class, Category::class], version = 1, exportSchema = false)
@TypeConverters(DateConverter::class)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun recordDao(): RecordDao
    abstract fun budgetDao(): BudgetDao
    abstract fun categoryDao(): CategoryDao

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