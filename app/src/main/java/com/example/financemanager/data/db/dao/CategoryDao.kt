package com.example.financemanager.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.financemanager.data.model.Category

@Dao
interface CategoryDao {
    // @Insert默认返回Long（插入的ID）
    @Insert
    suspend fun insertCategory(category: Category): Long


    @Query("SELECT * FROM category WHERE type = :type ORDER BY isDefault DESC")
    suspend fun getCategoriesByType(type: Int): List<Category>

    @Query("DELETE FROM category WHERE id = :id")
    suspend fun deleteCategory(id: Long): Int
}