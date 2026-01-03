package com.example.financemanager.utils

import android.Manifest
import android.content.Context
import android.content.DialogInterface
import android.os.Build
import androidx.appcompat.app.AlertDialog

object PermissionUtils {
    // 存储权限（适配Android 13+）
    fun getStoragePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    // 显示权限申请说明弹窗
    fun showStorageRationaleDialog(context: Context, onConfirm: () -> Unit) {
        AlertDialog.Builder(context)
            .setMessage("需要存储权限来导出Excel文件")
            .setPositiveButton("确定") { _: DialogInterface, _: Int -> onConfirm() }
            .setNegativeButton("取消", null)
            .show()
    }
}