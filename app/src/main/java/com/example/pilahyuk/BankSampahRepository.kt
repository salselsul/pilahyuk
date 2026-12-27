package com.example.pilahyuk

import android.location.Location
import java.util.Locale

data class FacilityCategoryInfo(
    val label: String,
    val primaryHex: String,
    val bgHex: String,
    val iconEmoji: String,
    val iconRes: Int
)

data class BankFacility(
    val id: String,
    val name: String,
    val address: String,
    val category: String,
    val dotColorHex: String,
    val latitude: Double,
    val longitude: Double,
    val operatingHours: String,
    val contact: String,
    val statusText: String = "Buka Sekarang",
    val isOpenNow: Boolean = true,
    val acceptedCategories: String = "Organik, Anorganik, B3"
)

object BankSampahRepository {

    val defaultFacilities = listOf(
        BankFacility(
            id = "BS-0001",
            name = "Bank Sampah Induk Kota Bandung (Cab. Sadang Serang)",
            address = "Jl. Sadang Tengah No. 6, Sekeloa, Kec. Coblong, Kota Bandung 40133",
            category = "Bank Sampah",
            dotColorHex = "#1E7E53",
            latitude = -6.8864,
            longitude = 107.6186,
            operatingHours = "Senin–Jumat, 08.00–16.30",
            contact = "0859-2806-1940",
            statusText = "Buka Sekarang",
            isOpenNow = true,
            acceptedCategories = "Organik, Anorganik, B3"
        ),
        BankFacility(
            id = "BS-0002",
            name = "Bank Sampah Hijau Lestari",
            address = "Jl. Jurang Gg. Akinari, Kel. Pasteur, Kec. Sukajadi, Kota Bandung",
            category = "Bank Sampah",
            dotColorHex = "#1E7E53",
            latitude = -6.8920,
            longitude = 107.5980,
            operatingHours = "Hubungi pengelola di jam kerja",
            contact = "-",
            statusText = "Buka Sekarang",
            isOpenNow = true,
            acceptedCategories = "Anorganik, Plastik, Kertas"
        ),
        BankFacility(
            id = "BS-0003",
            name = "Bank Sampah Bumi Inspirasi",
            address = "Jl. Cisitu Indah VI No. 188, Dago, Kec. Coblong, Kota Bandung 40135",
            category = "Bank Sampah",
            dotColorHex = "#1E7E53",
            latitude = -6.8778,
            longitude = 107.6133,
            operatingHours = "Minggu, 12.30–14.30",
            contact = "(022) 2504040",
            statusText = "Buka Hari Minggu",
            isOpenNow = false,
            acceptedCategories = "Organik, Daur Ulang, Kompos"
        ),
        BankFacility(
            id = "BS-0004",
            name = "Bank Sampah Bersinar",
            address = "Jl. Terusan Bojongsoang No. 174A, Baleendah, Kab. Bandung 40375",
            category = "Bank Sampah",
            dotColorHex = "#1E7E53",
            latitude = -6.9745,
            longitude = 107.6321,
            operatingHours = "Senin–Jumat 08.00–16.00, Sabtu 08.00–14.00",
            contact = "0851-8686-1856",
            statusText = "Buka Sekarang",
            isOpenNow = true,
            acceptedCategories = "Organik, Anorganik, Residu"
        ),
        BankFacility(
            id = "BS-0005",
            name = "Bank Sampah Resik Babakan Sari",
            address = "Jl. Babakan Sari No. 64, Kec. Kiaracondong, Kota Bandung 40272",
            category = "Bank Sampah",
            dotColorHex = "#1E7E53",
            latitude = -6.9205,
            longitude = 107.6492,
            operatingHours = "Senin–Jumat, 09.00–16.00",
            contact = "0812-1063-5356",
            statusText = "Buka Sekarang",
            isOpenNow = true,
            acceptedCategories = "Anorganik, Kaca, Logam"
        ),
        BankFacility(
            id = "BS-0006",
            name = "TPS 3R Babakan Siliwangi",
            address = "Jl. Siliwangi No. 7, Sekeloa, Kec. Coblong, Kota Bandung 40132",
            category = "TPS",
            dotColorHex = "#D97706",
            latitude = -6.8845,
            longitude = 107.6112,
            operatingHours = "Setiap Hari, 06.00–17.00",
            contact = "-",
            statusText = "Buka Sekarang",
            isOpenNow = true,
            acceptedCategories = "Organik, Anorganik, Residu"
        ),
        BankFacility(
            id = "BS-0007",
            name = "Rumah Maggot Kang Pisman Coblong",
            address = "Jl. Coblong Raya No. 12, Kec. Coblong, Kota Bandung 40134",
            category = "Rumah Maggot",
            dotColorHex = "#15803D",
            latitude = -6.8830,
            longitude = 107.6160,
            operatingHours = "Senin–Sabtu, 08.00–15.00",
            contact = "0813-2211-4455",
            statusText = "Buka Sekarang",
            isOpenNow = true,
            acceptedCategories = "Sampah Dapur, Sisa Makanan"
        ),
        BankFacility(
            id = "BS-0008",
            name = "Pusat Daur Ulang (Recycling Center) Tamansari",
            address = "Jl. Tamansari No. 45, Dago, Kota Bandung 40116",
            category = "Daur Ulang",
            dotColorHex = "#1967D2",
            latitude = -6.8970,
            longitude = 107.6105,
            operatingHours = "Senin–Jumat, 08.00–16.00",
            contact = "(022) 4201234",
            statusText = "Buka Sekarang",
            isOpenNow = true,
            acceptedCategories = "Plastik, Kertas, Logam, Kaca"
        )
    )

