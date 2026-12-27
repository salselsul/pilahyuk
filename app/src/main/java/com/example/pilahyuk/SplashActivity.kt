package com.example.pilahyuk

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val btnStart = findViewById<Button>(R.id.btnStart)
        val btnSkip = findViewById<TextView>(R.id.btnSkip)

        // Mulai Sekarang: menuju halaman Login / Register
        btnStart.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }

        // Lewati: masuk sebagai tamu
        btnSkip.setOnClickListener {
            masukSebagaiTamu()
        }
    }

    private fun masukSebagaiTamu() {
        val intent = Intent(this, MainActivity::class.java)
        intent.putExtra("MODE_TAMU", true)
        startActivity(intent)
        finish()
    }
}
