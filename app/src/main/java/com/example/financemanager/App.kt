package com.example.financemanager

import android.app.Application
import com.example.financemanager.data.db.FinanceDatabase

class App : Application() {
    // 全局数据库实例
    val database: FinanceDatabase by lazy {
        FinanceDatabase.getDatabase(this)
    }

    override fun onCreate() {
        super.onCreate()
        // 初始化全局上下文
        instance = this
    }

    companion object {
        lateinit var instance: App
            private set
    }
}