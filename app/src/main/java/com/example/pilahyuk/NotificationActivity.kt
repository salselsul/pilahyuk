package com.example.pilahyuk

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity

class NotificationActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notification)

        findViewById<View>(R.id.btnBack).setOnClickListener {
            finish()
        }
    }
}
