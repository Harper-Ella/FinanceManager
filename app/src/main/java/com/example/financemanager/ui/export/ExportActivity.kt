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
import com.example.financemanager.data.model.Record
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ExportActivity : AppCompatActivity() {
    private lateinit var binding: ActivityExportBinding
    private lateinit var recordViewModel: RecordViewModel
    private var isExporting = false

    // 🔥 关键修复：提前注册权限Launcher（生命周期安全）
    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // 直接在Launcher中处理权限结果（不再依赖工具类的错误回调）
        handleStoragePermissionResult(permissions)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.title = "数据导出"
        recordViewModel = ViewModelProvider(this)[RecordViewModel::class.java]
        initExportButton()
    }

    private fun initExportButton() {
        binding.btnExport.setOnClickListener {
            if (isExporting) {
                ToastUtils.showShort("正在导出中，请稍候...")
                return@setOnClickListener
            }

            // 直接启动权限申请（不再调用工具类的错误方法）
            storagePermissionLauncher.launch(PermissionUtils.getStoragePermissions())
        }
    }

    /**
     * 处理存储权限申请结果
     */
    private fun handleStoragePermissionResult(permissions: Map<String, Boolean>) {
        val allGranted = permissions.all { it.value }
        if (allGranted) {
            // 权限通过，执行导出
            exportRecords()
        } else {
            // 权限拒绝，判断是否需要显示说明弹窗
            val shouldShowRationale = PermissionUtils.getStoragePermissions().any {
                shouldShowRequestPermissionRationale(it)
            }

            if (shouldShowRationale) {
                // 显示权限说明弹窗，用户确认后重新申请
                PermissionUtils.showStorageRationaleDialog(this) {
                    storagePermissionLauncher.launch(PermissionUtils.getStoragePermissions())
                }
            } else {
                // 权限被永久拒绝，提示用户去设置开启
                ToastUtils.showShort("权限已被永久拒绝，请在设置中开启“文件和媒体”权限")
            }
        }
    }

    private fun exportRecords() {
        isExporting = true
        binding.btnExport.isEnabled = false
        binding.tvExportResult.text = "正在导出数据，请稍候..."

        // 观察数据并导出
        recordViewModel.getAllRecords().observe(this) { records ->
            recordViewModel.getAllRecords().removeObservers(this)
            println("📌 获取到的记录数量：${records?.size ?: 0}") // 日志排查

            CoroutineScope(Dispatchers.IO).launch {
                val resultMsg = when {
                    records.isNullOrEmpty() -> "暂无记账记录可导出"
                    else -> {
                        ExcelUtils.exportRecordsToExcel(this@ExportActivity, records) ?: "导出失败"
                    }
                }

                withContext(Dispatchers.Main) {
                    binding.tvExportResult.text = resultMsg
                    ToastUtils.showShort(resultMsg)
                    isExporting = false
                    binding.btnExport.isEnabled = true
                }
            }
        }
    }
}