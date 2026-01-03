package com.example.financemanager.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.financemanager.R
import com.example.financemanager.databinding.ActivityMainBinding
import com.example.financemanager.ui.budget.BudgetSettingActivity
import com.example.financemanager.ui.chart.ChartActivity
import com.example.financemanager.ui.export.ExportActivity
import com.example.financemanager.ui.ocr.OCRActivity
import com.example.financemanager.ui.record.AddRecordActivity
import com.example.financemanager.ui.record.RecordListActivity
import com.example.financemanager.ui.exchange.ExchangeActivity
import com.example.financemanager.utils.ToastUtils
import com.example.financemanager.viewmodel.BudgetViewModel
import com.example.financemanager.viewmodel.ChartViewModel

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var budgetViewModel: BudgetViewModel
    private lateinit var chartViewModel: ChartViewModel

    // 更多功能列表数据
    private val moreFunctions = listOf(
        FunctionItem("预算设置", R.drawable.ic_budget) { openBudgetSetting() }, // 统一跳转方法
        FunctionItem("记账记录", R.drawable.ic_record_list) { startActivity(Intent(this, RecordListActivity::class.java)) },
        FunctionItem("数据导出", R.drawable.ic_export) { startActivity(Intent(this, ExportActivity::class.java)) },
        FunctionItem("汇率换算", R.drawable.ic_exchange) { startActivity(Intent(this, ExchangeActivity::class.java)) }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initViewModels()
        initRecyclerView()
        observeData()
    }

    private fun initViewModels() {
        budgetViewModel = ViewModelProvider(this)[BudgetViewModel::class.java]
        chartViewModel = ViewModelProvider(this)[ChartViewModel::class.java]
    }

    private fun initRecyclerView() {
        // 修复：变量名改为val（不可变），符合kotlin规范
        val adapter = MoreFunctionAdapter(moreFunctions)
        binding.rvMoreFunctions.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            this.adapter = adapter
            addItemDecoration(DividerItemDecoration(this@MainActivity, LinearLayoutManager.VERTICAL))
        }
    }

    // 统一的预算设置页面跳转方法（复用）
    private fun openBudgetSetting() {
        try {
            startActivity(Intent(this, BudgetSettingActivity::class.java))
        } catch (e: Exception) {
            ToastUtils.showShort("打开预算设置失败：${e.message ?: "未知错误"}")
            e.printStackTrace()
        }
    }

    private fun observeData() {
        // 加载预算数据
        budgetViewModel.loadCurrentMonthBudget()
        budgetViewModel.currentBudget.observe(this) { budget ->
            budget?.let {
                binding.tvBudgetStatus.text = "本月预算：¥${it.totalBudget}（已用¥${it.usedAmount}）"
                // 超支提醒
                if (budgetViewModel.isOverBudget.value == true) {
                    ToastUtils.showShort("本月预算已超支！")
                }
            } ?: run {
                // 空值兜底：无预算时显示默认文案
                binding.tvBudgetStatus.text = "本月预算：未设置"
            }
        }

        // 加载收支统计（计算余额）
        chartViewModel.loadMonthStat()
        chartViewModel.statData.observe(this) { stat ->
            stat?.let {
                binding.tvBalance.text = "¥${"%.2f".format(it.balance)}"
            } ?: run {
                binding.tvBalance.text = "¥0.00"
            }
        }
    }

    // 快捷功能点击事件（XML中绑定的方法）
    fun onAddRecordClick(view: android.view.View) {
        startActivity(Intent(this, AddRecordActivity::class.java))
    }

    fun onChartClick(view: android.view.View) {
        startActivity(Intent(this, ChartActivity::class.java))
    }

    fun onOcrClick(view: android.view.View) {
        startActivity(Intent(this, OCRActivity::class.java))
    }

    fun onExchangeClick(view: android.view.View) {
        startActivity(Intent(this, ExchangeActivity::class.java))
    }

    // 新增：XML中绑定的预算设置点击方法（可选）
    fun onBudgetSettingClick(view: android.view.View) {
        openBudgetSetting()
    }

    // 功能列表项数据类
    data class FunctionItem(
        val name: String,
        val iconRes: Int,
        val onClick: () -> Unit
    )

    // 功能列表适配器
    inner class MoreFunctionAdapter(private val data: List<FunctionItem>) :
        androidx.recyclerview.widget.RecyclerView.Adapter<MoreFunctionAdapter.ViewHolder>() {

        inner class ViewHolder(itemView: android.view.View) :
            androidx.recyclerview.widget.RecyclerView.ViewHolder(itemView) {
            val ivIcon: android.widget.ImageView = itemView.findViewById(R.id.iv_function_icon)
            val tvName: android.widget.TextView = itemView.findViewById(R.id.tv_function_name)
        }

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
            val view = android.view.LayoutInflater.from(parent.context)
                .inflate(R.layout.item_more_function, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = data[position]
            holder.ivIcon.setImageResource(item.iconRes)
            holder.tvName.text = item.name
            holder.itemView.setOnClickListener { item.onClick() }
        }

        override fun getItemCount(): Int = data.size
    }
}