package com.example.financemanager.utils

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.example.financemanager.App

/**
 * 吐司工具类，简化吐司调用（优化版）
 */
object ToastUtils {
    private var mToast: Toast? = null
    // 修复：用Handler实现主线程切换（替代App的runOnUiThread）
    private val mainHandler = Handler(Looper.getMainLooper())

    fun showShort(msg: String) {
        if (msg.isBlank()) return
        showToast(App.instance, msg, Toast.LENGTH_SHORT)
    }

    fun showLong(msg: String) {
        if (msg.isBlank()) return
        showToast(App.instance, msg, Toast.LENGTH_LONG)
    }

    fun showShort(context: Context, msg: String) {
        if (msg.isBlank() || context == null) return
        showToast(context.applicationContext, msg, Toast.LENGTH_SHORT)
    }

    private fun showToast(context: Context, msg: String, duration: Int) {
        // 子线程切换到主线程
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post {
                showToastInternal(context, msg, duration)
            }
            return
        }
        // 主线程直接显示
        showToastInternal(context, msg, duration)
    }

    private fun showToastInternal(context: Context, msg: String, duration: Int) {
        mToast?.cancel()
        mToast = Toast.makeText(context.applicationContext, msg, duration)
        mToast?.show()
    }
}