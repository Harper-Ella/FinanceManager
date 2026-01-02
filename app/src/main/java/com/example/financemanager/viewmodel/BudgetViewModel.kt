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

    // 设置当月预算（修复insert→update的核心问题）
    fun setMonthBudget(totalBudget: Float, onSuccess: () -> Unit) {
        val currentMonth = DateUtils.getCurrentMonth()
        viewModelScope.launch {
            val existingBudget = repository.getBudgetByMonth(currentMonth)
            if (existingBudget != null) {
                // 修复：更新现有预算（需先在Repository/DAO补充updateBudget方法）
                val updatedBudget = existingBudget.copy(totalBudget = totalBudget)
                repository.updateBudget(updatedBudget) // 替换insert为update
            } else {
                // 创建新预算
                val newBudget = Budget(
                    month = currentMonth,
                    totalBudget = totalBudget,
                    usedAmount = 0f
                )
                repository.insertBudget(newBudget)
            }
            // 重新查询最新预算，更新UI
            val latestBudget = repository.getBudgetByMonth(currentMonth)
            _currentBudget.postValue(latestBudget)
            checkOverBudget(latestBudget) // 新增：检查超支状态
            onSuccess()
        }
    }

    // 更新已使用金额（逻辑优化：空预算时自动创建默认预算）
    fun updateUsedAmount(amount: Float) {
        val currentMonth = DateUtils.getCurrentMonth()
        viewModelScope.launch {
            var budget = repository.getBudgetByMonth(currentMonth)
            // 优化：无预算时自动创建默认预算（避免直接return）
            if (budget == null) {
                budget = Budget(
                    month = currentMonth,
                    totalBudget = 0f, // 默认总预算0（超支状态直接为true）
                    usedAmount = amount
                )
                repository.insertBudget(budget)
            } else {
                val newUsedAmount = budget.usedAmount + amount
                repository.updateBudgetUsedAmount(currentMonth, newUsedAmount)
                budget = budget.copy(usedAmount = newUsedAmount)
            }
            _currentBudget.postValue(budget)
            checkOverBudget(budget)
        }
    }

    // 检查是否超支（逻辑优化：总预算为0时也判定为超支）
    private fun checkOverBudget(budget: Budget?) {
        budget?.let {
            // 优化：总预算≤0时，只要有已用金额就判定为超支
            val over = if (it.totalBudget <= 0) {
                it.usedAmount > 0
            } else {
                it.usedAmount > it.totalBudget
            }
            _isOverBudget.postValue(over)
        } ?: run {
            _isOverBudget.postValue(false)
        }
    }

    // 新增：重置当月已用金额（可选功能）
    fun resetUsedAmount(onSuccess: () -> Unit) {
        val currentMonth = DateUtils.getCurrentMonth()
        viewModelScope.launch {
            val budget = repository.getBudgetByMonth(currentMonth) ?: return@launch
            repository.updateBudgetUsedAmount(currentMonth, 0f)
            val updatedBudget = budget.copy(usedAmount = 0f)
            _currentBudget.postValue(updatedBudget)
            checkOverBudget(updatedBudget)
            onSuccess()
        }
    }
}