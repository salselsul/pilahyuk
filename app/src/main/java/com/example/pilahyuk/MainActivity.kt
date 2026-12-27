package com.example.pilahyuk

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val preferences by lazy { ProfilePreferences.prefs(this) }

    private lateinit var searchInput: EditText
    private lateinit var searchResults: LinearLayout
    private lateinit var welcomeText: TextView
    private lateinit var profileIcon: ImageView
    private lateinit var tvUserRoleBadge: TextView
    private lateinit var greetingContainer: View
    private lateinit var tvNotificationBadge: TextView

    private lateinit var articleListHomeContainer: LinearLayout

    private data class WasteLookupItem(
        val itemName: String,
        val categoryCode: String
    )

    private val wasteLookupItems = listOf(
        // KTG-01: Organik
        WasteLookupItem("Kulit Buah", "KTG-01"),
        WasteLookupItem("Sisa Sayuran", "KTG-01"),
        WasteLookupItem("Daun Kering", "KTG-01"),
        WasteLookupItem("Sisa Makanan", "KTG-01"),
        WasteLookupItem("Nasi", "KTG-01"),
        WasteLookupItem("Tulang", "KTG-01"),
        WasteLookupItem("Ampas Kopi", "KTG-01"),
        WasteLookupItem("Kulit Pisang", "KTG-01"),
        WasteLookupItem("Rumput", "KTG-01"),
        WasteLookupItem("Ranting", "KTG-01"),

        // KTG-02: Anorganik
        WasteLookupItem("Botol Plastik", "KTG-02"),
        WasteLookupItem("Kaleng Minuman", "KTG-02"),
        WasteLookupItem("Kardus", "KTG-02"),
        WasteLookupItem("Kertas", "KTG-02"),
        WasteLookupItem("Botol Kaca", "KTG-02"),
        WasteLookupItem("Plastik", "KTG-02"),
        WasteLookupItem("Aluminium", "KTG-02"),
        WasteLookupItem("Koran", "KTG-02"),
        WasteLookupItem("Gelas Plastik", "KTG-02"),
        WasteLookupItem("Tutup Botol", "KTG-02"),

        // KTG-03: B3
        WasteLookupItem("Baterai Bekas", "KTG-03"),
        WasteLookupItem("Lampu Neon", "KTG-03"),
        WasteLookupItem("Obat Kedaluwarsa", "KTG-03"),
        WasteLookupItem("Kaleng Cat", "KTG-03"),
        WasteLookupItem("Aerosol", "KTG-03"),
        WasteLookupItem("Tinta", "KTG-03"),
        WasteLookupItem("Pestisida", "KTG-03"),
        WasteLookupItem("Elektronik Rusak", "KTG-03"),
        WasteLookupItem("Termometer", "KTG-03"),
        WasteLookupItem("Aki", "KTG-03"),

        // KTG-04: Residu
        WasteLookupItem("Tisu Bekas", "KTG-04"),
        WasteLookupItem("Spons Bekas", "KTG-04"),
        WasteLookupItem("Kemasan Multilapis", "KTG-04"),
        WasteLookupItem("Popok Sekali Pakai", "KTG-04"),
        WasteLookupItem("Pembalut", "KTG-04"),
        WasteLookupItem("Styrofoam", "KTG-04"),
        WasteLookupItem("Puntung Rokok", "KTG-04"),
        WasteLookupItem("Masker Sekali Pakai", "KTG-04"),
        WasteLookupItem("Bungkus Kopi Sachet", "KTG-04"),
        WasteLookupItem("Permen Karet", "KTG-04")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        makeProfileCircular()
        setupListeners()
        setupSearch()
        renderUserProfile()
        renderNotificationBadge()
        renderNearbyFacilities()
        renderArticlesPreview()

        BottomNavigationHelper.setup(this, MainTab.HOME)
    }

    private fun bindViews() {
        searchInput = findViewById(R.id.searchInput)
        searchResults = findViewById(R.id.searchResults)
        welcomeText = findViewById(R.id.welcomeText)
        profileIcon = findViewById(R.id.profileIcon)
        tvUserRoleBadge = findViewById(R.id.tvUserRoleBadge)
        greetingContainer = findViewById(R.id.greetingContainer)
        tvNotificationBadge = findViewById(R.id.tvNotificationBadge)
        articleListHomeContainer = findViewById(R.id.articleListHomeContainer)
    }

    private fun makeProfileCircular() {
        profileIcon.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setOval(0, 0, view.width, view.height)
            }
        }
        profileIcon.clipToOutline = true
        profileIcon.scaleType = ImageView.ScaleType.CENTER_CROP
    }

    private fun setupListeners() {
        // Tapping avatar/greeting navigates to Profil tab
        val openProfile = View.OnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        greetingContainer.setOnClickListener(openProfile)
        profileIcon.setOnClickListener(openProfile)

        // Notification bell icon opens Notification page and clears unread badge
        findViewById<View>(R.id.btnNotification).setOnClickListener {
            ProfilePreferences.setUnreadNotifCount(preferences, 0)
            renderNotificationBadge()
            startActivity(Intent(this, NotificationActivity::class.java))
        }

        // Hero AI Scan Banner
        val openScan = View.OnClickListener {
            startActivity(Intent(this, ScanActivity::class.java))
        }
        findViewById<View>(R.id.scanBanner).setOnClickListener(openScan)
        findViewById<View>(R.id.btnScan).setOnClickListener(openScan)

        // 4 Category Grid Cards
        findViewById<View>(R.id.btnOrganic).setOnClickListener {
            openCategoryByCode("KTG-01")
        }
        findViewById<View>(R.id.btnPlastic).setOnClickListener {
            openCategoryByCode("KTG-02")
        }
        findViewById<View>(R.id.btnPaper).setOnClickListener {
            openCategoryByCode("KTG-03")
        }
        findViewById<View>(R.id.btnResidual).setOnClickListener {
            openCategoryByCode("KTG-04")
        }

        // "Lihat semua" links
        findViewById<View>(R.id.btnSeeAllCategories).setOnClickListener {
            startActivity(Intent(this, EducationActivity::class.java))
        }
        findViewById<View>(R.id.btnSeeAllFacilities).setOnClickListener {
            startActivity(Intent(this, BankMapActivity::class.java))
        }
        findViewById<View>(R.id.btnSeeAllArticles).setOnClickListener {
            startActivity(Intent(this, EducationActivity::class.java))
        }
    }

    private fun setupSearch() {
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchWaste(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                val query = searchInput.text.toString().trim().lowercase(Locale.getDefault())
                if (query.isNotEmpty()) {
                    val match = wasteLookupItems.firstOrNull {
                        it.itemName.lowercase(Locale.getDefault()).contains(query)
                    }
                    if (match != null) {
                        openCategoryByCode(match.categoryCode)
                        searchResults.visibility = View.GONE
                    }
                }
                true
            } else {
                false
            }
        }
    }

    private fun searchWaste(input: String) {
        searchResults.removeAllViews()
        val query = input.trim().lowercase(Locale.getDefault())

        if (query.isEmpty()) {
            searchResults.visibility = View.GONE
            return
        }

        val matches = wasteLookupItems.filter {
            it.itemName.lowercase(Locale.getDefault()).contains(query)
        }

        searchResults.visibility = View.VISIBLE

        if (matches.isEmpty()) {
            val emptyCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                val p = (12 * resources.displayMetrics.density).toInt()
                setPadding(p, p, p, p)
                gravity = Gravity.CENTER
            }

            val msgTv = TextView(this).apply {
                text = "Belum ditemukan. Coba gunakan fitur Scan Sampah!"
                textSize = 13f
                setTextColor(Color.parseColor("#47584E"))
                gravity = Gravity.CENTER
            }

            val scanBtn = Button(this).apply {
                text = "📷 Scan Sampah"
                textSize = 12f
                isAllCaps = false
                setTextColor(Color.WHITE)
                backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1F6F54"))
                setOnClickListener {
                    startActivity(Intent(this@MainActivity, ScanActivity::class.java))
                }
            }

            emptyCard.addView(msgTv)
            emptyCard.addView(
                scanBtn,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (8 * resources.displayMetrics.density).toInt()
                }
            )

            searchResults.addView(emptyCard)
            return
        }

        val density = resources.displayMetrics.density

        matches.forEach { item ->
            val category = EducationData.categories.firstOrNull { it.code == item.categoryCode }
                ?: EducationData.categories[0]

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding((12 * density).toInt(), (10 * density).toInt(), (12 * density).toInt(), (10 * density).toInt())
                setBackgroundResource(R.drawable.bg_profile_ripple_row)
                isClickable = true
                isFocusable = true

                setOnClickListener {
                    searchResults.visibility = View.GONE
                    showCategoryBottomSheet(category)
                }
            }

            val nameTv = TextView(this).apply {
                text = item.itemName
                textSize = 13.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#14211A"))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            val pillTv = TextView(this).apply {
                text = category.name
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor(category.primaryHex))
                setPadding((10 * density).toInt(), (4 * density).toInt(), (10 * density).toInt(), (4 * density).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 999 * density
                    setColor(Color.parseColor(category.bgHex))
                }
            }

            row.addView(nameTv)
            row.addView(pillTv)
            searchResults.addView(row)
        }
    }

    private fun renderUserProfile() {
        val user = SupabaseClient.client.auth.currentSessionOrNull()?.user
        val localName = ProfilePreferences.getFullName(preferences)
        val role = ProfilePreferences.getRole(preferences)
        val avatarKey = ProfilePreferences.getAvatarName(preferences)

        val displayName = when {
            localName.isNotBlank() -> localName
            user != null -> user.email?.substringBefore("@")?.takeIf { it.isNotBlank() } ?: "Salsabila"
            else -> "Salsabila"
        }

        welcomeText.text = "Halo, $displayName!"
        tvUserRoleBadge.text = role
        profileIcon.setImageResource(ProfilePreferences.resolveAvatarRes(avatarKey))

        syncFromSupabaseIfNeeded()
    }

    private fun syncFromSupabaseIfNeeded() {
        val hasLocalName = ProfilePreferences.getFullName(preferences).isNotBlank()
        if (hasLocalName) return

        lifecycleScope.launch {
            try {
                val user = SupabaseClient.client.auth.currentSessionOrNull()?.user ?: return@launch
                val rows = SupabaseClient.client
                    .from("profiles")
                    .select {
                        filter {
                            eq("id", user.id)
                        }
                    }
                    .decodeList<JsonObject>()

                val profile = rows.firstOrNull()
                val remoteName = profile?.get("nama")?.jsonPrimitive?.contentOrNull
                    ?.takeIf { it.isNotBlank() }
                    ?: profile?.get("full_name")?.jsonPrimitive?.contentOrNull
                        ?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "Salsabila"

                if (remoteName.isNotBlank()) {
                    welcomeText.text = "Halo, $remoteName!"
                }
            } catch (e: Exception) {
                Log.e("PILAHYUK_HOME", "Gagal sync nama Supabase", e)
            }
        }
    }

    private fun renderNotificationBadge() {
        val count = ProfilePreferences.getUnreadNotifCount(preferences)
        if (count > 0) {
            tvNotificationBadge.visibility = View.VISIBLE
            tvNotificationBadge.text = count.toString()
        } else {
            tvNotificationBadge.visibility = View.GONE
        }
    }

    private fun openCategoryByCode(categoryCode: String) {
        val category = EducationData.categories.firstOrNull { it.code == categoryCode }
            ?: EducationData.categories[0]
        showCategoryBottomSheet(category)
    }

    private fun showCategoryBottomSheet(category: EduCategory) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_edu_category, null)
        dialog.setContentView(view)
        dialog.setCanceledOnTouchOutside(true)
        prepareSheetContainer(dialog)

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
            cornerRadius = 999 * density
            setColor(Color.parseColor(category.bgHex))
        }

        val iconBadge = view.findViewById<FrameLayout>(R.id.sheetCategoryIconBadge)
        iconBadge.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 15 * density
            setColor(Color.parseColor(category.primaryHex))
        }
        view.findViewById<ImageView>(R.id.ivSheetCategoryIcon).setImageResource(category.iconRes)

        view.findViewById<TextView>(R.id.tvSheetCategoryTitle).text = "Sampah ${category.name}"
        view.findViewById<TextView>(R.id.tvSheetCategoryDefinition).text = category.definition

        // 2x2 Contoh Barang Grid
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

        // Numbered Langkah Pengelolaan
        val stepsContainer = view.findViewById<LinearLayout>(R.id.sheetStepsContainer)
        populateNumberedSteps(
            container = stepsContainer,
            steps = category.steps,
            badgeBgHex = category.bgHex,
            badgeTextHex = category.primaryHex
        )

        dialog.show()
    }

    private fun renderNearbyFacilities() {
        val userLocation = getUserLocationOrNull()
        var facilities = BankSampahRepository.defaultFacilities

        if (userLocation != null) {
            facilities = facilities.sortedBy {
                BankSampahRepository.calculateDistanceKm(
                    userLocation.latitude, userLocation.longitude,
                    it.latitude, it.longitude
                )
            }
        }

        val f1 = facilities.getOrNull(0) ?: BankSampahRepository.defaultFacilities[0]
        val f2 = facilities.getOrNull(1) ?: BankSampahRepository.defaultFacilities[1]

        val dist1 = if (userLocation != null) {
            BankSampahRepository.calculateDistanceKm(
                userLocation.latitude, userLocation.longitude,
                f1.latitude, f1.longitude
            )
        } else null

        val dist2 = if (userLocation != null) {
            BankSampahRepository.calculateDistanceKm(
                userLocation.latitude, userLocation.longitude,
                f2.latitude, f2.longitude
            )
        } else null

        val tvF1Name = findViewById<TextView>(R.id.tvFacility1Name)
        val tvF1Sub = findViewById<TextView>(R.id.tvFacility1Subtitle)
        val tvF1Dist = findViewById<TextView>(R.id.tvFacility1Distance)
        val cardF1 = findViewById<View>(R.id.cardFacility1)

        tvF1Name.text = f1.name
        tvF1Sub.text = "${f1.address.substringBefore(",")} • ${f1.operatingHours}"
        tvF1Dist.text = if (dist1 != null) String.format(Locale.getDefault(), "⌖ %.1f km", dist1) else "🟢 Bank Sampah"

        cardF1.setOnClickListener {
            showLocationBottomSheet(f1, dist1)
        }

        val tvF2Name = findViewById<TextView>(R.id.tvFacility2Name)
        val tvF2Sub = findViewById<TextView>(R.id.tvFacility2Subtitle)
        val tvF2Dist = findViewById<TextView>(R.id.tvFacility2Distance)
        val cardF2 = findViewById<View>(R.id.cardFacility2)

        tvF2Name.text = f2.name
        tvF2Sub.text = "${f2.address.substringBefore(",")} • ${f2.operatingHours}"
        tvF2Dist.text = if (dist2 != null) String.format(Locale.getDefault(), "⌖ %.1f km", dist2) else "🟢 Bank Sampah"

        cardF2.setOnClickListener {
            showLocationBottomSheet(f2, dist2)
        }
    }

    private fun getUserLocationOrNull(): Location? {
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return null
        }

        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        var bestLocation: Location? = null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)

        for (provider in providers) {
            try {
                if (lm.isProviderEnabled(provider)) {
                    val loc = lm.getLastKnownLocation(provider)
                    if (loc != null && (bestLocation == null || loc.accuracy < bestLocation.accuracy)) {
                        bestLocation = loc
                    }
                }
            } catch (_: Exception) {}
        }
        return bestLocation
    }

    private fun showLocationBottomSheet(facility: BankFacility, distanceKm: Float?) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_location_detail, null)
        dialog.setContentView(view)
        dialog.setCanceledOnTouchOutside(true)
        prepareSheetContainer(dialog)

        view.findViewById<ImageButton>(R.id.btnCloseLocationSheet).setOnClickListener {
            dialog.dismiss()
        }

        view.findViewById<TextView>(R.id.tvSheetLocationCategory).text = "🟢 ${facility.category}"
        view.findViewById<TextView>(R.id.tvSheetLocationName).text = facility.name
        view.findViewById<TextView>(R.id.tvSheetLocationDistance).text = BankSampahRepository.formatDistance(distanceKm)
        view.findViewById<TextView>(R.id.tvSheetLocationAddress).text = facility.address
        view.findViewById<TextView>(R.id.tvSheetLocationHours).text = "${facility.operatingHours} • Telp: ${facility.contact}"

        view.findViewById<Button>(R.id.btnCopyAddress).setOnClickListener {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Alamat Bank Sampah", facility.address)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "Alamat tersalin ke papan klip", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<Button>(R.id.btnOpenMaps).setOnClickListener {
            val destination = "${facility.latitude},${facility.longitude}"
            val uri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(destination)}&travelmode=driving")
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (_: Exception) {
                Toast.makeText(this, "Tidak dapat membuka Google Maps.", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
    }

    private fun renderArticlesPreview() {
        articleListHomeContainer.removeAllViews()
        val density = resources.displayMetrics.density
        val inflater = LayoutInflater.from(this)

        EducationData.articles.forEach { article ->
            val card = inflater.inflate(R.layout.item_edu_article, articleListHomeContainer, false)

            val thumb = card.findViewById<ImageView>(R.id.ivArticleThumb)
            thumb.setImageResource(article.imageRes)
            clipRounded(thumb, 14f)

            val badge = card.findViewById<TextView>(R.id.tvArticleMetaBadge)
            badge.text = article.metaText
            badge.setTextColor(Color.parseColor(article.accentHex))
            badge.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 999 * density
                setColor(Color.parseColor(article.badgeBgHex))
            }

            card.findViewById<TextView>(R.id.tvArticleTitle).text = article.title

            card.setOnClickListener {
                showArticleBottomSheet(article)
            }

            articleListHomeContainer.addView(card)
        }
    }

    private fun showArticleBottomSheet(article: EduArticle) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_edu_article, null)
        dialog.setContentView(view)
        dialog.setCanceledOnTouchOutside(true)
        prepareSheetContainer(dialog)

        val density = resources.displayMetrics.density

        view.findViewById<ImageButton>(R.id.btnCloseArticleSheet).setOnClickListener {
            dialog.dismiss()
        }

        val badge = view.findViewById<TextView>(R.id.tvSheetArticleBadge)
        badge.text = article.metaText
        badge.setTextColor(Color.parseColor(article.accentHex))
        badge.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999 * density
            setColor(Color.parseColor(article.badgeBgHex))
        }

        val hero = view.findViewById<ImageView>(R.id.ivSheetArticleHero)
        hero.setImageResource(article.imageRes)
        clipRounded(hero, 18f)

        view.findViewById<TextView>(R.id.tvSheetArticleTitle).text = article.title
        view.findViewById<TextView>(R.id.tvSheetArticleIntro).text = article.intro

        val stepsContainer = view.findViewById<LinearLayout>(R.id.sheetArticleStepsContainer)
        populateNumberedSteps(
            container = stepsContainer,
            steps = article.points,
            badgeBgHex = article.badgeBgHex,
            badgeTextHex = article.accentHex
        )

        dialog.show()
    }

    private fun populateNumberedSteps(
        container: LinearLayout,
        steps: List<String>,
        badgeBgHex: String,
        badgeTextHex: String
    ) {
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)

        steps.forEachIndexed { index, text ->
            val row = inflater.inflate(R.layout.item_edu_step, container, false)
            val tvNum = row.findViewById<TextView>(R.id.tvStepNumber)
            tvNum.text = (index + 1).toString()
            tvNum.setTextColor(Color.parseColor(badgeTextHex))
            tvNum.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor(badgeBgHex))
            }
            row.findViewById<TextView>(R.id.tvStepText).text = text
            container.addView(row)
        }
    }

    private fun prepareSheetContainer(dialog: BottomSheetDialog) {
        val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        sheet?.setBackgroundColor(Color.TRANSPARENT)
        if (sheet != null) {
            val behavior = BottomSheetBehavior.from(sheet)
            behavior.skipCollapsed = true
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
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

    override fun onResume() {
        super.onResume()
        renderUserProfile()
        renderNotificationBadge()
        renderNearbyFacilities()
    }
}
