package com.example.financemanager.network.ocr

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

private const val API_KEY = "DTlydWcTm50ncd1PqkMwZ5bE"
private const val SECRET_KEY = "Gr7dp74Ikuobc5a2o8N3yxSbhvqWRVRb"

// 识别结果数据类
data class ReceiptInfo(
    var amount: Double = 0.0,
    var time: String = "",
    var merchant: String = "",
    var type: String = "支出" // 默认支出
)

class BaiduOCRManager {
    // Retrofit服务
    private val tokenService: TokenService by lazy {
        RetrofitClient.instance.create(TokenService::class.java)
    }
    private val ocrService: OcrService by lazy {
        RetrofitClient.instance.create(OcrService::class.java)
    }

    // Token缓存
    private var cachedToken: String? = null
    private var tokenExpireTime: Long = 0L

    // 最大重试次数
    private val MAX_RETRY = 3

    /**
     * 通用文字识别（高精度版）- 适配拍照识别场景
     */
    suspend fun recognizeReceipt(bitmap: Bitmap): ReceiptInfo {
        val receiptInfo = ReceiptInfo()
        return withContext(Dispatchers.IO) {
            try {
                // 1. 校验图片有效性
                if (bitmap.isRecycled) {
                    return@withContext receiptInfo
                }

                // 2. 获取有效Token
                val accessToken = getValidAccessToken() ?: return@withContext receiptInfo

                // 3. 图片压缩并转Base64
                val compressedBitmap = compressBitmap(bitmap, 800)
                val base64Image = bitmapToBase64(compressedBitmap) ?: return@withContext receiptInfo

                // 4. 带重试的OCR识别请求（移除无用的receiptType参数）
                val ocrResult = requestOcrWithRetry(accessToken, base64Image)
                if (ocrResult == null) return@withContext receiptInfo

                // 5. 解析高精度版接口响应
                parseAccurateBasicResult(ocrResult, receiptInfo)

            } catch (e: Exception) {
                e.printStackTrace()
            }
            return@withContext receiptInfo
        }
    }

