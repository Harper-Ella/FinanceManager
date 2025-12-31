package com.example.financemanager.ui.record

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import androidx.lifecycle.ViewModelProvider
import com.example.financemanager.R
import com.example.financemanager.data.model.Record
import com.example.financemanager.databinding.ActivityAddRecordBinding
import com.example.financemanager.viewmodel.RecordViewModel
import com.example.financemanager.utils.ToastUtils
import java.util.Date

class AddRecordActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddRecordBinding
    private lateinit var recordViewModel: RecordViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddRecordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化ViewModel
        recordViewModel = ViewModelProvider(this)[RecordViewModel::class.java]

        // 保存按钮点击事件
        binding.btnSave.setOnClickListener {
            saveRecord()
        }
    }

    /**
     * 验证并保存记账记录
     */
    private fun saveRecord() {
        // 1. 获取输入数据
        val type = if (binding.rbExpense.isChecked) "支出" else "收入"
        val amountStr = binding.etAmount.text.toString().trim()
        val category = binding.etCategory.text.toString().trim()
        val remark = binding.etRemark.text.toString().trim()

        // 2. 验证输入
        if (amountStr.isEmpty()) {
            ToastUtils.show(this, "请输入金额")
            return
        }
        if (category.isEmpty()) {
            ToastUtils.show(this, "请输入分类")
            return
        }

        // 3. 转换金额为Double
        val amount = try {
            amountStr.toDouble()
        } catch (e: NumberFormatException) {
            ToastUtils.show(this, "金额格式错误")
            return
        }

        // 4. 创建Record对象
        val record = Record(
            id = 0, // Room会自动生成主键
            type = type,
            amount = amount,
            category = category,
            remark = if (remark.isEmpty()) null else remark,
            createTime = Date(), // 当前时间
            month = DateUtils.getMonthFromDate(Date()) // 格式：2025-12
        )

        // 5. 调用ViewModel保存记录
        recordViewModel.addRecord(record) {
            // 保存成功的回调
            ToastUtils.show(this, "记录保存成功")
            finish() // 关闭当前页面，返回主界面
        }
    }
}