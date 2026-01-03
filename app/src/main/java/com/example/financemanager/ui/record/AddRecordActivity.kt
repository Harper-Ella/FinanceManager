package com.example.financemanager.ui.record

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.financemanager.databinding.ActivityAddRecordBinding
import com.example.financemanager.data.model.Record
import com.example.financemanager.viewmodel.RecordViewModel
import java.text.SimpleDateFormat
import java.util.*

class AddRecordActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddRecordBinding
    private lateinit var recordViewModel: RecordViewModel

    // 分类数据源（支出/收入分类分开）
    private val expenseCategories = listOf("餐饮", "交通", "购物", "娱乐", "房租", "水电", "其他")
    private val incomeCategories = listOf("工资", "兼职", "理财", "红包", "其他")
    private lateinit var currentCategories: List<String>
    private var selectedCategory = "" // 选中的分类
    private var selectedDate = Date() // 选中的时间

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddRecordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化ViewModel
        recordViewModel = ViewModelProvider(this)[RecordViewModel::class.java]

        // 初始化分类Spinner（默认显示支出分类）
        initCategorySpinner(expenseCategories)
        currentCategories = expenseCategories
        selectedCategory = expenseCategories[0] // 默认选中第一个分类

        // 监听支出/收入切换
        binding.rgType.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                binding.rbExpense.id -> {
                    initCategorySpinner(expenseCategories)
                    currentCategories = expenseCategories
                }
                binding.rbIncome.id -> {
                    initCategorySpinner(incomeCategories)
                    currentCategories = incomeCategories
                }
            }
            // 切换后默认选中第一个分类
            selectedCategory = currentCategories[0]
        }

        // 时间选择点击事件
        binding.tvSelectedTime.setOnClickListener {
            showDatePickerDialog()
        }

        // 初始化当前时间显示
        updateSelectedTimeText(selectedDate)

        // 提交按钮点击事件
        binding.btnSubmit.setOnClickListener {
            submitRecord()
        }
    }

    /**
     * 初始化分类Spinner适配器
     */
    private fun initCategorySpinner(categories: List<String>) {
        // 创建ArrayAdapter（使用系统默认布局）
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            categories
        )
        // 设置下拉列表的布局
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        // 绑定适配器到Spinner
        binding.spCategory.adapter = adapter

        // 监听分类选择
        binding.spCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedCategory = categories[position]
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                // 未选择时默认第一个
                selectedCategory = categories[0]
            }
        }
    }

    /**
     * 显示日期选择对话框
     */
    private fun showDatePickerDialog() {
        val calendar = Calendar.getInstance()
        calendar.time = selectedDate

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        // 弹出日期选择器
        DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            val selectedCalendar = Calendar.getInstance()
            selectedCalendar.set(selectedYear, selectedMonth, selectedDay)
            selectedDate = selectedCalendar.time
            // 更新时间显示
            updateSelectedTimeText(selectedDate)
        }, year, month, day).show()
    }

    /**
     * 更新选中时间的显示文本
     */
    private fun updateSelectedTimeText(date: Date) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        binding.tvSelectedTime.text = sdf.format(date)
    }

    /**
     * 提交记账记录
     */
    private fun submitRecord() {
        // 1. 获取金额
        val amountStr = binding.etAmount.text.toString().trim()
        if (amountStr.isEmpty() || amountStr.toDoubleOrNull() == null || amountStr.toDouble() <= 0) {
            Toast.makeText(this, "请输入有效的金额", Toast.LENGTH_SHORT).show()
            return
        }
        val amount = amountStr.toDouble()

        // 2. 获取类型（0=支出，1=收入）
        val type = if (binding.rbExpense.isChecked) 0 else 1

        // 3. 获取备注
        val remark = binding.etRemark.text.toString().trim()

        // 4. 构建Record对象
        val record = Record(
            amount = amount,
            type = type,
            category = selectedCategory,
            remark = if (remark.isEmpty()) "无备注" else remark,
            recordTime = selectedDate,
            month = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(selectedDate),
            createTime = Date()
        )

        // 5. 插入数据库
       recordViewModel.addRecord(record, onSuccess = {
       Toast.makeText(this, "记账成功", Toast.LENGTH_SHORT).show()
       finish() // 关闭当前页面
      })
    }
}