package com.example.financemanager

import android.app.Application
import com.example.financemanager.data.db.FinanceDatabase

class App : Application() {
    // 全局数据库实例
    val database: FinanceDatabase by lazy {
        FinanceDatabase.getDatabase(this.applicationContext as Application)
    }

    override fun onCreate() {
        super.onCreate()
        // 直接赋值，不需要判空（lateinit 变量未初始化时赋值是合法的）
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