package com.example.pilahyuk

import android.graphics.Color
import android.graphics.Outline
import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class EditProfileActivity : AppCompatActivity() {

    private val preferences by lazy { ProfilePreferences.prefs(this) }

    private lateinit var ivPreviewAvatar: ImageView
    private lateinit var avatarGrid: GridLayout
    private lateinit var etFullName: EditText
    private lateinit var etEmail: EditText
    private lateinit var btnSaveEdit: TextView

    private lateinit var roleViews: Map<String, TextView>

    private var selectedAvatarKey: String = ProfilePreferences.DEFAULT_AVATAR_NAME
    private var selectedRole: String = ProfilePreferences.DEFAULT_ROLE
    private var isSaving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        bindViews()
        clipAsCircle(ivPreviewAvatar)
        loadInitialValues()
        renderAvatarGrid()
        setupRoleSelector()
        setupListeners()
        updateAvatarPreview()
    }

    private fun bindViews() {
        ivPreviewAvatar = findViewById(R.id.ivPreviewAvatar)
        avatarGrid = findViewById(R.id.avatarGrid)
        etFullName = findViewById(R.id.etFullName)
        etEmail = findViewById(R.id.etEmail)
        btnSaveEdit = findViewById(R.id.btnSaveEdit)

        roleViews = mapOf(
            "Anak Kos" to findViewById(R.id.roleAnakKos),
            "Ibu Rumah Tangga" to findViewById(R.id.roleIbuRumahTangga),
            "Pengguna Umum" to findViewById(R.id.rolePenggunaUmum)
        )
    }

    private fun clipAsCircle(imageView: ImageView) {
        imageView.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setOval(0, 0, view.width, view.height)
            }
        }
        imageView.clipToOutline = true
    }

    private fun loadInitialValues() {
        val user = SupabaseClient.client.auth.currentSessionOrNull()?.user
        val localName = ProfilePreferences.getFullName(preferences)
        val localEmail = ProfilePreferences.getEmail(preferences)

        val initialName = when {
            localName.isNotBlank() -> localName
            user != null -> user.email?.substringBefore("@").orEmpty()
            else -> "Pengguna Tamu"
        }

        val initialEmail = when {
            localEmail.isNotBlank() -> localEmail
            user != null -> user.email.orEmpty()
            else -> "tamu@pilahyuk.id"
        }

        selectedRole = ProfilePreferences.getRole(preferences)
        selectedAvatarKey = ProfilePreferences.getAvatarName(preferences)

        etFullName.setText(initialName)
        etFullName.setSelection(initialName.length)
        etEmail.setText(initialEmail)
    }

    private fun renderAvatarGrid() {
        avatarGrid.removeAllViews()
        val inflater = LayoutInflater.from(this)

        ProfilePreferences.AVATAR_OPTIONS.forEachIndexed { index, option ->
            val itemView = inflater.inflate(R.layout.item_avatar_option, avatarGrid, false)

            val row = index / 3
            val col = index % 3
            val params = GridLayout.LayoutParams(
                GridLayout.spec(row, 1f),
                GridLayout.spec(col, 1f)
            ).apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
            }
            itemView.layoutParams = params

            val ringContainer = itemView.findViewById<FrameLayout>(R.id.avatarRingContainer)
            val ivOption = itemView.findViewById<ImageView>(R.id.ivAvatarOption)
            val checkBadge = itemView.findViewById<FrameLayout>(R.id.avatarCheckBadge)
            val tvLabel = itemView.findViewById<TextView>(R.id.tvAvatarOptionLabel)

            ivOption.setImageResource(option.resId)
            clipAsCircle(ivOption)
            tvLabel.text = option.label

            val isSelected = option.key == selectedAvatarKey
            if (isSelected) {
                ringContainer.setBackgroundResource(R.drawable.bg_profile_avatar_selected_ring)
                checkBadge.visibility = View.VISIBLE
                tvLabel.setTextColor(Color.parseColor("#1F6F54"))
            } else {
                ringContainer.setBackgroundResource(R.drawable.bg_profile_avatar_unselected_ring)
                checkBadge.visibility = View.GONE
                tvLabel.setTextColor(Color.parseColor("#5D6F65"))
            }

            itemView.setOnClickListener {
                if (selectedAvatarKey != option.key) {
                    selectedAvatarKey = option.key
                    updateAvatarPreview()
                    renderAvatarGrid()
                }
            }

            avatarGrid.addView(itemView)
        }
    }

    private fun setupRoleSelector() {
        roleViews.forEach { (role, view) ->
            view.setOnClickListener {
                selectedRole = role
                renderRoleSelection()
            }
        }
        renderRoleSelection()
    }

    private fun renderRoleSelection() {
        roleViews.forEach { (role, view) ->
            if (role == selectedRole) {
                view.setBackgroundResource(R.drawable.bg_profile_role_selected)
                view.setTextColor(Color.parseColor("#1F6F54"))
            } else {
                view.setBackgroundResource(R.drawable.bg_profile_role_unselected)
                view.setTextColor(Color.parseColor("#14211A"))
            }
        }
    }

    private fun setupListeners() {
        findViewById<ImageButton>(R.id.btnBackEdit).setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.btnCancelEdit).setOnClickListener {
            finish()
        }

        btnSaveEdit.setOnClickListener {
            saveProfileChanges()
        }
    }

    private fun updateAvatarPreview() {
        ivPreviewAvatar.setImageResource(ProfilePreferences.resolveAvatarRes(selectedAvatarKey))
    }

    private fun saveProfileChanges() {
        if (isSaving) return

        val fullName = etFullName.text?.toString()?.trim().orEmpty()
        val email = etEmail.text?.toString()?.trim().orEmpty()

        when {
            fullName.isEmpty() -> {
                etFullName.error = "Nama lengkap tidak boleh kosong"
                etFullName.requestFocus()
                return
            }
            email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                etEmail.error = "Masukkan format email yang valid"
                etEmail.requestFocus()
                return
            }
        }

        isSaving = true
        btnSaveEdit.isEnabled = false
        btnSaveEdit.text = "Menyimpan..."

        // Persist locally under "profile_avatar" so Profile & Home header sync immediately
        ProfilePreferences.saveProfile(
            prefs = preferences,
            fullName = fullName,
            email = email,
            role = selectedRole,
            avatarName = selectedAvatarKey
        )

        lifecycleScope.launch {
            try {
                val user = SupabaseClient.client.auth.currentSessionOrNull()?.user
                if (user != null) {
                    SupabaseClient.client
                        .from("profiles")
                        .update(
                            buildJsonObject {
                                put("nama", fullName)
                                put("email", email)
                            }
                        ) {
                            filter {
                                eq("id", user.id)
                            }
                        }
                }
                Toast.makeText(
                    this@EditProfileActivity,
                    "Perubahan profil berhasil disimpan",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (_: Exception) {
                Toast.makeText(
                    this@EditProfileActivity,
                    "Profil disimpan di perangkat",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                setResult(RESULT_OK)
                finish()
            }
        }
    }
}
