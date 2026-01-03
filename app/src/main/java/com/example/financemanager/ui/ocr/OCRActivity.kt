package com.example.financemanager.ui.ocr

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.annotation.SuppressLint
import android.provider.MediaStore
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.financemanager.databinding.ActivityOcrBinding
import com.example.financemanager.data.model.Record
import com.example.financemanager.network.ocr.BaiduOCRManager
import com.example.financemanager.utils.ToastUtils
import com.example.financemanager.viewmodel.RecordViewModel
import com.example.financemanager.viewmodel.BudgetViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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

    private val baiduOCRManager: BaiduOCRManager by lazy {
        BaiduOCRManager(
            appId = "121650104",
            apiKey = "O43n0e2FCU2mwyTU4QucolgS",
            secretKey = "VMTa7sU8HtPFF9ynDPCw1Jj8RJ3xiNoy"
        )
    }

    private var selectedBitmap: Bitmap? = null
    private var recognizedAmount: Double = 0.0
    private var recognizedTime: String = ""

    private lateinit var cameraPermissionLauncher: ActivityResultLauncher<String>
    private lateinit var mediaPermissionLauncher: ActivityResultLauncher<String>

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val bitmap = getBitmapFromExtras(result.data?.extras)
            bitmap?.let {
                selectedBitmap = it
                binding.ivPreview.setImageBitmap(it)
                recognizeReceipt(it)
            } ?: ToastUtils.showShort("拍照失败，无法获取图片")
        }
    }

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
                    ToastUtils.showShort("图片加载失败：${e.localizedMessage}")
                    e.printStackTrace()
                }
            } ?: ToastUtils.showShort("未选择图片")
        }
    }

    private val DATETIME_FORMAT = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOcrBinding.inflate(layoutInflater)
        setContentView(binding.root)

        recordViewModel = ViewModelProvider(this)[RecordViewModel::class.java]
        budgetViewModel = ViewModelProvider(this)[BudgetViewModel::class.java]

        registerPermissionLaunchers()
        initButtons()
    }

    private fun registerPermissionLaunchers() {
        cameraPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                launchCamera()
            } else {
                ToastUtils.showShort("相机权限被拒绝，无法拍照，请前往设置开启")
                if (!ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA)) {
                    goToAppSettings()
                }
            }
        }

        mediaPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                launchGallery()
            } else {
                val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Manifest.permission.READ_MEDIA_IMAGES
                } else {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                }
                ToastUtils.showShort("访问图片权限被拒绝，无法选图，请前往设置开启")
                if (!ActivityCompat.shouldShowRequestPermissionRationale(this, permission)) {
                    goToAppSettings()
                }
            }
        }
    }

    private fun initButtons() {
        binding.btnTakePhoto.setOnClickListener {
            checkAndRequestCameraPermission()
        }

        binding.btnSelectPhoto.setOnClickListener {
            checkAndRequestMediaPermission()
        }

        binding.btnConfirmRecord.setOnClickListener {
            if (recognizedAmount <= 0) {
                ToastUtils.showShort("请先识别小票金额")
                return@setOnClickListener
            }

            val recordDateTime = if (recognizedTime.isNotEmpty()) {
                try {
                    DATETIME_FORMAT.parse(recognizedTime) ?: Date()
                } catch (e: Exception) {
                    e.printStackTrace()
                    Date()
                }
            } else {
                Date()
            }

            val recordMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(recordDateTime)
            val record = Record(
                amount = recognizedAmount,
                type = 0,
                category = "餐饮",
                remark = "小票识别记账",
                recordTime = recordDateTime,
                month = recordMonth,
                createTime = Date()
            )

            // 核心修复：调用 ViewModel 中定义的 addRecord 重载方法（onResult 回调）
            recordViewModel.addRecord(record) { isSuccess ->
                if (isSuccess) {
                    println("📌 OCR记账成功，金额：$recognizedAmount") // 日志：验证记账结果
                    // 确保预算更新完成后再返回
                    lifecycleScope.launch(Dispatchers.IO) {
                        budgetViewModel.updateUsedAmount(recognizedAmount.toFloat())
                        println("📌 预算已用金额更新：+$recognizedAmount") // 日志：验证预算更新
                        // 主线程返回结果
                        withContext(Dispatchers.Main) {
                            ToastUtils.showShort("记账成功")
                            setResult(Activity.RESULT_OK)
                            // 延迟finish，保证结果传递
                            lifecycleScope.launch {
                                delay(100)
                                finish()
                            }
                        }
                    }
                } else {
                    // 记账失败的处理
                    ToastUtils.showShort("记账失败")
                    println("📌 OCR记账失败：数据库插入失败")
                }
            }
        }
    }

    private fun checkAndRequestCameraPermission() {
        when {
            ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> {
                launchCamera()
            }
            else -> {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun checkAndRequestMediaPermission() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        when {
            ActivityCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED -> {
                launchGallery()
            }
            else -> {
                mediaPermissionLauncher.launch(permission)
            }
        }
    }

    private fun launchCamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (intent.resolveActivity(packageManager) != null) {
            cameraLauncher.launch(intent)
        } else {
            ToastUtils.showShort("未找到相机应用")
        }
    }

    private fun launchGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        if (intent.resolveActivity(packageManager) != null) {
            galleryLauncher.launch(intent)
        } else {
            ToastUtils.showShort("未找到相册应用")
        }
    }

    private fun goToAppSettings() {
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        val uri = Uri.fromParts("package", packageName, null)
        intent.data = uri
        startActivity(intent)
        ToastUtils.showShort("请在设置中开启所需权限")
    }

    private fun recognizeReceipt(bitmap: Bitmap) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val receiptInfo = baiduOCRManager.recognizeReceipt(bitmap)
                recognizedAmount = receiptInfo.amount.toDouble()
                recognizedTime = receiptInfo.time
                println("📌 OCR识别结果：金额=$recognizedAmount，时间=$recognizedTime") // 日志：验证识别结果

                withContext(Dispatchers.Main) {
                    binding.tvAmountResult.text = String.format(Locale.getDefault(), "金额：¥%.2f", recognizedAmount)
                    binding.tvTimeResult.text = if (recognizedTime.isNotEmpty()) {
                        "时间：$recognizedTime"
                    } else {
                        "时间：未识别"
                    }

                    if (recognizedAmount <= 0) {
                        ToastUtils.showShort("未识别到金额，请重试")
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    ToastUtils.showShort("识别失败：${e.localizedMessage}")
                    binding.tvAmountResult.text = "金额：未识别"
                    binding.tvTimeResult.text = "时间：未识别"
                }
            }
        }
    }

    @SuppressLint("NewApi")
    private fun getBitmapFromExtras(extras: Bundle?): Bitmap? {
        extras ?: return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelable("data", Bitmap::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras.getParcelable("data") as? Bitmap
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    @SuppressLint("NewApi")
    @Throws(IOException::class)
    private fun getBitmapFromUri(uri: Uri): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(contentResolver, uri)
        }
    }

    // 回收Bitmap，避免内存泄漏
    override fun onDestroy() {
        super.onDestroy()
        selectedBitmap?.recycle()
        selectedBitmap = null
    }
}