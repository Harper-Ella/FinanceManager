package com.example.financemanager.utils

import android.content.Context
import android.os.Environment
import com.example.financemanager.data.model.Record
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

object ExcelUtils {
    private val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
    private val displayDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    /**
     * 导出记账记录到CSV文件（Android原生支持，无第三方库）
     */
    fun exportRecordsToExcel(context: Context, records: List<Record>): String? {
        if (records.isEmpty()) {
            return "暂无记账记录可导出"
        }

        val csvFileName = "财务记录导出_${dateFormat.format(Date())}.csv"
        return try {
            // 应用专属目录（无需存储权限）
            val exportDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "FinanceExports")
            if (!exportDir.exists() && !exportDir.mkdirs()) {
                return "导出失败：无法创建导出目录"
            }
            val csvFile = File(exportDir, csvFileName)

            // 写入CSV（解决中文乱码+特殊字符转义）
            FileWriter(csvFile).use { writer ->
                writer.write("\uFEFF") // BOM头：解决Excel中文乱码
                // 表头
                writer.write("序号,金额,类型,分类,备注,记账时间,月份,创建时间\n")
                // 数据行
                records.forEachIndexed { index, record ->
                    val row = mutableListOf(
                        (index + 1).toString(),
                        record.amount?.toString() ?: "0",
                        if (record.type == 0) "支出" else "收入",
                        record.category ?: "未分类",
                        escapeCsvValue(record.remark ?: "无备注"),
                        record.recordTime?.let { displayDateFormat.format(it) } ?: "未设置",
                        record.month ?: "未设置",
                        record.createTime?.let { displayDateFormat.format(it) } ?: "未设置"
                    )
                    writer.write(row.joinToString(",") + "\n")
                }
            }

            "导出成功！文件路径：\n${csvFile.absolutePath}\n（文件管理→Android→data→com.example.financemanager→files→Documents→FinanceExports）"
        } catch (e: Exception) {
            e.printStackTrace()
            "导出失败：${e.message ?: "未知错误"}"
        }
    }

    /**
     * CSV特殊字符转义
     */
    private fun escapeCsvValue(value: String): String {
        var escaped = value.replace("\"", "\"\"")
        if (escaped.contains(",") || escaped.contains("\n") || escaped.contains("\"")) {
            escaped = "\"$escaped\""
        }
        return escaped
    }
}