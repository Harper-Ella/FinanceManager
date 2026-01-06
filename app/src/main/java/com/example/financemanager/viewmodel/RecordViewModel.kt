package com.example.financemanager.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financemanager.data.model.Record
import com.example.financemanager.data.repository.FinanceRepository
import com.example.financemanager.utils.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

class RecordViewModel : ViewModel() {
    private val repository = FinanceRepository()
    private val _records = MutableLiveData<List<Record>>()
    val records: LiveData<List<Record>> = _records

    // 通过ViewModelProvider获取BudgetViewModel（避免单例内存泄漏）
    private lateinit var budgetViewModel: BudgetViewModel
    fun initBudgetViewModel(budgetViewModel: BudgetViewModel) {
        this.budgetViewModel = budgetViewModel
    }

    // 获取所有记录（避免重复查询）
    fun getAllRecords(): LiveData<List<Record>> {
        if (_records.value.isNullOrEmpty()) {
            viewModelScope.launch {
                val allRecords = withContext(Dispatchers.IO) {
                    repository.getAllRecords()
                }
                _records.postValue(allRecords)
            }
        }
        return records
    }

    // 加载指定月份的记录
    fun loadRecordsByMonth(month: String) {
        viewModelScope.launch {
            val data = repository.getRecordsByMonth(month)
            _records.postValue(data)
        }
    }

    // 添加新记录（核心修复：类型混淆+预算更新逻辑）
    fun addRecord(record: Record, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                // 1. 插入记录：Dao返回Long类型的ID（非Record对象）
                val recordId = repository.insertRecord(record)
                if (recordId == -1L) { // 插入失败（Repository中定义-1为失败标识）
                    onResult(false)
                    return@launch
                }

                // 2. 仅支出记录更新预算（使用原record对象的属性，避免类型错误）
                if (record.type == 0) { // 0=支出
                    // 启动协程更新预算，确保挂起函数在协程内执行
                    viewModelScope.launch {
                        // 调用BudgetViewModel的updateUsedAmount，传入正确参数
                        budgetViewModel.updateUsedAmount(
                            amount = record.amount.toFloat(),
                            targetMonth = record.month,
                            onComplete = { success ->
                                if (!success) {
                                    // 预算更新失败：回滚删除记录（传入原record对象）
                                    viewModelScope.launch(Dispatchers.IO) {
                                        repository.deleteRecord(record)
                                    }
                                    onResult(false)
                                }
                            }
                        )
                    }
                }

                // 3. 刷新记录列表，通知UI更新
                val allRecords = repository.getAllRecords()
                _records.postValue(allRecords)
                onResult(true)
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false)
            }
        }
    }

    // 加载指定时间段的记录（虽未使用，保留以备后续扩展）
    fun loadRecordsByTime(start: Date, end: Date) {
        viewModelScope.launch {
            val data = repository.getRecordsByTime(start, end)
            _records.postValue(data)
        }
    }

    // 加载当前月份的记录（虽未使用，保留以备后续扩展）
    fun loadCurrentMonthRecords() {
        loadRecordsByMonth(DateUtils.getCurrentMonth())
    }

    // 导出记录到CSV（联动ExcelUtils）
    fun exportRecordsToExcel(context: android.content.Context, onExportComplete: (String?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentRecords = _records.value ?: emptyList()
            val exportResult = com.example.financemanager.utils.ExcelUtils.exportRecordsToExcel(context, currentRecords)
            withContext(Dispatchers.Main) {
                onExportComplete(exportResult)
            }
        }
    }
}