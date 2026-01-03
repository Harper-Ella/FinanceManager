package com.example.financemanager.network.exchange

import com.example.financemanager.network.RetrofitClient
import com.example.financemanager.utils.ToastUtils
import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * 汇率换算管理类（修复参数名+有效Key+正确响应模型）
 */
class ExchangeManager(private val apiKey: String) {
    private val EXCHANGE_BASE_URL = "http://op.juhe.cn/onebox/"

    // Retrofit服务实例
    private val exchangeApi: ExchangeApi by lazy {
        RetrofitClient.createService(ExchangeApi::class.java, EXCHANGE_BASE_URL)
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
            val response = exchangeApi.getExchangeRate(
                from = baseCurrency,
                to = targetCurrency,
                key = apiKey
            )

            // 接口返回“查询成功”且result不为空
            if (response.reason == "查询成功!" && response.result.isNotEmpty()) {
                // 从数组中匹配“源货币=baseCurrency，目标货币=targetCurrency”的项
                val matchedRate = response.result.find {
                    it.currencyF == baseCurrency && it.currencyT == targetCurrency
                }

                if (matchedRate != null) {
                    // 解析汇率并计算结果
                    val rate = matchedRate.exchange.toFloat()
                    val result = amount * rate
                    Pair(result, matchedRate.updateTime)
                } else {
                    // 未找到匹配的货币对
                    Pair(null, "未找到${baseCurrency}→${targetCurrency}的汇率")
                }
            } else {
                Pair(null, "汇率获取失败：${response.reason}")
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Pair(null, "网络错误：${e.message ?: "未知错误"}")
        }
    }    /**
     * 单独获取汇率（供扩展使用）
     */
    suspend fun getExchangeRate(baseCurrency: String, targetCurrency: String): ExchangeResponse? {
        return try {
            val response = exchangeApi.getExchangeRate(
                from = baseCurrency,
                to = targetCurrency,
                key = apiKey
            )
            if (response.resultcode == "200") response else null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

interface ExchangeApi {
    /**
     * 聚合数据官方实时汇率接口
     * 文档：https://www.juhe.cn/docs/api/id/80
     * @param from 源货币（如CNY）
     * @param to 目标货币（如USD）
     * @param key 聚合数据API Key（必须是真实有效的）
     */
    @GET("exchange/currency")
    suspend fun getExchangeRate(
        @Query("from") from: String,
        @Query("to") to: String,
        @Query("key") key: String
    ): ExchangeResponse
}

// 聚合数据官方真实响应模型
data class ExchangeResponse(
    @SerializedName("resultcode") val resultcode: String, // 结果码（200=成功）
    @SerializedName("reason") val reason: String, // 错误/成功描述
    @SerializedName("result") val result: List<ExchangeResult>,  // 汇率结果（成功时有值）
    @SerializedName("error_code") val errorCode: Int // 错误码（10001=Key无效）
)

// 汇率结果详情
data class ExchangeResult(
    @SerializedName("currencyF") val currencyF: String, // 源货币（如CNY）
    @SerializedName("currencyT") val currencyT: String, // 目标货币（如USD）
    @SerializedName("exchange") val exchange: String,   // 汇率（字符串）
    @SerializedName("updateTime") val updateTime: String // 更新时间
)