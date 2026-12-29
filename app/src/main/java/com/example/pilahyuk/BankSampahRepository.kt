package com.example.pilahyuk

import android.location.Location
import java.util.Calendar
import java.util.Locale

data class FacilityCategoryInfo(
    val label: String,
    val primaryHex: String,
    val bgHex: String,
    val iconRes: Int
)

data class DayHours(
    val day: String,
    val hours: String,
    val isClosed: Boolean = false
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
    val statusText: String = "",
    val isOpenNow: Boolean? = null,
    val acceptedCategories: String = "Organik, Anorganik",
    val weeklyHours: List<DayHours>? = null
)

object BankSampahRepository {

    var cachedFacilities: List<BankFacility>? = null

    fun getFacilities(userLocation: Location?): List<BankFacility> {
        val baseList = cachedFacilities ?: defaultFacilities
        return if (userLocation != null) {
            baseList.sortedBy {
                calculateDistanceKm(userLocation.latitude, userLocation.longitude, it.latitude, it.longitude)
            }
        } else {
            baseList
        }
    }

    val DAY_NAMES = listOf(
        "Minggu",
        "Senin",
        "Selasa",
        "Rabu",
        "Kamis",
        "Jumat",
        "Sabtu"
    )

    private val TPS_REGEX = Regex("""\btps\b|\btps\s*3r\b|tempat penampungan sementara""", RegexOption.IGNORE_CASE)

