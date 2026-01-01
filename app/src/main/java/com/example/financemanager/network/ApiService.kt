package com.example.financemanager.network

import com.example.financemanager.network.exchange.ExchangeResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * 网络接口定义（汇率换算用）
 */
interface ApiService {
    /**
     * 聚合数据-实时汇率接口
     * 接口文档：https://www.juhe.cn/docs/api/id/80
     * @param base 基准货币代码（如CNY）
     * @param to 目标货币代码（如USD）
     * @param key 聚合数据API Key
     * @return 汇率响应结果
     */
    @GET("json.shtml") // 聚合数据汇率接口路径
    suspend fun getExchangeRate(
        @Query("from") base: String, // 聚合数据参数名是from，而非base
        @Query("to") to: String,
        @Query("key") key: String
    ): ExchangeResponse
}