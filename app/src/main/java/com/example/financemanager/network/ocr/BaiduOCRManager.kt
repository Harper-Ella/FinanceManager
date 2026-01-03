package com.example.financemanager.network.ocr

import android.graphics.Bitmap
import android.util.Base64
import com.example.financemanager.network.RetrofitClient
import retrofit2.http.*
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.*

class BaiduOCRManager(appId: String, apiKey: String, secretKey: String) {
    // 补充：OCRActivity中调用的时间格式化常量
    val DATETIME_FORMAT = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    private val apiKey = "O43n0e2FCU2mwyTU4QucolgS"
    private val secretKey = "VMTa7sU8HtPFF9ynDPCw1Jj8RJ3xiNoy"

    private val ocrService = RetrofitClient.createOcrService(OcrService::class.java)
    private val tokenService = RetrofitClient.createOcrService(TokenService::class.java)

    /**
     * 获取百度OCR AccessToken（核心：处理URL编码+异常增强）
     */
    private suspend fun getAccessToken(): String? {
        return try {
            val response = tokenService.getAccessToken(
                grantType = "client_credentials",
                clientId = apiKey,
                clientSecret = secretKey
            )
            // 空值校验：防止token为空导致后续崩溃
            if (response.access_token.isNullOrEmpty()) {
                null
            } else {
                response.access_token
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 识别小票（核心优化：增强异常处理+类型安全）
     */
    suspend fun recognizeReceipt(bitmap: Bitmap): ReceiptInfo {
        val receiptInfo = ReceiptInfo()
        try {
            val accessToken = getAccessToken() ?: return receiptInfo

            // 1. Bitmap转Base64（百度API要求：无换行+URL安全）
            val base64Image = bitmapToBase64(bitmap) ?: return receiptInfo
            // 2. 调用百度通用票据识别接口
            val response = ocrService.recognizeReceipt(
                accessToken = accessToken,
                image = URLEncoder.encode(base64Image, "UTF-8"),
                type = "receipt"
            )
            // 3. 解析返回结果（适配百度实际返回格式+空值保护）
            response.words_result?.takeIf { it.isNotEmpty() }?.forEach { (key, value) ->
                // 空值过滤：避免key/value为空导致崩溃
                if (key.isNullOrEmpty() || value.isNullOrEmpty()) return@forEach

                when {
                    // 增强金额匹配：兼容"总计/实付/金额"等关键词
                    key.contains("合计") || key.contains("金额") ||
                            key.contains("总计") || key.contains("实付") -> {
                        val amountStr = value.replace("[^0-9.]".toRegex(), "")
                        if (amountStr.isNotEmpty()) {
                            receiptInfo.amount = amountStr.toFloat()
                        }
                    }
                    // 增强时间匹配：兼容"日期/时间/年月日"等关键词
                    key.contains("日期") || key.contains("时间") ||
                            key.contains("年月日") -> {
                        receiptInfo.time = value
                    }
                }
            }
        } catch (e: NumberFormatException) {
            // 单独捕获金额转换异常
            e.printStackTrace()
            receiptInfo.amount = 0f
        } catch (e: Exception) {
            // 通用异常捕获
            e.printStackTrace()
        }
        return receiptInfo
    }

    /**
     * OCRActivity中调用的extractReceiptInfo方法（补充缺失）
     */
    fun extractReceiptInfo(receiptInfo: ReceiptInfo): ReceiptInfo {
        // 可在此扩展额外的信息处理逻辑（如时间格式标准化）
        return receiptInfo.apply {
            // 示例：标准化时间格式（如果识别的时间格式不统一）
            if (time.isNotEmpty() && !time.contains(":")) {
                time = "$time 00:00:00"
            }
        }
    }

    /**
     * Bitmap转Base64（适配百度API：去除换行符+不包含头信息）
     */
    private fun bitmapToBase64(bitmap: Bitmap): String? {
        return try {
            val baos = ByteArrayOutputStream()
            // 压缩图片（平衡体积和识别率，80%压缩率）
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
            val bytes = baos.toByteArray()
            // Base64编码：NO_WRAP去除换行，URL_SAFE适配URL传输
            Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // 小票信息数据类（增强：默认值+不可变优化）
    data class ReceiptInfo(
        var amount: Float = 0f,
        var time: String = ""
    )
}

/**
 * Token请求接口（适配百度OAuth2.0）
 */
interface TokenService {
    @POST("oauth/2.0/token")
    suspend fun getAccessToken(
        @Query("grant_type") grantType: String,
        @Query("client_id") clientId: String,
        @Query("client_secret") clientSecret: String
    ): TokenResponse
}

/**
 * OCR识别接口（适配百度通用票据识别V1）
 */
interface OcrService {
    @POST("rest/2.0/ocr/v1/receipt")
    suspend fun recognizeReceipt(
        @Query("access_token") accessToken: String,
        @Query("image") image: String, // Base64编码的图片（URL编码后）
        @Query("type") type: String = "receipt" // 通用票据类型
    ): OcrReceiptResponse
}

/**
 * Token返回数据类（空值保护：添加默认值）
 */
data class TokenResponse(
    val access_token: String = "",
    val expires_in: Long = 0
)

/**
 * OCR识别返回数据类（适配百度实际返回格式+空值保护）
 */
data class OcrReceiptResponse(
    val log_id: Long = 0,
    val words_result: Map<String, String>? = emptyMap() // 核心：key=字段名，value=字段值
)