package com.example.pilahyuk

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.Executors

data class BankSampah(
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distance: Float,
    val category: String
)

class BankMapActivity : AppCompatActivity() {

    private lateinit var locationManager: LocationManager
    private lateinit var statusText: TextView
    private lateinit var listLayout: LinearLayout
    private lateinit var searchInput: EditText
    private lateinit var areaInfo: TextView

    private val executor = Executors.newSingleThreadExecutor()

    private var currentLocation: Location? = null
    private var locationListener: LocationListener? = null

    private var allBanks = mutableListOf<BankSampah>()
    private var currentArea = "Mendeteksi lokasi..."

    private val green = Color.rgb(31, 105, 77)
    private val darkGreen = Color.rgb(23, 70, 53)
    private val darkText = Color.rgb(38, 54, 46)
    private val lightBackground = Color.rgb(245, 248, 246)

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {
            if (hasLocationPermission()) {
                getUserLocation()
            } else {
                statusText.text =
                    "Izin lokasi ditolak. Aktifkan izin lokasi."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        locationManager =
            getSystemService(LOCATION_SERVICE) as LocationManager

        createLayout()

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
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun roundedBackground(
        color: Int,
        radius: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    // ==============================
    // TAMPILAN UTAMA
    // ==============================

    private fun createLayout() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(lightBackground)
            clipChildren = false
            clipToPadding = false
        }

        val contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(14), dp(10), 0)
        }

        val title = TextView(this).apply {
            text = "Bank Sampah"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(darkText)
        }

        val subtitle = TextView(this).apply {
            text = "Temukan tempat pengelolaan sampah di sekitar kamu"
            textSize = 11f
            setTextColor(Color.GRAY)
            setPadding(0, dp(4), 0, dp(12))
        }

