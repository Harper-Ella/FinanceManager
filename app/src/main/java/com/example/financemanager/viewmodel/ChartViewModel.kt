package com.example.financemanager.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financemanager.data.model.Record
import com.example.financemanager.data.repository.FinanceRepository
import com.example.financemanager.utils.DateUtils
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

class ChartViewModel : ViewModel() {
    private val repository = FinanceRepository()

    // 收支统计数据（将Float改为Double，匹配Record的amount类型）
    data class IncomeExpenseStat(
        val totalIncome: Double,      // 总收入
        val totalExpense: Double,     // 总支出
        val balance: Double,          // 结余（收入-支出）
        val expenseByCategory: Map<String, Double> // 支出分类统计
    )

    // 趋势数据（将Float改为Double）
    data class TrendData(
        val dates: List<String>,     // 日期列表
        val incomeList: List<Double>, // 每日收入
        val expenseList: List<Double> // 每日支出
    )

    // 统计数据LiveData（类型同步改为Double）
    private val _statData = MutableLiveData<IncomeExpenseStat>()
    val statData: LiveData<IncomeExpenseStat> = _statData

    // 趋势数据LiveData（类型同步改为Double）
    private val _trendData = MutableLiveData<TrendData>()
    val trendData: LiveData<TrendData> = _trendData

    /**
     * 加载指定月份的收支统计（默认当前月）
     */
    fun loadMonthStat(month: String = DateUtils.getCurrentMonth()) {
        viewModelScope.launch {
            val startDate = DateUtils.getMonthStartDate(month)
            val endDate = DateUtils.getMonthEndDate(month)
            val records = repository.getRecordsByTime(startDate, endDate)
            calculateStatData(records)
        }
    }

    /**
     * 加载近7天的收支趋势数据
     */
    fun loadLast7DaysTrend() {
        viewModelScope.launch {
            val startDate = DateUtils.getLast7DaysStartDate()
            val endDate = Date()
            val records = repository.getRecordsByTime(startDate, endDate)
            calculateTrendData(records, startDate, endDate)
        }
    }

    /**
     * 计算收支统计数据（饼图用）
     */
    private fun calculateStatData(records: List<Record>) {
        var totalIncome = 0.0 // 改为Double
        var totalExpense = 0.0 // 改为Double
        val expenseByCategory = mutableMapOf<String, Double>()

        records.forEach { record ->
            when (record.type) {
                1 -> totalIncome += record.amount // 直接用Double的+=
                0 -> { // 支出
                    totalExpense += record.amount
                    expenseByCategory[record.category] = expenseByCategory.getOrDefault(record.category, 0.0) + record.amount
                }
            }
        }

        _statData.postValue(
            IncomeExpenseStat(
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                balance = totalIncome - totalExpense,
                expenseByCategory = expenseByCategory
            )
        )
    }

    /**
     * 计算近7天趋势数据（折线图用）
     */
    private fun calculateTrendData(records: List<Record>, startDate: Date, endDate: Date) {
        val dates = mutableListOf<String>()
        val incomeList = mutableListOf<Double>() // 改为Double
        val expenseList = mutableListOf<Double>() // 改为Double

        // 生成日期列表（从startDate到endDate）
        val calendar = Calendar.getInstance().apply { time = startDate }
        while (!calendar.time.after(endDate)) {
            dates.add(DateUtils.formatDate(calendar.time, DateUtils.DATE_FORMAT))
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        // 初始化每日收支为0.0
        repeat(dates.size) {
            incomeList.add(0.0)
            expenseList.add(0.0)
        }

        // 统计每日收支
        records.forEach { record ->
            val recordDateStr = DateUtils.formatDate(record.recordTime, DateUtils.DATE_FORMAT)
            val index = dates.indexOf(recordDateStr)
            if (index != -1) {
                when (record.type) {
                    1 -> incomeList[index] += record.amount // Double的+=
                    0 -> expenseList[index] += record.amount // Double的+=
                }
            }
        }

        _trendData.postValue(
            TrendData(
                dates = dates,
                incomeList = incomeList,
                expenseList = expenseList
            )
        )
    }
}