package com.example.pilahyuk

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.Executors

class BankMapActivity : AppCompatActivity() {

    private lateinit var locationManager: LocationManager
    private lateinit var tvGpsStatus: TextView
    private lateinit var searchInput: EditText
    private lateinit var listLayout: LinearLayout
    private lateinit var rowFilterStatus: LinearLayout
    private lateinit var rowFilterType: LinearLayout

    private val executor = Executors.newSingleThreadExecutor()

    private var currentLocation: Location? = null
    private var locationListener: LocationListener? = null

    private var allFacilities = mutableListOf<BankFacility>()
    private var selectedFacilityId: String? = null

    private var activeStatusFilter: String = "ALL" // "ALL", "OPEN", "NEAR"
    private var activeTypeFilter: String = "ALL"   // "ALL", "Bank Sampah", "TPS", "Rumah Maggot", "Daur Ulang"

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {
            if (hasLocationPermission()) {
                getUserLocation()
            } else {
                tvGpsStatus.text = "📍 GPS Off"
                tvGpsStatus.setTextColor(Color.parseColor("#94A3B8"))
                loadFallbackFacilities()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bank_map)

        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        bindViews()
        setupFilterChips()
        setupSearch()
        loadFallbackFacilities()

        if (hasLocationPermission()) {
            getUserLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }

        BottomNavigationHelper.setup(this, MainTab.MAP)
    }

    private fun bindViews() {
        tvGpsStatus = findViewById(R.id.tvGpsStatus)
        searchInput = findViewById(R.id.searchInput)
        listLayout = findViewById(R.id.listLayout)
        rowFilterStatus = findViewById(R.id.rowFilterStatus)
        rowFilterType = findViewById(R.id.rowFilterType)
    }

    private fun setupFilterChips() {
        renderFilterRow1()
        renderFilterRow2()
    }

