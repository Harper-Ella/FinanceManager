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
import com.example.financemanager.viewmodel.BudgetViewModel
import java.text.SimpleDateFormat
import java.util.*

class AddRecordActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddRecordBinding
    private lateinit var recordViewModel: RecordViewModel

    private val expenseCategories = listOf("餐饮", "交通", "购物", "娱乐", "房租", "水电", "其他")
    private val incomeCategories = listOf("工资", "兼职", "理财", "红包", "其他")
    private lateinit var currentCategories: List<String>
    private var selectedCategory = ""
    private var selectedDate = Date()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddRecordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化ViewModel
        recordViewModel = ViewModelProvider(this)[RecordViewModel::class.java]
        val budgetViewModel = ViewModelProvider(this)[BudgetViewModel::class.java]
        recordViewModel.initBudgetViewModel(budgetViewModel)

        // 初始化分类
        initCategorySpinner(expenseCategories)
        currentCategories = expenseCategories
        selectedCategory = expenseCategories[0]

        // 支出/收入切换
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
            selectedCategory = currentCategories[0]
        }

        // 时间选择
        binding.tvSelectedTime.setOnClickListener { showDatePickerDialog() }
        updateSelectedTimeText(selectedDate)

        // 提交按钮
        binding.btnSubmit.setOnClickListener { submitRecord() }
    }

    private fun initCategorySpinner(categories: List<String>) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spCategory.adapter = adapter

        binding.spCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedCategory = categories[position]
            }
            override fun onNothingSelected(parent: AdapterView<*>) {
                selectedCategory = categories[0]
            }
        }
    }

    private fun showDatePickerDialog() {
        val calendar = Calendar.getInstance()
        calendar.time = selectedDate

        DatePickerDialog(this, { _, year, month, day ->
            val selectedCalendar = Calendar.getInstance()
            selectedCalendar.set(year, month, day)
            selectedDate = selectedCalendar.time
            updateSelectedTimeText(selectedDate)
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun updateSelectedTimeText(date: Date) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        binding.tvSelectedTime.text = sdf.format(date)
    }

    private fun submitRecord() {
        // 金额校验
        val amountStr = binding.etAmount.text.toString().trim()
        if (amountStr.isEmpty() || amountStr.toDoubleOrNull() == null || amountStr.toDouble() <= 0) {
            Toast.makeText(this, "请输入有效的金额", Toast.LENGTH_SHORT).show()
            return
        }
        val amount = amountStr.toDouble()

        // 构建记录
        val record = Record(
            amount = amount,
            type = if (binding.rbExpense.isChecked) 0 else 1,
            category = selectedCategory,
            remark = binding.etRemark.text.toString().trim().ifEmpty { "无备注" },
            recordTime = selectedDate,
            month = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(selectedDate),
            createTime = Date()
        )

        recordViewModel.addRecord(record) { isSuccess ->
            if (isSuccess) {
                Toast.makeText(this, "记账成功", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "记账失败，请重试", Toast.LENGTH_SHORT).show()
            }
        }
    }
}