package com.example.pilahyuk

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

class BankMapActivity : AppCompatActivity() {

    private enum class FetchState {
        LOADING,
        SUCCESS,
        EMPTY,
        ERROR
    }

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationManager: LocationManager
    private lateinit var tvGpsStatus: TextView
    private lateinit var tvLocationPrompt: TextView
    private lateinit var searchInput: EditText
    private lateinit var listLayout: LinearLayout
    private lateinit var rowFilterType: LinearLayout

    private var currentLocation: Location? = null
    private var locationListener: LocationListener? = null
    private var isUsingFallback = true
    private var isFetching = false
    private var currentFetchState: FetchState = FetchState.LOADING

    private var allFacilities = mutableListOf<BankFacility>()
    private var selectedFacilityId: String? = null

    // Strictly 4 filter chips: "Semua", "TPS", "Bank Sampah", "Rumah Maggot"
    private var activeTypeFilter: String = "ALL"

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {
            if (hasLocationPermission()) {
                tvLocationPrompt.visibility = View.GONE
                getUserLocation()
            } else {
                showFallbackWithPrompt("Aktifkan lokasi untuk melihat titik terdekat")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bank_map)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        bindViews()
        renderTypeFilterChips()
        setupSearch()

        tvGpsStatus.setOnClickListener { requestLocationOrOpenSettings() }
        tvLocationPrompt.setOnClickListener { requestLocationOrOpenSettings() }

        if (hasLocationPermission()) {
            tvLocationPrompt.visibility = View.GONE
            getUserLocation()
        } else {
            showFallbackWithPrompt("Aktifkan lokasi untuk melihat titik terdekat")
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }

        BottomNavigationHelper.setup(this, MainTab.MAP)
    }

    override fun onResume() {
        super.onResume()
        if (hasLocationPermission() && isUsingFallback && !isFetching) {
            tvLocationPrompt.visibility = View.GONE
            getUserLocation()
        }
    }

    private fun bindViews() {
        tvGpsStatus = findViewById(R.id.tvGpsStatus)
        tvLocationPrompt = findViewById(R.id.tvLocationPrompt)
        searchInput = findViewById(R.id.searchInput)
        listLayout = findViewById(R.id.listLayout)
        rowFilterType = findViewById(R.id.rowFilterType)
    }

    private fun requestLocationOrOpenSettings() {
        if (hasLocationPermission()) {
            getUserLocation()
            return
        }
        val showFineRationale =
            ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val showCoarseRationale =
            ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_COARSE_LOCATION)

