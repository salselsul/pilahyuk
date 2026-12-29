package com.example.pilahyuk

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class AvatarOption(
    val key: String,
    val label: String,
    @DrawableRes val resId: Int
)

data class ScanHistoryItem(
    val id: String,
    val itemName: String,
    val timestamp: String,
    val categoryCode: String,
    val categoryLabel: String,
    val categoryKey: String,
    val confidencePercent: Int,
    val imageResName: String,
    val imagePath: String = ""
)

object ProfilePreferences {

    const val PREFS_NAME = "PilahYukSettings"

    const val KEY_FULL_NAME = "profile_full_name"
    const val KEY_EMAIL = "profile_email"
    const val KEY_ROLE = "profile_role"
    const val KEY_AVATAR_NAME = "profile_avatar"
    const val KEY_IMAGE_URI = "profile_image_uri"
    const val KEY_REMINDER_ENABLED = "notification_reminder_enabled"
    const val KEY_UNREAD_NOTIF_COUNT = "unread_notification_count"
    const val KEY_SCAN_HISTORY = "scan_history_json"
    const val KEY_HISTORY_INITIALIZED = "scan_history_initialized"

    const val DEFAULT_BANK_SAMPAH_COUNT = 5
    const val DEFAULT_ROLE = "Pengguna Umum"
    const val DEFAULT_AVATAR_NAME = "avatar_bumi"

    val AVATAR_OPTIONS = listOf(
        AvatarOption("avatar_bumi", "Bumi", R.drawable.avatar_bumi),
        AvatarOption("avatar_kaca", "Kaca", R.drawable.avatar_kaca),
        AvatarOption("avatar_recycle", "Recycle", R.drawable.avatar_recycle),
        AvatarOption("avatar_kertas", "Kertas", R.drawable.avatar_kertas),
        AvatarOption("avatar_organik", "Organik", R.drawable.avatar_organik),
        AvatarOption("avatar_plastik", "Plastik", R.drawable.avatar_plastik)
    )

    val ROLE_OPTIONS = listOf(
        "Anak Kos",
        "Ibu Rumah Tangga",
        "Pengguna Umum"
    )

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @DrawableRes
    fun resolveAvatarRes(avatarKey: String?): Int {
        return AVATAR_OPTIONS.firstOrNull { it.key == avatarKey }?.resId
            ?: R.drawable.avatar_bumi
    }

    fun getFullName(prefs: SharedPreferences): String =
        prefs.getString(KEY_FULL_NAME, null)?.takeIf { it.isNotBlank() } ?: ""

    fun getEmail(prefs: SharedPreferences): String =
        prefs.getString(KEY_EMAIL, null)?.takeIf { it.isNotBlank() } ?: ""

    fun getRole(prefs: SharedPreferences): String =
        prefs.getString(KEY_ROLE, DEFAULT_ROLE)?.takeIf { it.isNotBlank() } ?: DEFAULT_ROLE

    fun getAvatarName(prefs: SharedPreferences): String {
        val saved = prefs.getString(KEY_AVATAR_NAME, DEFAULT_AVATAR_NAME)
        return if (AVATAR_OPTIONS.any { it.key == saved }) saved!! else DEFAULT_AVATAR_NAME
    }

