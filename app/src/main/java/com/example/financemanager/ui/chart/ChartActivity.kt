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
import android.graphics.Color // 导入Color类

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

    // 修复：重写已弃用方法的标注
    @Deprecated("Deprecated in Java", ReplaceWith("super.onBackPressed()"))
    override fun onBackPressed() {
        setResult(RESULT_OK)
        super.onBackPressed()
    }

    /**
     * 观察收支统计（包含小票支出的饼图展示）
     */
    private fun observeStatData() {
        chartViewModel.statData.observe(this) { stat ->
            // 格式化显示金额（保留2位小数）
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

            // 转换为Float（适配PieEntry），保留小票支出分类
            val expenseByCategoryFloat = stat.expenseByCategory.mapValues { it.value.toFloat() }
            initPieChart(binding.pieChart, expenseByCategoryFloat)
        }
    }

    /**
     * 观察趋势数据（包含小票支出的折线图展示）
     */
    private fun observeTrendData() {
        chartViewModel.trendData.observe(this) { trendData ->
            initLineChart(binding.lineChart, trendData)
        }
    }

    /**
     * 初始化饼图（显示小票支出分类）
     */
    private fun initPieChart(pieChart: PieChart, expenseByCategory: Map<String, Float>) {
        val entries = mutableListOf<PieEntry>()
        // 遍历所有支出分类（包含小票支出）
        expenseByCategory.forEach { (category, amount) ->
            if (amount > 0) { // 过滤金额为0的分类（优化显示）
                entries.add(PieEntry(amount, category))
            }
        }

        val dataSet = PieDataSet(entries, "支出分类")
        // 修复：显式指定类型，解决类型推断错误
        dataSet.colors = (ColorTemplate.COLORFUL_COLORS + ColorTemplate.MATERIAL_COLORS + ColorTemplate.VORDIPLOM_COLORS).toList()
        dataSet.valueTextSize = 12f
        dataSet.valueTextColor = Color.BLACK // 数值文字颜色

        val data = PieData(dataSet)
        pieChart.apply {
            this.data = data
            legend.isEnabled = true
            legend.textSize = 10f // 图例文字大小
            legend.verticalAlignment = com.github.mikephil.charting.components.Legend.LegendVerticalAlignment.BOTTOM
            legend.horizontalAlignment = com.github.mikephil.charting.components.Legend.LegendHorizontalAlignment.CENTER
            legend.orientation = com.github.mikephil.charting.components.Legend.LegendOrientation.HORIZONTAL
            legend.setDrawInside(false)
            description.isEnabled = false
            centerText = "支出分布" // 明确标注包含小票支出
            setCenterTextSize(16f)
            setUsePercentValues(false) // 显示实际金额而非百分比
            invalidate() // 刷新图表
        }
    }

    /**
     * 初始化折线图（包含小票支出的每日支出）
     */
    private fun initLineChart(lineChart: LineChart, trendData: ChartViewModel.TrendData) {
        // 收入折线
        val incomeEntries = mutableListOf<Entry>()
        trendData.dates.forEachIndexed { index, _ ->
            incomeEntries.add(Entry(index.toFloat(), trendData.incomeList[index].toFloat()))
        }
        val incomeDataSet = LineDataSet(incomeEntries, "收入").apply {
            color = Color.parseColor("#4CAF50")
            lineWidth = 2f
            circleRadius = 4f
            setDrawValues(false)
        }

        // 支出折线
        val expenseEntries = mutableListOf<Entry>()
        trendData.dates.forEachIndexed { index, _ ->
            expenseEntries.add(Entry(index.toFloat(), trendData.expenseList[index].toFloat()))
        }
        val expenseDataSet = LineDataSet(expenseEntries, "支出（含小票）").apply {
            color = Color.parseColor("#F44336")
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
                labelRotationAngle = -45f // 日期文字旋转，避免重叠
            }
            axisLeft.apply {
                setDrawGridLines(true)
                gridColor = Color.LTGRAY
            }
            axisRight.isEnabled = false
            legend.isEnabled = true
            description.isEnabled = false
            invalidate() // 刷新图表
        }
    }
}