package com.example.financemanager.ui.record

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.financemanager.databinding.ActivityAddRecordBinding
import com.example.financemanager.data.model.Record
import com.example.financemanager.utils.DateUtils
import com.example.financemanager.utils.ToastUtils
import com.example.financemanager.viewmodel.RecordViewModel
import com.example.financemanager.viewmodel.BudgetViewModel
import com.example.financemanager.data.repository.FinanceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Date

class AddRecordActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddRecordBinding
    private lateinit var recordViewModel: RecordViewModel
    private lateinit var budgetViewModel: BudgetViewModel
    private val repository = FinanceRepository()
    private var selectedDate: Date = Date() // 默认当前时间
    private var categoryList: List<String> = mutableListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddRecordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initViewModels()
        initCategorySpinner()
        initSelectedTime()
        initSubmitButton()
    }

    private fun initViewModels() {
        recordViewModel = ViewModelProvider(this)[RecordViewModel::class.java]
        budgetViewModel = ViewModelProvider(this)[BudgetViewModel::class.java]
    }

    private fun initCategorySpinner() {
        binding.rgType.setOnCheckedChangeListener { _, checkedId ->
            val type = if (checkedId == binding.rbExpense.id) 0 else 1
            loadCategories(type)
        }
        loadCategories(0)
    }

    private fun loadCategories(type: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            val categories = if (type == 0) {
                repository.getExpenseCategories()
            } else {
                repository.getIncomeCategories()
            }
            categoryList = categories.map { it.name }

            withContext(Dispatchers.Main) {
                val adapter = ArrayAdapter(
                    this@AddRecordActivity,
                    android.R.layout.simple_spinner_item,
                    categoryList
                )
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                binding.spCategory.adapter = adapter
            }
        }
    }

    private fun initSelectedTime() {
        binding.tvSelectedTime.text = DateUtils.formatDate(selectedDate)
    }

    private fun initSubmitButton() {
        binding.btnSubmit.setOnClickListener {
            val amountStr = binding.etAmount.text.toString()
            if (amountStr.isEmpty()) {
                ToastUtils.showShort("请输入金额")
                return@setOnClickListener
            }

            val amount = amountStr.toFloat()
            val type = if (binding.rbExpense.isChecked) 0 else 1
            val category = binding.spCategory.selectedItem.toString()
            val remark = binding.etRemark.text.toString()

            // 匹配Record实体的字段
            val record = Record(
                amount = amount,
                type = type,
                category = category,
                remark = remark,
                recordTime = selectedDate,
                month = DateUtils.getCurrentMonth(),
                createTime = Date()
            )

            // 关键修复：删除as () -> Unit，直接传递带success参数的回调
            recordViewModel.addRecord(record) { success ->
                if (success) {
                    if (type == 0) {
                        budgetViewModel.updateUsedAmount(amount)
                    }
                    ToastUtils.showShort("记账成功")
                    finish()
                } else {
                    ToastUtils.showShort("记账失败，请重试")
                }
            }
        }
    }

    fun onTimeSelectClick(view: View) {
        val calendar = Calendar.getInstance()
        calendar.time = selectedDate

        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth)
                selectedDate = calendar.time
                binding.tvSelectedTime.text = DateUtils.formatDate(selectedDate)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
}