    /**
     * 获取有效AccessToken（带缓存）
     */
    private suspend fun getValidAccessToken(): String? {
        // 检查缓存是否有效（提前5分钟过期）
        if (cachedToken != null && System.currentTimeMillis() < tokenExpireTime) {
            return cachedToken
        }

        return withContext(Dispatchers.IO) {
            try {
                val response = tokenService.getAccessToken(
                    "client_credentials",
                    API_KEY,
                    SECRET_KEY
                )
                if (response.isSuccessful && response.body() != null) {
                    val tokenData = response.body()!!
                    cachedToken = tokenData.access_token
                    // 计算过期时间（秒转毫秒，提前5分钟失效）
                    tokenExpireTime = System.currentTimeMillis() + (tokenData.expires_in - 300) * 1000L
                    return@withContext tokenData.access_token
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return@withContext null
        }
    }

    /**
     * 带重试机制的OCR请求（适配accurate_basic接口）
     */
    private suspend fun requestOcrWithRetry(
        token: String,
        base64Image: String
    ): OcrResponse? {
        var retryCount = 0
        while (retryCount < MAX_RETRY) {
            try {
                // 调用高精度版接口，使用FormUrlEncoded自动处理参数编码
                val response = ocrService.recognizeReceipt(
                    contentType = "application/x-www-form-urlencoded",
                    token = token,
                    image = base64Image,
                    languageType = "CHN_ENG" // 中英混合识别
                )
                if (response.isSuccessful && response.body() != null) {
                    // 打印原始响应（方便调试）
                    println("OCR原始响应：${response.body()}")
                    return response.body()
                } else {
                    // 修复：先保存errorBody字符串，避免流被消耗
                    val errorBody = response.errorBody()?.string() ?: "无错误信息"
                    println("OCR请求失败：${response.code()} - $errorBody")
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            retryCount++
            // 重试间隔（1秒）
            withContext(Dispatchers.IO) {
                TimeUnit.SECONDS.sleep(1)
            }
        }
        return null
    }

    /**
     * 解析高精度版接口响应（核心修改：适配words字段）
     */
    private fun parseAccurateBasicResult(ocrResult: OcrResponse, receiptInfo: ReceiptInfo) {
        // 1. 拼接所有识别到的文字
        val allText = ocrResult.words_result?.joinToString("\n") { it.words ?: "" } ?: ""
        if (allText.isEmpty()) {
            println("OCR未识别到任何文字")
            return
        }
        println("OCR识别到文字：$allText")

        // 2. 提取金额（匹配“总价/应付/合计/实付/金额”+数字）
        val amountPattern = Regex("(总价|应付|合计|实付|金额)[:：]?\\s*(\\d+\\.?\\d{0,2})")
        val amountMatch = amountPattern.find(allText)
        if (amountMatch != null) {
            receiptInfo.amount = amountMatch.groupValues[2].toDoubleOrNull() ?: 0.0
        }

        // 3. 提取时间（匹配“交易时间/消费日期/日期”+日期格式）
        val timePattern = Regex("(交易时间|消费日期|日期)[:：]?\\s*(\\d{4}[-/]?\\d{2}[-/]?\\d{2}(\\s+\\d{2}:\\d{2})?)")
        val timeMatch = timePattern.find(allText)
        if (timeMatch != null) {
            receiptInfo.time = normalizeTime(timeMatch.groupValues[2])
        }

        // 4. 提取商户名称（匹配“商户/店名/商家”）
        val merchantPattern = Regex("(商户|店名|商家)[:：]?\\s*(.*)")
        val merchantMatch = merchantPattern.find(allText)
        if (merchantMatch != null) {
            receiptInfo.merchant = merchantMatch.groupValues[2].trim()
        }
    }

    /**
     * 图片压缩（避免大图片识别失败）
     */
    private fun compressBitmap(bitmap: Bitmap, maxWidth: Int): Bitmap {
        val width = bitmap.width
        if (width <= maxWidth) {
            return bitmap // 无需压缩
        }
        val scale = maxWidth.toFloat() / width.toFloat()
        val newHeight = (bitmap.height * scale).toInt()
        return Bitmap.createScaledBitmap(bitmap, maxWidth, newHeight, true)
    }

    /**
     * Bitmap转Base64
     */
    private fun bitmapToBase64(bitmap: Bitmap): String? {
        return try {
            ByteArrayOutputStream().use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
                val bytes = outputStream.toByteArray()
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 时间格式标准化
     */
    private fun normalizeTime(timeStr: String): String {
        // 修复：将-放在末尾，避免正则引擎误判为字符范围
        val cleanTime = timeStr.replace("[^0-9:/\\s-]".toRegex(), "")
        return when {
            // 格式：20240103 → 2024-01-03 00:00:00
            cleanTime.matches(Regex("\\d{8}")) -> {
                "${cleanTime.substring(0,4)}-${cleanTime.substring(4,6)}-${cleanTime.substring(6,8)} 00:00:00"
            }
            // 格式：2024-01-03 → 2024-01-03 00:00:00
            cleanTime.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) -> {
                "$cleanTime 00:00:00"
            }
            // 格式：2024-01-03 12:30 → 2024-01-03 12:30:00
            cleanTime.matches(Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")) -> {
                "$cleanTime:00"
            }
            // 格式：2024/01/03 → 2024-01-03 00:00:00
            cleanTime.matches(Regex("\\d{4}/\\d{2}/\\d{2}")) -> {
                cleanTime.replace("/", "-") + " 00:00:00"
            }
            else -> cleanTime
        }
    }
}

// Retrofit客户端（带重试和日志）
object RetrofitClient {
    val instance: Retrofit by lazy {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .addInterceptor { chain ->
                // 重试拦截器
                val maxRetry = 3
                var retryCount = 0
                var request = chain.request()
                var response = chain.proceed(request)

                while (!response.isSuccessful && retryCount < maxRetry) {
                    retryCount++
                    response.close()
                    response = chain.proceed(request)
                }
                response
            }
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl("https://aip.baidubce.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}

// Token请求服务
interface TokenService {
    @retrofit2.http.POST("oauth/2.0/token")
    suspend fun getAccessToken(
        @retrofit2.http.Query("grant_type") grantType: String,
        @retrofit2.http.Query("client_id") clientId: String,
        @retrofit2.http.Query("client_secret") clientSecret: String
    ): retrofit2.Response<AccessTokenResponse>
}

// OCR请求服务（适配accurate_basic接口）
interface OcrService {
    @retrofit2.http.POST("rest/2.0/ocr/v1/accurate_basic")
    @retrofit2.http.FormUrlEncoded // 表单编码（必须）
    suspend fun recognizeReceipt(
        @retrofit2.http.Header("Content-Type") contentType: String,
        @retrofit2.http.Field("token") token: String, // 百度OCR的access_token
        @retrofit2.http.Field("image") image: String, // 图片Base64编码
        @retrofit2.http.Field("language_type") languageType: String
    ): retrofit2.Response<OcrResponse>
}

// Token响应模型
data class AccessTokenResponse(
    val access_token: String,
    val expires_in: Int
)

// OCR响应模型
data class OcrResponse(
    val words_result: List<OcrItem>?,
    val error_code: Int? = null,
    val error_msg: String? = null
)

// 适配高精度版接口的Item模型（
data class OcrItem(
    val words: String?
)