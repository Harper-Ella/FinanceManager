package com.example.financemanager.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.financemanager.data.model.Record
import java.util.Date

@Dao
interface RecordDao {
    // 插入记账记录，返回插入的ID（Long类型）
    @Insert
    suspend fun insertRecord(record: Record): Long

    // 更新记录
    @Update
    suspend fun updateRecord(record: Record): Int

    // 删除记录
    @Delete
    suspend fun deleteRecord(record: Record): Int

    // 根据ID删除记录
    @Query("DELETE FROM record WHERE id = :recordId")
    suspend fun deleteRecordById(recordId: Long): Int

    // 根据月份查询记录，返回List<Record>
    @Query("SELECT * FROM record WHERE month = :month ORDER BY recordTime DESC")
    suspend fun getRecordsByMonth(month: String): List<Record>

    // 根据时间段查询记录，返回List<Record>
    @Query("SELECT * FROM record WHERE recordTime BETWEEN :start AND :end ORDER BY recordTime DESC")
    suspend fun getRecordsByTime(start: Date, end: Date): List<Record>

    // 查询所有记录，返回List<Record>
    @Query("SELECT * FROM record ORDER BY recordTime DESC")
    suspend fun getAllRecords(): List<Record>
}