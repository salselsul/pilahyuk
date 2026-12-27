package com.example.pilahyuk

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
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
import androidx.core.content.ContextCompat
import java.io.InputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ScanActivity : AppCompatActivity() {

    enum class ScannerState {
        IDLE,
        LOADING,
        SUCCESS,
        ERROR
    }

    private lateinit var viewFinder: PreviewView
    private lateinit var capturedImageView: ImageView
    private lateinit var darkOverlay: View
    private lateinit var loadingProgress: ProgressBar
    private lateinit var tvFrameInstruction: TextView
    private lateinit var btnFlash: TextView

    // State Cards
    private lateinit var cardIdle: LinearLayout
    private lateinit var cardLoading: LinearLayout
    private lateinit var cardSuccess: LinearLayout
    private lateinit var cardError: LinearLayout

    // Success Card Views
    private lateinit var tvCategoryBadge: TextView
    private lateinit var tvConfidenceBadge: TextView
    private lateinit var tvWasteTitle: TextView
    private lateinit var tvWasteDesc: TextView
    private lateinit var btnGuide: Button
    private lateinit var btnBank: Button

    // Error Card Views
    private lateinit var btnRetryScan: Button

    // Controls
    private lateinit var btnGallery: LinearLayout
    private lateinit var btnTakePhoto: LinearLayout
    private lateinit var btnRetry: LinearLayout

    // AI & Camera
    private lateinit var classifier: WasteClassifier
    private var imageCapture: ImageCapture? = null
    private var camera: Camera? = null
    private var isTorchOn = false
    private var isProcessing = false

    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                startCamera()
            } else {
                Toast.makeText(
                    this,
                    "Izin kamera diperlukan untuk fitur Scan Sampah.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    private val galleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                if (isProcessing) return@registerForActivityResult
                try {
                    val bitmap = loadBitmapFromUri(uri)
                    if (bitmap != null) {
                        freezeAndAnalyzeBitmap(bitmap)
                    } else {
                        setScannerState(ScannerState.ERROR)
                    }
                } catch (e: Exception) {
                    Log.e("PILAHYUK_SCAN", "Gagal memuat gambar dari galeri", e)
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

        checkCameraPermission()
    }

    private fun initViews() {
        viewFinder = findViewById(R.id.viewFinder)
        capturedImageView = findViewById(R.id.capturedImageView)
        darkOverlay = findViewById(R.id.darkOverlay)
        loadingProgress = findViewById(R.id.loadingProgress)
        tvFrameInstruction = findViewById(R.id.tvFrameInstruction)
        btnFlash = findViewById(R.id.btnFlash)

        cardIdle = findViewById(R.id.cardIdle)
        cardLoading = findViewById(R.id.cardLoading)
        cardSuccess = findViewById(R.id.cardSuccess)
        cardError = findViewById(R.id.cardError)

        tvCategoryBadge = findViewById(R.id.tvCategoryBadge)
        tvConfidenceBadge = findViewById(R.id.tvConfidenceBadge)
        tvWasteTitle = findViewById(R.id.tvWasteTitle)
        tvWasteDesc = findViewById(R.id.tvWasteDesc)
        btnGuide = findViewById(R.id.btnGuide)
        btnBank = findViewById(R.id.btnBank)

        btnRetryScan = findViewById(R.id.btnRetryScan)

        btnGallery = findViewById(R.id.btnGallery)
        btnTakePhoto = findViewById(R.id.btnTakePhoto)
        btnRetry = findViewById(R.id.btnRetry)

        resetScannerToLive()
    }

    private fun initClassifier() {
        try {
            classifier = WasteClassifier(this)
        } catch (e: Exception) {
            Log.e("PILAHYUK_SCAN", "Gagal inisialisasi WasteClassifier", e)
        }
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(viewFinder.surfaceProvider)
            }

            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageCapture
                )
            } catch (e: Exception) {
                Log.e("PILAHYUK_SCAN", "Binding kamera gagal", e)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun setupListeners() {
        // Toggle Flash
        btnFlash.setOnClickListener {
            toggleFlash()
        }

        // Action Buttons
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

        // Ulang / Retry Button -> Resets back to live camera
        btnRetry.setOnClickListener {
            resetScannerToLive()
        }

        btnRetryScan.setOnClickListener {
            resetScannerToLive()
        }

        btnGuide.setOnClickListener {
            startActivity(Intent(this, EducationActivity::class.java))
        }

        btnBank.setOnClickListener {
            startActivity(Intent(this, BankMapActivity::class.java))
        }
    }

    private fun toggleFlash() {
        camera?.let { cam ->
            if (cam.cameraInfo.hasFlashUnit()) {
                isTorchOn = !isTorchOn
                cam.cameraControl.enableTorch(isTorchOn)
                btnFlash.text = if (isTorchOn) "⚡" else "💡"
            } else {
                Toast.makeText(this, "Perangkat tidak mendukung senter.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun takePhotoAndFreeze() {
        val capture = imageCapture
        if (capture == null) {
            // Fallback jika ImageCapture belum terikat: gunakan frame bitmap dari viewFinder
            val bitmap = viewFinder.bitmap
            if (bitmap != null) {
                freezeAndAnalyzeBitmap(bitmap)
            } else {
                setScannerState(ScannerState.ERROR)
            }
            return
        }

        isProcessing = true
        btnTakePhoto.isClickable = false

        capture.takePicture(
            cameraExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(imageProxy: ImageProxy) {
                    val bitmap = imageProxyToBitmap(imageProxy)
                    imageProxy.close()

                    runOnUiThread {
                        if (bitmap != null) {
                            freezeAndAnalyzeBitmap(bitmap)
                        } else {
                            isProcessing = false
                            btnTakePhoto.isClickable = true
                            setScannerState(ScannerState.ERROR)
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e("PILAHYUK_SCAN", "Gagal mengambil foto", exception)
                    runOnUiThread {
                        val bitmap = viewFinder.bitmap
                        if (bitmap != null) {
                            freezeAndAnalyzeBitmap(bitmap)
                        } else {
                            isProcessing = false
                            btnTakePhoto.isClickable = true
                            setScannerState(ScannerState.ERROR)
                        }
                    }
                }
            }
        )
    }

    private fun freezeAndAnalyzeBitmap(bitmap: Bitmap) {
        // Tampilkan gambar yang baru diambil/dipilih di ImageView dan bekukan (freeze)
        capturedImageView.setImageBitmap(bitmap)
        capturedImageView.visibility = View.VISIBLE

        setScannerState(ScannerState.LOADING)
        isProcessing = true
        btnTakePhoto.isClickable = false

        analysisExecutor.execute {
            try {
                // Jeda singkat agar proses transisi & loading terasa alami
                Thread.sleep(600)

                val prediction = classifier.classify(bitmap)
                val category = prediction.label.trim()
                val confidence = prediction.confidence

                runOnUiThread {
                    isProcessing = false
                    btnTakePhoto.isClickable = true

                    if (confidence >= 0.30f) {
                        displayResult(category, confidence)
                        setScannerState(ScannerState.SUCCESS)
                    } else {
                        setScannerState(ScannerState.ERROR)
                    }
                }
            } catch (e: Exception) {
                Log.e("PILAHYUK_SCAN", "Gagal menganalisis gambar", e)
                runOnUiThread {
                    isProcessing = false
                    btnTakePhoto.isClickable = true
                    setScannerState(ScannerState.ERROR)
                }
            }
        }
    }

    private fun resetScannerToLive() {
        isProcessing = false
        btnTakePhoto.isClickable = true

        capturedImageView.setImageBitmap(null)
        capturedImageView.visibility = View.GONE

        setScannerState(ScannerState.IDLE)
    }

    private fun displayResult(category: String, confidence: Float) {
        val percentStr = "%.0f%% cocok".format(confidence * 100)
        tvConfidenceBadge.text = percentStr

        when (category.uppercase()) {
            "ORGANIK" -> {
                tvCategoryBadge.text = "Organik"
                tvCategoryBadge.setBackgroundResource(R.drawable.bg_badge_success)
                tvCategoryBadge.setTextColor(ContextCompat.getColor(this, R.color.primary_green))

                tvWasteTitle.text = "Sampah Organik / Sisa Makanan"
                tvWasteDesc.text =
                    "Sampah dari sisa sayuran, buah, atau makanan. Pisahkan dari sampah anorganik agar dapat diolah menjadi kompos berkualitas."
            }

            "PLASTIK" -> {
                tvCategoryBadge.text = "Anorganik"
                tvCategoryBadge.setBackgroundResource(R.drawable.bg_badge_success)
                tvCategoryBadge.setTextColor(ContextCompat.getColor(this, R.color.primary_green))

                tvWasteTitle.text = "Botol / Kemasan Plastik"
                tvWasteDesc.text =
                    "Cuci bersih, lepaskan label, dan pipihkan botol sebelum disetorkan ke bank sampah terdekat untuk didaur ulang."
            }

            "KERTAS" -> {
                tvCategoryBadge.text = "Anorganik"
                tvCategoryBadge.setBackgroundResource(R.drawable.bg_badge_success)
                tvCategoryBadge.setTextColor(ContextCompat.getColor(this, R.color.primary_green))

                tvWasteTitle.text = "Kertas / Kardus Bekas"
                tvWasteDesc.text =
                    "Jaga kertas tetap kering dan bersih dari sisa minyak atau makanan. Pipihkan kardus untuk menghemat tempat penyimpanan."
            }

            "RESIDU" -> {
                tvCategoryBadge.text = "Residu"
                tvCategoryBadge.setBackgroundResource(R.drawable.bg_badge_confidence)
                tvCategoryBadge.setTextColor(ContextCompat.getColor(this, R.color.dark_green))

                tvWasteTitle.text = "Sampah Residu"
                tvWasteDesc.text =
                    "Sampah sulit didaur ulang (seperti tisu bekas atau kemasan komposit). Bungkus dengan rapi sebelum dibuang ke tempat sampah akhir."
            }

            else -> {
                tvCategoryBadge.text = "Anorganik"
                tvCategoryBadge.setBackgroundResource(R.drawable.bg_badge_success)
                tvCategoryBadge.setTextColor(ContextCompat.getColor(this, R.color.primary_green))

                tvWasteTitle.text = category
                tvWasteDesc.text =
                    "Pastikan sampah dipilah dengan benar sesuai jenisnya sebelum disetorkan ke bank sampah terdekat."
            }
        }
    }

    private fun setScannerState(state: ScannerState) {
        when (state) {
            ScannerState.IDLE -> {
                capturedImageView.visibility = View.GONE
                darkOverlay.visibility = View.GONE
                loadingProgress.visibility = View.GONE
                tvFrameInstruction.visibility = View.VISIBLE

                cardIdle.visibility = View.VISIBLE
                cardLoading.visibility = View.GONE
                cardSuccess.visibility = View.GONE
                cardError.visibility = View.GONE
            }

            ScannerState.LOADING -> {
                capturedImageView.visibility = View.VISIBLE
                darkOverlay.visibility = View.VISIBLE
                loadingProgress.visibility = View.VISIBLE
                tvFrameInstruction.visibility = View.GONE

                cardIdle.visibility = View.GONE
                cardLoading.visibility = View.VISIBLE
                cardSuccess.visibility = View.GONE
                cardError.visibility = View.GONE
            }

            ScannerState.SUCCESS -> {
                capturedImageView.visibility = View.VISIBLE
                darkOverlay.visibility = View.GONE
                loadingProgress.visibility = View.GONE
                tvFrameInstruction.visibility = View.GONE

                cardIdle.visibility = View.GONE
                cardLoading.visibility = View.GONE
                cardSuccess.visibility = View.VISIBLE
                cardError.visibility = View.GONE
            }

            ScannerState.ERROR -> {
                capturedImageView.visibility = View.VISIBLE
                darkOverlay.visibility = View.GONE
                loadingProgress.visibility = View.GONE
                tvFrameInstruction.visibility = View.GONE

                cardIdle.visibility = View.GONE
                cardLoading.visibility = View.GONE
                cardSuccess.visibility = View.GONE
                cardError.visibility = View.VISIBLE
            }
        }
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
        val inputStream: InputStream? = contentResolver.openInputStream(uri)
        return BitmapFactory.decodeStream(inputStream)
    }

    private fun setupBottomNavigation() {
        BottomNavigationHelper.setup(
            activity = this,
            activeTab = MainTab.SCAN,
            onReselect = { resetScannerToLive() }
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        analysisExecutor.shutdown()

        if (::classifier.isInitialized) {
            classifier.close()
        }
    }
}
