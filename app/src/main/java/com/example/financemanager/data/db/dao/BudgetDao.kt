package com.example.financemanager.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.financemanager.data.model.Budget

/**
 * 预算DAO：定义预算表的数据库操作接口
 * 所有方法均为suspend，确保在协程中执行
 */
@Dao
interface BudgetDao {
    /**
     * 插入预算记录
     * @param budget 预算实体
     * @return 插入成功返回主键ID，失败抛出异常（上层Repository捕获）
     */
    @Insert
    suspend fun insertBudget(budget: Budget): Long

    /**
     * 根据月份查询预算
     * @param month 月份（格式：yyyy-MM）
     * @return 匹配的预算实体，无数据返回null
     */
    @Query("SELECT * FROM budget WHERE month = :month LIMIT 1")
    suspend fun getBudgetByMonth(month: String): Budget?

    /**
     * 更新指定月份的预算已用金额
     * @param month 月份（格式：yyyy-MM）
     * @param usedAmount 新的已用金额
     * @return 受影响的行数（1=更新成功，0=无匹配数据）
     */
    @Query("UPDATE budget SET usedAmount = :usedAmount WHERE month = :month")
    suspend fun updateUsedAmount(month: String, usedAmount: Float): Int

    /**
     * 更新整个预算实体（根据主键id匹配）
     * @param budget 预算实体（必须包含主键id）
     * @return 受影响的行数（1=更新成功，0=无匹配数据）
     */
    @Update
    suspend fun updateBudget(budget: Budget): Int
}