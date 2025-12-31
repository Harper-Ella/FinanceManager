package com.example.financemanager.utils

import android.os.Environment
import com.example.financemanager.data.model.Record
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.ss.usermodel.Workbook
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object ExcelUtils {
    private const val SHEET_NAME = "记账记录"

    fun exportRecordsToExcel(records: List<Record>): String? {
        val excelFileName = "财务记录导出_${DateUtils.getCurrentDate()}.xlsx"

        return try {
            val workbook: Workbook = XSSFWorkbook()
            val sheet: Sheet = workbook.createSheet(SHEET_NAME)

            // 表头
            val headers = arrayOf("序号", "金额", "类型", "分类", "备注", "记账时间", "月份", "创建时间")
            val headerRow: Row = sheet.createRow(0)
            headers.forEachIndexed { index, header ->
                headerRow.createCell(index).setCellValue(header)
            }

            // 填充数据（内部做类型转换）
            records.forEachIndexed { index, record ->
                val row: Row = sheet.createRow(index + 1)
                // 序号（Long转String，避免Double精度问题）
                row.createCell(0).setCellValue(record.id.toString())
                // 金额（Float转Double）
                row.createCell(1).setCellValue(record.amount.toDouble())
                // 类型
                row.createCell(2).setCellValue(if (record.type == 0) "支出" else "收入")
                // 分类
                row.createCell(3).setCellValue(record.category)
                // 备注
                row.createCell(4).setCellValue(record.remark)
                // 记账时间（Date转String）
                row.createCell(5).setCellValue(DateUtils.formatDate(record.recordTime))
                // 月份
                row.createCell(6).setCellValue(record.month)
                // 创建时间（Date转String）
                row.createCell(7).setCellValue(DateUtils.formatDate(record.createTime))
            }

            // 调整列宽
            headers.indices.forEach { sheet.autoSizeColumn(it) }

            // 保存文件
            val excelFile = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), excelFileName)
            FileOutputStream(excelFile).use { workbook.write(it) }
            workbook.close()

            excelFile.absolutePath
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }
    }
}