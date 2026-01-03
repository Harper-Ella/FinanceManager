package com.example.financemanager.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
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

    // 新增：新版Activity Result Launcher
    private lateinit var budgetResultLauncher: ActivityResultLauncher<Intent>
    private lateinit var ocrResultLauncher: ActivityResultLauncher<Intent>
    private lateinit var recordResultLauncher: ActivityResultLauncher<Intent>

    // 核心修改：移除更多功能列表中的“预算设置”和“汇率换算”，避免重复
    private val moreFunctions = listOf(
        FunctionItem("记账记录", R.drawable.ic_record_list) { startActivity(Intent(this, RecordListActivity::class.java)) },
        FunctionItem("数据导出", R.drawable.ic_export) { startActivity(Intent(this, ExportActivity::class.java)) }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initViewModels()
        initRecyclerView()
        // 初始化Result Launcher（必须在onCreate中）
        initResultLaunchers()
        observeData()
        // 新增：强制刷新预算数据（避免数据加载延迟）
        binding.tvBudgetStatus.post {
            budgetViewModel.loadCurrentMonthBudget()
        }
    }

    private fun initViewModels() {
        budgetViewModel = ViewModelProvider(this)[BudgetViewModel::class.java]
        chartViewModel = ViewModelProvider(this)[ChartViewModel::class.java]
    }

    private fun initRecyclerView() {
        val adapter = MoreFunctionAdapter(moreFunctions)
        binding.rvMoreFunctions.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            this.adapter = adapter
            addItemDecoration(DividerItemDecoration(this@MainActivity, LinearLayoutManager.VERTICAL))
        }
    }

    // 初始化新版Result Launcher（核心修复：移除已用金额显示）
    private fun initResultLaunchers() {
        // 预算设置返回后刷新
        budgetResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                println("📌 预算设置返回，刷新预算数据") // 日志：验证是否触发
                // 强制刷新+重新赋值（仅显示总预算）
                budgetViewModel.loadCurrentMonthBudget()
                binding.tvBudgetStatus.post {
                    budgetViewModel.currentBudget.value?.let {
                        val total = String.format("%.2f", it.totalBudget)
                        binding.tvBudgetStatus.text = "本月预算：¥$total" // 移除已用金额
                    } ?: run {
                        binding.tvBudgetStatus.text = "本月预算：未设置"
                    }
                }
            }
        }

        // OCR记账返回后刷新
        ocrResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                println("📌 OCR记账返回，刷新预算+余额") // 日志：验证是否触发
                budgetViewModel.loadCurrentMonthBudget()
                chartViewModel.loadMonthStat()
            }
        }

        // 手动记账返回后刷新
        recordResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                println("📌 手动记账返回，刷新预算+余额") // 日志：验证是否触发
                budgetViewModel.loadCurrentMonthBudget()
                chartViewModel.loadMonthStat()
            }
        }
    }

    // 统一跳转：使用新版Launcher
    private fun openBudgetSetting() {
        try {
            val intent = Intent(this, BudgetSettingActivity::class.java)
            budgetResultLauncher.launch(intent) // 替换startActivityForResult
        } catch (e: Exception) {
            ToastUtils.showShort("打开预算设置失败：${e.message ?: "未知错误"}")
            e.printStackTrace()
        }
    }

    private fun observeData() {
        // 加载预算数据（核心修改：移除已用金额显示）
        budgetViewModel.loadCurrentMonthBudget()
        budgetViewModel.currentBudget.observe(this) { budget ->
            budget?.let {
                // 格式化金额显示（仅保留总预算）
                val total = String.format("%.2f", it.totalBudget)
                // 强制更新UI（仅显示总预算，移除已用金额）
                binding.tvBudgetStatus.text = "本月预算：¥$total"
                println("📌 预算数据更新：总预算=$total") // 日志：验证数据是否变化

                if (budgetViewModel.isOverBudget.value == true) {
                    ToastUtils.showShort("本月预算已超支！")
                }
            } ?: run {
                binding.tvBudgetStatus.text = "本月预算：未设置"
                println("📌 无预算数据") // 日志：验证无数据场景
            }
        }

        // 加载收支统计
        chartViewModel.loadMonthStat()
        chartViewModel.statData.observe(this) { stat ->
            stat?.let {
                binding.tvBalance.text = "¥${"%.2f".format(it.balance)}"
            } ?: run {
                binding.tvBalance.text = "¥0.00"
            }
        }
    }

    // 快捷功能点击事件：使用新版Launcher
    fun onAddRecordClick(view: android.view.View) {
        val intent = Intent(this, AddRecordActivity::class.java)
        recordResultLauncher.launch(intent)
    }

    fun onChartClick(view: android.view.View) {
        startActivity(Intent(this, ChartActivity::class.java))
    }

    fun onOcrClick(view: android.view.View) {
        val intent = Intent(this, OCRActivity::class.java)
        ocrResultLauncher.launch(intent)
    }

    fun onExchangeClick(view: android.view.View) {
        startActivity(Intent(this, ExchangeActivity::class.java))
    }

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