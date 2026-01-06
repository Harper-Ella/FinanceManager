package com.example.financemanager.ui.chart

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.financemanager.R
import com.example.financemanager.databinding.ActivityChartBinding
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.utils.ColorTemplate
import com.example.financemanager.viewmodel.ChartViewModel
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.util.Locale

class ChartActivity : AppCompatActivity() {
    private lateinit var binding: ActivityChartBinding
    private lateinit var chartViewModel: ChartViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        chartViewModel = ViewModelProvider(this)[ChartViewModel::class.java]
        observeStatData()
        observeTrendData()

        chartViewModel.loadMonthStat()
        chartViewModel.loadLast7DaysTrend()
    }

    /**
     * 页面返回时，通知主页面刷新（可选：如果需要主动触发）
     */
    override fun onBackPressed() {
        setResult(RESULT_OK) // 标记返回结果为成功，触发主页面刷新
        super.onBackPressed()
    }

    /**
     * 观察收支统计数据（修复类型+资源）
     */
    private fun observeStatData() {
        chartViewModel.statData.observe(this) { stat ->
            // 修复1：使用正确资源名 + 显式指定Locale
            binding.tvTotalIncome.text = getString(
                R.string.total_income,
                String.format(Locale.getDefault(), "%.2f", stat.totalIncome)
            )
            binding.tvTotalExpense.text = getString(
                R.string.total_expense,
                String.format(Locale.getDefault(), "%.2f", stat.totalExpense)
            )
            binding.tvBalance.text = getString(
                R.string.balance,
                String.format(Locale.getDefault(), "%.2f", stat.balance)
            )

            // 修复2：Double转Float（匹配PieEntry）
            val expenseByCategoryFloat = stat.expenseByCategory.mapValues { it.value.toFloat() }
            initPieChart(binding.pieChart, expenseByCategoryFloat)
        }
    }

    /**
     * 观察趋势数据（修复类型不匹配）
     */
    private fun observeTrendData() {
        chartViewModel.trendData.observe(this) { trendData ->
            // 修复3：Float转Double（匹配ChartViewModel.TrendData的类型）
            val incomeListDouble = trendData.incomeList.map { it.toDouble() }
            val expenseListDouble = trendData.expenseList.map { it.toDouble() }

            initLineChart(binding.lineChart, trendData)
        }
    }

    /**
     * 初始化饼图（参数为Float类型）
     */
    private fun initPieChart(pieChart: PieChart, expenseByCategory: Map<String, Float>) {
        val entries = mutableListOf<PieEntry>()
        expenseByCategory.forEach { (category, amount) ->
            // 修复4：PieEntry接收Float
            entries.add(PieEntry(amount, category))
        }

        val dataSet = PieDataSet(entries, "支出分类")
        dataSet.colors = ColorTemplate.COLORFUL_COLORS.toList()
        dataSet.valueTextSize = 12f

        val data = PieData(dataSet)
        pieChart.apply {
            this.data = data
            legend.isEnabled = true
            description.isEnabled = false
            centerText = "支出分布"
            setCenterTextSize(16f)
            invalidate()
        }
    }

    /**
     * 初始化折线图（修复Double转Float）
     */
    private fun initLineChart(lineChart: LineChart, trendData: ChartViewModel.TrendData) {
        // 收入折线（Double转Float）
        val incomeEntries = mutableListOf<Entry>()
        trendData.dates.forEachIndexed { index, _ ->
            incomeEntries.add(Entry(index.toFloat(), trendData.incomeList[index].toFloat()))
        }
        val incomeDataSet = LineDataSet(incomeEntries, "收入").apply {
            color = android.graphics.Color.parseColor("#4CAF50")
            lineWidth = 2f
            circleRadius = 4f
            setDrawValues(false)
        }

        // 支出折线（Double转Float）
        val expenseEntries = mutableListOf<Entry>()
        trendData.dates.forEachIndexed { index, _ ->
            expenseEntries.add(Entry(index.toFloat(), trendData.expenseList[index].toFloat()))
        }
        val expenseDataSet = LineDataSet(expenseEntries, "支出").apply {
            color = android.graphics.Color.parseColor("#F44336")
            lineWidth = 2f
            circleRadius = 4f
            setDrawValues(false)
        }

        val data = LineData(incomeDataSet, expenseDataSet)
        lineChart.apply {
            this.data = data
            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(trendData.dates)
                granularity = 1f
                isGranularityEnabled = true
            }
            axisLeft.setDrawGridLines(false)
            axisRight.isEnabled = false
            legend.isEnabled = true
            description.isEnabled = false
            invalidate()
        }
    }
}