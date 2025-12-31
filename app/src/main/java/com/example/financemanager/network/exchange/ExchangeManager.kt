package com.example.financemanager.network.exchange

import com.example.financemanager.network.ApiService
import com.example.financemanager.network.RetrofitClient
import com.example.financemanager.utils.ToastUtils

/**
 * 汇率换算管理类
 */
class ExchangeManager {
    // 聚合数据API Key（需自行申请：https://www.juhe.cn/docs/api/id/80）
    private val EXCHANGE_API_KEY = "你的聚合数据API Key"
    // 汇率接口BaseUrl（替换为实际接口的BaseUrl）
    private val EXCHANGE_BASE_URL = "https://v.juhe.cn/"

    private val apiService: ApiService by lazy {
        RetrofitClient.createService(ApiService::class.java, EXCHANGE_BASE_URL)
    }

    /**
     * 获取汇率
     * @param baseCurrency 基准货币（如CNY）
     * @param targetCurrency 目标货币（如USD）
     * @return 汇率（1基准货币 = x目标货币）
     */
    suspend fun getExchangeRate(baseCurrency: String, targetCurrency: String): Float? {
        return try {
            val response = apiService.getExchangeRate(baseCurrency, targetCurrency, EXCHANGE_API_KEY)
            if (response.errorCode == 0) {
                response.result.rate
            } else {
                ToastUtils.showShort("汇率获取失败：${response.errorMsg}")
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            ToastUtils.showShort("网络错误，汇率获取失败")
            null
        }
    }

    /**
     * 汇率换算
     * @param amount 待换算金额
     * @param baseCurrency 基准货币
     * @param targetCurrency 目标货币
     * @return 换算后的金额
     */
    suspend fun convertCurrency(
        amount: Float,
        baseCurrency: String,
        targetCurrency: String
    ): Float? {
        val rate = getExchangeRate(baseCurrency, targetCurrency)
        return rate?.times(amount)
    }
}

// 汇率响应数据模型
data class ExchangeResponse(
    val errorCode: Int, // 0=成功
    val errorMsg: String,
    val result: ExchangeResult
)

data class ExchangeResult(
    val rate: Float, // 汇率
    val base: String, // 基准货币
    val to: String, // 目标货币
    val updateTime: String // 更新时间
)