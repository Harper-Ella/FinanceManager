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

    // 记账记录LiveData（供UI层观察）
    private val _records = MutableLiveData<List<Record>>()
    val records: LiveData<List<Record>> = _records

    // 【新增】获取所有记录（返回LiveData，供RecordListActivity使用）
    fun getAllRecords(): LiveData<List<Record>> {
        // 加载所有记录并更新到_records
        viewModelScope.launch {
            val allRecords = withContext(Dispatchers.IO) {
                repository.getAllRecords()
            }
            _records.postValue(allRecords)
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

    // 添加新记录（添加后刷新列表）
// RecordViewModel.kt中修改addRecord方法
    fun addRecord(record: Record, onSuccess: () -> Unit) {
        viewModelScope.launch {
            // 接收insertRecord返回的主键id（可选，可用于后续操作）
            val recordId = repository.insertRecord(record)
            // 重新加载所有记录，更新UI
            val allRecords = repository.getAllRecords()
            _records.postValue(allRecords)
            onSuccess() // 回调通知UI层
        }
    }

    fun addRecord(record: Record, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                // 接收insertRecord返回的主键id
                val recordId = repository.insertRecord(record)
                // 重新加载所有记录，更新UI
                val allRecords = repository.getAllRecords()
                _records.postValue(allRecords)
                onResult(true) // 成功：返回true
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false) // 失败：返回false
            }
        }
    }
    // 加载指定时间段的记录（用于图表）
    fun loadRecordsByTime(start: Date, end: Date) {
        viewModelScope.launch {
            val data = repository.getRecordsByTime(start, end)
            _records.postValue(data)
        }
    }

    // 【可选】加载当前月份的记录（默认展示当月）
    fun loadCurrentMonthRecords() {
        loadRecordsByMonth(DateUtils.getCurrentMonth())
    }
}