    private fun renderFilterRow1() {
        rowFilterStatus.removeAllViews()
        val density = resources.displayMetrics.density
        val statusFilters = listOf(
            "Semua" to "ALL",
            "Buka" to "OPEN",
            "Terdekat" to "NEAR"
        )

        statusFilters.forEach { (label, code) ->
            val isSelected = code == activeStatusFilter
            val chip = TextView(this).apply {
                text = label
                textSize = 12f
                setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(
                    if (isSelected) Color.WHITE
                    else Color.parseColor("#475569")
                )
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 999 * density
                    if (isSelected) {
                        setColor(Color.parseColor("#1F6F54"))
                    } else {
                        setColor(Color.parseColor("#F1F5F9"))
                        setStroke((1 * density).toInt(), Color.parseColor("#E2E8F0"))
                    }
                }
                setPadding((14 * density).toInt(), (6 * density).toInt(), (14 * density).toInt(), (6 * density).toInt())
                isClickable = true
                isFocusable = true

                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (8 * density).toInt()
                }

                setOnClickListener {
                    if (activeStatusFilter != code) {
                        activeStatusFilter = code
                        renderFilterRow1()
                        applyFiltersAndRender()
                    }
                }
            }
            rowFilterStatus.addView(chip)
        }
    }

    private fun renderFilterRow2() {
        rowFilterType.removeAllViews()
        val density = resources.displayMetrics.density
        val typeFilters = listOf(
            "Semua Jenis" to "ALL",
            "● Bank Sampah" to "Bank Sampah",
            "● TPS" to "TPS",
            "● Rumah Maggot" to "Rumah Maggot",
            "● Daur Ulang" to "Daur Ulang"
        )

        typeFilters.forEach { (label, type) ->
            val isSelected = type == activeTypeFilter
            val chip = TextView(this).apply {
                text = label
                textSize = 12f
                setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(
                    if (isSelected) Color.WHITE
                    else Color.parseColor("#334155")
                )
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 999 * density
                    if (isSelected) {
                        setColor(Color.parseColor("#1F6F54"))
                    } else {
                        setColor(Color.parseColor("#F8FAFC"))
                        setStroke((1 * density).toInt(), Color.parseColor("#CBD5E1"))
                    }
                }
                setPadding((12 * density).toInt(), (6 * density).toInt(), (12 * density).toInt(), (6 * density).toInt())
                isClickable = true
                isFocusable = true

                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (8 * density).toInt()
                }

                setOnClickListener {
                    if (activeTypeFilter != type) {
                        activeTypeFilter = type
                        renderFilterRow2()
                        applyFiltersAndRender()
                    }
                }
            }
            rowFilterType.addView(chip)
        }
    }

    private fun setupSearch() {
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFiltersAndRender()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                applyFiltersAndRender()
                true
            } else {
                false
            }
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun loadFallbackFacilities() {
        val loc = currentLocation
        if (loc != null) {
            allFacilities = BankSampahRepository.defaultFacilities.sortedBy { fac ->
                BankSampahRepository.calculateDistanceKm(loc.latitude, loc.longitude, fac.latitude, fac.longitude)
            }.toMutableList()
        } else {
            allFacilities = BankSampahRepository.defaultFacilities.toMutableList()
        }
        applyFiltersAndRender()
    }

    @Suppress("MissingPermission")
    private fun getUserLocation() {
        if (!hasLocationPermission()) return

        try {
            tvGpsStatus.text = "📍 GPS..."
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            var bestLocation: Location? = null

            for (provider in providers) {
                try {
                    if (locationManager.isProviderEnabled(provider)) {
                        val location = locationManager.getLastKnownLocation(provider)
                        if (location != null && (bestLocation == null || location.accuracy < bestLocation.accuracy)) {
                            bestLocation = location
                        }
                    }
                } catch (_: Exception) {}
            }

            if (bestLocation != null) {
                currentLocation = bestLocation
                tvGpsStatus.text = "📍 GPS Aktif"
                fetchOverpassData(bestLocation.latitude, bestLocation.longitude)
                return
            }

            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    try {
                        locationManager.removeUpdates(this)
                    } catch (_: Exception) {}
                    locationListener = null
                    currentLocation = location
                    tvGpsStatus.text = "📍 GPS Aktif"
                    fetchOverpassData(location.latitude, location.longitude)
                }
            }

            locationListener = listener
            for (provider in providers) {
                try {
                    if (locationManager.isProviderEnabled(provider)) {
                        locationManager.requestLocationUpdates(
                            provider, 3000L, 0f, listener, android.os.Looper.getMainLooper()
                        )
                    }
                } catch (_: Exception) {}
            }

        } catch (_: Exception) {
            tvGpsStatus.text = "📍 GPS Off"
            loadFallbackFacilities()
        }
    }

    private fun fetchOverpassData(lat: Double, lon: Double) {
        executor.execute {
            try {
                val endpoints = listOf(
                    "https://overpass.kumi.systems/api/interpreter",
                    "https://lz4.overpass-api.de/api/interpreter",
                    "https://overpass-api.de/api/interpreter"
                )

                val radius = 10000
                val query = """
                    [out:json][timeout:25];
                    (
                      nwr(around:$radius,$lat,$lon)["amenity"~"^(recycling|waste_disposal|waste_transfer_station|waste_basket)$"];
                      nwr(around:$radius,$lat,$lon)["recycling_type"="centre"];
                      nwr(around:$radius,$lat,$lon)["landuse"="landfill"];
                      nwr(around:$radius,$lat,$lon)["shop"="waste"];
                      nwr(around:$radius,$lat,$lon)["name"~"bank sampah|tps|maggot|rumah maggot|daur ulang|recycling|tempat sampah|waste management|pembuangan sampah|pengepul|lapak",i];
                    );
                    out center tags;
                """.trimIndent()

                var response: String? = null
                for (endpoint in endpoints) {
                    var connection: HttpURLConnection? = null
                    try {
                        connection = URL(endpoint).openConnection() as HttpURLConnection
                        connection.requestMethod = "POST"
                        connection.connectTimeout = 15000
                        connection.readTimeout = 25000
                        connection.doOutput = true
                        connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                        connection.setRequestProperty("User-Agent", "PilahYukApp/1.0")

                        val body = "data=" + URLEncoder.encode(query, "UTF-8")
                        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

                        if (connection.responseCode in 200..299) {
                            response = connection.inputStream.bufferedReader().use { it.readText() }
                            break
                        }
                    } catch (_: Exception) {
                    } finally {
                        connection?.disconnect()
                    }
                }

                if (response != null) {
                    val elements = JSONObject(response).getJSONArray("elements")
                    val fetchedList = mutableListOf<BankFacility>()

                    for (i in 0 until elements.length()) {
                        val item = elements.getJSONObject(i)
                        val tags = item.optJSONObject("tags") ?: JSONObject()
                        val center = item.optJSONObject("center")

                        val itemLat = if (item.has("lat")) item.optDouble("lat") else center?.optDouble("lat") ?: Double.NaN
                        val itemLon = if (item.has("lon")) item.optDouble("lon") else center?.optDouble("lon") ?: Double.NaN

                        if (!itemLat.isFinite() || !itemLon.isFinite()) continue

                        val name = tags.optString("name")
                            .takeIf { it.isNotBlank() && it != "null" }
                            ?: "Fasilitas Pengelolaan Sampah"

                        val address = tags.optString("addr:full")
                            .takeIf { it.isNotBlank() && it != "null" }
                            ?: listOf("addr:street", "addr:suburb", "addr:city")
                                .mapNotNull { tags.optString(it).takeIf { s -> s.isNotBlank() && s != "null" } }
                                .joinToString(", ")
                                .ifBlank { "Lokasi sekitar $name" }

                        val tagMap = mutableMapOf<String, String>()
                        val keys = tags.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            tagMap[k] = tags.optString(k)
                        }

                        val catInfo = BankSampahRepository.classifyFacility(name, tagMap)

                        fetchedList.add(
                            BankFacility(
                                id = "osm-$i-$itemLat",
                                name = name,
                                address = address,
                                category = catInfo.label,
                                dotColorHex = catInfo.primaryHex,
                                latitude = itemLat,
                                longitude = itemLon,
                                operatingHours = tags.optString("opening_hours").ifBlank { "Setiap Hari, 08.00–16.00" },
                                contact = tags.optString("phone").ifBlank { "-" },
                                statusText = "Buka Sekarang",
                                isOpenNow = true,
                                acceptedCategories = "Organik, Anorganik, Daur Ulang"
                            )
                        )
                    }

                    val combined = (fetchedList + BankSampahRepository.defaultFacilities)
                        .distinctBy { "${it.latitude},${it.longitude}" }
                        .sortedBy { fac ->
                            BankSampahRepository.calculateDistanceKm(lat, lon, fac.latitude, fac.longitude)
                        }

                    runOnUiThread {
                        allFacilities.clear()
                        allFacilities.addAll(combined)
                        applyFiltersAndRender()
                    }
                } else {
                    runOnUiThread { loadFallbackFacilities() }
                }
            } catch (_: Exception) {
                runOnUiThread { loadFallbackFacilities() }
            }
        }
    }

    private fun applyFiltersAndRender() {
        val keyword = searchInput.text.toString().trim().lowercase(Locale.getDefault())
        val userLoc = currentLocation

        val filtered = allFacilities.filter { facility ->
            val matchesKeyword = keyword.isEmpty() ||
                    facility.name.lowercase(Locale.getDefault()).contains(keyword) ||
                    facility.address.lowercase(Locale.getDefault()).contains(keyword) ||
                    facility.category.lowercase(Locale.getDefault()).contains(keyword)

            val matchesType = when (activeTypeFilter) {
                "ALL" -> true
                else -> facility.category.equals(activeTypeFilter, ignoreCase = true)
            }

            val matchesStatus = when (activeStatusFilter) {
                "OPEN" -> facility.isOpenNow
                "NEAR" -> {
                    val dist = if (userLoc != null) BankSampahRepository.calculateDistanceKm(userLoc.latitude, userLoc.longitude, facility.latitude, facility.longitude) else 999f
                    dist <= 5.0f
                }
                else -> true
            }

            matchesKeyword && matchesType && matchesStatus
        }.sortedBy { fac ->
            if (userLoc != null) {
                BankSampahRepository.calculateDistanceKm(userLoc.latitude, userLoc.longitude, fac.latitude, fac.longitude)
            } else 0f
        }

        renderListView(filtered)
    }

    private fun renderListView(facilities: List<BankFacility>) {
        listLayout.removeAllViews()
        val density = resources.displayMetrics.density
        val userLoc = currentLocation

        if (facilities.isEmpty()) {
            val emptyCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding((20 * density).toInt(), (30 * density).toInt(), (20 * density).toInt(), (30 * density).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 18 * density
                    setColor(Color.WHITE)
                }
            }

            val iconTv = TextView(this).apply {
                text = "🔍"
                textSize = 32f
            }

            val titleTv = TextView(this).apply {
                text = "Lokasi Tidak Ditemukan"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#14211A"))
                setPadding(0, (6 * density).toInt(), 0, (4 * density).toInt())
            }

            val descTv = TextView(this).apply {
                text = "Coba ubah kata kunci pencarian atau reset filter kategori."
                textSize = 12f
                setTextColor(Color.parseColor("#64748B"))
                gravity = Gravity.CENTER
            }

            emptyCard.addView(iconTv)
            emptyCard.addView(titleTv)
            emptyCard.addView(descTv)
            listLayout.addView(emptyCard)
            return
        }

        facilities.forEach { facility ->
            val isSelected = facility.id == selectedFacilityId
            val distKm = if (userLoc != null) {
                BankSampahRepository.calculateDistanceKm(userLoc.latitude, userLoc.longitude, facility.latitude, facility.longitude)
            } else null

            val catInfo = BankSampahRepository.classifyFacility(facility.name)

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((14 * density).toInt(), (14 * density).toInt(), (14 * density).toInt(), (14 * density).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 18 * density
                    setColor(Color.WHITE)
                    if (isSelected) {
                        setStroke((2 * density).toInt(), Color.parseColor("#1F6F54"))
                    } else {
                        setStroke((1 * density).toInt(), Color.parseColor("#E2E8F0"))
                    }
                }
                elevation = 3 * density
                isClickable = true
                isFocusable = true

                setOnClickListener {
                    selectedFacilityId = facility.id
                    applyFiltersAndRender()
                    showLocationBottomSheet(facility, distKm)
                }
            }

            // Top Row: Circular Icon Badge + Distance Badge + Status Badge
            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val iconBadge = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams((38 * density).toInt(), (38 * density).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(catInfo.bgHex))
                }
            }

            val iconIv = ImageView(this).apply {
                layoutParams = FrameLayout.LayoutParams((20 * density).toInt(), (20 * density).toInt()).apply {
                    gravity = Gravity.CENTER
                }
                setImageResource(catInfo.iconRes)
            }
            iconBadge.addView(iconIv)

            val infoCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = (10 * density).toInt()
                }
            }

            val distPill = TextView(this).apply {
                text = BankSampahRepository.formatDistanceShort(distKm)
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#1F6F54"))
                setPadding((8 * density).toInt(), (3 * density).toInt(), (8 * density).toInt(), (3 * density).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 999 * density
                    setColor(Color.parseColor("#EBF5F0"))
                }
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            infoCol.addView(distPill)

            val statusTv = TextView(this).apply {
                text = if (facility.isOpenNow) "• Buka" else "• Tutup"
                textSize = 10.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (facility.isOpenNow) Color.parseColor("#15803D") else Color.parseColor("#94A3B8"))
                setPadding((8 * density).toInt(), (3 * density).toInt(), (8 * density).toInt(), (3 * density).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 999 * density
                    setColor(if (facility.isOpenNow) Color.parseColor("#DCFCE7") else Color.parseColor("#F1F5F9"))
                }
            }

            topRow.addView(iconBadge)
            topRow.addView(infoCol)
            topRow.addView(statusTv)

            // Facility Name
            val nameTv = TextView(this).apply {
                text = facility.name
                textSize = 14.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#14211A"))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = (10 * density).toInt()
                }
            }

            // Truncated Address
            val addressTv = TextView(this).apply {
                text = facility.address
                textSize = 12f
                setTextColor(Color.parseColor("#64748B"))
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = (3 * density).toInt()
                }
            }

            // Bottom Row: Left side colored-dot category label, Right side "Detail ›" link
            val bottomRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = (12 * density).toInt()
                }
            }

            val dotLabel = TextView(this).apply {
                text = "● ${facility.category}"
                textSize = 11.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor(facility.dotColorHex))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            val detailLink = TextView(this).apply {
                text = "Detail ›"
                textSize = 12.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#1F6F54"))
                setOnClickListener {
                    selectedFacilityId = facility.id
                    applyFiltersAndRender()
                    showLocationBottomSheet(facility, distKm)
                }
            }

            bottomRow.addView(dotLabel)
            bottomRow.addView(detailLink)

            card.addView(topRow)
            card.addView(nameTv)
            card.addView(addressTv)
            card.addView(bottomRow)

            listLayout.addView(
                card,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = (10 * density).toInt()
                }
            )
        }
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

        val tvCat = view.findViewById<TextView>(R.id.tvSheetLocationCategory)
        tvCat.text = "● ${facility.category}"
        tvCat.setTextColor(Color.parseColor(facility.dotColorHex))

        val tvStatus = view.findViewById<TextView>(R.id.tvSheetLocationStatus)
        tvStatus.text = if (facility.isOpenNow) "• Buka Sekarang" else "• Tutup"
        tvStatus.setTextColor(if (facility.isOpenNow) Color.parseColor("#15803D") else Color.parseColor("#94A3B8"))

        view.findViewById<TextView>(R.id.tvSheetLocationName).text = facility.name
        view.findViewById<TextView>(R.id.tvSheetLocationDistance).text = BankSampahRepository.formatDistance(distanceKm)
        view.findViewById<TextView>(R.id.tvSheetLocationAddress).text = facility.address
        view.findViewById<TextView>(R.id.tvSheetLocationHours).text = "${facility.operatingHours} • Telp: ${facility.contact}"

        val tvCategories = view.findViewById<TextView>(R.id.tvSheetLocationCategories)
        if (tvCategories != null) {
            tvCategories.text = "• ${facility.acceptedCategories}"
        }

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

    private fun prepareSheetContainer(dialog: BottomSheetDialog) {
        val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        sheet?.setBackgroundColor(Color.TRANSPARENT)
        if (sheet != null) {
            val behavior = BottomSheetBehavior.from(sheet)
            behavior.skipCollapsed = true
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    override fun onDestroy() {
        locationListener?.let {
            try {
                locationManager.removeUpdates(it)
            } catch (_: Exception) {}
        }
        executor.shutdownNow()
        super.onDestroy()
    }
}
