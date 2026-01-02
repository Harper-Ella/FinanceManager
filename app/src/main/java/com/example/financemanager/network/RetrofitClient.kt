package com.example.financemanager.network

import com.example.financemanager.BuildConfig
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Retrofit网络请求工具类
 * 支持多BaseUrl、统一超时配置、日志拦截器、Gson空值兼容
 */
object RetrofitClient {
    // ========== 常量配置（规范命名+精简） ==========
    // 超时时间（秒）- 全大写+下划线命名（符合Kotlin常量规范）
    private const val TIMEOUT_SECONDS = 10L

    // 预设BaseUrl（统一管理，方便维护）
    const val BASE_URL_EXCHANGE = "https://v.juhe.cn/exchange/" // 聚合数据-汇率
    const val BASE_URL_OCR = "https://aip.baidubce.com/" // 百度OCR

    // ========== Gson配置（优化：避免空值解析崩溃） ==========
    private val gson: Gson by lazy {
        GsonBuilder()
            .setLenient() // 兼容非标准JSON格式
            .serializeNulls() // 序列化空值字段
            .disableHtmlEscaping() // 禁用HTML转义（适配百度OCR接口）
            .setDateFormat("yyyy-MM-dd HH:mm:ss") // 统一时间格式
            .create()
    }

    // ========== 日志拦截器（优化：调试/正式版区分） ==========
    private val loggingInterceptor: HttpLoggingInterceptor by lazy {
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY // 调试版：打印完整日志（请求/响应体）
            } else {
                HttpLoggingInterceptor.Level.NONE // 正式版：关闭日志（安全）
            }
        }
    }

    // ========== OkHttp客户端（优化：增强稳定性） ==========
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            // 超时配置（统一管理）
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            // 优化：防止网络抖动导致的重复请求
            .retryOnConnectionFailure(true)
            // 优化：禁用缓存（适配实时接口如汇率/OCR）
            .cache(null)
            .build()
    }

    // ========== 核心方法：创建Service实例（通用+精简） ==========
    /**
     * 创建Retrofit Service实例（通用方法）
     * @param clazz Service接口类
     * @param baseUrl 接口基准域名
     * @return 实例化的Service
     */
    fun <T> createService(clazz: Class<T>, baseUrl: String): T {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(clazz)
    }

    // ========== 快捷方法（简化调用，无冗余） ==========
    /**
     * 创建汇率接口Service
     */
    fun <T> createExchangeService(clazz: Class<T>): T = createService(clazz, BASE_URL_EXCHANGE)

    /**
     * 创建OCR接口Service
     */
    fun <T> createOcrService(clazz: Class<T>): T = createService(clazz, BASE_URL_OCR)
}