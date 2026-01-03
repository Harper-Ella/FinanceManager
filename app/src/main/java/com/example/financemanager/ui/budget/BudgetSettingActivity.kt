package com.example.financemanager.ui.budget

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.financemanager.R
import com.example.financemanager.data.db.FinanceDatabase
import com.example.financemanager.data.db.dao.BudgetDao
import com.example.financemanager.data.model.Budget
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BudgetSettingActivity : AppCompatActivity() {

    // 控件定义
    private lateinit var etTotalBudget: EditText
    private lateinit var tvSpent: TextView
    private lateinit var tvRemaining: TextView
    private lateinit var btnSave: Button

    // DAO 实例
    private lateinit var budgetDao: BudgetDao
    // 当前月份（yyyy-MM）
    private lateinit var currentMonth: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 1. 先确保布局正确加载（核心：布局文件名必须匹配）
        setContentView(R.layout.activity_budget_setting)

        // 2. 初始化控件（避免空指针）
        initViews()

        // 3. 获取当前月份（容错：避免格式化异常）
        currentMonth = try {
            SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        } catch (e: Exception) {
            "2026-01" // 默认月份，防止崩溃
        }

        // 4. 初始化数据库（使用ApplicationContext，避免内存泄漏）
        val db = FinanceDatabase.getDatabase(applicationContext)
        budgetDao = db.budgetDao()

        // 5. 加载预算数据（协程中执行，避免主线程阻塞）
        loadBudgetData()

        // 6. 绑定保存按钮点击事件
        btnSave.setOnClickListener {
            saveBudget()
        }
    }

    /**
     * 初始化UI控件（增加空指针校验）
     */
    private fun initViews() {
        try {
            etTotalBudget = findViewById(R.id.et_total_budget)
            tvSpent = findViewById(R.id.tv_spent_amount)
            tvRemaining = findViewById(R.id.tv_remaining_amount)
            btnSave = findViewById(R.id.btn_save_budget)
        } catch (e: Exception) {
            Toast.makeText(this, "控件初始化失败：${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * 加载当月预算数据（增加异常捕获）
     */
    private fun loadBudgetData() {
        lifecycleScope.launch {
            try {
                val budget = budgetDao.getBudgetByMonth(currentMonth)

                budget?.let {
                    // 显示总预算（保留2位小数）
                    etTotalBudget.setText(String.format("%.2f", it.totalBudget))
                    // 显示已使用金额
                    val usedAmount = it.usedAmount
                    tvSpent.text = "已支出：¥${String.format("%.2f", usedAmount)}"
                    // 计算剩余预算
                    val remaining = it.totalBudget - usedAmount
                    tvRemaining.text = "剩余预算：¥${String.format("%.2f", remaining)}"

                    // 预算超限提醒（红色文字）
                    if (remaining < 0) {
                        tvRemaining.setTextColor(resources.getColor(android.R.color.holo_red_light))
                        Toast.makeText(this@BudgetSettingActivity, "预算已超限！", Toast.LENGTH_SHORT).show()
                    } else {
                        tvRemaining.setTextColor(resources.getColor(android.R.color.black))
                    }
                } ?: run {
                    // 当月无预算数据时的默认显示
                    tvSpent.text = "已支出：¥0.00"
                    tvRemaining.text = "剩余预算：¥0.00"
                    etTotalBudget.setText("") // 清空输入框
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@BudgetSettingActivity, "加载预算失败：${e.message}", Toast.LENGTH_SHORT).show()
                // 兜底显示默认值
                tvSpent.text = "已支出：¥0.00"
                tvRemaining.text = "剩余预算：¥0.00"
            }
        }
    }

    /**
     * 保存/更新预算（增强容错）
     */
    private fun saveBudget() {
        // 1. 校验输入
        val budgetStr = etTotalBudget.text.toString().trim()
        if (budgetStr.isEmpty()) {
            Toast.makeText(this, "请输入预算金额", Toast.LENGTH_SHORT).show()
            return
        }

        // 2. 转换为Float类型（匹配实体类字段）
        val totalBudget = try {
            budgetStr.toFloat()
        } catch (e: NumberFormatException) {
            Toast.makeText(this, "请输入有效的数字（如 1000.00）", Toast.LENGTH_SHORT).show()
            return
        }

        // 3. 校验金额大于0
        if (totalBudget <= 0) {
            Toast.makeText(this, "预算金额必须大于0", Toast.LENGTH_SHORT).show()
            return
        }

        // 4. 协程中执行数据库操作
        lifecycleScope.launch {
            try {
                val existingBudget = budgetDao.getBudgetByMonth(currentMonth)
                if (existingBudget != null) {
                    // 更新现有预算
                    val updatedBudget = existingBudget.copy(
                        totalBudget = totalBudget
                    )
                    val updateCount = budgetDao.updateBudget(updatedBudget)
                    if (updateCount > 0) {
                        Toast.makeText(this@BudgetSettingActivity, "预算更新成功", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@BudgetSettingActivity, "预算更新失败（无数据可更）", Toast.LENGTH_SHORT).show()
                    }
                } else {
 
                    val newBudget = Budget(
                        month = currentMonth,
                        totalBudget = totalBudget,
                        usedAmount = 0f
                    )
                    val insertId = budgetDao.insertBudget(newBudget)
                    if (insertId > 0) {
                        Toast.makeText(this@BudgetSettingActivity, "预算保存成功", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@BudgetSettingActivity, "预算保存失败（插入ID无效）", Toast.LENGTH_SHORT).show()
                    }
                }

                // 5. 重新加载数据，刷新UI
                loadBudgetData()
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@BudgetSettingActivity, "保存预算失败：${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}