package com.example.financemanager.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financemanager.network.exchange.ExchangeManager
import com.example.financemanager.network.exchange.ExchangeResponse
import com.example.financemanager.utils.ToastUtils
import kotlinx.coroutines.launch

class ExchangeViewModel : ViewModel() {
    private val exchangeManager = ExchangeManager()

    // 换算结果（LiveData供UI观察）
    private val _exchangeResult = MutableLiveData<Float?>()
    val exchangeResult: LiveData<Float?> = _exchangeResult

    // 加载状态（控制进度条）
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    // 汇率更新时间
    private val _rateUpdateTime = MutableLiveData<String>()
    val rateUpdateTime: LiveData<String> = _rateUpdateTime

    /**
     * 执行汇率换算
     * @param amount 待换算金额
     * @param baseCurrency 基准货币代码（如CNY）
     * @param targetCurrency 目标货币代码（如USD）
     */
    fun convertCurrency(amount: Float, baseCurrency: String, targetCurrency: String) {
        if (amount <= 0) {
            ToastUtils.showShort("请输入大于0的金额")
            return
        }

        _isLoading.postValue(true)
        viewModelScope.launch {
            try {
                // 调用网络层获取汇率并换算
                val (result, updateTime) = exchangeManager.convertWithUpdateTime(amount, baseCurrency, targetCurrency)
                _exchangeResult.postValue(result)
                _rateUpdateTime.postValue(updateTime ?: "未知")
            } catch (e: Exception) {
                e.printStackTrace()
                _exchangeResult.postValue(null)
                ToastUtils.showShort("换算失败：${e.message ?: "网络异常"}")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }
}