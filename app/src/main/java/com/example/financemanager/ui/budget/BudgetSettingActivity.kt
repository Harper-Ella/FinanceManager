package com.example.financemanager.ui.budget

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.financemanager.R
import com.example.financemanager.utils.DateUtils
import com.example.financemanager.viewmodel.BudgetViewModel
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

    private lateinit var currentMonth: String
    private lateinit var budgetViewModel: BudgetViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_budget_setting)

        // 初始化ViewModel（避免单例，使用ViewModelProvider）
        budgetViewModel = ViewModelProvider(this)[BudgetViewModel::class.java]
        currentMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())

        initViews()
        observeBudgetData() // 核心：实时观察预算变化
        budgetViewModel.loadCurrentMonthBudget() // 初始加载
    }

    private fun initViews() {
        try {
            etTotalBudget = findViewById(R.id.et_total_budget)
            tvSpent = findViewById(R.id.tv_spent_amount)
            tvRemaining = findViewById(R.id.tv_remaining_amount)
            btnSave = findViewById(R.id.btn_save_budget)

            btnSave.setOnClickListener { saveBudget() }
        } catch (e: Exception) {
            Toast.makeText(this, "控件初始化失败：${e.message}", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }

    /**
     * 核心：实时观察预算数据，UI自动更新
     */
    private fun observeBudgetData() {
        budgetViewModel.currentBudget.observe(this, Observer { budget ->
            budget?.let {
                etTotalBudget.setText(String.format("%.2f", it.totalBudget))
                tvSpent.text = "已支出：¥${String.format("%.2f", it.usedAmount)}"

                val remaining = it.totalBudget - it.usedAmount
                tvRemaining.text = "剩余预算：¥${String.format("%.2f", remaining)}"

                // 超支提示
                if (remaining < 0) {
                    tvRemaining.setTextColor(resources.getColor(android.R.color.holo_red_light))
                    Toast.makeText(this, "预算已超限！", Toast.LENGTH_SHORT).show()
                } else {
                    tvRemaining.setTextColor(resources.getColor(android.R.color.black))
                }
            } ?: run {
                tvSpent.text = "已支出：¥0.00"
                tvRemaining.text = "剩余预算：¥0.00"
                etTotalBudget.setText("")
            }
        })

        // 观察超支状态
        budgetViewModel.isOverBudget.observe(this, Observer { isOver ->
            if (isOver) {
                Toast.makeText(this, "⚠️ 预算已超支！", Toast.LENGTH_SHORT).show()
            }
        })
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
            Toast.makeText(this, "请输入有效的数字", Toast.LENGTH_SHORT).show()
            return
        }

        if (totalBudget <= 0) {
            Toast.makeText(this, "预算金额必须大于0", Toast.LENGTH_SHORT).show()
            return
        }

        // 调用ViewModel设置预算（实时更新UI）
        budgetViewModel.setMonthBudget(currentMonth, totalBudget) {
            Toast.makeText(this, "预算设置成功", Toast.LENGTH_SHORT).show()
            setResult(Activity.RESULT_OK)
            lifecycleScope.launch {
                delay(500)
                finish()
            }
        }
    }

    // 页面恢复时刷新数据
    override fun onResume() {
        super.onResume()
        budgetViewModel.loadCurrentMonthBudget()
    }
}