package com.example.financemanager.ui.ocr

import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import android.view.View
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import com.example.financemanager.BuildConfig
import com.example.financemanager.R
import com.example.financemanager.databinding.ActivityOcrBinding
import com.example.financemanager.network.ocr.AliOCRManager
import com.example.financemanager.ui.record.AddRecordActivity
import com.example.financemanager.utils.ToastUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class OCRActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOcrBinding
    private val ocrManager = AliOCRManager()
    private var receiptBitmap: Bitmap? = null
    private lateinit var cameraPermissionLauncher: ActivityResultLauncher<Array<String>>
    private lateinit var takePhotoLauncher: ActivityResultLauncher<Intent>
    private lateinit var pickPhotoLauncher: ActivityResultLauncher<Intent>
    private var ocrJob: Job? = null

    private val TAG = "OCRActivity"
    // 权限适配：Android 13+ 只需要相机权限，读取相册权限在使用时动态申请
    private val REQUIRED_PERMISSIONS = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(android.Manifest.permission.CAMERA)
    } else {
        arrayOf(
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityOcrBinding.inflate(layoutInflater)
            setContentView(binding.root)
        } catch (e: Exception) {
            Log.e(TAG, "布局加载失败", e)
            ToastUtils.showShort("页面加载失败，请重试")
            finish()
            return
        }

        initViewState()

        try {
            initResultLaunchers()
        } catch (e: Exception) {
            Log.e(TAG, "Launcher初始化失败", e)
            ToastUtils.showShort("功能初始化失败，请重试")
            finish()
            return
        }

        // 拍照按钮点击事件
        binding.btnTakePhoto.setOnClickListener {
            if (binding.btnTakePhoto.isClickable) {
                binding.btnTakePhoto.isClickable = false
                checkCameraPermission()
                binding.btnTakePhoto.postDelayed({
                    binding.btnTakePhoto.isClickable = true
                }, 1000)
            }
        }

        // 相册按钮点击事件
        binding.btnSelectPhoto.setOnClickListener {
            if (binding.btnSelectPhoto.isClickable) {
                binding.btnSelectPhoto.isClickable = false
                checkPhotoPermissionAndLaunch()
                binding.btnSelectPhoto.postDelayed({
                    binding.btnSelectPhoto.isClickable = true
                }, 1000)
            }
        }

        // 确认按钮点击事件
        binding.btnConfirmRecord.setOnClickListener {
            handleConfirmClick()
        }
    }

    /**
     * 初始化页面状态
     */
    private fun initViewState() {
        try {
            binding.ivPreview.visibility = View.GONE
            binding.progressBar.visibility = View.GONE
            binding.tvTimeResult.visibility = View.GONE
            binding.tvAmountResult.visibility = View.GONE
            binding.etTimeEdit.visibility = View.GONE
            binding.etAmountEdit.visibility = View.GONE
            binding.btnConfirmRecord.visibility = View.GONE

            binding.btnTakePhoto.visibility = View.VISIBLE
            binding.btnSelectPhoto.visibility = View.VISIBLE
        } catch (e: Exception) {
            Log.e(TAG, "初始化页面状态失败", e)
        }
    }

    /**
     * 初始化所有ActivityResultLauncher
     */
    private fun initResultLaunchers() {
        // 1. 相机/相册权限申请
        cameraPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            try {
                val allGranted = permissions.all { it.value }
                if (allGranted) {
                    // 判断是点击了拍照还是相册按钮
                    val caller = permissions.keys.firstOrNull()
                    if (caller == android.Manifest.permission.CAMERA) {
                        launchCamera()
                    } else {
                        launchPhotoPicker()
                    }
                } else {
                    val shouldShowRationale = REQUIRED_PERMISSIONS.any {
                        ActivityCompat.shouldShowRequestPermissionRationale(this, it)
                    }
                    if (shouldShowRationale) {
                        ToastUtils.showShort("📷 所需权限未授予，无法使用对应功能")
                    } else {
                        showPermissionSettingDialog()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "权限回调处理失败", e)
                ToastUtils.showShort("权限处理失败，请重试")
            }
        }

        // 2. 拍照结果处理（终极方案：读取系统相册最新照片）
        // 2. 拍照结果处理（终极方案：读取系统相册最新照片）
        takePhotoLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            try {
                if (result.resultCode == RESULT_OK) {
                    // 优先获取缩略图（添加空防护）
                    val data = result.data
                    val thumbnail = data?.extras?.get("data") as? Bitmap
                    if (thumbnail != null && !thumbnail.isRecycled && thumbnail.width > 0 && thumbnail.height > 0) {
                        processSelectedImage(thumbnail)
                        return@registerForActivityResult
                    }

                    // 缩略图为空/无效，读取系统相册最新照片（核心防护）
                    lifecycleScope.launch {
                        delay(1000) // 等待相册写入完成
                        val latestPhotoUri = getLatestCameraPhotoUri()
                        if (latestPhotoUri == null) {
                            Log.e(TAG, "读取最新照片失败：Uri为空")
                            ToastUtils.showShort("📷 未找到拍摄的照片，请重新拍摄")
                            return@launch
                        }

                        // 多层防护：防止输入流/图片解析失败
                        var inputStream: java.io.InputStream? = null
                        try {
                            inputStream = contentResolver.openInputStream(latestPhotoUri)
                            if (inputStream == null) {
                                Log.e(TAG, "读取最新照片失败：输入流为空")
                                ToastUtils.showShort("📷 图片读取失败，请重新拍摄")
                                return@launch
                            }

                            val options = BitmapFactory.Options().apply {
                                inSampleSize = 1 // 不压缩（或改为 1，保留高清）
                                inPreferredConfig = Bitmap.Config.RGB_565
                            }
                            val bitmap = BitmapFactory.decodeStream(inputStream, null, options)
                            if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0 || bitmap.isRecycled) {
                                Log.e(TAG, "读取最新照片失败：图片解析无效")
                                ToastUtils.showShort("📷 图片解析失败，请重新拍摄")
                                return@launch
                            }

                            // 图片有效，进入OCR识别
                            processSelectedImage(bitmap)
                        } catch (e: Exception) {
                            Log.e(TAG, "读取最新照片异常", e)
                            ToastUtils.showShort("📷 图片读取异常，请重新拍摄")
                        } finally {
                            // 确保输入流关闭，避免内存泄漏
                            if (inputStream != null) {
                                try {
                                    inputStream.close()
                                } catch (e: Exception) {
                                    Log.w(TAG, "关闭输入流失败", e)
                                }
                            }
                        }
                    }
                } else {
                    ToastUtils.showShort("已取消拍照")
                }
            } catch (e: Exception) {
                Log.e(TAG, "拍照结果处理崩溃", e)
                ToastUtils.showShort("📷 拍照结果处理失败：${e.message ?: "系统异常"}")
            }
        }

        // 3. 相册选择结果处理
        pickPhotoLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            try {
                if (result.resultCode == RESULT_OK) {
                    val imageUri = result.data?.data
                    imageUri?.let { uri ->
                        val inputStream = contentResolver.openInputStream(uri) ?: run {
                            Log.e(TAG, "相册图片输入流为空")
                            ToastUtils.showShort("🖼️ 图片读取失败，无法识别")
                            return@registerForActivityResult
                        }
                        val options = BitmapFactory.Options().apply {
                            inSampleSize = 2
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        val bitmap = BitmapFactory.decodeStream(inputStream, null, options)
                        inputStream.close()

                        bitmap?.let {
                            if (it.width <= 0 || it.height <= 0) {
                                Log.e(TAG, "相册图片Bitmap尺寸异常：${it.width}x${it.height}")
                                it.recycle()
                                ToastUtils.showShort("🖼️ 图片尺寸异常，无法识别")
                                return@registerForActivityResult
                            }
                            processSelectedImage(it)
                        } ?: run {
                            Log.e(TAG, "相册图片解析为Bitmap失败")
                            ToastUtils.showShort("🖼️ 图片解析失败，无法识别")
                        }
                    } ?: run {
                        Log.e(TAG, "未选择相册图片")
                        ToastUtils.showShort("🖼️ 请选择要识别的小票图片")
                    }
                } else {
                    ToastUtils.showShort("已取消选择图片")
                }
            } catch (e: Exception) {
                Log.e(TAG, "相册结果处理崩溃", e)
                ToastUtils.showShort("🖼️ 相册选择处理失败：${e.message ?: "未知错误"}")
            }
        }
    }

    /**
     * 检查相机权限
     */
    private fun checkCameraPermission() {
        try {
            val allGranted = REQUIRED_PERMISSIONS.all {
                ActivityCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
            }
            if (allGranted) {
                launchCamera()
            } else {
                cameraPermissionLauncher.launch(REQUIRED_PERMISSIONS)
            }
        } catch (e: Exception) {
            Log.e(TAG, "检查权限崩溃", e)
            ToastUtils.showShort("权限检查失败：${e.message ?: "未知错误"}")
        }
    }

    /**
     * 检查相册权限并启动
     */
    private fun checkPhotoPermissionAndLaunch() {
        val photoPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ActivityCompat.checkSelfPermission(this, photoPermission) == PackageManager.PERMISSION_GRANTED) {
            launchPhotoPicker()
        } else {
            cameraPermissionLauncher.launch(arrayOf(photoPermission))
        }
    }

    /**
     * 启动相机拍照（终极适配：放弃指定输出文件）
     */
    private fun launchCamera() {
        try {
            // 不指定输出文件，让相机默认保存到系统相册
            val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            val resolveInfo = packageManager.resolveActivity(takePictureIntent, PackageManager.MATCH_DEFAULT_ONLY)
            if (resolveInfo == null) {
                ToastUtils.showShort("❌ 未检测到相机应用，请检查设备")
                return
            }
            takePhotoLauncher.launch(takePictureIntent)
        } catch (e: Exception) {
            Log.e(TAG, "启动相机崩溃", e)
            ToastUtils.showShort("❌ 启动相机失败：${e.message ?: "系统异常"}")
        }
    }

    /**
     * 启动相册选择
     */
    private fun launchPhotoPicker() {
        try {
            val pickIntent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            pickIntent.type = "image/*"
            pickPhotoLauncher.launch(pickIntent)
        } catch (e: Exception) {
            Log.e(TAG, "启动相册崩溃", e)
            ToastUtils.showShort("🖼️ 启动相册失败：${e.message ?: "系统异常"}")
        }
    }

    /**
     * 获取系统相册中最新拍摄的照片Uri
     */
    /**
     * 获取系统相册中最新拍摄的照片Uri（添加空防护）
     */
    private fun getLatestCameraPhotoUri(): Uri? {
        try {
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DATE_TAKEN
            )
            // 按拍摄时间倒序排序，取最新的一张
            val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC"
            val cursor = contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )
            // 多层空防护
            if (cursor == null || !cursor.moveToFirst()) {
                Log.e(TAG, "获取最新照片失败：游标为空/无数据")
                cursor?.close()
                return null
            }

            val idColumn = cursor.getColumnIndex(MediaStore.Images.Media._ID)
            if (idColumn == -1) {
                Log.e(TAG, "获取最新照片失败：列索引无效")
                cursor.close()
                return null
            }

            val photoId = cursor.getLong(idColumn)
            cursor.close()
            return Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "$photoId")
        } catch (e: Exception) {
            Log.e(TAG, "获取最新照片异常", e)
            return null
        }
    }

    /**
     * 处理选择的图片
     */
    private fun processSelectedImage(bitmap: Bitmap) {
        try {
            if (receiptBitmap != null && !receiptBitmap!!.isRecycled) {
                receiptBitmap!!.recycle()
            }
            receiptBitmap = bitmap

            binding.btnTakePhoto.visibility = View.GONE
            binding.btnSelectPhoto.visibility = View.GONE
            binding.ivPreview.visibility = View.VISIBLE
            binding.progressBar.visibility = View.VISIBLE
            binding.tvTimeResult.visibility = View.VISIBLE
            binding.tvAmountResult.visibility = View.VISIBLE
            binding.etTimeEdit.visibility = View.VISIBLE
            binding.etAmountEdit.visibility = View.VISIBLE
            binding.btnConfirmRecord.visibility = View.VISIBLE
            binding.btnConfirmRecord.isEnabled = false

            binding.ivPreview.setImageBitmap(bitmap)

            startOcrRecognition(bitmap)
        } catch (e: Exception) {
            Log.e(TAG, "处理图片崩溃", e)
            ToastUtils.showShort("📷 图片处理失败：${e.message ?: "未知错误"}")
            binding.progressBar.visibility = View.GONE
            binding.btnConfirmRecord.isEnabled = true
            binding.tvTimeResult.text = "🕒 时间：请手动输入"
            binding.tvAmountResult.text = "💰 金额：请手动输入"
        }
    }

    /**
     * 启动OCR识别
     */
    private fun startOcrRecognition(bitmap: Bitmap) {
        ocrJob?.cancel()

        binding.tvTimeResult.text = "⏳ 正在识别时间..."
        binding.tvAmountResult.text = "⏳ 正在识别金额..."

        ocrJob = lifecycleScope.launch {
            try {
                val result = ocrManager.recognizeReceipt(bitmap)
                binding.progressBar.visibility = View.GONE

                val timeStr = if (result.time.isBlank() || result.time == "未识别") "❓ 未识别" else result.time
                val amountStr = if (result.amount.isBlank() || result.amount == "未识别") "❓ 未识别" else result.amount

                binding.tvTimeResult.text = "🕒 时间：$timeStr"
                binding.tvAmountResult.text = "💰 金额：$amountStr"
                binding.etTimeEdit.setText(if (timeStr == "❓ 未识别") "" else result.time)
                binding.etAmountEdit.setText(if (amountStr == "❓ 未识别") "" else result.amount)

                binding.btnConfirmRecord.isEnabled = true

                when {
                    timeStr == "❓ 未识别" && amountStr == "❓ 未识别" -> {
                        ToastUtils.showShort("📝 小票信息识别失败，请手动输入时间/金额")
                    }
                    timeStr != "❓ 未识别" && amountStr == "❓ 未识别" -> {
                        ToastUtils.showShort("📝 金额识别失败，请手动输入")
                    }
                    timeStr == "❓ 未识别" && amountStr != "❓ 未识别" -> {
                        ToastUtils.showShort("📝 时间识别失败，请手动输入")
                    }
                    else -> {
                        ToastUtils.showShort("✅ 识别成功，可修改后确认")
                    }
                }
            } catch (e: CancellationException) {
                Log.d(TAG, "OCR识别协程取消")
            } catch (e: Exception) {
                Log.e(TAG, "OCR识别异常", e)
                binding.progressBar.visibility = View.GONE
                binding.tvTimeResult.text = "🕒 时间：❌ 识别出错"
                binding.tvAmountResult.text = "💰 金额：❌ 识别出错"
                binding.btnConfirmRecord.isEnabled = true
                ToastUtils.showShort("❌ 识别出错，请重试")
            }
        }
    }

    /**
     * 处理确认按钮点击
     */
    private fun handleConfirmClick() {
        try {
            val time = binding.etTimeEdit.text.toString().trim()
            val amount = binding.etAmountEdit.text.toString().trim()

            when {
                time.isBlank() && amount.isBlank() -> {
                    ToastUtils.showShort("⚠️ 请输入时间和金额后再确认")
                    return
                }
                time.isBlank() -> {
                    ToastUtils.showShort("⚠️ 请输入小票时间")
                    binding.etTimeEdit.requestFocus()
                    return
                }
                amount.isBlank() -> {
                    ToastUtils.showShort("⚠️ 请输入小票金额")
                    binding.etAmountEdit.requestFocus()
                    return
                }
            }

            val resultIntent = Intent().apply {
                putExtra("ocr_time", time)
                putExtra("ocr_amount", amount)
            }
            setResult(RESULT_OK, resultIntent)

            val addRecordIntent = Intent(this, AddRecordActivity::class.java).apply {
                putExtra("ocr_time", time)
                putExtra("ocr_amount", amount)
            }
            startActivity(addRecordIntent)

            finish()
        } catch (e: Exception) {
            Log.e(TAG, "确认按钮处理崩溃", e)
            ToastUtils.showShort("⚠️ 操作失败：${e.message ?: "未知错误"}")
        }
    }

    /**
     * 显示权限设置引导弹窗
     */
    private fun showPermissionSettingDialog() {
        try {
            AlertDialog.Builder(this)
                .setTitle("🔑 权限未开启")
                .setMessage("拍照/相册识别需要对应权限，请前往设置开启，否则无法使用相关功能")
                .setPositiveButton("前往设置") { _, _ ->
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", packageName, null)
                    }
                    startActivity(intent)
                }
                .setNegativeButton("取消", null)
                .setCancelable(false)
                .show()
        } catch (e: Exception) {
            Log.e(TAG, "显示权限弹窗失败", e)
            ToastUtils.showShort("请手动前往设置开启所需权限")
        }
    }

    /**
     * 清理资源（防止内存泄漏）
     */
    private fun cleanResources() {
        try {
            if (receiptBitmap != null && !receiptBitmap!!.isRecycled) {
                receiptBitmap!!.recycle()
            }
            receiptBitmap = null

            ocrJob?.cancel()
            ocrJob = null
        } catch (e: Exception) {
            Log.e(TAG, "清理资源失败", e)
        }
    }

    override fun onDestroy() {
        try {
            cleanResources()
        } catch (e: Exception) {
            Log.e(TAG, "销毁页面清理资源失败", e)
        }
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        try {
            super.onSaveInstanceState(outState)
            outState.putString("ocr_time", binding.etTimeEdit.text.toString())
            outState.putString("ocr_amount", binding.etAmountEdit.text.toString())
        } catch (e: Exception) {
            Log.e(TAG, "保存状态失败", e)
        }
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        try {
            super.onRestoreInstanceState(savedInstanceState)
            val time = savedInstanceState.getString("ocr_time", "")
            val amount = savedInstanceState.getString("ocr_amount", "")
            binding.etTimeEdit.setText(time)
            binding.etAmountEdit.setText(amount)
            if (time.isNotBlank() || amount.isNotBlank()) {
                binding.tvTimeResult.text = "🕒 时间：${if (time.isBlank()) "未识别" else time}"
                binding.tvAmountResult.text = "💰 金额：${if (amount.isBlank()) "未识别" else amount}"
            }
        } catch (e: Exception) {
            Log.e(TAG, "恢复状态失败", e)
        }
    }

    override fun onResume() {
        super.onResume()
        binding.btnTakePhoto.isClickable = true
        binding.btnSelectPhoto.isClickable = true
    }
}