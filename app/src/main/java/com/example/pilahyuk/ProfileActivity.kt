package com.example.pilahyuk

import android.content.Intent
import android.graphics.Color
import android.graphics.Outline
import android.os.Bundle
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.switchmaterial.SwitchMaterial
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

class ProfileActivity : AppCompatActivity() {

    private val preferences by lazy { ProfilePreferences.prefs(this) }

    private lateinit var avatarContainer: FrameLayout
    private lateinit var ivProfileAvatar: ImageView
    private lateinit var profileName: TextView
    private lateinit var profileEmail: TextView
    private lateinit var profileRoleBadge: TextView

    private lateinit var tvStatScanCount: TextView
    private lateinit var tvStatCategoryCount: TextView
    private lateinit var tvHistorySubtitle: TextView
    private lateinit var tvReminderStatus: TextView
    private lateinit var switchReminder: SwitchMaterial

    private val editProfileLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                renderProfile()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        bindViews()
        setupCircularAvatar(ivProfileAvatar)
        setupBottomNavigation()
        setupListeners()
        setupReminderToggle()

        renderProfile()
        renderStats()
        syncFromSupabaseIfNeeded()
    }

    private fun bindViews() {
        avatarContainer = findViewById(R.id.profileAvatarContainer)
        ivProfileAvatar = findViewById(R.id.ivProfileAvatar)
        profileName = findViewById(R.id.profileName)
        profileEmail = findViewById(R.id.profileEmail)
        profileRoleBadge = findViewById(R.id.profileRoleBadge)

        tvStatScanCount = findViewById(R.id.tvStatScanCount)
        tvStatCategoryCount = findViewById(R.id.tvStatCategoryCount)
        tvHistorySubtitle = findViewById(R.id.tvHistorySubtitle)
        tvReminderStatus = findViewById(R.id.tvReminderStatus)
        switchReminder = findViewById(R.id.switchReminder)
    }

    private fun setupCircularAvatar(imageView: ImageView) {
        imageView.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setOval(0, 0, view.width, view.height)
            }
        }
        imageView.clipToOutline = true
    }

    private fun setupListeners() {
        val openEdit = View.OnClickListener {
            editProfileLauncher.launch(Intent(this, EditProfileActivity::class.java))
        }

        findViewById<View>(R.id.btnHeaderEdit).setOnClickListener(openEdit)
        findViewById<View>(R.id.menuEditProfile).setOnClickListener(openEdit)
        avatarContainer.setOnClickListener(openEdit)

        val openHistory = View.OnClickListener {
            startActivity(Intent(this, ScanHistoryActivity::class.java))
        }

        findViewById<View>(R.id.menuScanHistory).setOnClickListener(openHistory)
        findViewById<View>(R.id.statScanHistory).setOnClickListener(openHistory)

        findViewById<View>(R.id.statCategoryDipilah).setOnClickListener(openHistory)

        findViewById<View>(R.id.menuAbout).setOnClickListener {
            showAboutBottomSheet()
        }

        findViewById<View>(R.id.menuSwitchAccount).setOnClickListener {
            navigateToAuth()
        }

        findViewById<View>(R.id.menuLogout).setOnClickListener {
            confirmLogout()
        }
    }

    private fun setupReminderToggle() {
        val enabled = ProfilePreferences.isReminderEnabled(preferences)
        switchReminder.isChecked = enabled
        updateReminderStatusText(enabled)

        switchReminder.setOnCheckedChangeListener { _, isChecked ->
            ProfilePreferences.setReminderEnabled(preferences, isChecked)
            updateReminderStatusText(isChecked)
        }

        findViewById<View>(R.id.menuReminder).setOnClickListener {
            switchReminder.toggle()
        }
    }

    private fun updateReminderStatusText(enabled: Boolean) {
        tvReminderStatus.text = if (enabled) "Aktif" else "Nonaktif"
        tvReminderStatus.setTextColor(
            if (enabled) Color.parseColor("#1F6F54")
            else Color.parseColor("#728279")
        )
    }

    private fun renderProfile() {
        val user = SupabaseClient.client.auth.currentSessionOrNull()?.user
        val localName = ProfilePreferences.getFullName(preferences)
        val localEmail = ProfilePreferences.getEmail(preferences)
        val role = ProfilePreferences.getRole(preferences)
        val avatarKey = ProfilePreferences.getAvatarName(preferences)

        val displayName = when {
            localName.isNotBlank() -> localName
            user != null -> user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: "Pengguna PilahYuk"
            else -> "Pengguna Tamu"
        }

        val displayEmail = when {
            localEmail.isNotBlank() -> localEmail
            user != null -> user.email.orEmpty().ifBlank { "akun@pilahyuk.id" }
            else -> "tamu@pilahyuk.id"
        }

        profileName.text = displayName
        profileEmail.text = displayEmail
        profileRoleBadge.text = role
        ivProfileAvatar.setImageResource(ProfilePreferences.resolveAvatarRes(avatarKey))
    }

    private fun renderStats() {
        val historyItems = ProfilePreferences.getScanHistory(preferences)
        val historyCount = historyItems.size
        tvStatScanCount.text = historyCount.toString()

        val distinctCategories = historyItems.mapNotNull { item ->
            when {
                item.categoryCode == "KTG-01" || item.categoryLabel.equals("Organik", ignoreCase = true) || item.categoryKey == "organic" -> "KTG-01"
                item.categoryCode == "KTG-02" || item.categoryLabel.equals("Anorganik", ignoreCase = true) || item.categoryKey == "plastic" -> "KTG-02"
                item.categoryCode == "KTG-03" || item.categoryLabel.equals("B3", ignoreCase = true) -> "KTG-03"
                item.categoryCode == "KTG-04" || item.categoryLabel.equals("Residu", ignoreCase = true) || item.categoryKey == "residual" -> "KTG-04"
                item.categoryCode.isNotBlank() -> item.categoryCode
                else -> null
            }
        }.distinct().filter { it in listOf("KTG-01", "KTG-02", "KTG-03", "KTG-04") }.size

        tvStatCategoryCount.text = "$distinctCategories/4"

        tvHistorySubtitle.text = if (historyCount == 0) {
            "Belum ada riwayat scan"
        } else {
            "$historyCount hasil scan tersimpan"
        }
    }

    private fun syncFromSupabaseIfNeeded() {
        val hasLocalName = ProfilePreferences.getFullName(preferences).isNotBlank()
        val hasLocalEmail = ProfilePreferences.getEmail(preferences).isNotBlank()
        if (hasLocalName && hasLocalEmail) return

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
                    ?: "Pengguna PilahYuk"

                val remoteEmail = profile?.get("email")?.jsonPrimitive?.contentOrNull
                    ?.takeIf { it.isNotBlank() }
                    ?: user.email.orEmpty()

                val nameToSave = if (hasLocalName) ProfilePreferences.getFullName(preferences) else remoteName
                val emailToSave = if (hasLocalEmail) ProfilePreferences.getEmail(preferences) else remoteEmail

                ProfilePreferences.saveProfile(
                    prefs = preferences,
                    fullName = nameToSave,
                    email = emailToSave,
                    role = ProfilePreferences.getRole(preferences),
                    avatarName = ProfilePreferences.getAvatarName(preferences)
                )

                renderProfile()
            } catch (_: Exception) {
                // Keep local profile data cleanly if network/Supabase is unavailable
            }
        }
    }

    private fun showAboutBottomSheet() {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_about_pilahyuk, null)
        dialog.setContentView(view)
        dialog.setCanceledOnTouchOutside(true)

        val bottomSheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        bottomSheet?.setBackgroundColor(Color.TRANSPARENT)

        view.findViewById<ImageButton>(R.id.btnCloseAbout).setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle("Keluar Akun")
            .setMessage("Apakah kamu yakin ingin keluar dari akun PilahYuk?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Keluar") { _, _ ->
                lifecycleScope.launch {
                    try {
                        val session = SupabaseClient.client.auth.currentSessionOrNull()
                        if (session != null) {
                            SupabaseClient.client.auth.signOut()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(
                            this@ProfileActivity,
                            "Sesi lokal ditutup (${e.message ?: "offline"})",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    navigateToAuth(clearTask = true)
                }
            }
            .show()
    }

    private fun navigateToAuth(clearTask: Boolean = false) {
        val intent = Intent(this, AuthActivity::class.java)
        if (clearTask) {
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        if (clearTask) {
            finish()
        }
    }

    private fun setupBottomNavigation() {
        BottomNavigationHelper.setup(this, MainTab.PROFILE)
    }

    override fun onResume() {
        super.onResume()
        renderProfile()
        renderStats()
    }
}
