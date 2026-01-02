package com.example.financemanager.ui.ocr

import android.Manifest
import android.content.Intent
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

    // 补充：时间格式化常量（解决DATETIME_FORMAT未定义）
    private val DATETIME_FORMAT = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    // 权限请求Launcher
    private lateinit var permissionLauncher: ActivityResultLauncher<Array<String>>

    // 拍照Launcher
    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val bitmap = getBitmapFromExtras(result.data?.extras)
            bitmap?.let {
                selectedBitmap = it
                binding.ivPreview.setImageBitmap(it)
                recognizeReceipt(it)
            }
        }
    }

    // 选图Launcher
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

        registerPermissionLauncher()
        initButtons()
    }

    private fun registerPermissionLauncher() {
        permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val cameraGranted = permissions[Manifest.permission.CAMERA] ?: false
            val storageGranted = permissions[Manifest.permission.WRITE_EXTERNAL_STORAGE] ?: false

            if (cameraGranted && storageGranted) {
                permissionAction?.invoke()
            } else {
                ToastUtils.showShort("需要相机和存储权限才能使用该功能")
            }
            permissionAction = null
        }
    }

    private var permissionAction: (() -> Unit)? = null

    private fun initButtons() {
        binding.btnTakePhoto.setOnClickListener {
            requestCameraStoragePermission {
                val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                cameraLauncher.launch(intent)
            }
        }

        binding.btnSelectPhoto.setOnClickListener {
            requestCameraStoragePermission {
                val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                galleryLauncher.launch(intent)
            }
        }

        binding.btnConfirmRecord.setOnClickListener {
            if (recognizedAmount <= 0) {
                ToastUtils.showShort("请先识别小票金额")
                return@setOnClickListener
            }

            // 处理时间（改用本地DATETIME_FORMAT）
            val recordDateTime = if (recognizedTime.isNotEmpty()) {
                try {
                    DATETIME_FORMAT.parse(recognizedTime) ?: Date()
                } catch (e: Exception) {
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
                month = recordMonth
            )

            recordViewModel.addRecord(record, onSuccess = {
                budgetViewModel.updateUsedAmount(recognizedAmount)
                ToastUtils.showShort("记账成功")
                finish()
            })
        }
    }

    private fun requestCameraStoragePermission(onGranted: () -> Unit) {
        permissionAction = onGranted
        permissionLauncher.launch(
            arrayOf(Manifest.permission.CAMERA, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        )
    }

    /**
     * 修复：移除extractReceiptInfo，直接使用recognizeReceipt返回的ReceiptInfo
     */
    private fun recognizeReceipt(bitmap: Bitmap) {
        CoroutineScope(Dispatchers.IO).launch {
            // 直接获取ReceiptInfo（假设BaiduOCRManager.recognizeReceipt返回该类型）
            val receiptInfo = baiduOCRManager.recognizeReceipt(bitmap)
            recognizedAmount = receiptInfo.amount
            recognizedTime = receiptInfo.time

            withContext(Dispatchers.Main) {
                binding.tvAmountResult.text = "金额：¥${"%.2f".format(recognizedAmount)}"
                binding.tvTimeResult.text = "时间：${if (recognizedTime.isNotEmpty()) recognizedTime else "未识别"}"

                if (recognizedAmount <= 0) {
                    ToastUtils.showShort("未识别到金额，请重试")
                }
            }
        }
    }

    @SuppressLint("NewApi")
    private fun getBitmapFromExtras(extras: android.os.Bundle?): Bitmap? {
        extras ?: return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable("data", Bitmap::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelable("data") as? Bitmap
        }
    }

    @SuppressLint("NewApi")
    @Throws(IOException::class)
    private fun getBitmapFromUri(uri: Uri): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(contentResolver, uri)
            ImageDecoder.decodeBitmap(source)
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(contentResolver, uri)
        }
    }
}