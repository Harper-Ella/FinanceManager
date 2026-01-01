package com.example.financemanager.utils

import android.Manifest
import android.content.Context
import android.content.DialogInterface
import android.os.Build
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.FragmentActivity
import androidx.activity.result.contract.ActivityResultContracts

/**
 * 权限申请工具类（使用Android原生API，无第三方依赖）
 */
object PermissionUtils {
    // 相机+存储权限（OCR识别用）
    private val CAMERA_STORAGE_PERMISSIONS = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.CAMERA, Manifest.permission.READ_MEDIA_IMAGES)
    } else {
        arrayOf(Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    // 存储权限（Excel导出用）
    private val STORAGE_PERMISSIONS = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }

    /**
     * 申请相机+存储权限
     */
    fun requestCameraStoragePermission(
        activity: FragmentActivity,
        onGranted: () -> Unit,
        onDenied: () -> Unit = {}
    ) {
        // 注册权限申请Contract
        val permissionLauncher = activity.registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            // 检查所有权限是否都被授予
            val allGranted = permissions.all { it.value }
            if (allGranted) {
                onGranted()
            } else {
                // 检查是否有被永久拒绝的权限
                val shouldShowRationale = CAMERA_STORAGE_PERMISSIONS.any {
                    activity.shouldShowRequestPermissionRationale(it)
                }
                if (shouldShowRationale) {
                    showRationaleDialog(activity, "需要相机和存储权限来识别小票") {
                        requestCameraStoragePermission(activity, onGranted, onDenied)
                    }
                } else {
                    ToastUtils.showShort("权限已被永久拒绝，请在设置中开启")
                    onDenied()
                }
            }
        }

        // 启动权限申请
        permissionLauncher.launch(CAMERA_STORAGE_PERMISSIONS)
    }

    /**
     * 申请存储权限（Excel导出）
     */
    fun requestStoragePermission(
        activity: FragmentActivity,
        onGranted: () -> Unit,
        onDenied: () -> Unit = {}
    ) {
        val permissionLauncher = activity.registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            val allGranted = permissions.all { it.value }
            if (allGranted) {
                onGranted()
            } else {
                val shouldShowRationale = STORAGE_PERMISSIONS.any {
                    activity.shouldShowRequestPermissionRationale(it)
                }
                if (shouldShowRationale) {
                    showRationaleDialog(activity, "需要存储权限来导出Excel文件") {
                        requestStoragePermission(activity, onGranted, onDenied)
                    }
                } else {
                    ToastUtils.showShort("权限已被永久拒绝，请在设置中开启")
                    onDenied()
                }
            }
        }
        permissionLauncher.launch(STORAGE_PERMISSIONS)
    }

    /**
     * 显示权限申请说明对话框
     */
    private fun showRationaleDialog(
        context: Context,
        message: String,
        onConfirm: () -> Unit
    ) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton("确定") { _: DialogInterface, _: Int -> onConfirm() }
            .setNegativeButton("取消", null)
            .show()
    }
}