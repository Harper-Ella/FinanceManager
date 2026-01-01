package com.example.financemanager.ui.export

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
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
            PermissionUtils.requestStoragePermission(
                this,
                onGranted = TODO()
            ) {
                exportRecords()
            }
        }
    }

    /**
     * 导出所有记账记录
     */
    private fun exportRecords() {
        CoroutineScope(Dispatchers.IO).launch {
            val records = recordViewModel.getAllRecords()
            if (records.isEmpty()) {
                withContext(Dispatchers.Main) {
                    ToastUtils.showShort("暂无记录可导出")
                }
                return@launch
            }

            val filePath = ExcelUtils.exportRecordsToExcel(records)
            withContext(Dispatchers.Main) {
                if (filePath != null) {
                    ToastUtils.showShort("导出成功，文件路径：$filePath")
                    binding.tvExportResult.text = "导出成功！文件已保存至：\n$filePath"
                } else {
                    ToastUtils.showShort("导出失败，请重试")
                }
            }
        }
    }
}