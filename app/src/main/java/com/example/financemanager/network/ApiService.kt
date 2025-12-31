package com.example.financemanager.network

import com.example.financemanager.network.exchange.ExchangeResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * 网络接口定义（汇率换算用）
 */
interface ApiService {
    /**
     * 汇率换算接口（使用聚合数据API，需替换为自己的key）
     * base: 基准货币（如CNY）
     * to: 目标货币（如USD）
     * 接口文档：https://www.juhe.cn/docs/api/id/80
     */
    @GET("get汇率接口路径") // 替换为实际接口路径（如聚合数据的汇率接口）
    suspend fun getExchangeRate(
        @Query("base") baseCurrency: String,
        @Query("to") targetCurrency: String,
        @Query("key") apiKey: String // 替换为你的聚合数据API Key
    ): ExchangeResponse
}