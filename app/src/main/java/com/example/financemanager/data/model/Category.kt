package com.example.financemanager.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.financemanager.data.model.Record
import com.example.financemanager.data.model.Budget
import com.example.financemanager.data.model.Category

/**
 * 自定义分类实体
 */
@Entity(tableName = "category")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String, // 分类名称（如：餐饮、交通、工资）
    val type: Int, // 0-支出分类，1-收入分类
    val isDefault: Boolean = true // 是否为默认分类
)