package com.example.financemanager.network

import com.example.financemanager.network.exchange.ExchangeResponse

import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * 统一网络接口定义（包含汇率、百度OCR）
 */
interface ApiService {
    // ==================== 1. 汇率接口 ====================
    /**
     * 聚合数据-实时汇率接口
     * 接口文档：https://www.juhe.cn/docs/api/id/80
     * @param from 基准货币代码（如CNY）
     * @param to 目标货币代码（如USD）
     * @param key 聚合数据API Key
     * @return 汇率响应结果
     */
    @GET("exchange/currency")
    suspend fun getExchangeRate(
        @Query("from") from: String,
        @Query("to") to: String,
        @Query("key") key: String
    ): ExchangeResponse
}