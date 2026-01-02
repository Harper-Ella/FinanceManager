package com.example.financemanager.ui.export

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.example.financemanager.R // 确保导入R文件
import com.example.financemanager.databinding.ActivityExportBinding
import com.example.financemanager.utils.ExcelUtils
import com.example.financemanager.utils.PermissionUtils
import com.example.financemanager.utils.ToastUtils
import com.example.financemanager.viewmodel.RecordViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ExportActivity : AppCompatActivity() {
    private lateinit var binding: ActivityExportBinding
    private lateinit var recordViewModel: RecordViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        recordViewModel = ViewModelProvider(this)[RecordViewModel::class.java]
        initExportButton()
    }

    private fun initExportButton() {
        binding.btnExport.setOnClickListener {
            // 修复1：权限回调逻辑（onGranted是授权后执行，onDenied是拒绝后）
            PermissionUtils.requestStoragePermission(
                this,
                onGranted = { exportRecords() }, // 授权后执行导出
                onDenied = { ToastUtils.showShort("需要存储权限才能导出文件") }
            )
        }
    }

    /**
     * 导出所有记账记录
     */
    private fun exportRecords() {
        // 修复2：观察LiveData获取数据（LiveData不能直接在协程中获取）
        recordViewModel.getAllRecords().observe(this, Observer { records ->
            CoroutineScope(Dispatchers.IO).launch {
                // 修复3：判断List是否为空（此时records是List<Record>）
                if (records.isNullOrEmpty()) {
                    withContext(Dispatchers.Main) {
                        ToastUtils.showShort("暂无记录可导出")
                    }
                    return@launch
                }

                val filePath = ExcelUtils.exportRecordsToExcel(records)
                withContext(Dispatchers.Main) {
                    // 修复4：使用资源占位符替换字符串拼接
                    if (filePath != null) {
                        ToastUtils.showShort(getString(R.string.export_success, filePath))
                        binding.tvExportResult.text = getString(R.string.export_path, filePath)
                    } else {
                        ToastUtils.showShort("导出失败，请重试")
                    }
                }
            }
        })
    }
}