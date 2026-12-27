package com.example.pilahyuk

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.util.Log
import android.graphics.Color
import android.content.res.ColorStateList
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val edtNama = findViewById<EditText>(R.id.edtNamaRegister)
        val edtEmail = findViewById<EditText>(R.id.edtEmailRegister)
        val edtPassword = findViewById<EditText>(R.id.edtPasswordRegister)
        val edtKonfirmasi =
            findViewById<EditText>(R.id.edtKonfirmasiPassword)

        val btnDaftar = findViewById<Button>(R.id.btnDaftar)
        val txtKeLogin = findViewById<TextView>(R.id.txtKeLogin)

        // PAKSA TOMBOL DAFTAR HITAM
        btnDaftar.backgroundTintList =
            ColorStateList.valueOf(Color.BLACK)

        btnDaftar.setTextColor(Color.WHITE)

        btnDaftar.setOnClickListener {

            val nama = edtNama.text.toString().trim()
            val email = edtEmail.text.toString().trim()
            val password = edtPassword.text.toString()
            val konfirmasi = edtKonfirmasi.text.toString()

            when {

                nama.isEmpty() -> {
                    edtNama.error = "Nama harus diisi"
                    edtNama.requestFocus()
                }

                email.isEmpty() -> {
                    edtEmail.error = "Email harus diisi"
                    edtEmail.requestFocus()
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    edtEmail.error = "Format email tidak valid"
                    edtEmail.requestFocus()
                }

                password.isEmpty() -> {
                    edtPassword.error = "Kata sandi harus diisi"
                    edtPassword.requestFocus()
                }

                password.length < 8 -> {
                    edtPassword.error =
                        "Kata sandi minimal 8 karakter"
                    edtPassword.requestFocus()
                }

                konfirmasi.isEmpty() -> {
                    edtKonfirmasi.error =
                        "Konfirmasi kata sandi harus diisi"
                    edtKonfirmasi.requestFocus()
                }

                password != konfirmasi -> {
                    edtKonfirmasi.error =
                        "Kata sandi tidak cocok"
                    edtKonfirmasi.requestFocus()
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

        txtKeLogin.setOnClickListener {
            finish()
        }
    }

    private fun daftarAkun(
        nama: String,
        email: String,
        password: String,
        btnDaftar: Button
    ) {

        // Tombol tetap hitam saat proses
        btnDaftar.isEnabled = false
        btnDaftar.text = "Mendaftarkan..."
        btnDaftar.backgroundTintList =
            ColorStateList.valueOf(Color.BLACK)
        btnDaftar.setTextColor(Color.WHITE)

        lifecycleScope.launch {

            try {

                SupabaseClient.client.auth.signUpWith(Email) {

                    this.email = email
                    this.password = password

                    data = buildJsonObject {
                        put("nama", nama)
                    }
                }

                Toast.makeText(
                    this@RegisterActivity,
                    "Pendaftaran berhasil! Silakan cek email jika diminta verifikasi.",
                    Toast.LENGTH_LONG
                ).show()

                startActivity(
                    Intent(
                        this@RegisterActivity,
                        LoginActivity::class.java
                    )
                )

                finish()

            } catch (e: Exception) {

                Log.e(
                    "PILAHYUK_REGISTER",
                    "Pendaftaran gagal",
                    e
                )

                Toast.makeText(
                    this@RegisterActivity,
                    "Pendaftaran gagal. Periksa email dan koneksi internet.",
                    Toast.LENGTH_LONG
                ).show()

            } finally {

                btnDaftar.isEnabled = true
                btnDaftar.text = "Daftar"

                // Kembalikan warna hitam
                btnDaftar.backgroundTintList =
                    ColorStateList.valueOf(Color.BLACK)

                btnDaftar.setTextColor(Color.WHITE)
            }
        }
    }
}
