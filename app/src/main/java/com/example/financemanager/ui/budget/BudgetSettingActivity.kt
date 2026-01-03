package com.example.financemanager.ui.budget

import android.app.Activity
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BudgetSettingActivity : AppCompatActivity() {

    private lateinit var etTotalBudget: EditText
    private lateinit var tvSpent: TextView
    private lateinit var tvRemaining: TextView
    private lateinit var btnSave: Button

    private lateinit var budgetDao: BudgetDao
    private lateinit var currentMonth: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_budget_setting)

        initViews()

        // 修复：简化月份获取，增加日志
        currentMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        println("📌 当前月份：$currentMonth")

        val db = FinanceDatabase.getDatabase(applicationContext)
        budgetDao = db.budgetDao()

        loadBudgetData()

        btnSave.setOnClickListener {
            saveBudget()
        }
    }

    private fun initViews() {
        try {
            etTotalBudget = findViewById(R.id.et_total_budget)
            tvSpent = findViewById(R.id.tv_spent_amount)
            tvRemaining = findViewById(R.id.tv_remaining_amount)
            btnSave = findViewById(R.id.btn_save_budget)
        } catch (e: Exception) {
            Toast.makeText(this, "控件初始化失败：${e.message}", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }

    private fun loadBudgetData() {
        lifecycleScope.launch {
            try {
                val budget = budgetDao.getBudgetByMonth(currentMonth)
                println("📌 加载预算数据：$budget") // 日志：验证数据库查询结果

                budget?.let {
                    etTotalBudget.setText(String.format("%.2f", it.totalBudget))
                    val usedAmount = it.usedAmount
                    tvSpent.text = "已支出：¥${String.format("%.2f", usedAmount)}"
                    val remaining = it.totalBudget - usedAmount
                    tvRemaining.text = "剩余预算：¥${String.format("%.2f", remaining)}"

                    if (remaining < 0) {
                        tvRemaining.setTextColor(resources.getColor(android.R.color.holo_red_light))
                        Toast.makeText(this@BudgetSettingActivity, "预算已超限！", Toast.LENGTH_SHORT).show()
                    } else {
                        tvRemaining.setTextColor(resources.getColor(android.R.color.black))
                    }
                } ?: run {
                    tvSpent.text = "已支出：¥0.00"
                    tvRemaining.text = "剩余预算：¥0.00"
                    etTotalBudget.setText("")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@BudgetSettingActivity, "加载预算失败：${e.message}", Toast.LENGTH_SHORT).show()
                tvSpent.text = "已支出：¥0.00"
                tvRemaining.text = "剩余预算：¥0.00"
            }
        }
    }

    private fun saveBudget() {
        val budgetStr = etTotalBudget.text.toString().trim()
        if (budgetStr.isEmpty()) {
            Toast.makeText(this, "请输入预算金额", Toast.LENGTH_SHORT).show()
            return
        }

        val totalBudget = try {
            budgetStr.toFloat()
        } catch (e: NumberFormatException) {
            Toast.makeText(this, "请输入有效的数字（如 1000.00）", Toast.LENGTH_SHORT).show()
            return
        }

        if (totalBudget <= 0) {
            Toast.makeText(this, "预算金额必须大于0", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val existingBudget = budgetDao.getBudgetByMonth(currentMonth)
                var isSuccess = false
                var operation = ""

                if (existingBudget != null) {
                    // 更新现有预算
                    val updatedBudget = existingBudget.copy(totalBudget = totalBudget)
                    val updateCount = budgetDao.updateBudget(updatedBudget)
                    isSuccess = updateCount > 0
                    operation = "更新"
                    println("📌 预算更新行数：$updateCount") // 日志：验证更新结果
                } else {
                    // 创建新预算
                    val newBudget = Budget(
                        month = currentMonth,
                        totalBudget = totalBudget,
                        usedAmount = 0f
                    )
                    val insertId = budgetDao.insertBudget(newBudget)
                    isSuccess = insertId > 0
                    operation = "插入"
                    println("📌 预算插入ID：$insertId") // 日志：验证插入结果
                }

                if (isSuccess) {
                    Toast.makeText(this@BudgetSettingActivity, "预算${operation}成功", Toast.LENGTH_SHORT).show()
                    setResult(Activity.RESULT_OK) // 确保返回结果
                    // 延迟finish，保证结果传递
                    lifecycleScope.launch {
                        delay(100)
                        finish()
                    }
                    loadBudgetData() // 刷新当前页面数据
                } else {
                    Toast.makeText(this@BudgetSettingActivity, "预算${operation}失败", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@BudgetSettingActivity, "保存预算失败：${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}