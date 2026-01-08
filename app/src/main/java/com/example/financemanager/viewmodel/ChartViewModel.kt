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

    // 收支统计数据（Double类型，匹配Record的amount）
    data class IncomeExpenseStat(
        val totalIncome: Double,
        val totalExpense: Double,
        val balance: Double,
        val expenseByCategory: Map<String, Double> // 包含"小票支出"分类
    )

    // 趋势数据（Double类型）
    data class TrendData(
        val dates: List<String>,
        val incomeList: List<Double>,
        val expenseList: List<Double> // 包含"小票支出"的每日支出总和
    )

    private val _statData = MutableLiveData<IncomeExpenseStat>()
    val statData: LiveData<IncomeExpenseStat> = _statData

    private val _trendData = MutableLiveData<TrendData>()
    val trendData: LiveData<TrendData> = _trendData

    /**
     * 加载指定月份的收支统计（包含小票支出）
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
     * 加载近7天的收支趋势（包含小票支出）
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
     * 计算收支统计（重点：保留"小票支出"分类，不做过滤）
     */
    private fun calculateStatData(records: List<Record>) {
        var totalIncome = 0.0
        var totalExpense = 0.0
        val expenseByCategory = mutableMapOf<String, Double>()

        records.forEach { record ->
            when (record.type) {
                1 -> totalIncome += record.amount // 收入
                0 -> { // 支出（包含小票支出）
                    totalExpense += record.amount
                    // 直接累加小票支出，不做分类过滤
                    val category = record.category.ifEmpty { "未分类" } // 兜底空分类
                    expenseByCategory[category] = expenseByCategory.getOrDefault(category, 0.0) + record.amount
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
     * 计算近7天趋势（包含小票支出的每日支出）
     */
    private fun calculateTrendData(records: List<Record>, startDate: Date, endDate: Date) {
        val dates = mutableListOf<String>()
        val incomeList = mutableListOf<Double>()
        val expenseList = mutableListOf<Double>()

        // 生成日期列表（近7天）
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

        // 统计每日收支（包含小票支出）
        records.forEach { record ->
            val recordDateStr = DateUtils.formatDate(record.recordTime, DateUtils.DATE_FORMAT)
            val index = dates.indexOf(recordDateStr)
            if (index != -1) {
                when (record.type) {
                    1 -> incomeList[index] += record.amount // 收入累加
                    0 -> expenseList[index] += record.amount // 支出累加（包含小票支出）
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