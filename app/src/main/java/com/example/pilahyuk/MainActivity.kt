package com.example.pilahyuk

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var isIndonesian = true

    private lateinit var searchInput: EditText
    private lateinit var searchResults: LinearLayout

    private data class WasteItem(
        val nameEn: String,
        val nameId: String,
        val categoryEn: String,
        val categoryId: String,
        val keywords: List<String>,
        val detailsEn: String,
        val detailsId: String
    )

    private val wasteItems = listOf(
        WasteItem(
            "Banana Peel", "Kulit Pisang",
            "Organic Waste", "Sampah Organik",
            listOf("banana", "banana peel", "kulit pisang", "pisang"),
            "Can be composted. Cut into small pieces and mix with organic materials.",
            "Dapat dijadikan kompos. Potong kecil dan campurkan dengan bahan organik lainnya."
        ),
        WasteItem(
            "Plastic Bottle", "Botol Plastik",
            "Plastic Waste", "Sampah Plastik",
            listOf("plastic", "bottle", "botol", "plastik"),
            "Empty and clean the bottle before taking it to a recycling center.",
            "Kosongkan dan bersihkan botol sebelum disetorkan ke tempat daur ulang."
        ),
        WasteItem(
            "Cardboard", "Kardus",
            "Paper Waste", "Sampah Kertas",
            listOf("cardboard", "paper", "kardus", "kertas", "koran"),
            "Keep paper dry and remove food residue before recycling.",
            "Jaga kertas tetap kering dan bersihkan sisa makanan sebelum didaur ulang."
        ),
        WasteItem(
            "Used Tissue", "Tisu Bekas",
            "Residual Waste", "Sampah Residu",
            listOf("tissue", "tisu", "diaper", "popok"),
            "Generally not accepted in paper recycling. Dispose according to local rules.",
            "Umumnya tidak diterima dalam daur ulang kertas. Buang sesuai aturan setempat."
        ),
        WasteItem(
            "Aluminum Can", "Kaleng Aluminium",
            "Metal Recyclables", "Sampah Logam",
            listOf("aluminum", "can", "kaleng", "logam"),
            "Empty and rinse the can before recycling.",
            "Kosongkan dan bilas kaleng sebelum didaur ulang."
        ),
        WasteItem(
            "Glass Bottle", "Botol Kaca",
            "Glass Recyclables", "Sampah Kaca",
            listOf("glass", "bottle", "kaca", "botol kaca"),
            "Separate glass from other waste and handle broken glass carefully.",
            "Pisahkan kaca dari sampah lainnya dan tangani pecahan kaca dengan hati-hati."
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        searchInput = findViewById(R.id.searchInput)
        searchResults = findViewById(R.id.searchResults)

        // Pencarian sampah
        searchInput.addTextChangedListener(
            object : android.text.TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    searchWaste(s?.toString().orEmpty())
                }

                override fun afterTextChanged(
                    s: android.text.Editable?
                ) {}
            }
        )

        // Kategori sampah
        findViewById<View>(R.id.btnOrganic).setOnClickListener {
            openCategory("organic")
        }

        findViewById<View>(R.id.btnPlastic).setOnClickListener {
            openCategory("plastic")
        }

        findViewById<View>(R.id.btnPaper).setOnClickListener {
            openCategory("paper")
        }

        findViewById<View>(R.id.btnResidual).setOnClickListener {
            openCategory("residual")
        }

        // Bank Sampah
        findViewById<Button>(R.id.btnFindBank).setOnClickListener {
            startActivity(
                Intent(this, BankMapActivity::class.java)
            )
        }

        // Scan
        findViewById<Button>(R.id.btnScan).setOnClickListener {
            startActivity(
                Intent(this, ScanActivity::class.java)
            )
        }

        // Profil
        findViewById<TextView>(R.id.profileIcon).setOnClickListener {
            startActivity(
                Intent(this, ProfileActivity::class.java)
            )
        }
    }

    // Membuka halaman edukasi kategori
    private fun openCategory(category: String) {
        val intent = Intent(this, CategoryDetailActivity::class.java)
        intent.putExtra("CATEGORY", category)

        startActivity(intent)

        overridePendingTransition(
            android.R.anim.fade_in,
            android.R.anim.fade_out
        )
    }

    override fun onResume() {
        super.onResume()

        val preferences = getSharedPreferences(
            "PilahYukSettings",
            MODE_PRIVATE
        )

        isIndonesian =
            preferences.getString("language", "id") == "id"

        updateLanguage()
    }

    // Pencarian sampah
    private fun searchWaste(input: String) {

        searchResults.removeAllViews()

        val query = input.trim().lowercase(Locale.ROOT)

        if (query.isEmpty()) {
            searchResults.visibility = View.GONE
            return
        }

        val results = wasteItems.filter { item ->

            val terms = item.keywords + listOf(
                item.nameEn,
                item.nameId,
                item.categoryEn,
                item.categoryId
            )

            terms.any {
                it.lowercase(Locale.ROOT).contains(query)
            }
        }

        searchResults.visibility = View.VISIBLE

        if (results.isEmpty()) {

            val message = TextView(this).apply {
                text = if (isIndonesian)
                    "Sampah tidak ditemukan."
                else
                    "No waste items found."

                textSize = 14f
                setTextColor(android.graphics.Color.DKGRAY)
                setPadding(12, 16, 12, 16)
            }

            searchResults.addView(message)
            return
        }

        results.forEach { item ->

            val resultButton = Button(this).apply {

                text = if (isIndonesian)
                    "${item.nameId} — ${item.categoryId}"
                else
                    "${item.nameEn} — ${item.categoryEn}"

                isAllCaps = false

                setOnClickListener {

                    when (item.categoryId) {
                        "Sampah Organik" -> openCategory("organic")
                        "Sampah Plastik" -> openCategory("plastic")
                        "Sampah Kertas" -> openCategory("paper")
                        "Sampah Residu" -> openCategory("residual")

                        else -> showCategory(
                            if (isIndonesian) item.nameId else item.nameEn,
                            if (isIndonesian) item.detailsId else item.detailsEn
                        )
                    }
                }
            }

            searchResults.addView(resultButton)
        }
    }

    // Informasi singkat hasil pencarian tambahan
    private fun showCategory(
        title: String,
        description: String
    ) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(description)
            .setPositiveButton(
                if (isIndonesian) "Tutup" else "Close",
                null
            )
            .show()
    }

    // Mengatur bahasa beranda
    private fun updateLanguage() {

        findViewById<TextView>(R.id.titleText).text =
            "PilahYuk 🌱"

        findViewById<TextView>(R.id.subtitleText).text =
            if (isIndonesian)
                "Mari ciptakan lingkungan yang lebih bersih!"
            else
                "Let's make our environment cleaner!"

        findViewById<TextView>(R.id.scanTitle).text =
            if (isIndonesian) "Kenali Jenis Sampahmu"
            else "Identify Your Waste"

        findViewById<TextView>(R.id.scanDescription).text =
            if (isIndonesian)
                "Pindai dan temukan kategori yang tepat."
            else
                "Scan and discover the right category."

        findViewById<Button>(R.id.btnScan).text =
            if (isIndonesian) "Mulai Scan"
            else "Start Scan"

        findViewById<TextView>(R.id.searchTitle).text =
            if (isIndonesian) "Cari Kategori Sampah"
            else "Find Your Waste Category"

        searchInput.hint =
            if (isIndonesian) "🔍  Cari jenis sampah..."
            else "🔍  Search waste items..."

        findViewById<TextView>(R.id.categoriesTitle).text =
            if (isIndonesian) "Kategori Sampah"
            else "Waste Categories"

        findViewById<TextView>(R.id.categoryDescription).text =
            if (isIndonesian)
                "Pilih kategori untuk mengetahui lebih lanjut."
            else
                "Choose a category to learn more."

        findViewById<TextView>(R.id.categoryOrganicName).text =
            if (isIndonesian) "Organik" else "Organic"

        findViewById<TextView>(R.id.categoryPlasticName).text =
            if (isIndonesian) "Plastik" else "Plastic"

        findViewById<TextView>(R.id.categoryPaperName).text =
            if (isIndonesian) "Kertas" else "Paper"

        findViewById<TextView>(R.id.categoryResidualName).text =
            if (isIndonesian) "Residu" else "Residual"

        findViewById<TextView>(R.id.bankTitle).text =
            if (isIndonesian)
                "Cari Bank Sampah Terdekat"
            else
                "Find a Waste Bank Near You"

        findViewById<TextView>(R.id.bankDescription).text =
            if (isIndonesian)
                "Temukan tempat daur ulang dan pengumpulan sampah di sekitarmu."
            else
                "Find nearby recycling and waste collection points."

        findViewById<Button>(R.id.btnFindBank).text =
            if (isIndonesian)
                "📍 Cari Bank Sampah Terdekat"
            else
                "📍 Find Nearby Waste Banks"

        findViewById<TextView>(R.id.tipTitle).text =
            if (isIndonesian)
                "🌱 Tips Ramah Lingkungan"
            else
                "🌱 Today's Eco Tip"

        findViewById<TextView>(R.id.tipText).text =
            if (isIndonesian)
                "Bersihkan dan keringkan barang yang dapat didaur ulang sebelum memasukkannya ke tempat daur ulang."
            else
                "Clean and dry recyclable items before placing them in the recycling bin."

        // Memperbarui hasil pencarian
        searchWaste(searchInput.text.toString())
    }
}
