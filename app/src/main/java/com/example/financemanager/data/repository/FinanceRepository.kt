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
import kotlin.math.max

/**
 * 财务数据仓库层：统一封装本地数据库的CRUD操作，对外提供简洁的业务接口
 * 所有操作均通过IO协程调度器执行，避免阻塞主线程
 */
class FinanceRepository {
    // 依赖注入DAO实例（建议通过构造函数注入，此处保留原有写法）
    private val recordDao: RecordDao = App.instance.database.recordDao()
    private val budgetDao: BudgetDao = App.instance.database.budgetDao()
    private val categoryDao: CategoryDao = App.instance.database.categoryDao()

    // ====================== 记账记录相关 ======================
    /**
     * 插入单条记账记录
     * @param record 待插入的记录实体
     * @return 插入成功返回记录ID（Long），失败返回-1
     */
    suspend fun insertRecord(record: Record): Long = withContext(Dispatchers.IO) {
        try {
            recordDao.insertRecord(record)
        } catch (e: Exception) {
            e.printStackTrace()
            -1L
        }
    }

    /**
     * 更新单条记账记录
     * @param record 待更新的记录实体（需包含主键ID）
     * @return 受影响的行数（Int），0表示未更新
     */
    suspend fun updateRecord(record: Record): Int = withContext(Dispatchers.IO) {
        try {
            recordDao.updateRecord(record)
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }

    /**
     * 删除单条记账记录（通过实体）
     * @param record 待删除的记录实体
     * @return 受影响的行数（Int），0表示未删除
     */
    suspend fun deleteRecord(record: Record): Int = withContext(Dispatchers.IO) {
        try {
            recordDao.deleteRecord(record)
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }

    /**
     * 根据ID删除记账记录
     * @param recordId 记录ID
     * @return 受影响的行数（Int），0表示未删除
     */
    suspend fun deleteRecordById(recordId: Long): Int = withContext(Dispatchers.IO) {
        try {
            recordDao.deleteRecordById(recordId)
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }

    /**
     * 根据月份查询记账记录
     * @param month 月份（格式建议：yyyy-MM）
     * @return 该月所有记录列表（空列表表示无数据）
     */
    suspend fun getRecordsByMonth(month: String): List<Record> = withContext(Dispatchers.IO) {
        try {
            recordDao.getRecordsByMonth(month)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * 根据时间段查询记账记录
     * @param start 开始时间
     * @param end 结束时间
     * @return 时间段内的记录列表（空列表表示无数据）
     */
    suspend fun getRecordsByTime(start: Date, end: Date): List<Record> = withContext(Dispatchers.IO) {
        try {
            recordDao.getRecordsByTime(start, end)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * 查询所有记账记录
     * @return 所有记录列表（空列表表示无数据）
     */
    suspend fun getAllRecords(): List<Record> = withContext(Dispatchers.IO) {
        try {
            recordDao.getAllRecords()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // ====================== 预算相关 ======================
    /**
     * 插入单条预算记录
     * @param budget 待插入的预算实体
     * @return 插入成功返回预算ID（Long），失败返回-1
     */
    suspend fun insertBudget(budget: Budget): Long = withContext(Dispatchers.IO) {
        try {
            budgetDao.insertBudget(budget)
        } catch (e: Exception) {
            e.printStackTrace()
            -1L
        }
    }

    /**
     * 根据月份查询预算
     * @param month 月份（格式建议：yyyy-MM）
     * @return 预算实体（null表示无数据）
     */
    suspend fun getBudgetByMonth(month: String): Budget? = withContext(Dispatchers.IO) {
        try {
            budgetDao.getBudgetByMonth(month)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 直接更新预算已用金额
     * @param month 月份（格式建议：yyyy-MM）
     * @param usedAmount 新的已用金额
     * @return 受影响的行数（Int），0表示未更新
     */
    suspend fun updateBudgetUsedAmount(month: String, usedAmount: Float): Int = withContext(Dispatchers.IO) {
        try {
            // 确保已用金额非负
            val finalUsedAmount = max(0f, usedAmount)
            budgetDao.updateUsedAmount(month, finalUsedAmount)
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }

    /**
     * 更新整个预算实体
     * @param budget 待更新的预算实体（需包含主键ID）
     * @return 受影响的行数（Int），0表示未更新
     */
    suspend fun updateBudget(budget: Budget): Int = withContext(Dispatchers.IO) {
        try {
            // 确保已用金额非负
            val safeBudget = budget.copy(usedAmount = max(0f, budget.usedAmount))
            budgetDao.updateBudget(safeBudget)
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }

    /**
     * 累加预算已用金额
     * @param month 月份（格式建议：yyyy-MM）
     * @param addAmount 要累加的金额（可正可负，代表消费/退款）
     * @return 受影响的行数（Int），0表示无对应预算或更新失败
     */
    suspend fun addBudgetUsedAmount(month: String, addAmount: Float): Int = withContext(Dispatchers.IO) {
        try {
            val currentBudget = budgetDao.getBudgetByMonth(month)
            if (currentBudget != null) {
                // 累加后确保金额非负
                val newUsedAmount = max(0f, currentBudget.usedAmount + addAmount)
                budgetDao.updateUsedAmount(month, newUsedAmount)
            } else {
                0 // 无预算记录
            }
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }

    // ====================== 分类相关 ======================
    /**
     * 插入分类
     * @param category 待插入的分类实体
     * @return 插入成功返回分类ID（Long），失败返回-1
     */
    suspend fun insertCategory(category: Category): Long = withContext(Dispatchers.IO) {
        try {
            categoryDao.insertCategory(category)
        } catch (e: Exception) {
            e.printStackTrace()
            -1L
        }
    }

    /**
     * 获取所有支出分类（类型0）
     * @return 支出分类列表（空列表表示无数据）
     */
    suspend fun getExpenseCategories(): List<Category> = withContext(Dispatchers.IO) {
        try {
            categoryDao.getCategoriesByType(0)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * 获取所有收入分类（类型1）
     * @return 收入分类列表（空列表表示无数据）
     */
    suspend fun getIncomeCategories(): List<Category> = withContext(Dispatchers.IO) {
        try {
            categoryDao.getCategoriesByType(1)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}