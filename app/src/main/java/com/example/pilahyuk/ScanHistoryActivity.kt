package com.example.pilahyuk

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import java.io.File
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class ScanHistoryActivity : AppCompatActivity() {

    private val preferences by lazy { ProfilePreferences.prefs(this) }

    private lateinit var tvCountSubtitle: TextView
    private lateinit var btnClearHistory: View
    private lateinit var rvScanHistory: RecyclerView
    private lateinit var emptyHistoryState: LinearLayout

    private lateinit var adapter: ScanHistoryAdapter
    private var historyItems: List<ScanHistoryItem> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scan_history)

        tvCountSubtitle = findViewById(R.id.tvHistoryCountSubtitle)
        btnClearHistory = findViewById(R.id.btnClearHistory)
        rvScanHistory = findViewById(R.id.rvScanHistory)
        emptyHistoryState = findViewById(R.id.emptyHistoryState)

        adapter = ScanHistoryAdapter { item ->
            openCategoryDetail(item)
        }

        rvScanHistory.layoutManager = LinearLayoutManager(this)
        rvScanHistory.adapter = adapter

        findViewById<ImageButton>(R.id.btnBackHistory).setOnClickListener {
            finish()
        }

        btnClearHistory.setOnClickListener {
            confirmClearHistory()
        }

        loadHistory()
    }

    private fun loadHistory() {
        historyItems = ProfilePreferences.getScanHistory(preferences)
        adapter.submitList(historyItems)

        val count = historyItems.size
        tvCountSubtitle.text = if (count == 0) {
            "0 item tersimpan"
        } else {
            "$count item tersimpan"
        }

        if (count == 0) {
            rvScanHistory.visibility = View.GONE
            emptyHistoryState.visibility = View.VISIBLE
            btnClearHistory.isEnabled = false
            btnClearHistory.alpha = 0.45f
        } else {
            rvScanHistory.visibility = View.VISIBLE
            emptyHistoryState.visibility = View.GONE
            btnClearHistory.isEnabled = true
            btnClearHistory.alpha = 1f
        }
    }

    private fun confirmClearHistory() {
        if (historyItems.isEmpty()) return

        AlertDialog.Builder(this)
            .setTitle("Kosongkan Riwayat Scan")
            .setMessage("Semua data riwayat scan akan dihapus. Tindakan ini tidak dapat dibatalkan.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Kosongkan") { _, _ ->
                ProfilePreferences.clearScanHistory(preferences)
                loadHistory()
                Toast.makeText(
                    this,
                    "Riwayat scan telah dikosongkan",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .show()
    }

    private fun openCategoryDetail(item: ScanHistoryItem) {
        val intent = Intent(this, CategoryDetailActivity::class.java).apply {
            putExtra("CATEGORY", item.categoryKey)
        }
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        loadHistory()
    }

    private class ScanHistoryAdapter(
        private val onItemClick: (ScanHistoryItem) -> Unit
    ) : RecyclerView.Adapter<ScanHistoryAdapter.ViewHolder>() {

        private val items = mutableListOf<ScanHistoryItem>()

        fun submitList(newItems: List<ScanHistoryItem>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_scan_history, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position], onItemClick)
        }

        override fun getItemCount(): Int = items.size

        class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val ivPhoto: ImageView = itemView.findViewById(R.id.ivHistoryItemPhoto)
            private val tvName: TextView = itemView.findViewById(R.id.tvHistoryItemName)
            private val tvConfidence: TextView = itemView.findViewById(R.id.tvHistoryConfidence)
            private val tvTimestamp: TextView = itemView.findViewById(R.id.tvHistoryTimestamp)
            private val tvCategoryBadge: TextView = itemView.findViewById(R.id.tvHistoryCategoryBadge)
            private val tvCategoryCode: TextView = itemView.findViewById(R.id.tvHistoryCategoryCode)

            fun bind(item: ScanHistoryItem, onClick: (ScanHistoryItem) -> Unit) {
                val context = itemView.context

                tvName.text = item.itemName
                tvConfidence.text = "${item.confidencePercent}%"
                tvTimestamp.text = item.timestamp
                tvCategoryBadge.text = item.categoryLabel
                tvCategoryCode.text = item.categoryCode

                val savedBitmap = if (item.imagePath.isNotBlank()) {
                    val file = File(item.imagePath)
                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                } else {
                    null
                }

                if (savedBitmap != null) {
                    ivPhoto.scaleType = ImageView.ScaleType.CENTER_CROP
                    ivPhoto.setImageBitmap(savedBitmap)
                } else {
                    ivPhoto.scaleType = ImageView.ScaleType.FIT_CENTER
                    val resId = context.resources.getIdentifier(
                        item.imageResName,
                        "drawable",
                        context.packageName
                    )
                    if (resId != 0) {
                        ivPhoto.setImageResource(resId)
                    } else {
                        ivPhoto.setImageResource(fallbackDrawable(item.categoryCode))
                    }
                }

                val (bgHex, textHex, borderHex) = categoryColors(item.categoryCode)
                val density = context.resources.displayMetrics.density
                tvCategoryBadge.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 999 * density
                    setColor(Color.parseColor(bgHex))
                    setStroke((1 * density).toInt(), Color.parseColor(borderHex))
                }
                tvCategoryBadge.setTextColor(Color.parseColor(textHex))

                itemView.setOnClickListener { onClick(item) }
            }

            private fun categoryColors(code: String): Triple<String, String, String> {
                return when (code) {
                    "KTG-01" -> Triple("#E3F7EC", "#1E7E53", "#BCE8D0") // Organik
                    "KTG-02" -> Triple("#E3F2FD", "#1967D2", "#B9DCFB") // Anorganik
                    "KTG-03" -> Triple("#FFE8EA", "#C62839", "#FFC8CE") // B3
                    else -> Triple("#EFE8FA", "#6A3BB5", "#D8C7F3")     // Residu
                }
            }

            private fun fallbackDrawable(code: String): Int {
                return when (code) {
                    "KTG-01" -> R.drawable.img_organik
                    "KTG-02" -> R.drawable.img_plastik
                    else -> R.drawable.img_residu
                }
            }
        }
    }
}