    /**
     * Strictly 5 verified Bandung Bank Sampah entries used ONLY as offline / permission-denied fallback.
     */
    val defaultFacilities = listOf(
        BankFacility(
            id = "BS-0001",
            name = "Bank Sampah Induk Kota Bandung (Cab. Sadang Serang)",
            address = "Jl. Sadang Tengah No. 6, Sekeloa, Kec. Coblong, Kota Bandung 40133",
            category = "Bank Sampah",
            dotColorHex = "#1E7E53",
            latitude = -6.8864,
            longitude = 107.6186,
            operatingHours = "Senin–Jumat, 08:00 - 16:30 (WIB)",
            contact = "0859-2806-1940",
            acceptedCategories = "Organik, Anorganik, B3",
            weeklyHours = buildWeeklyHours(
                sunday = closed("Minggu"),
                monday = open("Senin", "08:00 - 16:30 (WIB)"),
                tuesday = open("Selasa", "08:00 - 16:30 (WIB)"),
                wednesday = open("Rabu", "08:00 - 16:30 (WIB)"),
                thursday = open("Kamis", "08:00 - 16:30 (WIB)"),
                friday = open("Jumat", "08:00 - 16:30 (WIB)"),
                saturday = closed("Sabtu")
            )
        ),
        BankFacility(
            id = "BS-0002",
            name = "Bank Sampah Hijau Lestari",
            address = "Jl. Jurang Gg. Akinari, Kel. Pasteur, Kec. Sukajadi, Kota Bandung 40161",
            category = "Bank Sampah",
            dotColorHex = "#1E7E53",
            latitude = -6.8920,
            longitude = 107.5980,
            operatingHours = "Senin–Sabtu, 08:00 - 16:00 (WIB)",
            contact = "0813-2211-9876",
            acceptedCategories = "Anorganik, Plastik, Kertas",
            weeklyHours = buildWeeklyHours(
                sunday = closed("Minggu"),
                monday = open("Senin", "08:00 - 16:00 (WIB)"),
                tuesday = open("Selasa", "08:00 - 16:00 (WIB)"),
                wednesday = open("Rabu", "08:00 - 16:00 (WIB)"),
                thursday = open("Kamis", "08:00 - 16:00 (WIB)"),
                friday = open("Jumat", "08:00 - 16:00 (WIB)"),
                saturday = open("Sabtu", "08:00 - 16:00 (WIB)")
            )
        ),
        BankFacility(
            id = "BS-0003",
            name = "Bank Sampah Bumi Inspirasi",
            address = "Jl. Cisitu Indah VI No. 188, Dago, Kec. Coblong, Kota Bandung 40135",
            category = "Bank Sampah",
            dotColorHex = "#1E7E53",
            latitude = -6.8778,
            longitude = 107.6133,
            operatingHours = "Minggu, 12:30 - 14:30 (WIB)",
            contact = "(022) 2504040",
            acceptedCategories = "Organik, Anorganik",
            weeklyHours = buildWeeklyHours(
                sunday = open("Minggu", "12:30 - 14:30 (WIB)"),
                monday = closed("Senin"),
                tuesday = closed("Selasa"),
                wednesday = closed("Rabu"),
                thursday = closed("Kamis"),
                friday = closed("Jumat"),
                saturday = closed("Sabtu")
            )
        ),
        BankFacility(
            id = "BS-0004",
            name = "Bank Sampah Bersinar",
            address = "Jl. Terusan Bojongsoang No. 174A, Baleendah, Kab. Bandung 40375",
            category = "Bank Sampah",
            dotColorHex = "#1E7E53",
            latitude = -6.9745,
            longitude = 107.6321,
            operatingHours = "Senin–Jumat 08:00 - 16:00, Sabtu 08:00 - 14:00 (WIB)",
            contact = "0851-8686-1856",
            acceptedCategories = "Organik, Anorganik, Residu",
            weeklyHours = buildWeeklyHours(
                sunday = closed("Minggu"),
                monday = open("Senin", "08:00 - 16:00 (WIB)"),
                tuesday = open("Selasa", "08:00 - 16:00 (WIB)"),
                wednesday = open("Rabu", "08:00 - 16:00 (WIB)"),
                thursday = open("Kamis", "08:00 - 16:00 (WIB)"),
                friday = open("Jumat", "08:00 - 16:00 (WIB)"),
                saturday = open("Sabtu", "08:00 - 14:00 (WIB)")
            )
        ),
        BankFacility(
            id = "BS-0005",
            name = "Bank Sampah Resik Babakan Sari",
            address = "Jl. Babakan Sari No. 64, Kec. Kiaracondong, Kota Bandung 40272",
            category = "Bank Sampah",
            dotColorHex = "#1E7E53",
            latitude = -6.9205,
            longitude = 107.6492,
            operatingHours = "Senin–Jumat, 09:00 - 16:00 (WIB)",
            contact = "0812-1063-5356",
            acceptedCategories = "Anorganik, Kaca, Logam",
            weeklyHours = buildWeeklyHours(
                sunday = closed("Minggu"),
                monday = open("Senin", "09:00 - 16:00 (WIB)"),
                tuesday = open("Selasa", "09:00 - 16:00 (WIB)"),
                wednesday = open("Rabu", "09:00 - 16:00 (WIB)"),
                thursday = open("Kamis", "09:00 - 16:00 (WIB)"),
                friday = open("Jumat", "09:00 - 16:00 (WIB)"),
                saturday = closed("Sabtu")
            )
        )
    )

    private fun open(day: String, hours: String) = DayHours(day, hours, isClosed = false)
    private fun closed(day: String) = DayHours(day, "Tutup", isClosed = true)

    private fun buildWeeklyHours(
        sunday: DayHours,
        monday: DayHours,
        tuesday: DayHours,
        wednesday: DayHours,
        thursday: DayHours,
        friday: DayHours,
        saturday: DayHours
    ): List<DayHours> = listOf(sunday, monday, tuesday, wednesday, thursday, friday, saturday)

