package com.example.financemanager.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financemanager.data.model.Budget
import com.example.financemanager.data.repository.FinanceRepository
import com.example.financemanager.utils.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BudgetViewModel : ViewModel() {
    private val repository = FinanceRepository()

    // 当前月份预算（支持跨月观察）
    private val _currentBudget = MutableLiveData<Budget?>()
    val currentBudget: LiveData<Budget?> = _currentBudget

    // 预算超支状态
    private val _isOverBudget = MutableLiveData<Boolean>()
    val isOverBudget: LiveData<Boolean> = _isOverBudget

    // 加载指定月份预算（支持跨月）
    fun loadBudgetByMonth(month: String) {
        viewModelScope.launch {
            val budget = repository.getBudgetByMonth(month)
            withContext(Dispatchers.Main) {
                _currentBudget.value = budget // 同步更新，确保实时性
                checkOverBudget(budget)
            }
        }
    }

    // 加载当前月份预算
    fun loadCurrentMonthBudget() {
        loadBudgetByMonth(DateUtils.getCurrentMonth())
    }

    // 强制刷新当前预算
    fun refreshCurrentMonthBudget() {
        loadCurrentMonthBudget()
    }

    // 设置指定月份预算
    fun setMonthBudget(month: String, totalBudget: Float, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val existingBudget = repository.getBudgetByMonth(month)
            if (existingBudget != null) {
                val updatedBudget = existingBudget.copy(totalBudget = totalBudget)
                repository.updateBudget(updatedBudget)
            } else {
                val newBudget = Budget(
                    month = month,
                    totalBudget = totalBudget,
                    usedAmount = 0f
                )
                repository.insertBudget(newBudget)
            }
            // 同步更新LiveData
            val latestBudget = repository.getBudgetByMonth(month)
            withContext(Dispatchers.Main) {
                _currentBudget.value = latestBudget
                checkOverBudget(latestBudget)
            }
            onSuccess()
        }
    }

    // 重载：设置当前月份预算
    fun setMonthBudget(totalBudget: Float, onSuccess: () -> Unit) {
        setMonthBudget(DateUtils.getCurrentMonth(), totalBudget, onSuccess)
    }

    // 更新指定月份已使用金额（核心：实时更新）
    fun updateUsedAmount(amount: Float, targetMonth: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            try {
                var budget = repository.getBudgetByMonth(targetMonth)
                val newUsedAmount = budget?.usedAmount?.plus(amount) ?: amount

                // 1. 先更新内存LiveData（实时同步UI）
                val finalBudget = if (budget == null) {
                    Budget(
                        month = targetMonth,
                        totalBudget = 0f,
                        usedAmount = newUsedAmount
                    ).also { repository.insertBudget(it) }
                } else {
                    repository.updateBudgetUsedAmount(targetMonth, newUsedAmount)
                    budget.copy(usedAmount = newUsedAmount)
                }

                // 主线程同步更新，确保UI无延迟
                withContext(Dispatchers.Main) {
                    _currentBudget.value = finalBudget
                    checkOverBudget(finalBudget)
                }
                onComplete(true)
            } catch (e: Exception) {
                e.printStackTrace()
                onComplete(false)
                // 异常兜底
                withContext(Dispatchers.Main) {
                    _isOverBudget.value = false
                }
            }
        }
    }

    // 检查是否超支
    private fun checkOverBudget(budget: Budget?) {
        budget?.let {
            val over = if (it.totalBudget <= 0) {
                it.usedAmount > 0
            } else {
                it.usedAmount > it.totalBudget
            }
            _isOverBudget.value = over
        } ?: run {
            _isOverBudget.value = false
        }
    }

    // 重置指定月份已用金额
    fun resetUsedAmount(month: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val budget = repository.getBudgetByMonth(month) ?: return@launch
            repository.updateBudgetUsedAmount(month, 0f)
            val updatedBudget = budget.copy(usedAmount = 0f)
            withContext(Dispatchers.Main) {
                _currentBudget.value = updatedBudget
                checkOverBudget(updatedBudget)
            }
            onSuccess()
        }
    }

    // 重载：重置当前月份已用金额
    fun resetUsedAmount(onSuccess: () -> Unit) {
        resetUsedAmount(DateUtils.getCurrentMonth(), onSuccess)
    }
}