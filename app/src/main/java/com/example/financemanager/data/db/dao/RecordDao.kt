package com.example.financemanager.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.financemanager.data.model.Record
import java.util.Date

@Dao
interface RecordDao {
    // 插入记账记录，返回插入的ID（Long类型）
    @Insert
    suspend fun insertRecord(record: Record): Long

    // 根据月份查询记录，返回List<Record>
    @Query("SELECT * FROM record WHERE month = :month")
    suspend fun getRecordsByMonth(month: String): List<Record>

    // 根据时间段查询记录，返回List<Record>
    @Query("SELECT * FROM record WHERE recordTime BETWEEN :start AND :end")
    suspend fun getRecordsByTime(start: Date, end: Date): List<Record>

    // 查询所有记录，返回List<Record>
    @Query("SELECT * FROM record ORDER BY recordTime DESC")
    suspend fun getAllRecords(): List<Record>
}