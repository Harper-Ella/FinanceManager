package com.example.financemanager.network.exchange

import com.example.financemanager.network.ApiService
import com.example.financemanager.network.RetrofitClient
import com.example.financemanager.utils.ToastUtils

/**
 * 汇率换算管理类（网络层核心，处理汇率API调用）
 */
class ExchangeManager {
    // 聚合数据API Key（需自行申请：https://www.juhe.cn/docs/api/id/80）
    private val EXCHANGE_API_KEY = "你的聚合数据API Key"
    // 汇率接口BaseUrl（聚合数据汇率接口）
    private val EXCHANGE_BASE_URL = "https://v.juhe.cn/exchange/"

    // Retrofit服务实例
    private val apiService: ApiService by lazy {
        RetrofitClient.createService(ApiService::class.java, EXCHANGE_BASE_URL)
    }

    /**
     * 换算货币并返回结果+更新时间
     * @return Pair(换算结果, 汇率更新时间)
     */
    suspend fun convertWithUpdateTime(
        amount: Float,
        baseCurrency: String,
        targetCurrency: String
    ): Pair<Float?, String?> {
        return try {
            // 调用API获取汇率
            val response = apiService.getExchangeRate(
                base = baseCurrency,
                to = targetCurrency,
                key = EXCHANGE_API_KEY
            )

            if (response.errorCode == 0) {
                // 换算成功：金额 × 汇率
                val result = amount * response.result.rate
                Pair(result, response.result.updateTime)
            } else {
                ToastUtils.showShort("汇率获取失败：${response.errorMsg}")
                Pair(null, null)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            ToastUtils.showShort("网络错误：${e.message ?: "请检查网络连接"}")
            Pair(null, null)
        }
    }

    /**
     * 单独获取汇率（供扩展使用）
     */
    suspend fun getExchangeRate(baseCurrency: String, targetCurrency: String): ExchangeResponse? {
        return try {
            val response = apiService.getExchangeRate(baseCurrency, targetCurrency, EXCHANGE_API_KEY)
            if (response.errorCode == 0) response else null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

// 汇率响应数据模型（补充完整字段）
data class ExchangeResponse(
    val errorCode: Int, // 0=成功，非0=失败
    val reason: String, // 错误信息（聚合数据字段名是reason，而非errorMsg）
    val result: ExchangeResult,
    val error_code: Int // 兼容部分接口返回字段
)

data class ExchangeResult(
    val rate: Float, // 汇率（1基准货币 = rate 目标货币）
    val base: String, // 基准货币代码
    val to: String, // 目标货币代码
    val updateTime: String // 汇率更新时间（格式：yyyy-MM-dd HH:mm:ss）
)