        searchInput = EditText(this).apply {
            hint = "⌕  Cari bank sampah, TPS, daur ulang..."
            textSize = 12f
            setTextColor(darkText)
            setHintTextColor(0xFFADB8B0.toInt())
            background = roundedBackground(Color.WHITE, 30)
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }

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
                    filterBanks()
                }

                override fun afterTextChanged(
                    s: android.text.Editable?
                ) {}
            }
        )

        areaInfo = TextView(this).apply {
            text = "📍 Lokasi: Mendeteksi lokasi..."
            textSize = 11f
            setTextColor(darkGreen)
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = roundedBackground(
                0xFFEAF3ED.toInt(),
                20
            )
        }

        statusText = TextView(this).apply {
            text = "Menyiapkan pencarian lokasi..."
            textSize = 11f
            setTextColor(Color.GRAY)
            setPadding(0, dp(10), 0, dp(8))
        }

        listLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val scrollView = ScrollView(this).apply {
            isFillViewport = true

            addView(
                listLayout,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        val refreshButton = TextView(this).apply {
            text = "↻  Cari Lokasi Terdekat"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(12), dp(13), dp(12), dp(13))
            background = roundedBackground(green, 30)

            setOnClickListener {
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
            }
        }

        contentContainer.addView(title)
        contentContainer.addView(subtitle)

        contentContainer.addView(
            searchInput,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(42)
            )
        )

        contentContainer.addView(
            areaInfo,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
            }
        )

        contentContainer.addView(statusText)

        contentContainer.addView(
            scrollView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        contentContainer.addView(
            refreshButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(44)
            ).apply {
                topMargin = dp(8)
                bottomMargin = dp(8)
            }
        )

        root.addView(
            contentContainer,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        // SHARED BOTTOM NAVIGATION BAR
        val bottomNav = layoutInflater.inflate(R.layout.layout_bottom_navigation, root, false)
        root.addView(bottomNav)

        setContentView(root)
        BottomNavigationHelper.setup(this, MainTab.MAP)
        BottomNavigationHelper.applyStatusBarTopPadding(contentContainer)
    }

    // Bottom navigation is now managed by BottomNavigationHelper and layout_bottom_navigation.xml

    // ==============================
    // PERMISSION LOKASI
    // ==============================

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

    // ==============================
    // DETEKSI DAERAH
    // ==============================

    private fun getDetectedArea(
        latitude: Double,
        longitude: Double
    ): String {

        return try {

            if (!Geocoder.isPresent()) {
                return "Lokasi sekitar kamu"
            }

            val geocoder = Geocoder(
                this,
                Locale("id", "ID")
            )

            @Suppress("DEPRECATION")
            val addresses: List<Address>? =
                geocoder.getFromLocation(
                    latitude,
                    longitude,
                    1
                )

            val address = addresses?.firstOrNull()

            address?.subLocality
                ?: address?.locality
                ?: address?.subAdminArea
                ?: address?.adminArea
                ?: "Lokasi sekitar kamu"

        } catch (_: Exception) {
            "Lokasi sekitar kamu"
        }
    }

    // ==============================
    // MENGAMBIL GPS
    // ==============================

    @Suppress("MissingPermission")
    private fun getUserLocation() {

        if (!hasLocationPermission()) return

        try {

            statusText.text = "Memeriksa lokasi perangkat..."
            areaInfo.text = "📍 Lokasi: Mendeteksi lokasi..."

            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER
            )

            var bestLocation: Location? = null

            for (provider in providers) {

                try {

                    if (locationManager.isProviderEnabled(provider)) {

                        val location =
                            locationManager.getLastKnownLocation(provider)

                        if (
                            location != null &&
                            (
                                    bestLocation == null ||
                                            location.accuracy < bestLocation.accuracy
                                    )
                        ) {
                            bestLocation = location
                        }
                    }

                } catch (_: Exception) {}
            }

            if (bestLocation != null) {

                currentLocation = bestLocation

                loadNearbyBanks(
                    bestLocation.latitude,
                    bestLocation.longitude
                )

                return
            }

            statusText.text =
                "Sedang mendapatkan lokasi GPS..."

            val listener = object : LocationListener {

                override fun onLocationChanged(location: Location) {

                    try {
                        locationManager.removeUpdates(this)
                    } catch (_: Exception) {}

                    locationListener = null
                    currentLocation = location

                    loadNearbyBanks(
                        location.latitude,
                        location.longitude
                    )
                }
            }

            locationListener = listener

            var requested = false

            for (provider in providers) {

                try {

                    if (locationManager.isProviderEnabled(provider)) {

                        locationManager.requestLocationUpdates(
                            provider,
                            2000L,
                            0f,
                            listener,
                            android.os.Looper.getMainLooper()
                        )

                        requested = true
                    }

                } catch (_: Exception) {}
            }

            if (!requested) {
                statusText.text =
                    "Aktifkan GPS atau layanan lokasi perangkat."
            }

        } catch (_: Exception) {

            statusText.text =
                "Gagal mendapatkan lokasi."
        }
    }

    // ==============================
    // MULTI KEYWORD SEARCH
    // ==============================

    private fun loadNearbyBanks(
        lat: Double,
        lon: Double
    ) {

        runOnUiThread {
            statusText.text =
                "Mencari tempat pengelolaan sampah..."

            listLayout.removeAllViews()
        }

        executor.execute {

            try {

                val detectedArea = getDetectedArea(lat, lon)

                runOnUiThread {
                    currentArea = detectedArea
                    areaInfo.text =
                        "📍 Lokasi kamu: $detectedArea"

                    statusText.text =
                        "Mencari lokasi di sekitar $detectedArea..."
                }

                val endpoints = listOf(
                    "https://overpass.kumi.systems/api/interpreter",
                    "https://lz4.overpass-api.de/api/interpreter",
                    "https://z.overpass-api.de/api/interpreter",
                    "https://overpass-api.de/api/interpreter"
                )

                val searchRadii = listOf(
                    3000,
                    7000,
                    12000,
                    20000,
                    30000
                )

                val allResults = mutableListOf<BankSampah>()
                val errors = mutableListOf<String>()

                var successfulSearch = false

                for (radius in searchRadii) {

                    runOnUiThread {
                        statusText.text =
                            "Memperluas pencarian hingga ${radius / 1000} km..."
                    }

                    val query = """
                        [out:json][timeout:45];
                        (
                          nwr(around:$radius,$lat,$lon)
                            ["amenity"~"^(recycling|waste_disposal|waste_transfer_station)$"];

                          nwr(around:$radius,$lat,$lon)
                            ["recycling_type"="centre"];

                          nwr(around:$radius,$lat,$lon)
                            ["landuse"="landfill"];

                          nwr(around:$radius,$lat,$lon)
                            ["name"~"bank sampah|waste bank|tempat sampah|tong sampah|TPS|tempat penampungan|daur ulang|recycling|waste management|pengolahan sampah|kompos|composting|pengepul|lapak barang bekas",i];

                          nwr(around:$radius,$lat,$lon)
                            ["shop"="waste"];
                        );
                        out center tags;
                    """.trimIndent()

                    var response: String? = null

                    for ((index, endpoint) in endpoints.withIndex()) {

                        var connection: HttpURLConnection? = null

                        try {

                            if (index > 0) {
                                Thread.sleep(1200L * index)
                            }

                            connection =
                                URL(endpoint).openConnection()
                                        as HttpURLConnection

                            connection.requestMethod = "POST"
                            connection.connectTimeout = 20000
                            connection.readTimeout = 50000
                            connection.doOutput = true

                            connection.setRequestProperty(
                                "Content-Type",
                                "application/x-www-form-urlencoded; charset=UTF-8"
                            )

                            connection.setRequestProperty(
                                "User-Agent",
                                "PilahYukApp/1.0"
                            )

                            val body = "data=" +
                                    URLEncoder.encode(query, "UTF-8")

                            connection.outputStream.use {
                                it.write(
                                    body.toByteArray(Charsets.UTF_8)
                                )
                            }

                            val code = connection.responseCode

                            if (code !in 200..299) {
                                throw Exception("HTTP $code")
                            }

                            val result = connection.inputStream
                                .bufferedReader()
                                .use { it.readText() }

                            JSONObject(result)

                            response = result
                            successfulSearch = true

                            break

                        } catch (e: Exception) {

                            errors.add(
                                "${URL(endpoint).host}: ${e.message}"
                            )

                        } finally {
                            connection?.disconnect()
                        }
                    }

                    if (response == null) {
                        continue
                    }

                    val elements = JSONObject(response)
                        .getJSONArray("elements")

                    for (i in 0 until elements.length()) {

                        val item = elements.getJSONObject(i)

                        val tags = item.optJSONObject("tags")
                            ?: JSONObject()

                        val center = item.optJSONObject("center")

                        val itemLat = if (item.has("lat")) {
                            item.optDouble("lat", Double.NaN)
                        } else {
                            center?.optDouble("lat", Double.NaN)
                                ?: Double.NaN
                        }

                        val itemLon = if (item.has("lon")) {
                            item.optDouble("lon", Double.NaN)
                        } else {
                            center?.optDouble("lon", Double.NaN)
                                ?: Double.NaN
                        }

                        if (
                            !itemLat.isFinite() ||
                            !itemLon.isFinite()
                        ) {
                            continue
                        }

                        val name = tags.optString("name")
                            .takeIf {
                                it.isNotBlank() && it != "null"
                            }
                            ?: "Tempat pengelolaan sampah tanpa nama"

                        val address = buildAddress(tags)

                        val category = detectCategory(
                            name,
                            tags
                        )

                        val distanceResult = FloatArray(1)

                        Location.distanceBetween(
                            lat,
                            lon,
                            itemLat,
                            itemLon,
                            distanceResult
                        )

                        allResults.add(
                            BankSampah(
                                name = name,
                                address = address,
                                latitude = itemLat,
                                longitude = itemLon,
                                distance = distanceResult[0],
                                category = category
                            )
                        )
                    }

                    val uniqueResults = allResults.distinctBy {
                        "${it.latitude},${it.longitude}"
                    }

                    if (uniqueResults.size >= 10) {
                        break
                    }
                }

                if (!successfulSearch) {

                    throw Exception(
                        errors.takeLast(4).joinToString(" | ")
                    )
                }

                val sortedResults = allResults
                    .distinctBy {
                        "${it.latitude},${it.longitude}"
                    }
                    .sortedBy {
                        it.distance
                    }

                runOnUiThread {

                    allBanks.clear()
                    allBanks.addAll(sortedResults)

                    statusText.text =
                        "Ditemukan ${sortedResults.size} lokasi terdekat."

                    filterBanks()
                }

            } catch (e: Exception) {

                runOnUiThread {

                    statusText.text =
                        "Gagal mengambil data lokasi."

                    showEmptyState(
                        "Data belum tersedia",
                        "Periksa koneksi internet atau coba kembali."
                    )

                    Toast.makeText(
                        this,
                        "Detail: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // ==============================
    // DETEKSI KATEGORI TEMPAT
    // ==============================

    private fun detectCategory(
        name: String,
        tags: JSONObject
    ): String {

        val lowerName = name.lowercase(Locale.ROOT)

        val amenity = tags.optString("amenity")
            .lowercase(Locale.ROOT)

        val landuse = tags.optString("landuse")
            .lowercase(Locale.ROOT)

        val recyclingType = tags.optString("recycling_type")
            .lowercase(Locale.ROOT)

        return when {

            lowerName.contains("bank sampah") ||
                    lowerName.contains("waste bank") ->
                "Bank Sampah"

            amenity == "recycling" ||
                    recyclingType == "centre" ||
                    lowerName.contains("daur ulang") ||
                    lowerName.contains("recycling") ->
                "Tempat Daur Ulang"

            amenity == "waste_disposal" ||
                    amenity == "waste_transfer_station" ||
                    lowerName.contains("tps") ||
                    lowerName.contains("tempat penampungan") ->
                "TPS / Penampungan Sampah"

            landuse == "landfill" ->
                "Tempat Pembuangan Sampah"

            lowerName.contains("kompos") ||
                    lowerName.contains("compost") ->
                "Pengolahan Kompos"

            lowerName.contains("pengepul") ||
                    lowerName.contains("lapak") ->
                "Pengepul Sampah"

            tags.optString("shop") == "waste" ->
                "Pengelolaan Sampah"

            else ->
                "Fasilitas Sampah"
        }
    }

    // ==============================
    // ALAMAT
    // ==============================

    private fun buildAddress(tags: JSONObject): String {

        val full = tags.optString("addr:full", "")

        if (full.isNotBlank() && full != "null") {
            return full
        }

        val parts = mutableListOf<String>()

        listOf(
            "addr:street",
            "addr:suburb",
            "addr:city"
        ).forEach { key ->

            val value = tags.optString(key, "")

            if (value.isNotBlank() && value != "null") {
                parts.add(value)
            }
        }

        return parts.joinToString(", ")
            .ifBlank {
                "Alamat belum tersedia"
            }
    }

    // ==============================
    // PENCARIAN MANUAL
    // ==============================

    private fun filterBanks() {

        val keyword = searchInput.text.toString()
            .trim()
            .lowercase(Locale.getDefault())

        val filtered = allBanks.filter { bank ->

            bank.name.lowercase(Locale.getDefault())
                .contains(keyword) ||

                    bank.address.lowercase(Locale.getDefault())
                        .contains(keyword) ||

                    bank.category.lowercase(Locale.getDefault())
                        .contains(keyword)
        }

        listLayout.removeAllViews()

        if (filtered.isEmpty()) {

            showEmptyState(
                "Lokasi tidak ditemukan",
                "Coba kata kunci lain atau cari lokasi terdekat kembali."
            )

            return
        }

        filtered.forEach { bank ->
            addBankCard(bank)
        }
    }

    // ==============================
    // EMPTY STATE
    // ==============================

    private fun showEmptyState(
        title: String,
        description: String
    ) {

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(22))
            background = roundedBackground(Color.WHITE, 18)
        }

        val icon = TextView(this).apply {
            text = "⌕"
            textSize = 32f
            setTextColor(0xFF829187.toInt())
        }

        val heading = TextView(this).apply {
            text = title
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(darkText)
            setPadding(0, dp(5), 0, dp(3))
        }

        val detail = TextView(this).apply {
            text = description
            textSize = 11f
            setTextColor(Color.GRAY)
        }

        card.addView(icon)
        card.addView(heading)
        card.addView(detail)

        listLayout.addView(
            card,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(118)
            )
        )
    }

    // ==============================
    // KARTU HASIL PENCARIAN
    // ==============================

    private fun addBankCard(bank: BankSampah) {

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = roundedBackground(Color.WHITE, 18)
        }

        val name = TextView(this).apply {
            text = "♻  ${bank.name}"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(darkText)
        }

        val category = TextView(this).apply {
            text = bank.category
            textSize = 10f
            setTextColor(green)
            setPadding(dp(9), dp(5), dp(9), dp(5))
            background = roundedBackground(
                0xFFEAF3ED.toInt(),
                20
            )
        }

        val address = TextView(this).apply {
            text = bank.address
            textSize = 11f
            setTextColor(0xFF758078.toInt())
            setPadding(0, dp(8), 0, dp(8))
        }

        val distance = TextView(this).apply {
            text = String.format(
                Locale.getDefault(),
                "⌖  Sekitar %.2f km dari kamu",
                bank.distance / 1000f
            )

            textSize = 11f
            setTextColor(green)
        }

        val button = TextView(this).apply {
            text = "Lihat Rute di Google Maps  →"
            textSize = 11f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = roundedBackground(green, 25)

            setOnClickListener {
                openGoogleMapsRoute(bank)
            }
        }

        card.addView(name)

        card.addView(
            category,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
            }
        )

        card.addView(address)
        card.addView(distance)

        card.addView(
            button,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(38)
            ).apply {
                topMargin = dp(12)
            }
        )

        listLayout.addView(
            card,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            }
        )
    }

    // ==============================
    // GOOGLE MAPS
    // ==============================

    private fun openGoogleMapsRoute(bank: BankSampah) {

        val destination =
            "${bank.latitude},${bank.longitude}"

        val uri = Uri.parse(
            "https://www.google.com/maps/dir/?api=1" +
                    "&destination=${Uri.encode(destination)}" +
                    "&travelmode=driving"
        )

        try {

            startActivity(
                Intent(Intent.ACTION_VIEW, uri)
            )

        } catch (_: Exception) {

            Toast.makeText(
                this,
                "Tidak dapat membuka Google Maps.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // ==============================
    // DESTROY
    // ==============================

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
