package com.example.financemanager.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.financemanager.R
import com.example.financemanager.databinding.ActivityMainBinding
import com.example.financemanager.ui.ocr.OCRActivity
import com.example.financemanager.ui.budget.BudgetSettingActivity
import com.example.financemanager.ui.chart.ChartActivity
import com.example.financemanager.ui.export.ExportActivity
import com.example.financemanager.ui.record.AddRecordActivity
import com.example.financemanager.ui.record.RecordListActivity
import com.example.financemanager.ui.exchange.ExchangeActivity
import com.example.financemanager.utils.ToastUtils
import com.example.financemanager.viewmodel.BudgetViewModel
import com.example.financemanager.viewmodel.ChartViewModel
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var budgetViewModel: BudgetViewModel
    private lateinit var chartViewModel: ChartViewModel

    // 新版Activity Result Launcher
    private lateinit var budgetResultLauncher: ActivityResultLauncher<Intent>
    private lateinit var ocrResultLauncher: ActivityResultLauncher<Intent>
    private lateinit var recordResultLauncher: ActivityResultLauncher<Intent>

    // 更多功能列表
    private val moreFunctions = listOf(
        FunctionItem("记账记录", R.drawable.ic_record_list) {
            startActivity(Intent(this, RecordListActivity::class.java).apply {
                putExtra("REFRESH_BALANCE", true)
            })
        },
        FunctionItem("数据导出", R.drawable.ic_export) { startActivity(Intent(this, ExportActivity::class.java)) }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initViewModels()
        initRecyclerView()
        initResultLaunchers()
        observeData()

        // 初始化加载数据
        loadAllData()
    }

    override fun onResume() {
        super.onResume()
        loadAllData()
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

    private fun initResultLaunchers() {
        budgetResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                loadAllData()
            }
        }

        ocrResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                loadAllData()
                // 接收OCR识别结果并提示
                result.data?.let { intent ->
                    val time = intent.getStringExtra("ocr_time")
                    val amount = intent.getStringExtra("ocr_amount")
                    if (time != null && amount != null) {
                        ToastUtils.showShort("识别成功：$time | 金额 $amount")
                    }
                }
            }
        }

        recordResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                loadAllData()
            }
        }
    }

    /**
     * 保存Uri为临时文件（供OCRActivity接收）
     */
    private fun saveUriToTempFile(uri: Uri): String? {
        return try {
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            val tempFile = File(externalCacheDir, "temp_receipt_${System.currentTimeMillis()}.jpg")
            FileOutputStream(tempFile).use { outputStream ->
                inputStream?.copyTo(outputStream)
            }
            inputStream?.close()
            tempFile.absolutePath
        } catch (e: Exception) {
            Log.e("MainActivity", "图片保存失败：${e.message}", e)
            null
        }
    }

    private fun loadAllData() {
        budgetViewModel.loadCurrentMonthBudget()
        chartViewModel.loadMonthStat()
    }

    private fun observeData() {
        budgetViewModel.currentBudget.observe(this) { budget ->
            budget?.let {
                val total = String.format(Locale.getDefault(), "%.2f", it.totalBudget)
                binding.tvBudgetStatus.text = getString(R.string.monthly_budget_format, total)
            } ?: run {
                binding.tvBudgetStatus.text = getString(R.string.monthly_budget_not_set)
            }
        }

        chartViewModel.statData.observe(this) { stat ->
            val balance = stat?.balance ?: 0.0
            val balanceStr = String.format(Locale.getDefault(), "%.2f", balance)
            binding.tvBalance.text = getString(R.string.current_balance_format, balanceStr)
        }

        budgetViewModel.isOverBudget.observe(this) { isOver ->
            if (isOver) {
                ToastUtils.showShort("本月预算已超支！")
            }
        }
    }

    // 布局绑定的点击方法
    fun onAddRecordClick(view: android.view.View) {
        val intent = Intent(this, AddRecordActivity::class.java)
        recordResultLauncher.launch(intent)
    }

    fun onChartClick(view: android.view.View) {
        startActivity(Intent(this, ChartActivity::class.java))
    }

    fun onBudgetSettingClick(view: android.view.View) {
        try {
            val intent = Intent(this, BudgetSettingActivity::class.java)
            budgetResultLauncher.launch(intent)
        } catch (e: Exception) {
            ToastUtils.showShort("打开预算设置失败：${e.message ?: "未知错误"}")
            e.printStackTrace()
        }
    }

    /**
     * 核心修改：点击“小票识别”直接进入OCRActivity（显示拍照/相册按钮）
     */
    fun onOcrClick(view: android.view.View) {
        val intent = Intent(this, OCRActivity::class.java)
        ocrResultLauncher.launch(intent)
    }

    fun onExchangeClick(view: android.view.View) {
        startActivity(Intent(this, ExchangeActivity::class.java))
    }

    data class FunctionItem(
        val name: String,
        val iconRes: Int,
        val onClick: () -> Unit
    )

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