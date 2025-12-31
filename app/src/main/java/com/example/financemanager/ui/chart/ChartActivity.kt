package com.example.financemanager.ui.chart

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.financemanager.databinding.ActivityChartBinding
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.utils.ColorTemplate
import com.example.financemanager.viewmodel.ChartViewModel

private var ChartActivity.centerTextSize: Float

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

        // 加载数据
        chartViewModel.loadMonthStat()
        chartViewModel.loadLast7DaysTrend()
    }

    /**
     * 观察收支统计数据（饼图）
     */
    private fun observeStatData() {
        chartViewModel.statData.observe(this) { stat ->
            // 更新统计文本
            binding.tvTotalIncome.text = "¥${"%.2f".format(stat.totalIncome)}"
            binding.tvTotalExpense.text = "¥${"%.2f".format(stat.totalExpense)}"
            binding.tvBalance.text = "¥${"%.2f".format(stat.balance)}"

            // 初始化饼图
            initPieChart(binding.pieChart, stat.expenseByCategory)
        }
    }

    /**
     * 观察趋势数据（折线图）
     */
    private fun observeTrendData() {
        chartViewModel.trendData.observe(this) { trendData ->
            initLineChart(binding.lineChart, trendData)
        }
    }

    /**
     * 初始化饼图（支出分类）
     */
    private fun initPieChart(pieChart: PieChart, expenseByCategory: Map<String, Float>) {
        val entries = mutableListOf<PieEntry>()
        expenseByCategory.forEach { (category, amount) ->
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
            centerTextSize = 16f
            invalidate() // 刷新图表
        }
    }

    /**
     * 初始化折线图（近7天趋势）
     */
    private fun initLineChart(lineChart: LineChart, trendData: ChartViewModel.TrendData) {
        // 收入折线
        val incomeEntries = mutableListOf<Entry>()
        trendData.dates.forEachIndexed { index, date ->
            incomeEntries.add(Entry(index.toFloat(), trendData.incomeList[index]))
        }
        val incomeDataSet = LineDataSet(incomeEntries, "收入").apply {
            color = android.graphics.Color.parseColor("#4CAF50")
            lineWidth = 2f
            circleRadius = 4f
            setDrawValues(false)
        }

        // 支出折线
        val expenseEntries = mutableListOf<Entry>()
        trendData.dates.forEachIndexed { index, date ->
            expenseEntries.add(Entry(index.toFloat(), trendData.expenseList[index]))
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
                valueFormatter = com.github.mikephil.charting.formatter.IndexAxisValueFormatter(trendData.dates)
                granularity = 1f
                isGranularityEnabled = true
            }
            axisLeft.setDrawGridLines(false)
            axisRight.isEnabled = false
            legend.isEnabled = true
            description.isEnabled = false
            invalidate() // 刷新图表
        }
    }
}