package com.example.pilahyuk

import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.io.File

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

        adapter = ScanHistoryAdapter(
            onItemClick = { item -> showCategoryDetailBottomSheet(item) },
            onDeleteClick = { item -> deleteSingleItem(item) }
        )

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
        tvCountSubtitle.text = "$count item tersimpan"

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

    private fun deleteSingleItem(item: ScanHistoryItem) {
        ProfilePreferences.removeScanHistoryItem(preferences, item.id)
        loadHistory()
        Toast.makeText(
            this,
            "Item dihapus dari riwayat",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun confirmClearHistory() {
        if (historyItems.isEmpty()) return

        AlertDialog.Builder(this)
            .setTitle("Kosongkan semua riwayat?")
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

    private fun showCategoryDetailBottomSheet(item: ScanHistoryItem) {
        val category = EducationData.categories.firstOrNull { it.code == item.categoryCode }
            ?: EducationData.categories.firstOrNull {
                it.name.equals(item.categoryLabel, ignoreCase = true)
            }
            ?: EducationData.categories.first()

        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_edu_category, null)
        dialog.setContentView(view)
        dialog.setCanceledOnTouchOutside(true)

        val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        sheet?.setBackgroundColor(Color.TRANSPARENT)
        if (sheet != null) {
            val behavior = BottomSheetBehavior.from(sheet)
            behavior.skipCollapsed = true
            behavior.isFitToContents = true
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

        val scrollContent = view.findViewById<View>(R.id.sheetCategoryScrollContent)
        if (scrollContent != null) {
            val baseL = scrollContent.paddingLeft
            val baseT = scrollContent.paddingTop
            val baseR = scrollContent.paddingRight
            val baseB = scrollContent.paddingBottom
            ViewCompat.setOnApplyWindowInsetsListener(scrollContent) { v, insets ->
                val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                v.setPadding(baseL, baseT, baseR, baseB + navBottom)
                insets
            }
            ViewCompat.requestApplyInsets(scrollContent)
        }

        val density = resources.displayMetrics.density
        val inflater = LayoutInflater.from(this)

        view.findViewById<ImageButton>(R.id.btnCloseCategorySheet).setOnClickListener {
            dialog.dismiss()
        }

        val tvCode = view.findViewById<TextView>(R.id.tvSheetCategoryCode)
        tvCode.text = category.code
        tvCode.setTextColor(Color.parseColor(category.primaryHex))
        tvCode.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999 * density
            setColor(Color.parseColor(category.bgHex))
        }

        val iconBadge = view.findViewById<FrameLayout>(R.id.sheetCategoryIconBadge)
        iconBadge.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 15 * density
            setColor(Color.parseColor(category.primaryHex))
        }
        view.findViewById<ImageView>(R.id.ivSheetCategoryIcon).setImageResource(category.iconRes)

        view.findViewById<TextView>(R.id.tvSheetCategoryTitle).text = "Sampah ${category.name}"
        view.findViewById<TextView>(R.id.tvSheetCategoryDefinition).text = category.definition

        val examplesGrid = view.findViewById<GridLayout>(R.id.sheetExamplesGrid)
        examplesGrid.removeAllViews()
        category.examples.forEachIndexed { index, example ->
            val itemView = inflater.inflate(R.layout.item_edu_example, examplesGrid, false)
            val row = index / 2
            val col = index % 2
            itemView.layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(row, 1f),
                GridLayout.spec(col, 1f)
            ).apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
                val m = (5 * density).toInt()
                setMargins(m, m, m, m)
            }
            itemView.findViewById<ImageView>(R.id.ivExamplePhoto).setImageResource(example.imageRes)
            itemView.findViewById<TextView>(R.id.tvExampleName).text = example.name
            examplesGrid.addView(itemView)
        }

        val stepsContainer = view.findViewById<LinearLayout>(R.id.sheetStepsContainer)
        stepsContainer.removeAllViews()
        category.steps.forEachIndexed { index, stepText ->
            val row = inflater.inflate(R.layout.item_edu_step, stepsContainer, false)
            val tvNum = row.findViewById<TextView>(R.id.tvStepNumber)
            tvNum.text = (index + 1).toString()
            tvNum.setTextColor(Color.parseColor(category.primaryHex))
            tvNum.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor(category.bgHex))
            }
            row.findViewById<TextView>(R.id.tvStepText).text = stepText
            stepsContainer.addView(row)
        }

        dialog.show()
    }

    override fun onResume() {
        super.onResume()
        loadHistory()
    }

    private class ScanHistoryAdapter(
        private val onItemClick: (ScanHistoryItem) -> Unit,
        private val onDeleteClick: (ScanHistoryItem) -> Unit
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
            holder.bind(items[position], onItemClick, onDeleteClick)
        }

        override fun getItemCount(): Int = items.size

        class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val ivPhoto: ImageView = itemView.findViewById(R.id.ivHistoryItemPhoto)
            private val tvName: TextView = itemView.findViewById(R.id.tvHistoryItemName)
            private val tvConfidence: TextView = itemView.findViewById(R.id.tvHistoryConfidence)
            private val tvTimestamp: TextView = itemView.findViewById(R.id.tvHistoryTimestamp)
            private val tvCategoryBadge: TextView = itemView.findViewById(R.id.tvHistoryCategoryBadge)
            private val tvCategoryCode: TextView = itemView.findViewById(R.id.tvHistoryCategoryCode)
            private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDeleteHistoryItem)

            fun bind(
                item: ScanHistoryItem,
                onClick: (ScanHistoryItem) -> Unit,
                onDelete: (ScanHistoryItem) -> Unit
            ) {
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
                btnDelete.setOnClickListener { onDelete(item) }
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
