package com.example.financemanager.network.ocr

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.Proxy
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class AliOCRManager {
    // 你的ALAPI配置（与文档一致）
    private val ocrUrl = "https://v3.alapi.cn/api/ocr/text" // 与API地址一致
    private val alapiToken = "iajtrdpyjr3lxqvec4pxadgr1kvttg" // 你的Token
    private val TAG = "AliOCRManager"

    // OkHttpClient（适配HTTPS+超时）
    private val okHttpClient by lazy {
        // 忽略SSL证书（解决部分设备HTTPS验证失败）
        val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        })
        val sslContext = SSLContext.getInstance("SSL")
        sslContext.init(null, trustAllCerts, SecureRandom())

        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .proxy(Proxy.NO_PROXY) // 强制关闭代理，避免连接失败
            .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true } // 忽略域名验证
            .addInterceptor(HttpLoggingInterceptor { message ->
                Log.d(TAG, "ALAPI-OCR日志：$message")
            }.setLevel(HttpLoggingInterceptor.Level.BODY))
            .build()
    }

    /**
     * 调用ALAPI识别小票（参数：input_type=base64，input_data=图片Base64）
     */
    suspend fun recognizeReceipt(bitmap: Bitmap): ReceiptResult {
        // 最多重试2次
        repeat(2) { retryCount ->
            try {
                // 1. 验证Bitmap有效性
                if (bitmap.width <= 0 || bitmap.height <= 0) {
                    Log.e(TAG, "无效Bitmap：宽=${bitmap.width}，高=${bitmap.height}")
                    return ReceiptResult()
                }

                // 2. 转换Bitmap为Base64（严格适配API要求）
                val base64Image = bitmapToBase64(bitmap)
                if (base64Image.isBlank()) {
                    Log.e(TAG, "Bitmap转Base64失败")
                    return ReceiptResult()
                }
                Log.d(TAG, "Base64编码长度：${base64Image.length / 1024}KB")

                // 3. 构建请求参数（严格匹配API要求：token、input_type、input_data）
                val requestParams = JSONObject().apply {
                    put("token", alapiToken)         // 你的Token
                    put("input_type", "base64")      // 固定值：base64
                    put("input_data", base64Image)   // 图片的Base64编码
                }.toString()

                // 4. 构建POST请求（与API要求一致）
                val request = Request.Builder()
                    .url(ocrUrl)
                    .header("Content-Type", "application/json") // 必须是JSON格式
                    .post(requestParams.toRequestBody("application/json".toMediaType()))
                    .build()

                // 5. 发送请求并解析结果
                okHttpClient.newCall(request).execute().use { response ->
                    Log.d(TAG, "响应状态码：${response.code}，重试次数：$retryCount")
                    if (!response.isSuccessful) {
                        val errorBody = response.body?.string() ?: "无响应体"
                        Log.e(TAG, "ALAPI请求失败：状态码=${response.code}，响应体=$errorBody")
                        // 非最后一次重试则继续
                        if (retryCount < 1) {
                            Log.d(TAG, "进行第${retryCount + 2}次重试...")
                            return@repeat
                        }
                        return ReceiptResult()
                    }
                    val responseBody = response.body?.string() ?: ""
                    if (responseBody.isBlank()) {
                        Log.e(TAG, "ALAPI返回空文本")
                        if (retryCount < 1) {
                            Log.d(TAG, "进行第${retryCount + 2}次重试...")
                            return@repeat
                        }
                        return ReceiptResult()
                    }
                    return parseReceiptResult(responseBody)
                }
            } catch (e: Exception) {
                Log.e(TAG, "OCR识别异常（重试次数：$retryCount）", e)
                // 所有重试失败后返回默认结果
                if (retryCount >= 1) {
                    return ReceiptResult()
                }
            }
        }
        return ReceiptResult()
    }

    /**
     * 将Bitmap转为Base64字符串（严格适配API的base64要求）
     */
    private fun bitmapToBase64(bitmap: Bitmap): String {
        return try {
            ByteArrayOutputStream().use { outputStream ->
                // 压缩为JPEG（质量50%，避免Base64过长）
                val scaledBitmap = if (bitmap.width > 800 || bitmap.height > 800) {
                    val scale = 800f / max(bitmap.width, bitmap.height)
                    Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
                } else {
                    bitmap
                }
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
                if (scaledBitmap != bitmap) scaledBitmap.recycle()

                // 转为Base64（NO_WRAP：无换行符，严格匹配API要求）
                Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Bitmap转Base64失败", e)
            ""
        }
    }

    /**
     * 解析ALAPI返回的OCR结果
     */
    private fun parseReceiptResult(response: String): ReceiptResult {
        return try {
            val json = JSONObject(response)
            // 兼容success字段（int/boolean）
            val success = if (json.get("success") is Int) {
                json.getInt("success") == 1
            } else {
                json.getBoolean("success")
            }
            if (!success) {
                val errorMsg = json.getString("message")
                Log.e(TAG, "ALAPI识别失败：$errorMsg")
                return ReceiptResult()
            }

            // 获取识别文本（兼容API返回结构）
            val content = if (json.has("data")) {
                json.getJSONObject("data").optString("content", "")
            } else {
                json.optString("content", "")
            }
            Log.d(TAG, "ALAPI识别原始文本：$content")
            if (content.isBlank()) {
                Log.e(TAG, "ALAPI返回空文本")
                return ReceiptResult()
            }

            // 提取时间和金额（优化正则）
            val timeRegex = Regex("""\d{4}[-./年]\d{1,2}[-./月]\d{1,2}(?:\s+\d{1,2}[:：]\d{1,2}(?:[:：]\d{1,2})?)?""")
            val time = timeRegex.find(content)?.value?.replace(Regex("[年日月./]"), "-") ?: "未识别"

            val amountRegex = Regex("""(总计|合计|实付|金额)[:：]?\s*(\d+\.?\d{0,2})|(\d+\.?\d{0,2})\s*(元|￥)""")
            val amount = amountRegex.find(content)?.let {
                it.groupValues[2].takeIf { it.isNotBlank() } ?: it.groupValues[3]
            } ?: "未识别"

            ReceiptResult(time, amount)
        } catch (e: Exception) {
            Log.e(TAG, "解析OCR结果失败", e)
            ReceiptResult()
        }
    }

    private fun max(a: Int, b: Int): Int = if (a > b) a else b

    /**
     * 识别结果数据类
     */
    data class ReceiptResult(
        val time: String = "未识别",
        val amount: String = "未识别"
    )
}