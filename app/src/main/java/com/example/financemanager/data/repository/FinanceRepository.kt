package com.example.financemanager.data.repository

import com.example.financemanager.App
import com.example.financemanager.data.db.dao.BudgetDao
import com.example.financemanager.data.db.dao.CategoryDao
import com.example.financemanager.data.db.dao.RecordDao
import com.example.financemanager.data.model.Budget
import com.example.financemanager.data.model.Category
import com.example.financemanager.data.model.Record
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date

/**
 * 仓库层：统一管理本地数据库和网络数据的访问
 */
class FinanceRepository {
    // 获取DAO实例
    private val recordDao: RecordDao = App.instance.database.recordDao()
    private val budgetDao: BudgetDao = App.instance.database.budgetDao()
    private val categoryDao: CategoryDao = App.instance.database.categoryDao()

    // ====================== 记账记录相关 ======================
    // 显式声明返回类型Long
    suspend fun insertRecord(record: Record): Long = withContext(Dispatchers.IO) {
        recordDao.insertRecord(record)
    }
    suspend fun updateRecord(record: Record): Int = withContext(Dispatchers.IO) {
        recordDao.updateRecord(record)
    }

    suspend fun deleteRecord(record: Record): Int = withContext(Dispatchers.IO) {
        recordDao.deleteRecord(record)
    }

    suspend fun deleteRecordById(recordId: Long): Int = withContext(Dispatchers.IO) {
        recordDao.deleteRecordById(recordId)
    }
    // 显式声明返回类型List<Record>
    suspend fun getRecordsByMonth(month: String): List<Record> = withContext(Dispatchers.IO) {
        recordDao.getRecordsByMonth(month)
    }

    // 显式声明返回类型List<Record>
    suspend fun getRecordsByTime(start: Date, end: Date): List<Record> = withContext(Dispatchers.IO) {
        recordDao.getRecordsByTime(start, end)
    }

    // 显式声明返回类型List<Record>
    suspend fun getAllRecords(): List<Record> = withContext(Dispatchers.IO) {
        recordDao.getAllRecords()
    }

    // ====================== 预算相关 ======================
    suspend fun insertBudget(budget: Budget): Long = withContext(Dispatchers.IO) {
        budgetDao.insertBudget(budget)
    }

    suspend fun getBudgetByMonth(month: String): Budget? = withContext(Dispatchers.IO) {
        budgetDao.getBudgetByMonth(month)
    }

    suspend fun updateBudgetUsedAmount(month: String, usedAmount: Float): Int = withContext(Dispatchers.IO) {
        budgetDao.updateUsedAmount(month, usedAmount)
    }
    suspend fun updateBudget(budget: Budget): Int = withContext(Dispatchers.IO) {
        budgetDao.updateBudget(budget)
    }
    suspend fun addBudgetUsedAmount(month: String, addAmount: Float): Int = withContext(Dispatchers.IO) {
        // 先查询当前预算
        val currentBudget = budgetDao.getBudgetByMonth(month)
        return@withContext if (currentBudget != null) {
            // 累加已用金额
            val newUsedAmount = currentBudget.usedAmount + addAmount
            budgetDao.updateUsedAmount(month, newUsedAmount)
        } else {
            // 无预算时返回0（或可选择自动创建默认预算）
            0
        }
    }
    // ====================== 分类相关 ======================
    suspend fun insertCategory(category: Category): Long = withContext(Dispatchers.IO) {
        categoryDao.insertCategory(category)
    }

    suspend fun getExpenseCategories(): List<Category> = withContext(Dispatchers.IO) {
        categoryDao.getCategoriesByType(0) // 0=支出
    }

    suspend fun getIncomeCategories(): List<Category> = withContext(Dispatchers.IO) {
        categoryDao.getCategoriesByType(1) // 1=收入
    }
}