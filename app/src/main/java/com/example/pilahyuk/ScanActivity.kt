
package com.example.pilahyuk

import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ScanActivity : AppCompatActivity() {

    private lateinit var imagePreview: ImageView
    private lateinit var scanStatus: TextView
    private lateinit var categoryContainer: LinearLayout
    private lateinit var tvWasteResult: TextView

    private lateinit var classifier: WasteClassifier

    private val executor: ExecutorService =
        Executors.newSingleThreadExecutor()

    private val cameraLauncher =
        registerForActivityResult(
            ActivityResultContracts.TakePicturePreview()
        ) { bitmap: Bitmap? ->

            if (bitmap != null) {
                imagePreview.setImageBitmap(bitmap)

                scanStatus.text = "Foto berhasil diambil! AI sedang menganalisis..."

                categoryContainer.visibility = View.VISIBLE
                tvWasteResult.visibility = View.GONE

                analyzeImage(bitmap)

            } else {
                scanStatus.text = "Foto belum berhasil diambil."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scan)

        imagePreview = findViewById(R.id.imagePreview)
        scanStatus = findViewById(R.id.scanStatus)
        categoryContainer = findViewById(R.id.categoryContainer)
        tvWasteResult = findViewById(R.id.tvWasteResult)

        // Inisialisasi AI
        classifier = WasteClassifier(this)

        findViewById<Button>(R.id.btnTakePhoto).setOnClickListener {
            cameraLauncher.launch(null)
        }

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            finish()
        }

        // Pilihan kategori manual sebagai cadangan
        findViewById<Button>(R.id.btnOrganic).setOnClickListener {
            showWasteResult(
                "ORGANIK",
                "Contoh: sisa makanan, kulit buah, dan daun.\n\n" +
                        "Cara pengolahan: Pisahkan dari sampah lain. " +
                        "Sampah organik dapat diolah menjadi kompos."
            )
        }

        findViewById<Button>(R.id.btnPlastic).setOnClickListener {
            showWasteResult(
                "PLASTIK",
                "Contoh: botol plastik, gelas plastik, dan kemasan.\n\n" +
                        "Cara pengolahan: Kosongkan isinya, bersihkan, " +
                        "lalu kumpulkan untuk didaur ulang."
            )
        }

        findViewById<Button>(R.id.btnPaper).setOnClickListener {
            showWasteResult(
                "KERTAS",
                "Contoh: kardus, koran, dan kertas bekas.\n\n" +
                        "Cara pengolahan: Pisahkan dari sampah basah " +
                        "dan kumpulkan untuk didaur ulang."
            )
        }

        findViewById<Button>(R.id.btnResidual).setOnClickListener {
            showWasteResult(
                "RESIDU",
                "Contoh: tisu bekas, popok sekali pakai, " +
                        "dan sampah yang sulit didaur ulang.\n\n" +
                        "Cara pengolahan: Bungkus dengan baik " +
                        "dan buang ke tempat sampah residu."
            )
        }
    }

    private fun analyzeImage(bitmap: Bitmap) {

        scanStatus.text = "AI sedang menganalisis gambar..."

        executor.execute {
            try {
                val prediction = classifier.classify(bitmap)

                runOnUiThread {

                    val category = prediction.label.uppercase()
                    val confidence = prediction.confidence * 100

                    scanStatus.text = "Analisis AI selesai!"

                    val description = getWasteDescription(category)

                    tvWasteResult.text =
                        "HASIL DETEKSI AI\n\n" +
                                "Kategori: $category\n" +
                                "Confidence: %.2f%%".format(confidence) +
                                "\n\n$description"

                    tvWasteResult.visibility = View.VISIBLE
                }

            } catch (e: Exception) {

                runOnUiThread {
                    scanStatus.text =
                        "AI gagal menganalisis gambar. " +
                                "Silakan pilih kategori secara manual."

                    tvWasteResult.visibility = View.GONE
                }
            }
        }
    }

    private fun getWasteDescription(category: String): String {

        return when (category) {

            "ORGANIK" ->
                "Contoh: sisa makanan, kulit buah, dan daun.\n\n" +
                        "Cara pengolahan: Pisahkan dari sampah lain. " +
                        "Sampah organik dapat diolah menjadi kompos."

            "PLASTIK" ->
                "Contoh: botol plastik, gelas plastik, dan kemasan.\n\n" +
                        "Cara pengolahan: Kosongkan isinya, bersihkan, " +
                        "lalu kumpulkan untuk didaur ulang."

            "KERTAS" ->
                "Contoh: kardus, koran, dan kertas bekas.\n\n" +
                        "Cara pengolahan: Pisahkan dari sampah basah " +
                        "dan kumpulkan untuk didaur ulang."

            "RESIDU" ->
                "Contoh: tisu bekas, popok sekali pakai, " +
                        "dan sampah yang sulit didaur ulang.\n\n" +
                        "Cara pengolahan: Bungkus dengan baik " +
                        "dan buang ke tempat sampah residu."

            else ->
                "Kategori belum dikenali. " +
                        "Silakan pilih kategori secara manual."
        }
    }

    private fun showWasteResult(
        category: String,
        description: String
    ) {
        tvWasteResult.text =
            "Kategori: $category\n\n$description"

        tvWasteResult.visibility = View.VISIBLE
    }

    override fun onDestroy() {
        super.onDestroy()

        executor.shutdown()

        if (::classifier.isInitialized) {
            classifier.close()
        }
    }
}
