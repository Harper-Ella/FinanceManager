package com.example.financemanager.ui.ocr

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import com.example.financemanager.databinding.ActivityOcrBinding
import com.example.financemanager.data.model.Record
import com.example.financemanager.network.ocr.BaiduOCRManager
import com.example.financemanager.utils.PermissionUtils
import com.example.financemanager.utils.ToastUtils
import com.example.financemanager.viewmodel.RecordViewModel
import com.example.financemanager.viewmodel.BudgetViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OCRActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOcrBinding
    private lateinit var recordViewModel: RecordViewModel
    private lateinit var budgetViewModel: BudgetViewModel
    private val baiduOCRManager = BaiduOCRManager()
    private var selectedBitmap: Bitmap? = null
    private var recognizedAmount: Float = 0f
    private var recognizedTime: String = ""

    // 替换startActivityForResult为registerForActivityResult
    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val bitmap = result.data?.extras?.get("data") as Bitmap
            selectedBitmap = bitmap
            binding.ivPreview.setImageBitmap(bitmap)
            recognizeReceipt(bitmap)
        }
    }

    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val uri = result.data?.data
            uri?.let {
                try {
                    val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, uri)
                    selectedBitmap = bitmap
                    binding.ivPreview.setImageBitmap(bitmap)
                    recognizeReceipt(bitmap)
                } catch (e: IOException) {
                    e.printStackTrace()
                    ToastUtils.showShort("图片加载失败")
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOcrBinding.inflate(layoutInflater)
        setContentView(binding.root)

        recordViewModel = ViewModelProvider(this)[RecordViewModel::class.java]
        budgetViewModel = ViewModelProvider(this)[BudgetViewModel::class.java]

        initButtons()
    }

    private fun initButtons() {
        // 拍照按钮
        binding.btnTakePhoto.setOnClickListener {
            PermissionUtils.requestCameraStoragePermission(
                activity = this,
                onGranted = {
                    val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                    cameraLauncher.launch(intent)
                }
            )
        }

        // 选择图片按钮
        binding.btnSelectPhoto.setOnClickListener {
            PermissionUtils.requestCameraStoragePermission(
                activity = this,
                onGranted = {
                    val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                    galleryLauncher.launch(intent)
                }
            )
        }

// 确认记账按钮
        binding.btnConfirmRecord.setOnClickListener {
            if (recognizedAmount <= 0) {
                ToastUtils.showShort("请先识别小票金额")
                return@setOnClickListener
            }

            // 处理记账时间
            val recordDateTime = if (recognizedTime.isNotEmpty()) {
                try {
                    baiduOCRManager.DATETIME_FORMAT.parse(recognizedTime) ?: Date()
                } catch (e: Exception) {
                    Date()
                }
            } else {
                Date()
            }

            // 处理月份（格式示例："2025-12"）
            val recordMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(recordDateTime)

            // 创建支出记录（匹配Record构造函数参数）
            val record = Record(
                amount = recognizedAmount,
                type = 0, // 0=支出
                category = "餐饮",
                remark = "小票识别记账",
                recordTime = recordDateTime, // 修正参数名为recordTime
                month = recordMonth // 补充month参数
            )

            recordViewModel.addRecord(record, onSuccess = {
                budgetViewModel.updateUsedAmount(recognizedAmount)
                ToastUtils.showShort("记账成功")
                finish()
            }
            )
        }
    }

    /**
     * 识别小票信息
     */
    private fun recognizeReceipt(bitmap: Bitmap) {
        CoroutineScope(Dispatchers.IO).launch {
            val result = baiduOCRManager.recognizeReceipt(bitmap)
            result?.let { jsonResult ->
                val receiptInfo = baiduOCRManager.extractReceiptInfo(jsonResult)
                recognizedAmount = receiptInfo.amount
                recognizedTime = receiptInfo.time

                withContext(Dispatchers.Main) {
                    binding.tvAmountResult.text = "金额：¥${"%.2f".format(recognizedAmount)}"
                    binding.tvTimeResult.text = "时间：${if (recognizedTime.isNotEmpty()) recognizedTime else "未识别"}"

                    if (recognizedAmount <= 0) {
                        ToastUtils.showShort("未识别到金额，请重试")
                    }
                }
            } ?: run {
                withContext(Dispatchers.Main) {
                    ToastUtils.showShort("识别失败，请重试")
                }
            }
        }
    }
}