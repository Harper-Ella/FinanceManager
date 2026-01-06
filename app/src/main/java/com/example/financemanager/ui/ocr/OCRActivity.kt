package com.example.financemanager.ui.ocr

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.annotation.SuppressLint
import android.provider.MediaStore
import android.view.inputmethod.InputMethodManager
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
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
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.os.Environment

class OCRActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOcrBinding
    private lateinit var recordViewModel: RecordViewModel
    private lateinit var budgetViewModel: BudgetViewModel

    private val baiduOCRManager: BaiduOCRManager by lazy {
        BaiduOCRManager()
    }

    private var selectedBitmap: Bitmap? = null
    private var recognizedAmount: Double = 0.0
    private var recognizedTime: String = ""
    private var manualAmount: String = ""
    private var manualTime: String = ""

    private var photoFile: File? = null
    private lateinit var cameraPermissionLauncher: ActivityResultLauncher<String>
    private lateinit var mediaPermissionLauncher: ActivityResultLauncher<String>

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            photoFile?.let { file ->
                try {
                    val fullBitmap = BitmapFactory.decodeFile(file.absolutePath)
                    if (fullBitmap != null && !fullBitmap.isRecycled) {
                        val scaledBitmap = scaleBitmapToScreen(fullBitmap)
                        selectedBitmap = fullBitmap
                        binding.ivPreview.setImageBitmap(scaledBitmap)
                        recognizeReceipt(fullBitmap)
                    } else {
                        ToastUtils.showShort("拍照失败，无法获取图片")
                    }
                } catch (e: Exception) {
                    ToastUtils.showShort("图片加载失败：${e.localizedMessage}")
                    e.printStackTrace()
                }
            } ?: ToastUtils.showShort("拍照失败，文件未保存")
        }
    }

    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val uri = result.data?.data
            uri?.let {
                try {
                    val fullBitmap = getFullBitmapFromUri(it)
                    if (fullBitmap != null && !fullBitmap.isRecycled) {
                        val scaledBitmap = scaleBitmapToScreen(fullBitmap)
                        selectedBitmap = fullBitmap
                        binding.ivPreview.setImageBitmap(scaledBitmap)
                        recognizeReceipt(fullBitmap)
                    } else {
                        ToastUtils.showShort("图片加载失败，无法识别")
                    }
                } catch (e: IOException) {
                    ToastUtils.showShort("图片加载失败：${e.localizedMessage}")
                    e.printStackTrace()
                }
            } ?: ToastUtils.showShort("未选择图片")
        }
    }

    private val DATETIME_FORMAT = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    private val TIME_FORMATS = listOf(
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()),
        SimpleDateFormat("yyyyMMdd HH:mm:ss", Locale.getDefault()),
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()),
        SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOcrBinding.inflate(layoutInflater)
        setContentView(binding.root)

        recordViewModel = ViewModelProvider(this)[RecordViewModel::class.java]
        budgetViewModel = ViewModelProvider(this)[BudgetViewModel::class.java]
        recordViewModel.initBudgetViewModel(budgetViewModel) // 初始化BudgetViewModel

        registerPermissionLaunchers()
        initButtons()
        initManualEditViews()
    }

    private fun initManualEditViews() {
        binding.etAmountEdit?.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                manualAmount = s.toString().trim()
                if (manualAmount.isNotEmpty()) {
                    recognizedAmount = manualAmount.toDoubleOrNull() ?: recognizedAmount
                }
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        binding.etTimeEdit?.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                manualTime = s.toString().trim()
                if (manualTime.isNotEmpty()) {
                    recognizedTime = manualTime
                }
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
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
            val finalAmount = if (manualAmount.isNotEmpty()) {
                manualAmount.toDoubleOrNull() ?: recognizedAmount
            } else {
                recognizedAmount
            }

            val finalTime = if (manualTime.isNotEmpty()) {
                manualTime
            } else {
                recognizedTime
            }

            if (finalAmount <= 0) {
                ToastUtils.showShort("请输入有效金额（大于0）")
                binding.etAmountEdit?.requestFocus()
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showSoftInput(binding.etAmountEdit, InputMethodManager.SHOW_IMPLICIT)
                return@setOnClickListener
            }

            val recordDateTime = if (finalTime.isNotEmpty()) {
                parseTimeWithMultipleFormats(finalTime) ?: Date()
            } else {
                Date()
            }

            val recordMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(recordDateTime)
            val record = Record(
                amount = finalAmount,
                type = 0,
                category = "餐饮",
                remark = "小票识别记账",
                recordTime = recordDateTime,
                month = recordMonth,
                createTime = Date()
            )

            recordViewModel.addRecord(record) { isSuccess ->
                if (isSuccess) {
                    println("📌 OCR记账成功，金额：$finalAmount，时间：$finalTime")
                    lifecycleScope.launch {
                        // 修复：调用updateUsedAmount时传入targetMonth
                        budgetViewModel.updateUsedAmount(finalAmount.toFloat(), recordMonth)
                        withContext(Dispatchers.Main) {
                            ToastUtils.showShort("记账成功")
                            setResult(Activity.RESULT_OK)
                            delay(1000)
                            finish()
                        }
                    }
                } else {
                    ToastUtils.showShort("记账失败，请重试")
                }
            }
        }
    }

    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        storageDir?.mkdirs()
        return File.createTempFile(
            "JPEG_${timeStamp}_",
            ".jpg",
            storageDir
        ).apply {
            photoFile = this
        }
    }

    private fun launchCamera() {
        Intent(MediaStore.ACTION_IMAGE_CAPTURE).also { takePictureIntent ->
            takePictureIntent.resolveActivity(packageManager)?.also {
                photoFile = try {
                    createImageFile()
                } catch (ex: IOException) {
                    ToastUtils.showShort("创建图片文件失败：${ex.localizedMessage}")
                    null
                }
                photoFile?.also { file ->
                    val photoURI: Uri = FileProvider.getUriForFile(
                        this,
                        "${packageName}.fileprovider",
                        file
                    )
                    takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
                    cameraLauncher.launch(takePictureIntent)
                }
            } ?: ToastUtils.showShort("未找到相机应用")
        }
    }

    private fun launchGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        intent.type = "image/*"
        if (intent.resolveActivity(packageManager) != null) {
            galleryLauncher.launch(intent)
        } else {
            ToastUtils.showShort("未找到相册应用")
        }
    }

    @SuppressLint("NewApi")
    @Throws(IOException::class)
    private fun getFullBitmapFromUri(uri: Uri): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val inputStream = contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(inputStream)
        }
    }

    private fun scaleBitmapToScreen(bitmap: Bitmap): Bitmap {
        val screenWidth = resources.displayMetrics.widthPixels - 32
        if (bitmap.width <= screenWidth) {
            return bitmap
        }
        val scale = screenWidth.toFloat() / bitmap.width.toFloat()
        val newHeight = (bitmap.height * scale).toInt()
        return Bitmap.createScaledBitmap(bitmap, screenWidth, newHeight, true)
    }

    private fun parseTimeWithMultipleFormats(timeStr: String): Date? {
        val cleanTime = timeStr.trim().replace("[^0-9:\\-\\/\\s]".toRegex(), "")
        TIME_FORMATS.forEach { format ->
            try {
                return format.parse(cleanTime)
            } catch (e: Exception) {}
        }
        return try {
            val normalizedTime = when {
                cleanTime.matches(Regex("\\d{8}")) -> "${cleanTime.substring(0,4)}-${cleanTime.substring(4,6)}-${cleanTime.substring(6,8)} 00:00:00"
                cleanTime.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) -> "$cleanTime 00:00:00"
                cleanTime.matches(Regex("\\d{4}/\\d{2}/\\d{2}")) -> cleanTime.replace("/", "-") + " 00:00:00"
                else -> cleanTime
            }
            DATETIME_FORMAT.parse(normalizedTime)
        } catch (e: Exception) {
            null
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

    private fun goToAppSettings() {
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        val uri = Uri.fromParts("package", packageName, null)
        intent.data = uri
        startActivity(intent)
        ToastUtils.showShort("请在设置中开启所需权限")
    }

    private fun recognizeReceipt(bitmap: Bitmap) {
        binding.progressBar?.visibility = android.view.View.VISIBLE
        binding.btnConfirmRecord.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
                    throw IllegalArgumentException("无效的图片（已回收/尺寸异常）")
                }

                val receiptInfo = baiduOCRManager.recognizeReceipt(bitmap)

                recognizedAmount = receiptInfo.amount
                recognizedTime = receiptInfo.time
                println("📌 OCR识别结果：金额=$recognizedAmount，时间=$recognizedTime，商户=${receiptInfo.merchant}")

                withContext(Dispatchers.Main) {
                    binding.tvAmountResult.text = String.format(Locale.getDefault(), "金额：¥%.2f", recognizedAmount)
                    binding.tvTimeResult.text = if (recognizedTime.isNotEmpty()) {
                        "时间：$recognizedTime"
                    } else {
                        "时间：未识别"
                    }
                    if (manualAmount.isEmpty()) {
                        binding.etAmountEdit?.setText(String.format("%.2f", recognizedAmount))
                    }
                    if (manualTime.isEmpty()) {
                        binding.etTimeEdit?.setText(recognizedTime)
                    }

                    if (recognizedAmount <= 0) {
                        ToastUtils.showShort("未识别到金额，可手动输入")
                        binding.etAmountEdit?.requestFocus()
                        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.showSoftInput(binding.etAmountEdit, InputMethodManager.SHOW_IMPLICIT)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    val errorMsg = if (e.localizedMessage.isNullOrEmpty()) "未知错误" else e.localizedMessage
                    ToastUtils.showShort("识别失败：$errorMsg")
                    binding.tvAmountResult.text = "金额：未识别"
                    binding.tvTimeResult.text = "时间：未识别"
                    if (manualAmount.isEmpty()) {
                        binding.etAmountEdit?.setText("")
                    }
                    if (manualTime.isEmpty()) {
                        binding.etTimeEdit?.setText("")
                    }
                }
            } finally {
                withContext(Dispatchers.Main) {
                    binding.progressBar?.visibility = android.view.View.GONE
                    binding.btnConfirmRecord.isEnabled = true
                }
            }
        }
    }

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

    override fun onDestroy() {
        super.onDestroy()
        if (selectedBitmap != null && !selectedBitmap!!.isRecycled) {
            selectedBitmap?.recycle()
        }
        selectedBitmap = null
        manualAmount = ""
        manualTime = ""
        photoFile = null
    }
}