package com.example.financemanager.data.db

import androidx.room.TypeConverter
import java.util.Date


object DateConverter {
    // 将 Date 转换为 Long（时间戳）存入数据库
    @TypeConverter
    fun fromDateToLong(date: Date?): Long? {
        return date?.time
    }

    // 将 Long（时间戳）转换为 Date 从数据库读取
    @TypeConverter
    fun fromLongToDate(timestamp: Long?): Date? {
        return timestamp?.let { Date(it) }
    }
}