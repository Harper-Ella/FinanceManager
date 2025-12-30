package com.example.financemanager.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.financemanager.data.model.Record
import java.util.Date

@Dao
interface RecordDao {
    // 插入记账记录
    @Insert
    suspend fun insertRecord(record: Record)

    // 查询指定时间段的记录
    @Query("SELECT * FROM record WHERE time BETWEEN :start AND :end ORDER BY time DESC")
    suspend fun getRecordsByTime(start: Date, end: Date): List<Record>

    // 查询当月所有记录
    @Query("SELECT * FROM record WHERE strftime('%Y-%m', time/1000, 'unixepoch') = :month ORDER BY time DESC")
    suspend fun getRecordsByMonth(month: String): List<Record>

    // 查询所有记录
    @Query("SELECT * FROM record ORDER BY time DESC")
    suspend fun getAllRecords(): List<Record>
}