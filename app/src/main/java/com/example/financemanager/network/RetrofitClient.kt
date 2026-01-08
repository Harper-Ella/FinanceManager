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
 * 已移除百度OCR相关配置，适配阿里云OCR SDK场景
 */
object RetrofitClient {
    // ========== 常量配置 ==========
    private const val TIMEOUT_SECONDS = 15L // 通用接口超时时间
    private const val MAX_RETRY = 3 // 统一重试次数

    // BaseUrl配置（仅保留汇率接口，移除百度OCR）
    const val BASE_URL_EXCHANGE =  "http://op.juhe.cn/onebox/"// 聚合数据-汇率

    // ========== Gson配置 ==========
    private val gson: Gson by lazy {
        GsonBuilder()
            .setLenient() // 兼容非标准JSON格式
            .serializeNulls() // 序列化空值字段
            .disableHtmlEscaping() // 禁用HTML转义
            .setDateFormat("yyyy-MM-dd HH:mm:ss") // 统一时间格式
            .create()
    }

    // ========== 日志拦截器 ==========
    private val loggingInterceptor: HttpLoggingInterceptor by lazy {
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY // 调试版：打印完整日志
            } else {
                HttpLoggingInterceptor.Level.NONE // 正式版：关闭日志
            }
        }
    }

    // ========== 通用OkHttp客户端（带重试+超时） ==========
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            // 重试拦截器（统一处理所有接口重试）
            .addInterceptor { chain ->
                var retryCount = 0
                val request = chain.request()
                var response = chain.proceed(request)

                while (!response.isSuccessful && retryCount < MAX_RETRY) {
                    retryCount++
                    response.close()
                    TimeUnit.MILLISECONDS.sleep(500) // 重试间隔
                    response = chain.proceed(request)
                }
                response
            }
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS) // 恢复通用超时（移除OCR特殊配置）
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS) // 恢复通用超时
            .retryOnConnectionFailure(true)
            .cache(null)
            .build()
    }

    // ========== 核心方法：创建Service实例 ==========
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

    // ========== 快捷方法 ==========
    /**
     * 创建汇率接口Service
     */
    fun <T> createExchangeService(clazz: Class<T>): T = createService(clazz, BASE_URL_EXCHANGE)
}