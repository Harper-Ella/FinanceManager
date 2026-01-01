package com.example.financemanager.ui.exchange

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.financemanager.databinding.ActivityExchangeBinding
import com.example.financemanager.utils.ToastUtils
import com.example.financemanager.viewmodel.ExchangeViewModel

class ExchangeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityExchangeBinding
    private lateinit var exchangeViewModel: ExchangeViewModel

    // 支持的货币类型（显示名称+对应代码）
    private val currencyDisplay = arrayOf("CNY（人民币）", "USD（美元）", "EUR（欧元）", "GBP（英镑）", "JPY（日元）")
    private val currencyCodes = arrayOf("CNY", "USD", "EUR", "GBP", "JPY")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExchangeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化ViewModel
        exchangeViewModel = ViewModelProvider(this)[ExchangeViewModel::class.java]

        // 初始化UI组件
        initSpinners()
        initObservers()
        initConvertButton()
    }

    /**
     * 初始化货币选择下拉框
     */
    private fun initSpinners() {
        // 基准货币适配器
        val baseAdapter = android.widget.ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            currencyDisplay
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spBaseCurrency.adapter = baseAdapter

        // 目标货币适配器（默认选中USD）
        val targetAdapter = android.widget.ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            currencyDisplay
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spTargetCurrency.adapter = targetAdapter
        binding.spTargetCurrency.setSelection(1) // 默认选中美元
    }

    /**
     * 初始化ViewModel观察者（监听换算结果和加载状态）
     */
    private fun initObservers() {
        // 监听加载状态
        exchangeViewModel.isLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) android.view.View.VISIBLE else android.view.View.GONE
            binding.btnConvert.isEnabled = !isLoading
        }

        // 监听换算结果
        exchangeViewModel.exchangeResult.observe(this) { result ->
            result?.let {
                val baseCode = currencyCodes[binding.spBaseCurrency.selectedItemPosition]
                val targetCode = currencyCodes[binding.spTargetCurrency.selectedItemPosition]
                val inputAmount = binding.et_amount.text.toString()
                binding.tv_result.text = "换算结果：$inputAmount $baseCode = $it $targetCode"
            } ?: run {
                binding.tv_result.text = "换算结果：获取失败"
            }
        }

        // 监听汇率更新时间（需在ExchangeViewModel中扩展）
        exchangeViewModel.rateUpdateTime.observe(this) { time ->
            binding.tv_rate_info.text = "汇率更新时间：$time"
        }
    }

    /**
     * 初始化换算按钮点击事件
     */
    private fun initConvertButton() {
        binding.btnConvert.setOnClickListener {
            val amountStr = binding.et_amount.text.toString().trim()
            if (amountStr.isEmpty() || amountStr.toDoubleOrNull() == null) {
                ToastUtils.showShort("请输入有效金额")
                return@setOnClickListener
            }

            // 获取选中的货币代码
            val baseCode = currencyCodes[binding.spBaseCurrency.selectedItemPosition]
            val targetCode = currencyCodes[binding.spTargetCurrency.selectedItemPosition]

            if (baseCode == targetCode) {
                ToastUtils.showShort("基准货币和目标货币不能相同")
                return@setOnClickListener
            }

            // 调用ViewModel进行换算
            val amount = amountStr.toFloat()
            exchangeViewModel.convertCurrency(amount, baseCode, targetCode)
        }
    }
}