package com.example.financemanager.utils

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.fragment.app.FragmentActivity
import com.github.permissionsdispatcher.PermissionRequest
import com.github.permissionsdispatcher.ktx.needsPermission
import com.github.permissionsdispatcher.ktx.onNeverAskAgain
import com.github.permissionsdispatcher.ktx.onPermissionDenied
import com.github.permissionsdispatcher.ktx.onShowRationale
import com.github.permissionsdispatcher.ktx.permissionDispatcher

/**
 * 权限申请工具类（基于PermissionsDispatcher）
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
        activity.permissionDispatcher(
            needsPermission(*CAMERA_STORAGE_PERMISSIONS) {
                onGranted()
            },
            onShowRationale = { request ->
                showRationaleDialog(activity, "需要相机和存储权限来识别小票", request)
            },
            onPermissionDenied = {
                ToastUtils.showShort("权限被拒绝，无法使用小票识别功能")
                onDenied()
            },
            onNeverAskAgain = {
                ToastUtils.showShort("权限已被永久拒绝，请在设置中开启")
            }
        ).launch()
    }

    /**
     * 申请存储权限（Excel导出）
     */
    fun requestStoragePermission(
        activity: FragmentActivity,
        onGranted: () -> Unit,
        onDenied: () -> Unit = {}
    ) {
        activity.permissionDispatcher(
            needsPermission(*STORAGE_PERMISSIONS) {
                onGranted()
            },
            onShowRationale = { request ->
                showRationaleDialog(activity, "需要存储权限来导出Excel文件", request)
            },
            onPermissionDenied = {
                ToastUtils.showShort("权限被拒绝，无法导出Excel文件")
                onDenied()
            },
            onNeverAskAgain = {
                ToastUtils.showShort("权限已被永久拒绝，请在设置中开启")
            }
        ).launch()
    }

    /**
     * 显示权限申请说明对话框
     */
    private fun showRationaleDialog(context: Context, message: String, request: PermissionRequest) {
        androidx.appcompat.app.AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton("确定") { _, _ -> request.proceed() }
            .setNegativeButton("取消") { _, _ -> request.cancel() }
            .show()
    }
}