    fun classifyFacility(name: String, tagsMap: Map<String, String> = emptyMap()): FacilityCategoryInfo {
        val lower = name.lowercase(Locale.ROOT)
        val amenity = tagsMap["amenity"]?.lowercase(Locale.ROOT).orEmpty()
        val recyclingType = tagsMap["recycling_type"]?.lowercase(Locale.ROOT).orEmpty()

        return when {
            lower.contains("maggot") || lower.contains("rumah maggot") ->
                FacilityCategoryInfo("Rumah Maggot", "#15803D", "#DCFCE7", "🐛", R.drawable.ic_edu_leaf)

            lower.contains("tps") || lower.contains("penampungan sementara") ||
                    amenity == "waste_transfer_station" || amenity == "waste_disposal" ->
                FacilityCategoryInfo("TPS", "#D97706", "#FEF3C7", "🗑️", R.drawable.ic_edu_trash)

            lower.contains("daur ulang") || lower.contains("recycling") ||
                    amenity == "recycling" || recyclingType == "centre" ->
                FacilityCategoryInfo("Daur Ulang", "#1967D2", "#E3F2FD", "🔄", R.drawable.ic_edu_recycle)

            else ->
                FacilityCategoryInfo("Bank Sampah", "#1E7E53", "#E3F7EC", "♻️", R.drawable.ic_edu_recycle)
        }
    }

    fun calculateDistanceKm(userLat: Double, userLon: Double, targetLat: Double, targetLon: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(userLat, userLon, targetLat, targetLon, results)
        return results[0] / 1000f
    }

    fun formatDistance(distanceKm: Float?): String {
        return if (distanceKm != null && distanceKm > 0) {
            if (distanceKm < 1.0f) {
                String.format(Locale.getDefault(), "⌖ %d m dari kamu", (distanceKm * 1000).toInt())
            } else {
                String.format(Locale.getDefault(), "⌖ %.1f km dari kamu", distanceKm)
            }
        } else {
            "📍 Lokasi Terdekat"
        }
    }

    fun formatDistanceShort(distanceKm: Float?): String {
        return if (distanceKm != null && distanceKm > 0) {
            if (distanceKm < 1.0f) {
                String.format(Locale.getDefault(), "%d m", (distanceKm * 1000).toInt())
            } else {
                String.format(Locale.getDefault(), "%.1f km", distanceKm)
            }
        } else {
            "Terdekat"
        }
    }
}
