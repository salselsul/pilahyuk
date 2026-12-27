
package com.example.pilahyuk

import android.content.Intent
import android.os.Bundle
import android.graphics.BitmapFactory
import android.util.Patterns
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.builtin.Email

import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class LoginActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_OPEN_REGISTER = "OPEN_REGISTER"
    }

    private lateinit var tabLogin: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Proses tautan verifikasi jika aplikasi dibuka melalui Deep Link
        try {
            SupabaseClient.client.handleDeeplinks(intent)
        } catch (e: Exception) {
            Log.e("PILAHYUK_DEEPLINK", "Gagal memproses tautan", e)
        }

        setContentView(R.layout.activity_login)

        // Form Login
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)

        // Form Daftar
        val etNamaRegister =
            findViewById<EditText>(R.id.etNamaRegister)

        val etEmailRegister =
            findViewById<EditText>(R.id.etEmailRegister)

        val etPasswordRegister =
            findViewById<EditText>(R.id.etPasswordRegister)

        val etKonfirmasiRegister =
            findViewById<EditText>(R.id.etKonfirmasiRegister)

        // Tombol
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnDaftar = findViewById<Button>(R.id.btnDaftar)
        val btnGuest = findViewById<Button>(R.id.btnGuest)

        // Tab
        tabLogin = findViewById(R.id.tabLogin)
        val tabRegister = findViewById<TextView>(R.id.tabRegister)

        // Layout
        val layoutLogin =
            findViewById<LinearLayout>(R.id.layoutLogin)

        val layoutRegister =
            findViewById<LinearLayout>(R.id.layoutRegister)

        // Header
        val tvHeaderTitle =
            findViewById<TextView>(R.id.tvHeaderTitle)

        val tvHeaderDescription =
            findViewById<TextView>(R.id.tvHeaderDescription)

        val tvForgotPassword =
            findViewById<TextView>(R.id.tvForgotPassword)

        val ivLogo = findViewById<ImageView>(R.id.ivLogo)

        // Logo
        try {
            assets.open("Image Asset/dark_pilahyuk.png").use {
                ivLogo.setImageBitmap(
                    BitmapFactory.decodeStream(it)
                )
            }
        } catch (e: Exception) {
            Log.e("PILAHYUK_LOGO", "Logo tidak ditemukan", e)
            Toast.makeText(
                this,
                "Logo tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()
        }

        // Fungsi ganti tampilan Login dan Daftar
        fun tampilkanFormDaftar(daftar: Boolean) {

            if (daftar) {

                layoutLogin.visibility = View.GONE
                layoutRegister.visibility = View.VISIBLE

                tvHeaderTitle.text = "Bergabung dengan PilahYuk!"

                tvHeaderDescription.text =
                    "Daftarkan akunmu untuk mulai memilah sampah, mencatat aktivitas, dan menjaga lingkungan bersama PilahYuk."

                tabRegister.setBackgroundResource(
                    R.drawable.bg_tab_active
                )

                tabRegister.setTextColor(
                    android.graphics.Color.parseColor("#17251F")
                )

                tabLogin.background = null

                tabLogin.setTextColor(
                    android.graphics.Color.parseColor("#69736D")
                )

            } else {

                layoutLogin.visibility = View.VISIBLE
                layoutRegister.visibility = View.GONE

                tvHeaderTitle.text = "Selamat Datang!"

                tvHeaderDescription.text =
                    "Masuk untuk mencatat riwayat pilah sampah dan temukan bank sampah terdekat."

                tabLogin.setBackgroundResource(
                    R.drawable.bg_tab_active
                )

                tabLogin.setTextColor(
                    android.graphics.Color.parseColor("#17251F")
                )

                tabRegister.background = null

                tabRegister.setTextColor(
                    android.graphics.Color.parseColor("#69736D")
                )
            }
        }

        // Tampilan awal
        tampilkanFormDaftar(
            intent.getBooleanExtra(EXTRA_OPEN_REGISTER, false)
        )

        // Tab Login
        tabLogin.setOnClickListener {
            tampilkanFormDaftar(false)
        }

        // Tab Daftar
        tabRegister.setOnClickListener {
            tampilkanFormDaftar(true)
        }

        // =========================
        // LOGIN SUPABASE
        // =========================

        btnLogin.setOnClickListener {

            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            when {

                email.isEmpty() -> {
                    etEmail.error = "Email harus diisi"
                    etEmail.requestFocus()
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etEmail.error = "Format email tidak valid"
                    etEmail.requestFocus()
                }

                password.isEmpty() -> {
                    etPassword.error = "Password harus diisi"
                    etPassword.requestFocus()
                }

                else -> {
                    loginAkun(email, password, btnLogin)
                }
            }
        }

        // =========================
        // DAFTAR SUPABASE
        // =========================

        btnDaftar.setOnClickListener {

            val nama = etNamaRegister.text.toString().trim()
            val email = etEmailRegister.text.toString().trim()
            val password = etPasswordRegister.text.toString()
            val konfirmasi = etKonfirmasiRegister.text.toString()

            when {

                nama.isEmpty() -> {
                    etNamaRegister.error = "Nama harus diisi"
                    etNamaRegister.requestFocus()
                }

                email.isEmpty() -> {
                    etEmailRegister.error = "Email harus diisi"
                    etEmailRegister.requestFocus()
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etEmailRegister.error = "Format email tidak valid"
                    etEmailRegister.requestFocus()
                }

                password.isEmpty() -> {
                    etPasswordRegister.error = "Password harus diisi"
                    etPasswordRegister.requestFocus()
                }

                password.length < 8 -> {
                    etPasswordRegister.error =
                        "Password minimal 8 karakter"
                    etPasswordRegister.requestFocus()
                }

                konfirmasi.isEmpty() -> {
                    etKonfirmasiRegister.error =
                        "Konfirmasi password harus diisi"
                    etKonfirmasiRegister.requestFocus()
                }

                password != konfirmasi -> {
                    etKonfirmasiRegister.error =
                        "Password tidak cocok"
                    etKonfirmasiRegister.requestFocus()
                }

                else -> {
                    daftarAkun(
                        nama,
                        email,
                        password,
                        btnDaftar
                    )
                }
            }
        }

        // Masuk sebagai tamu
        btnGuest.setOnClickListener {

            startActivity(
                Intent(this, MainActivity::class.java)
            )

            finish()
        }

        // Lupa Password
        tvForgotPassword.setOnClickListener {

            Toast.makeText(
                this,
                "Fitur lupa kata sandi belum tersedia",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // =========================
    // MENANGANI DEEP LINK
    // =========================

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        try {
            SupabaseClient.client.handleDeeplinks(intent)

            Toast.makeText(
                this,
                "Tautan verifikasi berhasil diterima. Silakan coba login.",
                Toast.LENGTH_LONG
            ).show()

        } catch (e: Exception) {
            Log.e("PILAHYUK_DEEPLINK", "Gagal memproses tautan", e)

            Toast.makeText(
                this,
                "Verifikasi gagal. Periksa kembali email.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // =========================
    // FUNGSI DAFTAR AKUN
    // =========================

    private fun daftarAkun(
        nama: String,
        email: String,
        password: String,
        btnDaftar: Button
    ) {

        btnDaftar.isEnabled = false
        btnDaftar.text = "Mendaftarkan..."

        lifecycleScope.launch {

            try {

                SupabaseClient.client.auth.signUpWith(
                    Email,
                    redirectUrl = SupabaseClient.REDIRECT_URL
                ) {

                    this.email = email
                    this.password = password

                    data = buildJsonObject {
                        put("nama", nama)
                    }
                }

                Toast.makeText(
                    this@LoginActivity,
                    "Pendaftaran berhasil! Silakan buka email untuk verifikasi.",
                    Toast.LENGTH_LONG
                ).show()

                tabLogin.performClick()

            } catch (e: Exception) {

                Log.e(
                    "PILAHYUK_REGISTER",
                    "Pendaftaran gagal",
                    e
                )

                Toast.makeText(
                    this@LoginActivity,
                    "Pendaftaran gagal: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()

            } finally {

                btnDaftar.isEnabled = true
                btnDaftar.text = "Daftar ke PilahYuk"
            }
        }
    }

    // =========================
    // FUNGSI LOGIN AKUN
    // =========================

    private fun loginAkun(
        email: String,
        password: String,
        btnLogin: Button
    ) {

        btnLogin.isEnabled = false
        btnLogin.text = "Memproses..."

        lifecycleScope.launch {

            try {

                SupabaseClient.client.auth.signInWith(Email) {

                    this.email = email
                    this.password = password
                }

                Toast.makeText(
                    this@LoginActivity,
                    "Login berhasil! Selamat datang di PilahYuk.",
                    Toast.LENGTH_LONG
                ).show()

                startActivity(
                    Intent(
                        this@LoginActivity,
                        MainActivity::class.java
                    )
                )

                finish()

            } catch (e: Exception) {

                Log.e(
                    "PILAHYUK_LOGIN",
                    "Login gagal",
                    e
                )

                Toast.makeText(
                    this@LoginActivity,
                    "Login gagal. Periksa email, password, atau verifikasi email.",
                    Toast.LENGTH_LONG
                ).show()

            } finally {

                btnLogin.isEnabled = true
                btnLogin.text = "Masuk"
            }
        }
    }
}
