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
        setContentView(R.layout.activity_budget_setting)

        // 初始化控件
        initViews()
        // 获取当前月份
        currentMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        // 初始化 Room DAO（替换为你的数据库单例获取方式）
        budgetDao = FinanceDatabase.getDatabase(this).budgetDao()

        // 加载当月预算数据
        loadBudgetData()

        // 绑定保存按钮点击事件
        btnSave.setOnClickListener {
            saveBudget()
        }
    }

    /**
     * 初始化UI控件
     */
    private fun initViews() {
        etTotalBudget = findViewById(R.id.et_total_budget)
        tvSpent = findViewById(R.id.tv_spent_amount)
        tvRemaining = findViewById(R.id.tv_remaining_amount)
        btnSave = findViewById(R.id.btn_save_budget)
    }

    /**
     * 加载当月预算数据
     */
    private fun loadBudgetData() {
        lifecycleScope.launch {
            // 调用DAO查询当月预算（suspend函数，需在协程中执行）
            val budget = budgetDao.getBudgetByMonth(currentMonth)

            budget?.let {
                // 显示总预算
                etTotalBudget.setText(it.totalBudget.toString())
                // 显示已使用金额（适配usedAmount字段）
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
        }
    }

    /**
     * 保存/更新预算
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
            Toast.makeText(this, "请输入有效的数字", Toast.LENGTH_SHORT).show()
            return
        }

        // 3. 校验金额大于0
        if (totalBudget <= 0) {
            Toast.makeText(this, "预算金额必须大于0", Toast.LENGTH_SHORT).show()
            return
        }

        // 4. 协程中执行数据库操作
        lifecycleScope.launch {
            val existingBudget = budgetDao.getBudgetByMonth(currentMonth)
            if (existingBudget != null) {
                // 补充updatedBudget的定义，基于现有预算进行更新
                val updatedBudget = existingBudget.copy(
                    totalBudget = totalBudget
                )
                val updateCount = budgetDao.updateBudget(updatedBudget)
                if (updateCount > 0) {
                    Toast.makeText(this@BudgetSettingActivity, "预算更新成功", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@BudgetSettingActivity, "预算更新失败", Toast.LENGTH_SHORT).show()
                }
            }
            else {
                // 无预算：插入新预算（usedAmount默认0）
                val newBudget = Budget(
                    month = currentMonth,
                    totalBudget = totalBudget
                    // id自增、usedAmount默认0，无需手动传
                )
                val insertId = budgetDao.insertBudget(newBudget)
                if (insertId > 0) {
                    Toast.makeText(this@BudgetSettingActivity, "预算保存成功", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@BudgetSettingActivity, "预算保存失败", Toast.LENGTH_SHORT).show()
                }
            }

            // 5. 重新加载数据，刷新UI
            loadBudgetData()
        }
    }
}