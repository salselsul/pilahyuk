package com.example.pilahyuk

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.sqrt

class ScanActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "PILAHYUK_SCAN"
        private const val MIN_CONFIDENCE_THRESHOLD = 0.60f
        private const val MIN_AVG_LUMINANCE = 22.0
        private const val MIN_LUMINANCE_STD_DEV = 5.0
        private const val PREF_CAMERA_DENIED_ONCE = "camera_permission_denied_once"
    }

    enum class ScannerState {
        IDLE,
        LOADING,
        SUCCESS,
        ERROR
    }

    private data class WasteResultMeta(
        val categoryCode: String,
        val categoryLabel: String,
        val categoryKey: String,
        val itemName: String,
        val advice: String,
        val softBgHex: String,
        val primaryHex: String,
        val borderHex: String,
        val fallbackImageResName: String
    )

    private val preferences by lazy { ProfilePreferences.prefs(this) }

    // Viewfinder Views
    private lateinit var viewfinderContainer: FrameLayout
    private lateinit var viewFinder: PreviewView
    private lateinit var capturedImageView: ImageView
    private lateinit var darkOverlay: View
    private lateinit var scanLine: View
    private lateinit var tvFrameInstruction: TextView
    private lateinit var btnFlash: ImageButton

    // Permission / Camera Fallback Overlay
    private lateinit var permissionPromptLayout: LinearLayout
    private lateinit var tvCameraStatusTitle: TextView
    private lateinit var tvCameraStatusMessage: TextView
    private lateinit var btnGrantCamera: TextView

    // State Cards
    private lateinit var cardIdle: LinearLayout
    private lateinit var cardLoading: LinearLayout
    private lateinit var cardSuccess: LinearLayout
    private lateinit var cardError: LinearLayout

    // Result Card Views
    private lateinit var resultThumbnailContainer: FrameLayout
    private lateinit var ivResultThumbnail: ImageView
    private lateinit var tvCategoryBadge: TextView
    private lateinit var tvConfidenceBadge: TextView
    private lateinit var tvWasteTitle: TextView
    private lateinit var tvWasteDesc: TextView
    private lateinit var btnGuide: TextView
    private lateinit var btnBank: TextView

    // Controls
    private lateinit var btnGallery: LinearLayout
    private lateinit var btnTakePhoto: FrameLayout
    private lateinit var ivShutterIcon: ImageView
    private lateinit var shutterProgress: ProgressBar
    private lateinit var btnRetry: LinearLayout

    // AI, Camera & Animation
    private var classifier: WasteClassifier? = null
    private var imageCapture: ImageCapture? = null
    private var camera: Camera? = null
    private var isTorchOn = false
    private var isProcessing = false
    private var isCameraBinding = false
    private var isCameraInitFailed = false
    private var lastCategoryCode: String = "KTG-02"
    private var scanLineAnimator: ObjectAnimator? = null
    private var activeAnalysisToken = 0

    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                preferences.edit().putBoolean(PREF_CAMERA_DENIED_ONCE, false).apply()
                hideCameraPrompt()
                startCamera()
            } else {
                preferences.edit().putBoolean(PREF_CAMERA_DENIED_ONCE, true).apply()
                showPermissionDeniedPrompt()
            }
        }

    private val galleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null && !isProcessing) {
                try {
                    val bitmap = loadBitmapFromUri(uri)
                    if (bitmap != null) {
                        freezeAndAnalyzeBitmap(bitmap)
                    } else {
                        setScannerState(ScannerState.ERROR)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Gagal memuat gambar dari galeri", e)
                    setScannerState(ScannerState.ERROR)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scan)

        initViews()
        initClassifier()
        setupListeners()
        setupBottomNavigation()

        checkCameraPermission(requestIfNeeded = true)
    }

    override fun onResume() {
        super.onResume()
        val hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission && camera == null && !isCameraBinding && !isCameraInitFailed) {
            hideCameraPrompt()
            startCamera()
        }
    }

    private fun initViews() {
        viewfinderContainer = findViewById(R.id.viewfinderContainer)
        viewFinder = findViewById(R.id.viewFinder)
        capturedImageView = findViewById(R.id.capturedImageView)
        darkOverlay = findViewById(R.id.darkOverlay)
        scanLine = findViewById(R.id.scanLine)
        tvFrameInstruction = findViewById(R.id.tvFrameInstruction)
        btnFlash = findViewById(R.id.btnFlash)

        permissionPromptLayout = findViewById(R.id.permissionPromptLayout)
        tvCameraStatusTitle = findViewById(R.id.tvCameraStatusTitle)
        tvCameraStatusMessage = findViewById(R.id.tvCameraStatusMessage)
        btnGrantCamera = findViewById(R.id.btnGrantCamera)

        cardIdle = findViewById(R.id.cardIdle)
        cardLoading = findViewById(R.id.cardLoading)
        cardSuccess = findViewById(R.id.cardSuccess)
        cardError = findViewById(R.id.cardError)

        resultThumbnailContainer = findViewById(R.id.resultThumbnailContainer)
        ivResultThumbnail = findViewById(R.id.ivResultThumbnail)
        tvCategoryBadge = findViewById(R.id.tvCategoryBadge)
        tvConfidenceBadge = findViewById(R.id.tvConfidenceBadge)
        tvWasteTitle = findViewById(R.id.tvWasteTitle)
        tvWasteDesc = findViewById(R.id.tvWasteDesc)
        btnGuide = findViewById(R.id.btnGuide)
        btnBank = findViewById(R.id.btnBank)

        btnGallery = findViewById(R.id.btnGallery)
        btnTakePhoto = findViewById(R.id.btnTakePhoto)
        ivShutterIcon = findViewById(R.id.ivShutterIcon)
        shutterProgress = findViewById(R.id.shutterProgress)
        btnRetry = findViewById(R.id.btnRetry)

        // Render CameraX smoothly inside 30dp rounded viewfinder
        viewFinder.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        viewFinder.scaleType = PreviewView.ScaleType.FILL_CENTER
        clipRounded(viewfinderContainer, 30f)
        clipRounded(resultThumbnailContainer, 16f)

        updateFlashUi(false)
        resetScannerToLive()
    }

    private fun initClassifier() {
        try {
            classifier = WasteClassifier(this)
        } catch (e: Exception) {
            Log.e(TAG, "Gagal inisialisasi WasteClassifier", e)
        }
    }

    private fun checkCameraPermission(requestIfNeeded: Boolean) {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            hideCameraPrompt()
            startCamera()
        } else {
            showPermissionDeniedPrompt()
            if (requestIfNeeded) {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun showPermissionDeniedPrompt() {
        camera = null
        imageCapture = null
        viewFinder.visibility = View.INVISIBLE
        tvCameraStatusTitle.text = "Izin Kamera Diperlukan"
        tvCameraStatusMessage.text =
            "Izinkan akses kamera untuk memindai objek sampah secara langsung."
        btnGrantCamera.text = "Izinkan Kamera"
        btnGrantCamera.setOnClickListener {
            val deniedOnce = preferences.getBoolean(PREF_CAMERA_DENIED_ONCE, false)
            val shouldShowRationale =
                ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA)

            if (deniedOnce && !shouldShowRationale) {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
                startActivity(intent)
            } else {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
        permissionPromptLayout.visibility = View.VISIBLE
        tvFrameInstruction.visibility = View.GONE
    }

    private fun showCameraErrorPrompt() {
        isCameraInitFailed = true
        camera = null
        imageCapture = null
        viewFinder.visibility = View.INVISIBLE
        tvCameraStatusTitle.text = "Kamera Tidak Tersedia"
        tvCameraStatusMessage.text =
            "Gagal membuka kamera perangkat. Coba muat ulang atau gunakan tombol Galeri."
        btnGrantCamera.text = "Coba Lagi"
        btnGrantCamera.setOnClickListener {
            isCameraInitFailed = false
            hideCameraPrompt()
            startCamera()
        }
        permissionPromptLayout.visibility = View.VISIBLE
        tvFrameInstruction.visibility = View.GONE
    }

    private fun hideCameraPrompt() {
        permissionPromptLayout.visibility = View.GONE
        viewFinder.visibility = View.VISIBLE
        if (!isProcessing && capturedImageView.visibility != View.VISIBLE) {
            tvFrameInstruction.visibility = View.VISIBLE
        }
    }

    private fun startCamera() {
        if (isCameraBinding || isFinishing || isDestroyed) return
        isCameraBinding = true
        isCameraInitFailed = false

        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            isCameraBinding = false
            if (isFinishing || isDestroyed) return@addListener

            try {
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder()
                    .build()
                    .also { it.setSurfaceProvider(viewFinder.surfaceProvider) }

                imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val cameraSelector = when {
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                        CameraSelector.DEFAULT_BACK_CAMERA
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> {
                        showCameraErrorPrompt()
                        return@addListener
                    }
                }

                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageCapture
                )
                isTorchOn = false
                updateFlashUi(false)
                hideCameraPrompt()
            } catch (e: Exception) {
                Log.e(TAG, "Gagal inisialisasi / binding kamera", e)
                showCameraErrorPrompt()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun setupListeners() {
        btnFlash.setOnClickListener { toggleFlash() }

        btnTakePhoto.setOnClickListener {
            if (!isProcessing) {
                takePhotoAndFreeze()
            }
        }

        btnGallery.setOnClickListener {
            if (!isProcessing) {
                galleryLauncher.launch("image/*")
            }
        }

        btnRetry.setOnClickListener { resetScannerToLive() }
        cardError.setOnClickListener { resetScannerToLive() }

        btnGuide.setOnClickListener {
            val category = EducationData.categories.firstOrNull { it.code == lastCategoryCode }
                ?: EducationData.categories.firstOrNull()
            if (category != null) {
                showCategoryBottomSheet(category)
            }
        }

        btnBank.setOnClickListener {
            val intent = Intent(this, BankMapActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
            finish()
        }
    }

    private fun toggleFlash() {
        val cam = camera
        if (cam == null) {
            Toast.makeText(this, "Kamera belum siap.", Toast.LENGTH_SHORT).show()
            return
        }
        if (cam.cameraInfo.hasFlashUnit()) {
            isTorchOn = !isTorchOn
            cam.cameraControl.enableTorch(isTorchOn)
            updateFlashUi(isTorchOn)
        } else {
            Toast.makeText(this, "Perangkat tidak mendukung senter.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateFlashUi(enabled: Boolean) {
        if (enabled) {
            btnFlash.setBackgroundResource(R.drawable.bg_scan_flash_on)
            btnFlash.setImageResource(R.drawable.ic_scan_zap_on)
            btnFlash.contentDescription = "Matikan senter"
        } else {
            btnFlash.setBackgroundResource(R.drawable.bg_scan_flash_off)
            btnFlash.setImageResource(R.drawable.ic_scan_zap_off)
            btnFlash.contentDescription = "Nyalakan senter"
        }
    }

    private fun setAnalyzingControls(analyzing: Boolean) {
        isProcessing = analyzing
        btnTakePhoto.isEnabled = !analyzing
        btnTakePhoto.isClickable = !analyzing
        btnTakePhoto.alpha = if (analyzing) 0.60f else 1.0f

        btnGallery.isEnabled = !analyzing
        btnGallery.isClickable = !analyzing
        btnGallery.alpha = if (analyzing) 0.55f else 1.0f

        ivShutterIcon.visibility = if (analyzing) View.GONE else View.VISIBLE
        shutterProgress.visibility = if (analyzing) View.VISIBLE else View.GONE
    }

    private fun takePhotoAndFreeze() {
        val hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) {
            checkCameraPermission(requestIfNeeded = true)
            return
        }

        val capture = imageCapture
        if (capture == null) {
            val bitmap = viewFinder.bitmap
            if (bitmap != null) {
                freezeAndAnalyzeBitmap(bitmap)
            } else {
                Toast.makeText(this, "Kamera belum siap, silakan coba lagi.", Toast.LENGTH_SHORT).show()
            }
            return
        }

        setAnalyzingControls(true)

        capture.takePicture(
            cameraExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(imageProxy: ImageProxy) {
                    val bitmap = imageProxyToBitmap(imageProxy)
                    imageProxy.close()

                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        if (bitmap != null) {
                            freezeAndAnalyzeBitmap(bitmap)
                        } else {
                            setAnalyzingControls(false)
                            setScannerState(ScannerState.ERROR)
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Gagal mengambil foto", exception)
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        val bitmap = viewFinder.bitmap
                        if (bitmap != null) {
                            freezeAndAnalyzeBitmap(bitmap)
                        } else {
                            setAnalyzingControls(false)
                            setScannerState(ScannerState.ERROR)
                        }
                    }
                }
            }
        )
    }

    private fun freezeAndAnalyzeBitmap(bitmap: Bitmap) {
        capturedImageView.setImageBitmap(bitmap)
        ivResultThumbnail.setImageBitmap(bitmap)
        setScannerState(ScannerState.LOADING)
        setAnalyzingControls(true)

        val activeClassifier = classifier
        if (activeClassifier == null) {
            setAnalyzingControls(false)
            setScannerState(ScannerState.ERROR)
            return
        }

        val token = ++activeAnalysisToken
        analysisExecutor.execute {
            try {
                // Brief pause so scan line animation reads smoothly
                Thread.sleep(600)
                if (token != activeAnalysisToken) return@execute

                // Logic guard: reject empty, completely uniform, or very dark frames
                if (isFrameTooDarkOrEmpty(bitmap)) {
                    runOnUiThread {
                        if (isFinishing || isDestroyed || token != activeAnalysisToken) return@runOnUiThread
                        setAnalyzingControls(false)
                        setScannerState(ScannerState.ERROR)
                    }
                    return@execute
                }

                val prediction = activeClassifier.classify(bitmap)
                if (token != activeAnalysisToken) return@execute

                val rawLabel = prediction.label.trim()
                val confidence = prediction.confidence

                val scanId = "scan-${System.currentTimeMillis()}"
                val savedPath = if (confidence >= MIN_CONFIDENCE_THRESHOLD) {
                    ProfilePreferences.saveScanThumbnail(applicationContext, scanId, bitmap)
                } else {
                    ""
                }

                runOnUiThread {
                    if (isFinishing || isDestroyed || token != activeAnalysisToken) return@runOnUiThread
                    setAnalyzingControls(false)

                    if (confidence >= MIN_CONFIDENCE_THRESHOLD) {
                        val meta = resolveWasteMeta(rawLabel)
                        val percent = (confidence * 100f).toInt().coerceIn(60, 100)
                        displayResult(meta, percent)
                        saveScanResultToHistory(scanId, meta, percent, savedPath)
                        setScannerState(ScannerState.SUCCESS)
                    } else {
                        // Do NOT show guessed category or save low-confidence (< 60%) scans
                        setScannerState(ScannerState.ERROR)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Gagal menganalisis gambar", e)
                runOnUiThread {
                    if (isFinishing || isDestroyed || token != activeAnalysisToken) return@runOnUiThread
                    setAnalyzingControls(false)
                    setScannerState(ScannerState.ERROR)
                }
            }
        }
    }

    private fun isFrameTooDarkOrEmpty(bitmap: Bitmap): Boolean {
        val sampleSize = 64
        val scaled = Bitmap.createScaledBitmap(bitmap, sampleSize, sampleSize, true)
        val pixels = IntArray(sampleSize * sampleSize)
        scaled.getPixels(pixels, 0, sampleSize, 0, 0, sampleSize, sampleSize)

        var sum = 0.0
        var sumSq = 0.0
        val count = pixels.size.toDouble()

        for (pixel in pixels) {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            val lum = 0.299 * r + 0.587 * g + 0.114 * b
            sum += lum
            sumSq += lum * lum
        }

        val mean = sum / count
        val variance = (sumSq / count) - (mean * mean)
        val stdDev = sqrt(variance.coerceAtLeast(0.0))

        return mean < MIN_AVG_LUMINANCE || stdDev < MIN_LUMINANCE_STD_DEV
    }

    private fun resolveWasteMeta(label: String): WasteResultMeta {
        return when (label.uppercase(Locale.ROOT)) {
            "ORGANIK" -> WasteResultMeta(
                categoryCode = "KTG-01",
                categoryLabel = "Organik",
                categoryKey = "organic",
                itemName = "Sampah Organik",
                advice = "Pisahkan dari plastik dan tiriskan air berlebih agar dapat diolah menjadi kompos.",
                softBgHex = "#E3F7EC",
                primaryHex = "#1E7E53",
                borderHex = "#BCE8D0",
                fallbackImageResName = "scan_item_kulit_buah"
            )

            "PLASTIK" -> WasteResultMeta(
                categoryCode = "KTG-02",
                categoryLabel = "Anorganik",
                categoryKey = "plastic",
                itemName = "Botol Plastik",
                advice = "Cuci bersih, lepaskan label, dan pipihkan botol sebelum disetorkan ke bank sampah terdekat untuk didaur ulang.",
                softBgHex = "#E3F2FD",
                primaryHex = "#1967D2",
                borderHex = "#B9DCFB",
                fallbackImageResName = "scan_item_botol_plastik"
            )

            "KERTAS" -> WasteResultMeta(
                categoryCode = "KTG-02",
                categoryLabel = "Anorganik",
                categoryKey = "paper",
                itemName = "Kertas / Kardus",
                advice = "Jaga kertas tetap kering dan bebas minyak. Pipihkan kardus supaya hemat ruang sebelum disetor.",
                softBgHex = "#E3F2FD",
                primaryHex = "#1967D2",
                borderHex = "#B9DCFB",
                fallbackImageResName = "img_kertas"
            )

            "B3" -> WasteResultMeta(
                categoryCode = "KTG-03",
                categoryLabel = "B3",
                categoryKey = "residual",
                itemName = "Sampah B3",
                advice = "Jangan campur dengan sampah rumah tangga. Simpan tertutup lalu serahkan ke titik dropbox B3.",
                softBgHex = "#FFE8EA",
                primaryHex = "#C62839",
                borderHex = "#FFC8CE",
                fallbackImageResName = "scan_item_baterai_bekas"
            )

            "RESIDU" -> WasteResultMeta(
                categoryCode = "KTG-04",
                categoryLabel = "Residu",
                categoryKey = "residual",
                itemName = "Sampah Residu",
                advice = "Sampah sulit didaur ulang. Bungkus rapat sebelum dibuang ke tempat sampah akhir.",
                softBgHex = "#EFE8FA",
                primaryHex = "#6A3BB5",
                borderHex = "#D8C7F3",
                fallbackImageResName = "img_residu"
            )

            else -> WasteResultMeta(
                categoryCode = "KTG-02",
                categoryLabel = "Anorganik",
                categoryKey = "plastic",
                itemName = label.replaceFirstChar { it.uppercase() },
                advice = "Pastikan sampah dipilah sesuai jenisnya sebelum disetorkan ke bank sampah terdekat.",
                softBgHex = "#E3F2FD",
                primaryHex = "#1967D2",
                borderHex = "#B9DCFB",
                fallbackImageResName = "img_plastik"
            )
        }
    }

    private fun displayResult(meta: WasteResultMeta, confidencePercent: Int) {
        lastCategoryCode = meta.categoryCode
        val density = resources.displayMetrics.density
        val primaryColor = Color.parseColor(meta.primaryHex)
        val softBgColor = Color.parseColor(meta.softBgHex)
        val borderColor = Color.parseColor(meta.borderHex)

        // Result card: white, 26dp radius, 1dp border matching category border color
        cardSuccess.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 26f * density
            setColor(Color.WHITE)
            setStroke((1f * density).toInt(), borderColor)
        }

        // Category pill badge: solid category fill, white 10sp bold text
        tvCategoryBadge.text = meta.categoryLabel
        tvCategoryBadge.setTextColor(Color.WHITE)
        tvCategoryBadge.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999f * density
            setColor(primaryColor)
        }

        // "{confidence}% cocok" right-aligned in category text color
        tvConfidenceBadge.text = "$confidencePercent% cocok"
        tvConfidenceBadge.setTextColor(primaryColor)

        tvWasteTitle.text = meta.itemName
        tvWasteDesc.text = meta.advice

        // Right pill button ("Bank Sampah"): soft category tint + matching category text color
        btnBank.setTextColor(primaryColor)
        val pillShape = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999f * density
            setColor(softBgColor)
        }
        btnBank.background = RippleDrawable(
            ColorStateList.valueOf(Color.argb(30, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor))),
            pillShape,
            null
        )
    }

    private fun saveScanResultToHistory(
        scanId: String,
        meta: WasteResultMeta,
        confidencePercent: Int,
        savedImagePath: String
    ) {
        val timeText = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date())
        val item = ScanHistoryItem(
            id = scanId,
            itemName = meta.itemName,
            timestamp = "Hari ini, $timeText",
            categoryCode = meta.categoryCode,
            categoryLabel = meta.categoryLabel,
            categoryKey = meta.categoryKey,
            confidencePercent = confidencePercent,
            imageResName = meta.fallbackImageResName,
            imagePath = savedImagePath
        )
        ProfilePreferences.addScanHistoryItem(preferences, item)
    }

    private fun resetScannerToLive() {
        activeAnalysisToken++
        setAnalyzingControls(false)
        stopScanLineAnimation()

        capturedImageView.setImageBitmap(null)
        capturedImageView.visibility = View.GONE
        ivResultThumbnail.setImageBitmap(null)

        setScannerState(ScannerState.IDLE)

        val hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) {
            showPermissionDeniedPrompt()
        } else if (isCameraInitFailed) {
            showCameraErrorPrompt()
        } else {
            hideCameraPrompt()
            if (camera == null && !isCameraBinding) {
                startCamera()
            }
        }
    }

    private fun setScannerState(state: ScannerState) {
        when (state) {
            ScannerState.IDLE -> {
                capturedImageView.visibility = View.GONE
                darkOverlay.visibility = View.GONE
                stopScanLineAnimation()

                tvFrameInstruction.text = "Posisikan sampah di dalam bingkai"
                tvFrameInstruction.visibility =
                    if (permissionPromptLayout.visibility == View.VISIBLE) View.GONE else View.VISIBLE

                cardIdle.visibility = View.VISIBLE
                cardLoading.visibility = View.GONE
                cardSuccess.visibility = View.GONE
                cardError.visibility = View.GONE
            }

            ScannerState.LOADING -> {
                capturedImageView.visibility = View.VISIBLE
                darkOverlay.visibility = View.VISIBLE
                permissionPromptLayout.visibility = View.GONE
                startScanLineAnimation()

                tvFrameInstruction.text = "Menganalisis jenis sampah..."
                tvFrameInstruction.visibility = View.VISIBLE

                cardIdle.visibility = View.GONE
                cardLoading.visibility = View.VISIBLE
                cardSuccess.visibility = View.GONE
                cardError.visibility = View.GONE
            }

            ScannerState.SUCCESS -> {
                capturedImageView.visibility = View.VISIBLE
                darkOverlay.visibility = View.GONE
                permissionPromptLayout.visibility = View.GONE
                stopScanLineAnimation()
                tvFrameInstruction.visibility = View.GONE

                cardIdle.visibility = View.GONE
                cardLoading.visibility = View.GONE
                cardSuccess.visibility = View.VISIBLE
                cardError.visibility = View.GONE
            }

            ScannerState.ERROR -> {
                capturedImageView.visibility = View.VISIBLE
                darkOverlay.visibility = View.GONE
                permissionPromptLayout.visibility = View.GONE
                stopScanLineAnimation()
                tvFrameInstruction.visibility = View.GONE

                cardIdle.visibility = View.GONE
                cardLoading.visibility = View.GONE
                cardSuccess.visibility = View.GONE
                cardError.visibility = View.VISIBLE
            }
        }
    }

    private fun startScanLineAnimation() {
        scanLine.visibility = View.VISIBLE
        scanLine.post {
            if (isFinishing || isDestroyed) return@post
            val density = resources.displayMetrics.density
            val topMargin = 26f * density
            val bottomMargin = 52f * density
            val travel = (viewfinderContainer.height - scanLine.height - bottomMargin)
                .coerceAtLeast(topMargin + 40f * density)

            scanLineAnimator?.cancel()
            scanLine.translationY = topMargin
            scanLineAnimator = ObjectAnimator.ofFloat(scanLine, View.TRANSLATION_Y, topMargin, travel).apply {
                duration = 1100L
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                interpolator = LinearInterpolator()
                start()
            }
        }
    }

    private fun stopScanLineAnimation() {
        scanLineAnimator?.cancel()
        scanLineAnimator = null
        scanLine.visibility = View.GONE
        scanLine.translationY = 0f
    }

    private fun showCategoryBottomSheet(category: EduCategory) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_edu_category, null)
        dialog.setContentView(view)
        dialog.setCanceledOnTouchOutside(true)

        val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        sheet?.setBackgroundColor(Color.TRANSPARENT)
        if (sheet != null) {
            val behavior = BottomSheetBehavior.from(sheet)
            behavior.skipCollapsed = true
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

        val density = resources.displayMetrics.density
        val inflater = LayoutInflater.from(this)

        view.findViewById<ImageButton>(R.id.btnCloseCategorySheet).setOnClickListener {
            dialog.dismiss()
        }

        val tvCode = view.findViewById<TextView>(R.id.tvSheetCategoryCode)
        tvCode.text = category.code
        tvCode.setTextColor(Color.parseColor(category.primaryHex))
        tvCode.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999f * density
            setColor(Color.parseColor(category.bgHex))
        }

        val iconBadge = view.findViewById<FrameLayout>(R.id.sheetCategoryIconBadge)
        iconBadge.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 15f * density
            setColor(Color.parseColor(category.primaryHex))
        }
        view.findViewById<ImageView>(R.id.ivSheetCategoryIcon).setImageResource(category.iconRes)

        view.findViewById<TextView>(R.id.tvSheetCategoryTitle).text = "Sampah ${category.name}"
        view.findViewById<TextView>(R.id.tvSheetCategoryDefinition).text = category.definition

        val examplesGrid = view.findViewById<GridLayout>(R.id.sheetExamplesGrid)
        examplesGrid.removeAllViews()
        category.examples.forEachIndexed { index, example ->
            val itemView = inflater.inflate(R.layout.item_edu_example, examplesGrid, false)
            val row = index / 2
            val col = index % 2
            itemView.layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(row, 1f),
                GridLayout.spec(col, 1f)
            ).apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
                val m = (5 * density).toInt()
                setMargins(m, m, m, m)
            }

            itemView.findViewById<ImageView>(R.id.ivExamplePhoto).setImageResource(example.imageRes)
            itemView.findViewById<TextView>(R.id.tvExampleName).text = example.name
            examplesGrid.addView(itemView)
        }

        val stepsContainer = view.findViewById<LinearLayout>(R.id.sheetStepsContainer)
        stepsContainer.removeAllViews()
        category.steps.forEachIndexed { index, stepText ->
            val row = inflater.inflate(R.layout.item_edu_step, stepsContainer, false)
            val tvNum = row.findViewById<TextView>(R.id.tvStepNumber)
            tvNum.text = (index + 1).toString()
            tvNum.setTextColor(Color.parseColor(category.primaryHex))
            tvNum.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor(category.bgHex))
            }
            row.findViewById<TextView>(R.id.tvStepText).text = stepText
            stepsContainer.addView(row)
        }

        dialog.show()
    }

    private fun clipRounded(view: View, radiusDp: Float) {
        val radiusPx = radiusDp * resources.displayMetrics.density
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                outline.setRoundRect(0, 0, v.width, v.height, radiusPx)
            }
        }
        view.clipToOutline = true
    }

    private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
        val planeProxy = image.planes[0]
        val buffer = planeProxy.buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null

        val rotationDegrees = image.imageInfo.rotationDegrees
        return if (rotationDegrees != 0) {
            val matrix = Matrix()
            matrix.postRotate(rotationDegrees.toFloat())
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } else {
            bitmap
        }
    }

    private fun loadBitmapFromUri(uri: Uri): Bitmap? {
        return contentResolver.openInputStream(uri)?.use { inputStream: InputStream ->
            BitmapFactory.decodeStream(inputStream)
        }
    }

    private fun setupBottomNavigation() {
        BottomNavigationHelper.setup(
            activity = this,
            activeTab = MainTab.SCAN,
            onReselect = { resetScannerToLive() }
        )
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true
        BottomNavigationHelper.applyStatusBarTopPadding(findViewById(R.id.scanContent))
    }

    override fun onDestroy() {
        super.onDestroy()
        stopScanLineAnimation()
        cameraExecutor.shutdown()
        analysisExecutor.shutdown()
        classifier?.close()
        classifier = null
    }
}
