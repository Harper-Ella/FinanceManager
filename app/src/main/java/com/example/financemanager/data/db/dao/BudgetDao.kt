package com.example.financemanager.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.financemanager.data.model.Budget

@Dao
interface BudgetDao {
    // 插入预算，返回插入的ID（Long类型）
    @Insert
    suspend fun insertBudget(budget: Budget): Long

    // 根据月份查询预算，返回Budget?（可能为空）
    @Query("SELECT * FROM budget WHERE month = :month LIMIT 1")
    suspend fun getBudgetByMonth(month: String): Budget?

    // 更新预算已用金额，返回受影响的行数（Int类型）
    @Query("UPDATE budget SET usedAmount = :usedAmount WHERE month = :month")
    suspend fun updateUsedAmount(month: String, usedAmount: Float): Int

    // 新增：更新整个预算实体（根据主键id）
    @Update
    suspend fun updateBudget(budget: Budget): Int
}