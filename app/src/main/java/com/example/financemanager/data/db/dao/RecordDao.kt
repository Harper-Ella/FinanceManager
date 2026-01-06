package com.example.financemanager.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.financemanager.data.model.Record
import java.util.Date

/**
 * 记账记录DAO：定义记录表的数据库操作接口
 * 所有方法均为suspend，确保在协程中执行
 */
@Dao
interface RecordDao {
    /**
     * 插入单条记账记录
     * @param record 记录实体
     * @return 插入成功返回主键ID，失败抛出异常（上层Repository捕获）
     */
    @Insert
    suspend fun insertRecord(record: Record): Long

    /**
     * 更新记账记录（根据主键id匹配）
     * @param record 记录实体（必须包含主键id）
     * @return 受影响的行数（1=更新成功，0=无匹配数据）
     */
    @Update
    suspend fun updateRecord(record: Record): Int

    /**
     * 删除指定记账记录（根据实体匹配）
     * @param record 记录实体
     * @return 受影响的行数（1=删除成功，0=无匹配数据）
     */
    @Delete
    suspend fun deleteRecord(record: Record): Int

    /**
     * 根据ID删除记账记录
     * @param recordId 记录主键ID
     * @return 受影响的行数（1=删除成功，0=无匹配数据）
     */
    @Query("DELETE FROM record WHERE id = :recordId")
    suspend fun deleteRecordById(recordId: Long): Int

    /**
     * 根据月份查询记账记录
     * @param month 月份（格式：yyyy-MM）
     * @return 该月所有记录（按时间倒序排列），无数据返回空列表
     */
    @Query("SELECT * FROM record WHERE month = :month ORDER BY recordTime DESC")
    suspend fun getRecordsByMonth(month: String): List<Record>

    /**
     * 根据时间段查询记账记录
     * @param start 开始时间
     * @param end 结束时间
     * @return 时间段内的所有记录（按时间倒序排列），无数据返回空列表
     */
    @Query("SELECT * FROM record WHERE recordTime BETWEEN :start AND :end ORDER BY recordTime DESC")
    suspend fun getRecordsByTime(start: Date, end: Date): List<Record>

    /**
     * 查询所有记账记录
     * @return 所有记录（按时间倒序排列），无数据返回空列表
     */
    @Query("SELECT * FROM record ORDER BY recordTime DESC")
    suspend fun getAllRecords(): List<Record>
}