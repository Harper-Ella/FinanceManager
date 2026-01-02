package com.example.financemanager.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.financemanager.data.model.Record
import com.example.financemanager.data.model.Budget
import com.example.financemanager.data.model.Category

// 预算表
@Entity(tableName = "budget")
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val month: String, // 月份（格式：2025-12）
    val totalBudget: Float, // 总预算
    val usedAmount: Float = 0f // 已使用金额
)