        if (!showFineRationale && !showCoarseRationale && !isUsingFallback) {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(intent)
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun renderTypeFilterChips() {
        rowFilterType.removeAllViews()
        val density = resources.displayMetrics.density

        // Strictly ONLY 4 filter chips
        val typeFilters = listOf(
            "Semua" to "ALL",
            "TPS" to "TPS",
            "Bank Sampah" to "Bank Sampah",
            "Rumah Maggot" to "Rumah Maggot"
        )

        typeFilters.forEach { (label, type) ->
            val isSelected = type == activeTypeFilter
            val chip = TextView(this).apply {
                text = label
                textSize = 12.5f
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
                setPadding(
                    (14 * density).toInt(),
                    (7 * density).toInt(),
                    (14 * density).toInt(),
                    (7 * density).toInt()
                )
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
                        renderTypeFilterChips()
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
        val fine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun showFallbackWithPrompt(promptText: String) {
        isUsingFallback = true
        tvGpsStatus.text = "GPS Off"
        tvGpsStatus.setTextColor(Color.parseColor("#64748B"))
        tvLocationPrompt.text = promptText
        tvLocationPrompt.visibility = View.VISIBLE

        val loc = currentLocation
        allFacilities = if (loc != null) {
            BankSampahRepository.defaultFacilities.sortedBy { fac ->
                BankSampahRepository.calculateDistanceKm(
                    loc.latitude, loc.longitude, fac.latitude, fac.longitude
                )
            }.toMutableList()
        } else {
            BankSampahRepository.defaultFacilities.toMutableList()
        }
        BankSampahRepository.cachedFacilities = allFacilities
        currentFetchState = FetchState.SUCCESS
        applyFiltersAndRender()
    }

    @Suppress("MissingPermission")
    private fun getUserLocation() {
        if (!hasLocationPermission()) {
            showFallbackWithPrompt("Aktifkan lokasi untuk melihat titik terdekat")
            return
        }

        renderLoadingState()

        try {
            tvGpsStatus.text = "Mencari GPS..."
            tvGpsStatus.setTextColor(Color.parseColor("#1F6F54"))

            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        currentLocation = location
                        tvGpsStatus.text = "GPS Aktif"
                        tvGpsStatus.setTextColor(Color.parseColor("#1E7E53"))
                        tvLocationPrompt.visibility = View.GONE
                        fetchOverpassData(location.latitude, location.longitude)
                    } else {
                        requestFallbackLocationUpdates()
                    }
                }
                .addOnFailureListener {
                    requestFallbackLocationUpdates()
                }
        } catch (_: Exception) {
            requestFallbackLocationUpdates()
        }
    }

    @Suppress("MissingPermission")
    private fun requestFallbackLocationUpdates() {
        try {
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            var bestLocation: Location? = null
            var anyEnabled = false

            for (provider in providers) {
                try {
                    if (locationManager.isProviderEnabled(provider)) {
                        if (provider != LocationManager.PASSIVE_PROVIDER) anyEnabled = true
                        val loc = locationManager.getLastKnownLocation(provider)
                        if (loc != null && (bestLocation == null || loc.accuracy < bestLocation.accuracy)) {
                            bestLocation = loc
                        }
                    }
                } catch (_: Exception) {
                }
            }

            if (bestLocation != null) {
                currentLocation = bestLocation
                tvGpsStatus.text = "GPS Aktif"
                tvGpsStatus.setTextColor(Color.parseColor("#1E7E53"))
                tvLocationPrompt.visibility = View.GONE
                fetchOverpassData(bestLocation.latitude, bestLocation.longitude)
                return
            }

            if (!anyEnabled) {
                showFallbackWithPrompt("Aktifkan lokasi untuk melihat titik terdekat")
                return
            }

            locationListener?.let {
                try {
                    locationManager.removeUpdates(it)
                } catch (_: Exception) {
                }
            }

            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    try {
                        locationManager.removeUpdates(this)
                    } catch (_: Exception) {
                    }
                    locationListener = null
                    currentLocation = location
                    tvGpsStatus.text = "GPS Aktif"
                    tvGpsStatus.setTextColor(Color.parseColor("#1E7E53"))
                    tvLocationPrompt.visibility = View.GONE
                    fetchOverpassData(location.latitude, location.longitude)
                }
            }
            locationListener = listener

            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { provider ->
                try {
                    if (locationManager.isProviderEnabled(provider)) {
                        locationManager.requestLocationUpdates(
                            provider, 3000L, 0f, listener, Looper.getMainLooper()
                        )
                    }
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
            showFallbackWithPrompt("Aktifkan lokasi untuk melihat titik terdekat")
        }
    }

    private fun fetchOverpassData(lat: Double, lon: Double) {
        if (isFetching) return
        isFetching = true
        renderLoadingState()

        lifecycleScope.launch {
            val (fetched, errorOccurred) = withContext(Dispatchers.IO) {
                queryStrictOverpassFacilitiesWithRetry(lat, lon)
            }
            isFetching = false

            if (fetched != null && fetched.isNotEmpty()) {
                val deduplicated = BankSampahRepository.deduplicateFacilities(fetched)
                val sorted = deduplicated
                    .sortedBy { fac ->
                        BankSampahRepository.calculateDistanceKm(lat, lon, fac.latitude, fac.longitude)
                    }

                isUsingFallback = false
                tvLocationPrompt.visibility = View.GONE
                allFacilities.clear()
                allFacilities.addAll(sorted)
                BankSampahRepository.cachedFacilities = sorted
                currentFetchState = FetchState.SUCCESS
                applyFiltersAndRender()

                // Fill missing addresses in background via Geocoder on Dispatchers.IO
                resolveMissingAddresses(sorted)
            } else if (errorOccurred && allFacilities.isEmpty()) {
                currentFetchState = FetchState.ERROR
                renderErrorState()
            } else {
                // If 0 matching results found nearby from API
                if (fetched != null && fetched.isEmpty()) {
                    currentFetchState = FetchState.EMPTY
                    renderEmptyState()
                } else {
                    // Fallback to verified Bandung list if offline/unavailable
                    showFallbackWithPrompt("Menampilkan daftar terverifikasi sementara titik terdekat belum ditemukan")
                }
            }
        }
    }

    /**
     * Executes progressive radius query (20km -> 50km) across multiple Overpass endpoints
     * with retry logic for 429/504 status codes.
     */
    private suspend fun queryStrictOverpassFacilitiesWithRetry(lat: Double, lon: Double): Pair<List<BankFacility>?, Boolean> {
        val endpoints = listOf(
            "https://overpass.kumi.systems/api/interpreter",
            "https://lz4.overpass-api.de/api/interpreter",
            "https://overpass-api.de/api/interpreter",
            "https://z.overpass-api.de/api/interpreter"
        )

        val radiuses = listOf(20000, 50000)
        var lastError = false

        for (radius in radiuses) {
            // Combined regex matching TPS, Bank Sampah, and Rumah Maggot
            val query = """
                [out:json][timeout:25];
                (
                  nwr(around:$radius,$lat,$lon)["name"~"bank sampah|tps|tempat penampungan sementara|bak sampah|tempat pemilah|rumah pilah|rumah maggot|maggot",i];
                );
                out center tags;
            """.trimIndent()

            for (endpoint in endpoints) {
                var connection: HttpURLConnection? = null
                try {
                    connection = URL(endpoint).openConnection() as HttpURLConnection
                    connection.requestMethod = "POST"
                    connection.connectTimeout = 15000
                    connection.readTimeout = 25000
                    connection.doOutput = true
                    connection.setRequestProperty(
                        "Content-Type",
                        "application/x-www-form-urlencoded; charset=UTF-8"
                    )
                    connection.setRequestProperty("User-Agent", "PilahYukApp/1.0")

                    val body = "data=" + URLEncoder.encode(query, "UTF-8")
                    connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

                    val code = connection.responseCode
                    if (code in 200..299) {
                        val response = connection.inputStream.bufferedReader().use { it.readText() }
                        val parsed = parseOverpassJson(response)
                        if (parsed.isNotEmpty()) {
                            return Pair(parsed, false)
                        }
                    } else if (code == 429 || code == 504 || code == 503) {
                        lastError = true
                        delay(400)
                    }
                } catch (_: IOException) {
                    lastError = true
                } catch (_: Exception) {
                    lastError = true
                } finally {
                    connection?.disconnect()
                }
            }
        }

        return Pair(null, lastError)
    }

    private fun parseOverpassJson(jsonText: String): List<BankFacility> {
        val results = mutableListOf<BankFacility>()
        try {
            val elements = JSONObject(jsonText).getJSONArray("elements")
            for (i in 0 until elements.length()) {
                val item = elements.getJSONObject(i)
                val tags = item.optJSONObject("tags") ?: continue
                val center = item.optJSONObject("center")

                val itemLat = if (item.has("lat")) item.optDouble("lat")
                else center?.optDouble("lat") ?: Double.NaN
                val itemLon = if (item.has("lon")) item.optDouble("lon")
                else center?.optDouble("lon") ?: Double.NaN
                if (!itemLat.isFinite() || !itemLon.isFinite()) continue

                val rawName = tags.optString("name").trim()
                if (rawName.isEmpty() || rawName.equals("null", ignoreCase = true)) continue

                // Strictly match & classify TPS, Bank Sampah, or Rumah Maggot
                val catInfo = BankSampahRepository.classifyStrictFacility(rawName) ?: continue

                // Real address fields only (NO placeholder text)
                val fullAddr = tags.optString("addr:full")
                    .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                    ?.trim()

                val realAddress = fullAddr ?: listOf(
                    "addr:street",
                    "addr:housenumber",
                    "addr:suburb",
                    "addr:district",
                    "addr:city",
                    "addr:postcode"
                ).mapNotNull { key ->
                    tags.optString(key)
                        .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                        ?.trim()
                }.joinToString(", ")

                val rawHours = tags.optString("opening_hours")
                    .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                val weeklyHours = BankSampahRepository.parseOpeningHoursToWeekly(rawHours)

                val phone = tags.optString("phone")
                    .ifBlank { tags.optString("contact:phone") }
                    .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                    ?: "-"

                val accepted = when (catInfo.label) {
                    "Rumah Maggot" -> "Organik, Sisa Makanan"
                    "TPS" -> "Organik, Anorganik, Residu"
                    else -> "Anorganik, Organik"
                }

                results.add(
                    BankFacility(
                        id = "osm-${item.optLong("id", i.toLong())}-$i",
                        name = rawName,
                        address = realAddress,
                        category = catInfo.label,
                        dotColorHex = catInfo.primaryHex,
                        latitude = itemLat,
                        longitude = itemLon,
                        operatingHours = "",
                        contact = phone,
                        isOpenNow = BankSampahRepository.isOpenToday(weeklyHours),
                        acceptedCategories = accepted,
                        weeklyHours = weeklyHours
                    )
                )
            }
        } catch (_: Exception) {
        }
        return results
    }

    private fun resolveMissingAddresses(facilities: List<BankFacility>) {
        val missing = facilities.filter { it.address.isBlank() }.take(20)
        if (missing.isEmpty() || !Geocoder.isPresent()) return

        lifecycleScope.launch {
            val resolvedMap = withContext(Dispatchers.IO) {
                val geocoder = Geocoder(this@BankMapActivity, Locale("id", "ID"))
                val map = mutableMapOf<String, String>()
                for (fac in missing) {
                    val addr = reverseGeocode(geocoder, fac.latitude, fac.longitude)
                    if (!addr.isNullOrBlank()) {
                        map[fac.id] = addr
                    }
                }
                map
            }

            if (resolvedMap.isNotEmpty()) {
                for (idx in allFacilities.indices) {
                    val fac = allFacilities[idx]
                    val newAddr = resolvedMap[fac.id]
                    if (newAddr != null) {
                        allFacilities[idx] = fac.copy(address = newAddr)
                    }
                }
                applyFiltersAndRender()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocode(geocoder: Geocoder, lat: Double, lon: Double): String? {
        return try {
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                geocoder.getFromLocation(lat, lon, 1)
            } else {
                geocoder.getFromLocation(lat, lon, 1)
            }
            addresses?.firstOrNull()?.getAddressLine(0)?.trim()?.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    private fun applyFiltersAndRender() {
        if (isFetching) {
            renderLoadingState()
            return
        }

        if (currentFetchState == FetchState.ERROR) {
            renderErrorState()
            return
        }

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

            matchesKeyword && matchesType
        }.sortedBy { fac ->
            if (userLoc != null) {
                BankSampahRepository.calculateDistanceKm(
                    userLoc.latitude, userLoc.longitude, fac.latitude, fac.longitude
                )
            } else {
                0f
            }
        }

        if (filtered.isEmpty()) {
            currentFetchState = FetchState.EMPTY
            renderEmptyState()
        } else {
            currentFetchState = FetchState.SUCCESS
            renderListView(filtered)
        }
    }

    private fun renderLoadingState() {
        currentFetchState = FetchState.LOADING
        listLayout.removeAllViews()
        val density = resources.displayMetrics.density

        val loadingCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(
                (20 * density).toInt(),
                (36 * density).toInt(),
                (20 * density).toInt(),
                (36 * density).toInt()
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18 * density
                setColor(Color.WHITE)
                setStroke((1 * density).toInt(), Color.parseColor("#E2E8F0"))
            }
        }

        val progressBar = ProgressBar(this).apply {
            indeterminateTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1F6F54"))
        }

        val textTv = TextView(this).apply {
            text = "Mencari TPS, Bank Sampah, dan Rumah Maggot terdekat..."
            textSize = 13f
            setTextColor(Color.parseColor("#475569"))
            gravity = Gravity.CENTER
            setPadding(0, (14 * density).toInt(), 0, 0)
        }

        loadingCard.addView(progressBar)
        loadingCard.addView(textTv)
        listLayout.addView(loadingCard)
    }

    private fun renderErrorState() {
        currentFetchState = FetchState.ERROR
        listLayout.removeAllViews()
        val density = resources.displayMetrics.density

        val errorCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(
                (20 * density).toInt(),
                (28 * density).toInt(),
                (20 * density).toInt(),
                (28 * density).toInt()
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18 * density
                setColor(Color.WHITE)
                setStroke((1 * density).toInt(), Color.parseColor("#FECDD3"))
            }
        }

        val titleTv = TextView(this).apply {
            text = "Gagal memuat lokasi"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#14211A"))
        }

        val descTv = TextView(this).apply {
            text = "Gagal memuat lokasi. Periksa koneksi internetmu."
            textSize = 12.5f
            setTextColor(Color.parseColor("#64748B"))
            gravity = Gravity.CENTER
            setPadding(0, (4 * density).toInt(), 0, (14 * density).toInt())
        }

        val retryBtn = Button(this).apply {
            text = "Coba Lagi"
            textSize = 12.5f
            setTextColor(Color.WHITE)
            isAllCaps = false
            backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1F6F54"))
            setOnClickListener {
                getUserLocation()
            }
        }

        errorCard.addView(titleTv)
        errorCard.addView(descTv)
        errorCard.addView(retryBtn)
        listLayout.addView(errorCard)
    }

    private fun renderEmptyState() {
        currentFetchState = FetchState.EMPTY
        listLayout.removeAllViews()
        val density = resources.displayMetrics.density

        val emptyCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(
                (20 * density).toInt(),
                (26 * density).toInt(),
                (20 * density).toInt(),
                (26 * density).toInt()
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18 * density
                setColor(Color.WHITE)
                setStroke((1 * density).toInt(), Color.parseColor("#E2E8F0"))
            }
        }

        val titleTv = TextView(this).apply {
            text = "Lokasi tidak ditemukan"
            textSize = 14.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#14211A"))
        }

        val descTv = TextView(this).apply {
            text = "Coba ubah kata kunci pencarian atau pilih filter lain."
            textSize = 12f
            setTextColor(Color.parseColor("#64748B"))
            gravity = Gravity.CENTER
            setPadding(0, (4 * density).toInt(), 0, (14 * density).toInt())
        }

        val mapsBtn = Button(this).apply {
            text = "Cari di Google Maps"
            textSize = 12.5f
            setTextColor(Color.parseColor("#1E7E53"))
            isAllCaps = false
            backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#E3F7EC"))
            setOnClickListener {
                openGoogleMapsSearch()
            }
        }

        emptyCard.addView(titleTv)
        emptyCard.addView(descTv)
        emptyCard.addView(mapsBtn)
        listLayout.addView(emptyCard)
    }

    private fun renderListView(facilities: List<BankFacility>) {
        listLayout.removeAllViews()
        val density = resources.displayMetrics.density
        val userLoc = currentLocation

        // Top Google Maps Hint/Search Action Banner
        val gmapsBanner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                (14 * density).toInt(),
                (10 * density).toInt(),
                (14 * density).toInt(),
                (10 * density).toInt()
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 14 * density
                setColor(Color.parseColor("#E3F7EC"))
                setStroke((1 * density).toInt(), Color.parseColor("#BCE8D0"))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener {
                openGoogleMapsSearch()
            }
        }

        val gmapsText = TextView(this).apply {
            text = "Buka Google Maps untuk melihat semua titik penampungan"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1E7E53"))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val gmapsArrow = TextView(this).apply {
            text = "Buka ›"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1F6F54"))
        }

        gmapsBanner.addView(gmapsText)
        gmapsBanner.addView(gmapsArrow)
        listLayout.addView(
            gmapsBanner,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = (14 * density).toInt()
            }
        )

        facilities.forEach { facility ->
            val isSelected = facility.id == selectedFacilityId
            val distKm = if (userLoc != null) {
                BankSampahRepository.calculateDistanceKm(
                    userLoc.latitude, userLoc.longitude, facility.latitude, facility.longitude
                )
            } else {
                null
            }

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(
                    (14 * density).toInt(),
                    (14 * density).toInt(),
                    (14 * density).toInt(),
                    (14 * density).toInt()
                )
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 18 * density
                    setColor(Color.WHITE)
                    setStroke(
                        ((if (isSelected) 1.5f else 1f) * density).toInt(),
                        Color.parseColor(if (isSelected) "#1F6F54" else "#E2E8F0")
                    )
                }
                elevation = 2 * density
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    selectedFacilityId = facility.id
                    applyFiltersAndRender()
                    LocationDetailSheetHelper.show(this@BankMapActivity, facility, distKm)
                }
            }

            // Top row: Category dot badge + Distance (if GPS active)
            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }

            val badgeBgHex = when (facility.category) {
                "TPS" -> "#FEF3C7"
                "Rumah Maggot" -> "#DCFCE7"
                else -> "#E3F7EC"
            }

            val catBadge = TextView(this).apply {
                text = facility.category
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor(facility.dotColorHex))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 999 * density
                    setColor(Color.parseColor(badgeBgHex))
                }
                setPadding(
                    (10 * density).toInt(),
                    (3 * density).toInt(),
                    (10 * density).toInt(),
                    (3 * density).toInt()
                )
            }

            val spacer = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
            }

            topRow.addView(catBadge)
            topRow.addView(spacer)

            val distShort = BankSampahRepository.formatDistanceShort(distKm)
            if (distShort.isNotEmpty()) {
                val distTv = TextView(this).apply {
                    text = distShort
                    textSize = 11.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#1F6F54"))
                }
                topRow.addView(distTv)
            }

            val nameTv = TextView(this).apply {
                text = facility.name
                textSize = 14.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#14211A"))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (8 * density).toInt()
                }
            }

            val hasRealAddress = facility.address.isNotBlank()
            val addressTv = TextView(this).apply {
                text = if (hasRealAddress) facility.address else "Alamat lengkap belum tersedia"
                textSize = 12f
                setTextColor(Color.parseColor(if (hasRealAddress) "#64748B" else "#94A3B8"))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (3 * density).toInt()
                }
            }

            val bottomRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (10 * density).toInt()
                }
            }

            val hoursSummary = when {
                facility.weeklyHours == null -> "Jam operasional belum tersedia"
                else -> {
                    val today = facility.weeklyHours[BankSampahRepository.todayDayIndex()]
                    if (today.isClosed) "Hari ini: Tutup" else "Hari ini: ${today.hours}"
                }
            }
            val hoursTv = TextView(this).apply {
                text = hoursSummary
                textSize = 11.5f
                setTextColor(Color.parseColor("#64748B"))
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
                    LocationDetailSheetHelper.show(this@BankMapActivity, facility, distKm)
                }
            }

            bottomRow.addView(hoursTv)
            bottomRow.addView(detailLink)

            card.addView(topRow)
            card.addView(nameTv)
            card.addView(addressTv)
            card.addView(bottomRow)

            listLayout.addView(
                card,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = (10 * density).toInt()
                }
            )
        }
    }

    private fun openGoogleMapsSearch() {
        val queryText = when (activeTypeFilter) {
            "TPS" -> "TPS Tempat Penampungan Sementara terdekat"
            "Bank Sampah" -> "Bank Sampah terdekat"
            "Rumah Maggot" -> "Rumah Maggot terdekat"
            else -> "TPS Bank Sampah Rumah Maggot terdekat"
        }

        val loc = currentLocation
        val geoUri = if (loc != null) {
            Uri.parse("geo:${loc.latitude},${loc.longitude}?q=${Uri.encode(queryText)}")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(queryText)}")
        }

        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
        }

        try {
            startActivity(mapIntent)
        } catch (_: Exception) {
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(queryText)}")
            try {
                startActivity(Intent(Intent.ACTION_VIEW, webUri))
            } catch (_: Exception) {
            }
        }
    }

    override fun onDestroy() {
        locationListener?.let {
            try {
                locationManager.removeUpdates(it)
            } catch (_: Exception) {
            }
        }
        super.onDestroy()
    }
}
