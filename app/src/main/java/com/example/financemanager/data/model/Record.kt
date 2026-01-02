package com.example.financemanager.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date
import com.example.financemanager.data.model.Record
import com.example.financemanager.data.model.Budget
import com.example.financemanager.data.model.Category

// 记账记录表
@Entity(tableName = "record")
data class Record(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Float, // 金额
    val type: Int, // 类型：0-支出，1-收入
    val category: String, // 分类（自定义）
    val remark: String, // 备注
    val recordTime: Date, // 记账时间
    val month: String, // 月份（格式：2025-12）
    val createTime: Date = Date() // 创建时间
)