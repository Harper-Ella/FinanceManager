package com.example.financemanager.ui.ocr

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.SuppressLint
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.financemanager.databinding.ActivityOcrBinding
import com.example.financemanager.data.model.Record
import com.example.financemanager.network.ocr.BaiduOCRManager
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

    // 1. 提前声明权限请求Launcher
    private lateinit var permissionLauncher: ActivityResultLauncher<Array<String>>

    // 拍照Launcher（兼容所有minSdk=30+的设备，删除不合理的RequiresApi注解）
    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            // 核心修复：兼容API 30-32和33+的写法
            val bitmap = getBitmapFromExtras(result.data?.extras)
            bitmap?.let {
                selectedBitmap = it
                binding.ivPreview.setImageBitmap(it)
                recognizeReceipt(it)
            }
        }
    }

    // 选图Launcher（修复ImageDecoder的低版本兼容）
    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val uri = result.data?.data
            uri?.let {
                try {
                    val bitmap = getBitmapFromUri(it)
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

        // 2. 注册权限请求Launcher
        registerPermissionLauncher()

        // 初始化按钮
        initButtons()
    }

    /**
     * 注册权限请求Launcher
     */
    private fun registerPermissionLauncher() {
        permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val cameraGranted = permissions[Manifest.permission.CAMERA] ?: false
            val storageGranted = permissions[Manifest.permission.WRITE_EXTERNAL_STORAGE] ?: false

            if (cameraGranted && storageGranted) {
                // 执行权限授予后的逻辑
                permissionAction?.invoke()
            } else {
                ToastUtils.showShort("需要相机和存储权限才能使用该功能，请前往设置开启")
            }
            permissionAction = null
        }
    }

    // 临时存储权限授予后的执行逻辑
    private var permissionAction: (() -> Unit)? = null

    private fun initButtons() {
        // 拍照按钮
        binding.btnTakePhoto.setOnClickListener {
            requestCameraStoragePermission {
                val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                cameraLauncher.launch(intent)
            }
        }

        // 选择图片按钮
        binding.btnSelectPhoto.setOnClickListener {
            requestCameraStoragePermission {
                val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                galleryLauncher.launch(intent)
            }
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

            // 处理月份
            val recordMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(recordDateTime)

            // 创建支出记录
            val record = Record(
                amount = recognizedAmount,
                type = 0, // 0=支出
                category = "餐饮",
                remark = "小票识别记账",
                recordTime = recordDateTime,
                month = recordMonth
            )

            recordViewModel.addRecord(record, onSuccess = {
                budgetViewModel.updateUsedAmount(recognizedAmount)
                ToastUtils.showShort("记账成功")
                finish()
            })
        }
    }

    /**
     * 封装权限请求逻辑
     */
    private fun requestCameraStoragePermission(onGranted: () -> Unit) {
        permissionAction = onGranted
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        )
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

    // ******************** 新增：兼容工具方法 ********************
    /**
     * 从Extras中获取Bitmap（兼容API 30-32和33+）
     */
    @SuppressLint("NewApi")
    private fun getBitmapFromExtras(extras: android.os.Bundle?): Bitmap? {
        extras ?: return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // API 33+ 用新方法
            extras.getParcelable("data", Bitmap::class.java)
        } else {
            // API 30-32 用旧方法（屏蔽过时警告）
            @Suppress("DEPRECATION")
            extras.getParcelable("data") as? Bitmap
        }
    }

    /**
     * 从Uri中获取Bitmap（兼容ImageDecoder和旧版getBitmap）
     */
    @SuppressLint("NewApi")
    @Throws(IOException::class)
    private fun getBitmapFromUri(uri: Uri): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // API 28+ 用ImageDecoder（推荐）
            val source = ImageDecoder.createSource(contentResolver, uri)
            ImageDecoder.decodeBitmap(source)
        } else {
            // 低版本兼容（屏蔽过时警告）
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(contentResolver, uri)
        }
    }
}