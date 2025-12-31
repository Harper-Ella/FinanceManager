package com.example.financemanager.network.ocr

import android.graphics.Bitmap
import com.baidu.aip.ocr.AipOcr
import com.example.financemanager.BuildConfig
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.*

/**
 * 百度OCR管理类，用于识别小票信息
 */
class BaiduOCRManager {
    // 初始化AipOcr客户端
    private val client: AipOcr by lazy {
        // 修正：参数格式对齐，避免语法警告
        AipOcr(
            BuildConfig.OCR_APP_ID,
            BuildConfig.OCR_API_KEY,
            BuildConfig.OCR_SECRET_KEY
        ).apply {
            // 设置网络连接参数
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
            // 将Bitmap转为Base64编码（百度OCR要求）
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos)
            val imageBytes = baos.toByteArray()
            val imageBase64 = Base64.getEncoder().encodeToString(imageBytes)

            // 设置识别参数
            val options = HashMap<String, String>()
            options["language_type"] = "CHN_ENG" // 中英混合
            options["detect_direction"] = "true" // 检测图片方向
            options["vertexes_location"] = "true" // 返回文字坐标

            // 调用通用票据识别接口
            val result = client.receipt(imageBase64, options)
            result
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
            // 容错处理：避免JSON字段不存在导致崩溃
            if (result.has("words_result")) {
                val wordsResult = result.getJSONArray("words_result")
                // 遍历识别结果，提取金额和时间
                for (i in 0 until wordsResult.length()) {
                    val item = wordsResult.getJSONObject(i)
                    val key = if (item.has("key")) item.getString("key") else ""
                    val value = if (item.has("value")) item.getString("value") else ""

                    when {
                        // 匹配金额关键词（小票常见的"合计"、"总计"等）
                        key.contains("合计") || key.contains("总计") || key.contains("金额") -> {
                            // 提取数字（过滤非数字字符）
                            val amount = value.replace("[^0-9.]".toRegex(), "")
                            if (amount.isNotEmpty()) {
                                receiptInfo.amount = amount.toFloat()
                            }
                        }
                        // 匹配时间关键词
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
        var amount: Float = 0f, // 小票金额
        var time: String = "" // 小票时间
    )
}