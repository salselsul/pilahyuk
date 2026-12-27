package com.example.pilahyuk

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.util.Locale

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull

class MainActivity : AppCompatActivity() {

    private var isIndonesian = true

    private lateinit var searchInput: EditText
    private lateinit var searchResults: LinearLayout
    private lateinit var welcomeText: TextView
    private lateinit var profileIcon: ImageView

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
        welcomeText = findViewById(R.id.welcomeText)
        profileIcon = findViewById(R.id.profileIcon)

        // Membuat foto profil berbentuk lingkaran
        makeProfileCircular()

        loadProfileImage()
        loadProfileName()

        profileIcon.setOnClickListener {
            startActivity(
                Intent(this, ProfileActivity::class.java)
            )
        }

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

        // Notifikasi
        findViewById<View>(R.id.btnNotification).setOnClickListener {
            startActivity(
                Intent(this, NotificationActivity::class.java)
            )
        }

        // Bottom Navigation & Safe Area
        BottomNavigationHelper.setup(this, MainTab.HOME)
        BottomNavigationHelper.applyStatusBarTopPadding(findViewById(R.id.topHeaderBar))
    }

    // ==================================
    // MEMBUAT FOTO PROFIL BULAT
    // ==================================

    private fun makeProfileCircular() {

        profileIcon.background =
            android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(android.graphics.Color.parseColor("#E5F3E8"))
            }

        profileIcon.outlineProvider =
            object : android.view.ViewOutlineProvider() {

                override fun getOutline(
                    view: View,
                    outline: android.graphics.Outline
                ) {
                    outline.setOval(
                        0,
                        0,
                        view.width,
                        view.height
                    )
                }
            }

        profileIcon.clipToOutline = true
        profileIcon.scaleType = ImageView.ScaleType.CENTER_CROP

        profileIcon.post {
            profileIcon.invalidateOutline()
        }
    }

    // ==================================
    // MEMUAT FOTO PROFIL
    // ==================================

    private fun loadProfileImage() {

        val preferences = getSharedPreferences(
            "PilahYukSettings",
            MODE_PRIVATE
        )

        val imageUri = preferences.getString("profile_image_uri", null)
        val avatar = preferences.getString("profile_avatar", null)

        try {
            when {
                !imageUri.isNullOrEmpty() -> {

                    val uri = Uri.parse(imageUri)

                    try {
                        val inputStream = contentResolver.openInputStream(uri)

                        val bitmap = inputStream?.use {
                            android.graphics.BitmapFactory.decodeStream(it)
                        }

                        if (bitmap != null) {
                            profileIcon.setImageBitmap(bitmap)
                        } else {
                            profileIcon.setImageResource(R.drawable.profil)
                        }

                    } catch (e: Exception) {
                        Log.e("PILAHYUK_PROFILE", "Gagal membuka foto", e)
                        profileIcon.setImageResource(R.drawable.profil)
                    }
                }

                !avatar.isNullOrEmpty() -> {

                    val avatarResource = when (avatar) {
                        "avatar_bumi" -> R.drawable.avatar_bumi
                        "avatar_organik" -> R.drawable.avatar_organik
                        "avatar_plastik" -> R.drawable.avatar_plastik
                        "avatar_kertas" -> R.drawable.avatar_kertas
                        "avatar_kaca" -> R.drawable.avatar_kaca
                        "avatar_recycle" -> R.drawable.avatar_recycle
                        else -> R.drawable.profil
                    }

                    profileIcon.setImageResource(avatarResource)
                }

                else -> {
                    profileIcon.setImageResource(R.drawable.profil)
                }
            }

        } catch (e: Exception) {
            Log.e("PILAHYUK_PROFILE", "Gagal memuat foto profil", e)
            profileIcon.setImageResource(R.drawable.profil)
        }
    }

    // ==================================
    // MENGAMBIL PROFIL SUPABASE
    // ==================================

    private fun loadProfileName() {

        lifecycleScope.launch {

            try {

                val user = SupabaseClient.client.auth.currentSessionOrNull()?.user

                if (user == null) {

                    welcomeText.text = if (isIndonesian) {
                        "Halo! 👋"
                    } else {
                        "Hello! 👋"
                    }

                    return@launch
                }

                val profiles = SupabaseClient.client
                    .from("profiles")
                    .select {
                        filter {
                            eq("id", user.id)
                        }
                    }
                    .decodeList<JsonObject>()

                val profile = profiles.firstOrNull()

                val nama = profile?.get("nama")
                    ?.jsonPrimitive
                    ?.contentOrNull
                    ?: profile?.get("full_name")
                        ?.jsonPrimitive
                        ?.contentOrNull
                    ?: "Pengguna"

                welcomeText.text = if (isIndonesian) {
                    "Halo, $nama! 👋"
                } else {
                    "Hello, $nama! 👋"
                }

            } catch (e: Exception) {

                Log.e(
                    "PILAHYUK_PROFILE",
                    "Gagal mengambil profil pengguna",
                    e
                )

                welcomeText.text = if (isIndonesian) {
                    "Halo, selamat datang! 👋"
                } else {
                    "Hello, welcome! 👋"
                }
            }
        }
    }

    // ==================================
    // MEMBUKA KATEGORI
    // ==================================

    private fun openCategory(category: String) {

        val intent = Intent(
            this,
            CategoryDetailActivity::class.java
        )

        intent.putExtra("CATEGORY", category)

        startActivity(intent)

        overridePendingTransition(
            android.R.anim.fade_in,
            android.R.anim.fade_out
        )
    }

    // ==================================
    // PENGATURAN BAHASA
    // ==================================

    override fun onResume() {
        super.onResume()

        val preferences = getSharedPreferences(
            "PilahYukSettings",
            MODE_PRIVATE
        )

        isIndonesian =
            preferences.getString("language", "id") == "id"

        updateLanguage()

        if (::welcomeText.isInitialized) {
            loadProfileName()
        }

        if (::profileIcon.isInitialized) {
            loadProfileImage()
        }
    }

    // ==================================
    // PENCARIAN SAMPAH
    // ==================================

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

                text = if (isIndonesian) {
                    "Sampah tidak ditemukan."
                } else {
                    "No waste items found."
                }

                textSize = 14f
                setTextColor(android.graphics.Color.DKGRAY)
                setPadding(12, 16, 12, 16)
            }

            searchResults.addView(message)
            return
        }

        results.forEach { item ->

            val resultButton = Button(this).apply {

                text = if (isIndonesian) {
                    "${item.nameId} — ${item.categoryId}"
                } else {
                    "${item.nameEn} — ${item.categoryEn}"
                }

                isAllCaps = false

                setOnClickListener {

                    when (item.categoryId) {

                        "Sampah Organik" ->
                            openCategory("organic")

                        "Sampah Plastik" ->
                            openCategory("plastic")

                        "Sampah Kertas" ->
                            openCategory("paper")

                        "Sampah Residu" ->
                            openCategory("residual")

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

    // ==================================
    // INFORMASI HASIL PENCARIAN
    // ==================================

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

    // ==================================
    // MENGATUR BAHASA BERANDA
    // ==================================

    private fun updateLanguage() {

        findViewById<TextView>(R.id.titleText).text =
            "PilahYuk 🌱"

        findViewById<TextView>(R.id.subtitleText).text =
            if (isIndonesian) {
                "Mari ciptakan lingkungan yang lebih bersih!"
            } else {
                "Let's make our environment cleaner!"
            }

        if (::welcomeText.isInitialized) {

            val currentName = welcomeText.text.toString()
                .removePrefix("Halo, ")
                .removePrefix("Hello, ")
                .removeSuffix("! 👋")

            if (
                currentName.isNotBlank() &&
                currentName != "Halo" &&
                currentName != "Hello"
            ) {
                welcomeText.text = if (isIndonesian) {
                    "Halo, $currentName! 👋"
                } else {
                    "Hello, $currentName! 👋"
                }
            }
        }

        findViewById<TextView>(R.id.scanTitle).text =
            "Kenali sampah dalam sekali foto!"

        findViewById<TextView>(R.id.scanDescription).text =
            if (isIndonesian) {
                "Pindai dan temukan kategori yang tepat."
            } else {
                "Scan and discover the right category."
            }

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
            if (isIndonesian) {
                "Pilih kategori untuk mengetahui lebih lanjut."
            } else {
                "Choose a category to learn more."
            }

        findViewById<TextView>(R.id.categoryOrganicName).text =
            if (isIndonesian) "Organik" else "Organic"

        findViewById<TextView>(R.id.categoryPlasticName).text =
            if (isIndonesian) "Anorganik" else "Inorganic"

        findViewById<TextView>(R.id.categoryPaperName).text =
            if (isIndonesian) "B3" else "B3"

        findViewById<TextView>(R.id.categoryResidualName).text =
            if (isIndonesian) "Residu" else "Residual"

        findViewById<TextView>(R.id.bankTitle).text =
            if (isIndonesian) {
                "Cari Bank Sampah Terdekat"
            } else {
                "Find a Waste Bank Near You"
            }

        findViewById<TextView>(R.id.bankDescription).text =
            if (isIndonesian) {
                "Temukan tempat daur ulang dan pengumpulan sampah di sekitarmu."
            } else {
                "Find nearby recycling and waste collection points."
            }

        findViewById<Button>(R.id.btnFindBank).text =
            if (isIndonesian) {
                "📍 Cari Bank Sampah Terdekat"
            } else {
                "📍 Find Nearby Waste Banks"
            }

        findViewById<TextView>(R.id.tipTitle).text =
            if (isIndonesian) {
                "🌱 Tips Ramah Lingkungan"
            } else {
                "🌱 Today's Eco Tip"
            }

        findViewById<TextView>(R.id.tipText).text =
            if (isIndonesian) {
                "Bersihkan dan keringkan barang yang dapat didaur ulang sebelum memasukkannya ke tempat daur ulang."
            } else {
                "Clean and dry recyclable items before placing them in the recycling bin."
            }

        searchWaste(searchInput.text.toString())
    }
}