    fun isReminderEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_REMINDER_ENABLED, true)

    fun setReminderEnabled(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REMINDER_ENABLED, enabled).apply()
    }

    fun getUnreadNotifCount(prefs: SharedPreferences): Int =
        prefs.getInt(KEY_UNREAD_NOTIF_COUNT, 2)

    fun setUnreadNotifCount(prefs: SharedPreferences, count: Int) {
        prefs.edit().putInt(KEY_UNREAD_NOTIF_COUNT, count).apply()
    }

    fun saveProfile(
        prefs: SharedPreferences,
        fullName: String,
        email: String,
        role: String,
        avatarName: String
    ) {
        val validAvatar = if (AVATAR_OPTIONS.any { it.key == avatarName }) {
            avatarName
        } else {
            DEFAULT_AVATAR_NAME
        }

        prefs.edit()
            .putString(KEY_FULL_NAME, fullName.trim())
            .putString(KEY_EMAIL, email.trim())
            .putString(KEY_ROLE, role.ifBlank { DEFAULT_ROLE })
            .putString(KEY_AVATAR_NAME, validAvatar)
            .remove(KEY_IMAGE_URI)
            .apply()
    }

    fun getScanHistory(prefs: SharedPreferences): List<ScanHistoryItem> {
        ensureSeededHistory(prefs)
        val raw = prefs.getString(KEY_SCAN_HISTORY, "[]") ?: "[]"
        val result = mutableListOf<ScanHistoryItem>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                result.add(
                    ScanHistoryItem(
                        id = obj.optString("id", "scan-$i"),
                        itemName = obj.optString("itemName", "Sampah"),
                        timestamp = obj.optString("timestamp", "-"),
                        categoryCode = obj.optString("categoryCode", "KTG-04"),
                        categoryLabel = obj.optString("categoryLabel", "Residu"),
                        categoryKey = obj.optString("categoryKey", "residual"),
                        confidencePercent = obj.optInt("confidencePercent", 0),
                        imageResName = obj.optString("imageResName", "img_residu"),
                        imagePath = obj.optString("imagePath", "")
                    )
                )
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return result
    }

    fun addScanHistoryItem(prefs: SharedPreferences, item: ScanHistoryItem) {
        ensureSeededHistory(prefs)
        val raw = prefs.getString(KEY_SCAN_HISTORY, "[]") ?: "[]"
        val updated = JSONArray()

        updated.put(
            JSONObject().apply {
                put("id", item.id)
                put("itemName", item.itemName)
                put("timestamp", item.timestamp)
                put("categoryCode", item.categoryCode)
                put("categoryLabel", item.categoryLabel)
                put("categoryKey", item.categoryKey)
                put("confidencePercent", item.confidencePercent)
                put("imageResName", item.imageResName)
                put("imagePath", item.imagePath)
            }
        )

        try {
            val existing = JSONArray(raw)
            for (i in 0 until existing.length()) {
                val obj = existing.optJSONObject(i) ?: continue
                updated.put(obj)
            }
        } catch (_: Exception) {
            // Keep only the newly saved item if stored JSON was malformed
        }

        prefs.edit()
            .putBoolean(KEY_HISTORY_INITIALIZED, true)
            .putString(KEY_SCAN_HISTORY, updated.toString())
            .apply()
    }

    fun saveScanThumbnail(context: Context, id: String, bitmap: Bitmap): String {
        return try {
            val dir = File(context.filesDir, "scan_history").apply {
                if (!exists()) mkdirs()
            }
            val file = File(dir, "$id.jpg")
            val maxDim = 256
            val scale = minOf(
                1f,
                maxDim.toFloat() / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1)
            )
            val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
            val thumbnail = if (scale < 1f) {
                Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
            } else {
                bitmap
            }
            FileOutputStream(file).use { out ->
                thumbnail.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            file.absolutePath
        } catch (_: Exception) {
            ""
        }
    }

    fun removeScanHistoryItem(prefs: SharedPreferences, itemId: String) {
        ensureSeededHistory(prefs)
        val raw = prefs.getString(KEY_SCAN_HISTORY, "[]") ?: "[]"
        val updated = JSONArray()
        try {
            val existing = JSONArray(raw)
            for (i in 0 until existing.length()) {
                val obj = existing.optJSONObject(i) ?: continue
                if (obj.optString("id") == itemId) {
                    val savedPath = obj.optString("imagePath", "")
                    if (savedPath.isNotBlank()) {
                        try {
                            File(savedPath).delete()
                        } catch (_: Exception) {
                        }
                    }
                    continue
                }
                updated.put(obj)
            }
        } catch (_: Exception) {
            return
        }

        prefs.edit()
            .putBoolean(KEY_HISTORY_INITIALIZED, true)
            .putString(KEY_SCAN_HISTORY, updated.toString())
            .apply()
    }

    fun clearScanHistory(prefs: SharedPreferences) {
        prefs.edit()
            .putBoolean(KEY_HISTORY_INITIALIZED, true)
            .putString(KEY_SCAN_HISTORY, "[]")
            .apply()
    }

    private fun ensureSeededHistory(prefs: SharedPreferences) {
        if (prefs.getBoolean(KEY_HISTORY_INITIALIZED, false)) return

        val seedItems = listOf(
            ScanHistoryItem(
                id = "seed-1",
                itemName = "Botol Plastik",
                timestamp = "Hari ini, 10:24",
                categoryCode = "KTG-02",
                categoryLabel = "Anorganik",
                categoryKey = "plastic",
                confidencePercent = 96,
                imageResName = "scan_item_botol_plastik"
            ),
            ScanHistoryItem(
                id = "seed-2",
                itemName = "Kulit Buah",
                timestamp = "Hari ini, 08:15",
                categoryCode = "KTG-01",
                categoryLabel = "Organik",
                categoryKey = "organic",
                confidencePercent = 94,
                imageResName = "scan_item_kulit_buah"
            ),
            ScanHistoryItem(
                id = "seed-3",
                itemName = "Baterai Bekas",
                timestamp = "Kemarin, 19:40",
                categoryCode = "KTG-03",
                categoryLabel = "B3",
                categoryKey = "residual",
                confidencePercent = 91,
                imageResName = "scan_item_baterai_bekas"
            )
        )

        val array = JSONArray()
        for (item in seedItems) {
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("itemName", item.itemName)
                    put("timestamp", item.timestamp)
                    put("categoryCode", item.categoryCode)
                    put("categoryLabel", item.categoryLabel)
                    put("categoryKey", item.categoryKey)
                    put("confidencePercent", item.confidencePercent)
                    put("imageResName", item.imageResName)
                }
            )
        }

        prefs.edit()
            .putBoolean(KEY_HISTORY_INITIALIZED, true)
            .putString(KEY_SCAN_HISTORY, array.toString())
            .apply()
    }
}
