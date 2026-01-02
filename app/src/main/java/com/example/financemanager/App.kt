package com.example.financemanager

import android.app.Application
import com.example.financemanager.data.db.FinanceDatabase

class App : Application() {
    // 全局数据库实例（直接用this，Application本身就是Context）
    val database: FinanceDatabase by lazy {
        FinanceDatabase.getDatabase(this) // 关键修复：移除错误的类型转换
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: App
            private set

        // 全局获取数据库的方法
        fun getDatabase(): FinanceDatabase {
            return instance.database
        }
    }
}