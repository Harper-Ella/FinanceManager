package com.example.financemanager.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financemanager.data.model.Budget
import com.example.financemanager.data.repository.FinanceRepository
import com.example.financemanager.utils.DateUtils
import kotlinx.coroutines.launch

class BudgetViewModel : ViewModel() {
    private val repository = FinanceRepository()

    // 当前月份预算
    private val _currentBudget = MutableLiveData<Budget?>()
    val currentBudget: LiveData<Budget?> = _currentBudget

    // 预算超支状态
    private val _isOverBudget = MutableLiveData<Boolean>()
    val isOverBudget: LiveData<Boolean> = _isOverBudget

    // 加载当前月份预算
    fun loadCurrentMonthBudget() {
        val currentMonth = DateUtils.getCurrentMonth()
        viewModelScope.launch {
            val budget = repository.getBudgetByMonth(currentMonth)
            _currentBudget.postValue(budget)
            checkOverBudget(budget)
        }
    }

    // 设置当月预算
    fun setMonthBudget(totalBudget: Float, onSuccess: () -> Unit) {
        val currentMonth = DateUtils.getCurrentMonth()
        viewModelScope.launch {
            val existingBudget = repository.getBudgetByMonth(currentMonth)
            if (existingBudget != null) {
                // 更新现有预算
                val updatedBudget = existingBudget.copy(totalBudget = totalBudget)
                repository.insertBudget(updatedBudget)
            } else {
                // 创建新预算
                val newBudget = Budget(
                    month = currentMonth,
                    totalBudget = totalBudget,
                    usedAmount = 0f
                )
                repository.insertBudget(newBudget)
            }
            _currentBudget.postValue(repository.getBudgetByMonth(currentMonth))
            onSuccess()
        }
    }

    // 更新已使用金额
    fun updateUsedAmount(amount: Float) {
        val currentMonth = DateUtils.getCurrentMonth()
        viewModelScope.launch {
            val budget = repository.getBudgetByMonth(currentMonth) ?: return@launch
            val newUsedAmount = budget.usedAmount + amount
            repository.updateBudgetUsedAmount(currentMonth, newUsedAmount)
            val updatedBudget = budget.copy(usedAmount = newUsedAmount)
            _currentBudget.postValue(updatedBudget)
            checkOverBudget(updatedBudget)
        }
    }

    // 检查是否超支
    private fun checkOverBudget(budget: Budget?) {
        budget?.let {
            _isOverBudget.postValue(it.usedAmount > it.totalBudget)
        } ?: run {
            _isOverBudget.postValue(false)
        }
    }
}