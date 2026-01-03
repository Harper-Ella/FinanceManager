package com.example.financemanager.utils

import android.content.Context
import android.os.Environment
import com.example.financemanager.data.model.Record
import org.apache.poi.ss.usermodel.*
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

object ExcelUtils {
    private const val SHEET_NAME = "记账记录"
    private val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())

    fun exportRecordsToExcel(context: Context, records: List<Record>): String? {
        val excelFileName = "财务记录导出_${dateFormat.format(Date())}.xlsx"
        return try {
            // 1. 创建Excel工作簿
            val workbook: Workbook = XSSFWorkbook()
            val sheet: Sheet = workbook.createSheet(SHEET_NAME)

            // 2. 创建表头
            val headers = arrayOf("序号", "金额", "类型", "分类", "备注", "记账时间", "月份", "创建时间")
            val headerRow: Row = sheet.createRow(0)
            headers.forEachIndexed { index, header ->
                val cell: Cell = headerRow.createCell(index)
                cell.setCellValue(header)
                // 设置表头样式（可选，提升可读性）
                val cellStyle = workbook.createCellStyle()
                cellStyle.fillForegroundColor = IndexedColors.LIGHT_BLUE.index
                cellStyle.fillPattern = FillPatternType.SOLID_FOREGROUND
                cell.cellStyle = cellStyle
            }

            // 3. 填充数据（处理空值）
            records.forEachIndexed { index, record ->
                val row: Row = sheet.createRow(index + 1)
                row.createCell(0).setCellValue((index + 1).toString())
                row.createCell(1).setCellValue(record.amount.toString())
                row.createCell(2).setCellValue(if (record.type == 0) "支出" else "收入")
                row.createCell(3).setCellValue(record.category ?: "未分类")
                row.createCell(4).setCellValue(record.remark ?: "无备注")
                row.createCell(5).setCellValue(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(record.recordTime))
                row.createCell(6).setCellValue(record.month ?: "")
                row.createCell(7).setCellValue(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(record.createTime))
            }

            // 4. 调整列宽
            headers.indices.forEach { sheet.autoSizeColumn(it) }

            // 🔥 修复：使用应用专属目录（无需额外权限）
            val exportDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "FinanceExports")
            if (!exportDir.exists()) exportDir.mkdirs() // 自动创建目录
            val excelFile = File(exportDir, excelFileName)

            // 5. 写入文件（捕获IO异常）
            FileOutputStream(excelFile).use { outputStream ->
                workbook.write(outputStream)
            }
            workbook.close()

            // 返回文件路径 + 提示用户如何找到文件
            "${excelFile.absolutePath}\n（可在“文件管理→Android→data→com.example.financemanager→files→Documents→FinanceExports”中查看）"
        } catch (e: IOException) {
            e.printStackTrace()
            "导出失败：${e.message}"
        } catch (e: Exception) {
            e.printStackTrace()
            "导出失败：未知错误"
        }
    }
}