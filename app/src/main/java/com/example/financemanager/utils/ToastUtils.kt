package com.example.financemanager.utils

import android.content.Context
import android.widget.Toast
import com.example.financemanager.App

/**
 * 吐司工具类，简化吐司调用
 */
object ToastUtils {
    fun showShort(msg: String) {
        Toast.makeText(App.instance, msg, Toast.LENGTH_SHORT).show()
    }

    fun showLong(msg: String) {
        Toast.makeText(App.instance, msg, Toast.LENGTH_LONG).show()
    }

    fun showShort(context: Context, msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
}