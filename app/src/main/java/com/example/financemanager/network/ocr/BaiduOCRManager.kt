package com.example.financemanager.network.ocr

import android.graphics.Bitmap
import com.baidu.aip.ocr.AipOcr
import com.example.financemanager.BuildConfig
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.*

/**
 * 百度OCR管理类，用于识别小票信息
 */
class BaiduOCRManager {
    // 时间格式常量
    val DATETIME_FORMAT = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    // 初始化AipOcr客户端
    private val client: AipOcr by lazy {
        AipOcr(
            BuildConfig.OCR_APP_ID,
            BuildConfig.OCR_API_KEY,
            BuildConfig.OCR_SECRET_KEY
        ).apply {
            setConnectionTimeoutInMillis(2000)
            setSocketTimeoutInMillis(6000)
        }
    }

    /**
     * 识别小票图片（通用票据识别）
     * @param bitmap 小票图片
     * @return 识别结果（JSON格式），包含金额、时间等信息
     */
    fun recognizeReceipt(bitmap: Bitmap): JSONObject? {
        return try {
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
            val imageBytes = baos.toByteArray()
            val imageBase64 = Base64.getEncoder().encodeToString(imageBytes)

            val options = HashMap<String, String>()
            options["language_type"] = "CHN_ENG"
            options["detect_direction"] = "true"
            options["vertexes_location"] = "true"

            client.receipt(imageBase64, options)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 从识别结果中提取关键信息（金额、时间）
     * @param result OCR识别的JSON结果
     * @return 封装的小票信息（金额、时间）
     */
    fun extractReceiptInfo(result: JSONObject): ReceiptInfo {
        val receiptInfo = ReceiptInfo()
        try {
            if (result.has("words_result")) {
                val wordsResult = result.getJSONArray("words_result")
                for (i in 0 until wordsResult.length()) {
                    val item = wordsResult.getJSONObject(i)
                    val key = item.optString("key", "")
                    val value = item.optString("value", "")

                    when {
                        key.contains("合计") || key.contains("总计") || key.contains("金额") -> {
                            val amount = value.replace("[^0-9.]".toRegex(), "")
                            if (amount.isNotEmpty()) {
                                receiptInfo.amount = amount.toFloat()
                            }
                        }
                        key.contains("日期") || key.contains("时间") -> {
                            receiptInfo.time = value
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return receiptInfo
    }

    // 小票信息封装类
    data class ReceiptInfo(
        var amount: Float = 0f,
        var time: String = ""
    )
}