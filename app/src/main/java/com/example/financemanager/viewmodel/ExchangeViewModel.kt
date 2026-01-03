package com.example.financemanager.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.financemanager.network.exchange.ExchangeManager
import com.example.financemanager.utils.ToastUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ExchangeViewModel : ViewModel() {

    private val EXCHANGE_API_KEY = "dbe1076f0931ee5e4a3202f27349ab64"
    private val exchangeManager = ExchangeManager(EXCHANGE_API_KEY)

    // 换算结果（LiveData供UI观察，改为String类型更易控制小数位数）
    private val _exchangeResult = MutableLiveData<String?>()
    val exchangeResult: LiveData<String?> = _exchangeResult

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
        // 1. 基础校验增强（避免无效请求）
        if (amount <= 0) {
            ToastUtils.showShort("请输入大于0的金额")
            return
        }
        if (baseCurrency == targetCurrency) {
            ToastUtils.showShort("基准货币和目标货币不能相同")
            // 相同货币时，格式化显示原金额（保留2位小数）
            _exchangeResult.setValue(String.format("%.2f", amount))
            _rateUpdateTime.setValue("相同货币无需换算")
            return
        }

        // 2. 开始加载
        _isLoading.setValue(true)

        // 3. 协程执行网络请求（明确指定IO线程处理网络，主线程更新UI）
        viewModelScope.launch(Dispatchers.Main) {
            try {
                // 切换到IO线程执行网络请求
                val (result, updateTime) = withContext(Dispatchers.IO) {
                    exchangeManager.convertWithUpdateTime(
                        amount = amount,
                        baseCurrency = baseCurrency,
                        targetCurrency = targetCurrency
                    )
                }

                // 4. 处理成功结果（主线程直接用setValue更新LiveData）
                if (result != null) {
                    // 格式化结果为2位小数，解决多位小数显示混乱问题
                    val formattedResult = String.format("%.2f", result)
                    _exchangeResult.setValue(formattedResult)
                    _rateUpdateTime.setValue("汇率更新时间：${updateTime ?: "未知"}")
                } else {
                    _exchangeResult.setValue(null)
                    ToastUtils.showShort("换算失败：未获取到有效汇率数据")
                }
            } catch (e: Exception) {
                // 5. 异常处理（区分不同错误类型）
                e.printStackTrace()
                _exchangeResult.setValue(null)
                val errorMsg = when (e.message) {
                    "错误的请求KEY" -> "换算失败：API Key无效，请检查Key是否正确"
                    "无网络连接" -> "换算失败：请检查网络连接"
                    else -> "换算失败：${e.message ?: "未知错误"}"
                }
                ToastUtils.showShort(errorMsg)
            } finally {
                // 6. 结束加载（无论成功/失败都执行）
                _isLoading.setValue(false)
            }
        }
    }
}