package com.example.financemanager.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financemanager.network.exchange.ExchangeManager
import com.example.financemanager.utils.ToastUtils
import kotlinx.coroutines.launch

class ExchangeViewModel : ViewModel() {
    private val exchangeManager = ExchangeManager()

    // 汇率结果
    private val _exchangeResult = MutableLiveData<Float?>()
    val exchangeResult: LiveData<Float?> = _exchangeResult

    // 加载状态
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    /**
     * 执行汇率换算
     */
    fun convertCurrency(
        amount: Float,
        baseCurrency: String,
        targetCurrency: String
    ) {
        if (amount <= 0) {
            ToastUtils.showShort("请输入有效金额")
            return
        }

        _isLoading.postValue(true)
        viewModelScope.launch {
            val result = exchangeManager.convertCurrency(amount, baseCurrency, targetCurrency)
            _exchangeResult.postValue(result)
            _isLoading.postValue(false)
        }
    }
}