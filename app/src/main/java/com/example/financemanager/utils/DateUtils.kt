package com.example.financemanager.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    // 格式：2025-12
    val MONTH_FORMAT = SimpleDateFormat("yyyy-MM", Locale.getDefault())
    // 格式：2025-12-31
    val DATE_FORMAT = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    // 格式：2025-12-31 18:30:00
    val DATETIME_FORMAT = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    /**
     * 获取当前月份（yyyy-MM）
     */
    fun getCurrentMonth(): String = MONTH_FORMAT.format(Date())

    /**
     * 获取当前日期（yyyy-MM-dd）
     */
    fun getCurrentDate(): String = DATE_FORMAT.format(Date())

    /**
     * 获取当前时间（yyyy-MM-dd HH:mm:ss）
     */
    fun getCurrentDateTime(): String = DATETIME_FORMAT.format(Date())

    /**
     * Date转字符串（自定义格式）
     */
    fun formatDate(date: Date, format: SimpleDateFormat = DATETIME_FORMAT): String = format.format(date)

    /**
     * 字符串转Date（自定义格式）
     */
    fun parseDate(dateStr: String, format: SimpleDateFormat = DATETIME_FORMAT): Date = format.parse(dateStr)!!

    /**
     * 获取当月第一天的Date
     */
    fun getMonthStartDate(month: String = getCurrentMonth()): Date {
        val calendar = Calendar.getInstance()
        val year = month.split("-")[0].toInt()
        val monthNum = month.split("-")[1].toInt() - 1 // Calendar月份从0开始
        calendar.set(year, monthNum, 1, 0, 0, 0)
        return calendar.time
    }

    /**
     * 获取当月最后一天的Date
     */
    fun getMonthEndDate(month: String = getCurrentMonth()): Date {
        val calendar = Calendar.getInstance()
        val year = month.split("-")[0].toInt()
        val monthNum = month.split("-")[1].toInt() - 1
        calendar.set(year, monthNum, calendar.getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59)
        return calendar.time
    }

    /**
     * 获取近7天的起始时间
     */
    fun getLast7DaysStartDate(): Date {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -6) // 包含今天共7天
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        return calendar.time
    }
}