    /**
     * Accepts ONLY named facilities matching:
     * 1) Rumah Maggot ("rumah maggot", "maggot")
     * 2) TPS ("tps", "tempat penampungan sementara", "bak sampah", "tempat pemilah", "rumah pilah")
     * 3) Bank Sampah ("bank sampah")
     * Returns null for generic/unnamed/other places so they are dropped.
     */
    fun classifyStrictFacility(name: String): FacilityCategoryInfo? {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)) return null
        val lower = trimmed.lowercase(Locale.ROOT)

        if (lower == "fasilitas pengelolaan sampah" || lower == "tempat sampah") return null

        return when {
            lower.contains("rumah maggot") || lower.contains("maggot") ->
                FacilityCategoryInfo("Rumah Maggot", "#15803D", "#DCFCE7", R.drawable.ic_edu_leaf)

            lower.contains("bank sampah") ->
                FacilityCategoryInfo("Bank Sampah", "#1E7E53", "#E3F7EC", R.drawable.ic_edu_recycle)

            lower.contains("tps") || lower.contains("tempat penampungan sementara") ||
            lower.contains("bak sampah") || lower.contains("tempat pemilah") || lower.contains("rumah pilah") ->
                FacilityCategoryInfo("TPS", "#D97706", "#FEF3C7", R.drawable.ic_edu_trash)

            else -> null
        }
    }

    /**
     * Deduplicates facilities by place ID or normalized name within 100m.
     * Keeps entry with the highest quality information (address / weekly hours).
     */
    fun deduplicateFacilities(facilities: List<BankFacility>): List<BankFacility> {
        val result = mutableListOf<BankFacility>()
        for (fac in facilities) {
            val existingIndex = result.indexOfFirst { existing ->
                val sameId = existing.id.isNotBlank() && fac.id.isNotBlank() && existing.id == fac.id
                val normName1 = existing.name.lowercase(Locale.ROOT).replace(Regex("""\s+"""), " ").trim()
                val normName2 = fac.name.lowercase(Locale.ROOT).replace(Regex("""\s+"""), " ").trim()
                val sameName = normName1 == normName2

                val distMeters = calculateDistanceKm(
                    existing.latitude, existing.longitude,
                    fac.latitude, fac.longitude
                ) * 1000f

                sameId || (sameName && distMeters < 100f) || (distMeters < 30f && (normName1.contains(normName2) || normName2.contains(normName1)))
            }

            if (existingIndex == -1) {
                result.add(fac)
            } else {
                val existing = result[existingIndex]
                val existingScore = (if (existing.address.isNotBlank()) 2 else 0) + (if (existing.weeklyHours != null) 3 else 0) + (if (existing.contact != "-") 1 else 0)
                val facScore = (if (fac.address.isNotBlank()) 2 else 0) + (if (fac.weeklyHours != null) 3 else 0) + (if (fac.contact != "-") 1 else 0)

                if (facScore > existingScore) {
                    result[existingIndex] = fac
                }
            }
        }
        return result
    }

    /**
     * Parses common OSM `opening_hours` strings into a 7-day list ordered:
     * Minggu (0), Senin (1), Selasa (2), Rabu (3), Kamis (4), Jumat (5), Sabtu (6).
     * Returns null when hours are missing or unparseable (never invents fake hours).
     */
    fun parseOpeningHoursToWeekly(raw: String?): List<DayHours>? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty() || text.equals("null", ignoreCase = true)) return null

        if (text.equals("24/7", ignoreCase = true)) {
            return DAY_NAMES.map { DayHours(it, "Buka 24 jam", isClosed = false) }
        }

        val dayTokens = mapOf(
            "su" to 0, "sun" to 0,
            "mo" to 1, "mon" to 1,
            "tu" to 2, "tue" to 2,
            "we" to 3, "wed" to 3,
            "th" to 4, "thu" to 4,
            "fr" to 5, "fri" to 5,
            "sa" to 6, "sat" to 6
        )

        val slots = arrayOfNulls<String>(7)
        var parsedAny = false

        val timeRegex = Regex("""(\d{1,2}):(\d{2})\s*-\s*(\d{1,2}):(\d{2})""")
        val ruleRegex = Regex("""([A-Za-z,\-\s]+?)\s+((?:off|closed|\d{1,2}:\d{2}\s*-\s*\d{1,2}:\d{2}(?:\s*,\s*\d{1,2}:\d{2}\s*-\s*\d{1,2}:\d{2})*))""", RegexOption.IGNORE_CASE)

        val rules = text.split(";").map { it.trim() }.filter { it.isNotEmpty() }
        for (rule in rules) {
            val match = ruleRegex.matchEntire(rule) ?: continue
            val daysPart = match.groupValues[1].trim().lowercase(Locale.ROOT)
            val timePart = match.groupValues[2].trim().lowercase(Locale.ROOT)

            val formattedTime = when {
                timePart == "off" || timePart == "closed" -> "Tutup"
                timePart == "00:00-24:00" || timePart == "00:00-23:59" -> "Buka 24 jam"
                else -> {
                    val tm = timeRegex.find(timePart) ?: continue
                    val sh = tm.groupValues[1].padStart(2, '0')
                    val sm = tm.groupValues[2]
                    val eh = tm.groupValues[3].padStart(2, '0')
                    val em = tm.groupValues[4]
                    "$sh:$sm - $eh:$em (WIB)"
                }
            }

            val dayGroups = daysPart.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            for (group in dayGroups) {
                if (group.contains("-")) {
                    val bounds = group.split("-").map { it.trim() }
                    val start = dayTokens[bounds.getOrNull(0)] ?: continue
                    val end = dayTokens[bounds.getOrNull(1)] ?: continue
                    var idx = start
                    while (true) {
                        slots[idx] = formattedTime
                        parsedAny = true
                        if (idx == end) break
                        idx = (idx + 1) % 7
                    }
                } else {
                    val idx = dayTokens[group] ?: continue
                    slots[idx] = formattedTime
                    parsedAny = true
                }
            }
        }

        if (!parsedAny) {
            // Single time range without explicit day prefix applies to all 7 days only if strictly HH:mm-HH:mm
            val simple = timeRegex.matchEntire(text) ?: return null
            val sh = simple.groupValues[1].padStart(2, '0')
            val sm = simple.groupValues[2]
            val eh = simple.groupValues[3].padStart(2, '0')
            val em = simple.groupValues[4]
            val label = if (sh == "00" && sm == "00" && (eh == "24" || (eh == "23" && em == "59"))) {
                "Buka 24 jam"
            } else {
                "$sh:$sm - $eh:$em (WIB)"
            }
            return DAY_NAMES.map { DayHours(it, label, isClosed = false) }
        }

        return DAY_NAMES.mapIndexed { index, name ->
            val value = slots[index]
            if (value == null || value == "Tutup") {
                DayHours(name, "Tutup", isClosed = true)
            } else {
                DayHours(name, value, isClosed = false)
            }
        }
    }

    /**
     * Index 0 = Minggu ... 6 = Sabtu matching DAY_NAMES.
     */
    fun todayDayIndex(): Int {
        return Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1
    }

    fun isOpenToday(weeklyHours: List<DayHours>?): Boolean? {
        if (weeklyHours == null || weeklyHours.size != 7) return null
        val today = weeklyHours[todayDayIndex()]
        if (today.isClosed) return false
        if (today.hours.contains("24 jam", ignoreCase = true)) return true
        return true
    }

    fun calculateDistanceKm(userLat: Double, userLon: Double, targetLat: Double, targetLon: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(userLat, userLon, targetLat, targetLon, results)
        return results[0] / 1000f
    }

    fun formatDistance(distanceKm: Float?): String {
        return if (distanceKm != null && distanceKm >= 0f) {
            if (distanceKm < 1.0f) {
                String.format(Locale.getDefault(), "%d m dari lokasi kamu", (distanceKm * 1000).toInt())
            } else {
                String.format(Locale.getDefault(), "%.1f km dari lokasi kamu", distanceKm)
            }
        } else {
            "Aktifkan lokasi untuk jarak terdekat"
        }
    }

    fun formatDistanceShort(distanceKm: Float?): String {
        return if (distanceKm != null && distanceKm >= 0f) {
            if (distanceKm < 1.0f) {
                String.format(Locale.getDefault(), "%d m", (distanceKm * 1000).toInt())
            } else {
                String.format(Locale.getDefault(), "%.1f km", distanceKm)
            }
        } else {
            ""
        }
    }
}
