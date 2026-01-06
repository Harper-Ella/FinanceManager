package com.example.financemanager.ui.export

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.activity.result.contract.ActivityResultContracts
import com.example.financemanager.databinding.ActivityExportBinding
import com.example.financemanager.utils.ExcelUtils
import com.example.financemanager.utils.PermissionUtils
import com.example.financemanager.utils.ToastUtils
import com.example.financemanager.viewmodel.RecordViewModel
import com.example.financemanager.viewmodel.BudgetViewModel
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ExportActivity : AppCompatActivity() {
    private lateinit var binding: ActivityExportBinding
    private lateinit var recordViewModel: RecordViewModel
    private var isExporting = false

    // 权限申请Launcher
    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        handleStoragePermissionResult(permissions)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.title = "数据导出"

        // 初始化ViewModel
        recordViewModel = ViewModelProvider(this)[RecordViewModel::class.java]
        val budgetViewModel = ViewModelProvider(this)[BudgetViewModel::class.java]
        recordViewModel.initBudgetViewModel(budgetViewModel)

        initExportButton()
        loadAllRecords() // 提前加载数据
    }

    /**
     * 提前加载所有记录
     */
    private fun loadAllRecords() {
        binding.tvExportResult.text = "正在加载数据..."
        recordViewModel.getAllRecords().observe(this) { records ->
            if (records != null) {
                binding.tvExportResult.text = "共加载到 ${records.size} 条记录，可点击导出"
                binding.btnExport.isEnabled = true
            } else {
                binding.tvExportResult.text = "暂无记录数据"
                binding.btnExport.isEnabled = false
            }
        }
    }

    private fun initExportButton() {
        binding.btnExport.setOnClickListener {
            if (isExporting) {
                ToastUtils.showShort("正在导出中，请稍候...")
                return@setOnClickListener
            }
            storagePermissionLauncher.launch(PermissionUtils.getStoragePermissions())
        }
    }

    /**
     * 处理权限结果（无需权限也能导出到应用目录）
     */
    private fun handleStoragePermissionResult(permissions: Map<String, Boolean>) {
        val allGranted = permissions.all { it.value }
        if (!allGranted) {
            ToastUtils.showShort("权限不足，但仍可导出到应用专属目录")
        }
        exportRecords()
    }

    /**
     * 核心导出逻辑
     */
    private fun exportRecords() {
        isExporting = true
        binding.btnExport.isEnabled = false
        binding.tvExportResult.text = "正在导出数据，请稍候..."

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val records = recordViewModel.records.value ?: emptyList()
                val resultMsg = ExcelUtils.exportRecordsToExcel(this@ExportActivity, records) ?: "导出失败"

                withContext(Dispatchers.Main) {
                    binding.tvExportResult.text = resultMsg
                    ToastUtils.showShort(resultMsg)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    val errorMsg = "导出失败：${e.message ?: "未知异常"}"
                    binding.tvExportResult.text = errorMsg
                    ToastUtils.showShort(errorMsg)
                }
            } finally {
                withContext(Dispatchers.Main) {
                    isExporting = false
                    binding.btnExport.isEnabled = true
                }
            }
        }
    }
}