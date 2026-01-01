package com.example.financemanager.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financemanager.data.model.Record
import com.example.financemanager.data.repository.FinanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

class RecordViewModel : ViewModel() {
    private val repository = FinanceRepository()
    suspend fun getAllRecords(): List<Record> = withContext(Dispatchers.IO) {
        repository.getAllRecords()
    }
    // 记账记录LiveData（供UI层观察）
    private val _records = MutableLiveData<List<Record>>()
    val records: LiveData<List<Record>> = _records

    // 加载指定月份的记录
    fun loadRecordsByMonth(month: String) {
        viewModelScope.launch {
            val data = repository.getRecordsByMonth(month)
            _records.postValue(data)
        }
    }

    // 添加新记录
    fun addRecord(record: Record, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.insertRecord(record)
            onSuccess() // 回调通知UI层
        }
    }
    fun addRecord(record: Record, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                repository.insertRecord(record)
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
}