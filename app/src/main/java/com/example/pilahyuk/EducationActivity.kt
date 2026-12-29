package com.example.pilahyuk

import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.transition.TransitionManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog

class EducationActivity : AppCompatActivity() {

    private lateinit var chipRow: LinearLayout
    private lateinit var categoryGrid: GridLayout
    private lateinit var articleListContainer: LinearLayout
    private lateinit var tvArticleCountBadge: TextView
    private lateinit var tvEmptyArticles: TextView
    private lateinit var tipsRowContainer: LinearLayout

    private var activeFilterCode: String = "ALL"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_education)

        chipRow = findViewById(R.id.chipRow)
        categoryGrid = findViewById(R.id.categoryGrid)
        articleListContainer = findViewById(R.id.articleListContainer)
        tvArticleCountBadge = findViewById(R.id.tvArticleCountBadge)
        tvEmptyArticles = findViewById(R.id.tvEmptyArticles)
        tipsRowContainer = findViewById(R.id.tipsRowContainer)

        BottomNavigationHelper.setup(this, MainTab.EDUCATION)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true

        renderFilterChips()
        renderCategories()
        renderArticles()
        renderTips()
    }

    private fun renderFilterChips() {
        chipRow.removeAllViews()
        val density = resources.displayMetrics.density

        EducationData.FILTER_CHIPS.forEachIndexed { index, (label, code) ->
            val isSelected = code == activeFilterCode
            val chip = TextView(this).apply {
                text = label
                textSize = 12.5f
                setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(
                    if (isSelected) Color.WHITE
                    else Color.parseColor("#47584E")
                )
                setBackgroundResource(
                    if (isSelected) R.drawable.bg_edu_chip_selected
                    else R.drawable.bg_edu_chip_unselected
                )
                setPadding(
                    (16 * density).toInt(),
                    (8 * density).toInt(),
                    (16 * density).toInt(),
                    (8 * density).toInt()
                )
                isClickable = true
                isFocusable = true

                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (index < EducationData.FILTER_CHIPS.lastIndex) {
                        marginEnd = (8 * density).toInt()
                    }
                }

                setOnClickListener {
                    if (activeFilterCode != code) {
                        activeFilterCode = code
                        TransitionManager.beginDelayedTransition(categoryGrid.parent as ViewGroup)
                        renderFilterChips()
                        renderCategories()
                        renderArticles()
                    }
                }
            }
            chipRow.addView(chip)
        }
    }

    private fun renderCategories() {
        categoryGrid.removeAllViews()
        val density = resources.displayMetrics.density
        val inflater = LayoutInflater.from(this)

        val visibleCategories = if (activeFilterCode == "ALL") {
            EducationData.categories
        } else {
            EducationData.categories.filter { it.code == activeFilterCode }
        }

        val colCount = if (visibleCategories.size == 1) 1 else 2
        categoryGrid.columnCount = colCount

        visibleCategories.forEachIndexed { index, category ->
            val card = inflater.inflate(R.layout.item_edu_category, categoryGrid, false)

            val row = index / colCount
            val col = index % colCount
            val params = GridLayout.LayoutParams(
                GridLayout.spec(row, 1f),
                GridLayout.spec(col, 1f)
            ).apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
                val m = (6 * density).toInt()
                setMargins(m, m, m, m)
            }
            card.layoutParams = params

            card.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 22 * density
                setColor(Color.parseColor(category.bgHex))
                setStroke((1 * density).toInt(), Color.parseColor(category.borderHex))
            }

            val iconBadge = card.findViewById<FrameLayout>(R.id.categoryIconBadge)
            iconBadge.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 13 * density
                setColor(Color.parseColor(category.primaryHex))
            }

            card.findViewById<ImageView>(R.id.ivCategoryIcon).setImageResource(category.iconRes)

            val tvCode = card.findViewById<TextView>(R.id.tvCategoryCode)
            tvCode.text = category.code
            tvCode.setTextColor(Color.parseColor(category.primaryHex))
            tvCode.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 999 * density
                setColor(Color.WHITE)
            }

            card.findViewById<TextView>(R.id.tvCategoryTitle).text = category.name
            card.findViewById<TextView>(R.id.tvCategorySummary).text = category.summary

            card.setOnClickListener {
                showCategoryBottomSheet(category)
            }

            categoryGrid.addView(card)
        }
    }

    private fun renderArticles() {
        articleListContainer.removeAllViews()
        val density = resources.displayMetrics.density
        val inflater = LayoutInflater.from(this)

        val visibleArticles = if (activeFilterCode == "ALL") {
            EducationData.articles
        } else {
            EducationData.articles.filter { it.categoryCode == activeFilterCode }
        }

        tvArticleCountBadge.text = if (visibleArticles.isEmpty()) {
            "0 artikel"
        } else {
            "${visibleArticles.size} artikel"
        }

        if (visibleArticles.isEmpty()) {
            articleListContainer.visibility = View.GONE
            tvEmptyArticles.visibility = View.VISIBLE
            return
        }

        articleListContainer.visibility = View.VISIBLE
        tvEmptyArticles.visibility = View.GONE

        visibleArticles.forEach { article ->
            val card = inflater.inflate(R.layout.item_edu_article, articleListContainer, false)

            val thumb = card.findViewById<ImageView>(R.id.ivArticleThumb)
            thumb.setImageResource(article.imageRes)
            clipRounded(thumb, 14f)

            val badge = card.findViewById<TextView>(R.id.tvArticleMetaBadge)
            badge.text = article.metaText
            badge.setTextColor(Color.parseColor(article.accentHex))
            badge.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 999 * density
                setColor(Color.parseColor(article.badgeBgHex))
            }

            card.findViewById<TextView>(R.id.tvArticleTitle).text = article.title

            card.setOnClickListener {
                showArticleBottomSheet(article)
            }

            articleListContainer.addView(card)
        }
    }

    private fun renderTips() {
        tipsRowContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)

        EducationData.tips.forEachIndexed { index, tip ->
            val card = inflater.inflate(R.layout.item_edu_tip, tipsRowContainer, false)

            if (tip.isYellowTheme) {
                card.setBackgroundResource(R.drawable.bg_edu_tip_yellow)
            } else {
                card.setBackgroundResource(R.drawable.bg_edu_tip_green)
            }

            val iconBadge = card.findViewById<FrameLayout>(R.id.tipIconBadge)
            iconBadge.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
            }

            card.findViewById<ImageView>(R.id.ivTipIcon).setImageResource(tip.iconRes)
            card.findViewById<TextView>(R.id.tvTipTitle).text = tip.title
            card.findViewById<TextView>(R.id.tvTipBody).text = tip.body

            if (index == EducationData.tips.lastIndex) {
                val params = card.layoutParams as? ViewGroup.MarginLayoutParams
                params?.marginEnd = 0
                card.layoutParams = params
            }

            tipsRowContainer.addView(card)
        }
    }

    private fun showCategoryBottomSheet(category: EduCategory) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_edu_category, null)
        dialog.setContentView(view)
        dialog.setCanceledOnTouchOutside(true)
        prepareSheetContainer(dialog, view.findViewById(R.id.sheetCategoryScrollContent))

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

        // 2x2 Contoh Barang Grid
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

        // Numbered Langkah Pengelolaan
        val stepsContainer = view.findViewById<LinearLayout>(R.id.sheetStepsContainer)
        populateNumberedSteps(
            container = stepsContainer,
            steps = category.steps,
            badgeBgHex = category.bgHex,
            badgeTextHex = category.primaryHex
        )

        dialog.show()
    }

    private fun showArticleBottomSheet(article: EduArticle) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.bottom_sheet_edu_article, null)
        dialog.setContentView(view)
        dialog.setCanceledOnTouchOutside(true)
        prepareSheetContainer(dialog, view.findViewById(R.id.sheetArticleScrollContent))

        val density = resources.displayMetrics.density

        view.findViewById<ImageButton>(R.id.btnCloseArticleSheet).setOnClickListener {
            dialog.dismiss()
        }

        val badge = view.findViewById<TextView>(R.id.tvSheetArticleBadge)
        badge.text = article.metaText
        badge.setTextColor(Color.parseColor(article.accentHex))
        badge.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999 * density
            setColor(Color.parseColor(article.badgeBgHex))
        }

        val hero = view.findViewById<ImageView>(R.id.ivSheetArticleHero)
        hero.setImageResource(article.imageRes)
        clipRounded(hero, 18f)

        view.findViewById<TextView>(R.id.tvSheetArticleTitle).text = article.title
        view.findViewById<TextView>(R.id.tvSheetArticleIntro).text = article.intro

        val stepsContainer = view.findViewById<LinearLayout>(R.id.sheetArticleStepsContainer)
        populateNumberedSteps(
            container = stepsContainer,
            steps = article.points,
            badgeBgHex = article.badgeBgHex,
            badgeTextHex = article.accentHex
        )

        dialog.show()
    }

    private fun populateNumberedSteps(
        container: LinearLayout,
        steps: List<String>,
        badgeBgHex: String,
        badgeTextHex: String
    ) {
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)

        steps.forEachIndexed { index, text ->
            val row = inflater.inflate(R.layout.item_edu_step, container, false)
            val tvNum = row.findViewById<TextView>(R.id.tvStepNumber)
            tvNum.text = (index + 1).toString()
            tvNum.setTextColor(Color.parseColor(badgeTextHex))
            tvNum.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor(badgeBgHex))
            }
            row.findViewById<TextView>(R.id.tvStepText).text = text
            container.addView(row)
        }
    }

    private fun prepareSheetContainer(dialog: BottomSheetDialog, scrollContent: View? = null) {
        val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        sheet?.setBackgroundColor(Color.TRANSPARENT)
        if (sheet != null) {
            val behavior = BottomSheetBehavior.from(sheet)
            behavior.skipCollapsed = true
            behavior.isFitToContents = true
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

        if (scrollContent != null) {
            val baseLeft = scrollContent.paddingLeft
            val baseTop = scrollContent.paddingTop
            val baseRight = scrollContent.paddingRight
            val baseBottom = scrollContent.paddingBottom
            ViewCompat.setOnApplyWindowInsetsListener(scrollContent) { v, insets ->
                val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                v.setPadding(baseLeft, baseTop, baseRight, baseBottom + navBottom)
                insets
            }
            ViewCompat.requestApplyInsets(scrollContent)
        }
    }

    private fun clipRounded(view: View, radiusDp: Float) {
        val radiusPx = radiusDp * resources.displayMetrics.density
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                outline.setRoundRect(0, 0, v.width, v.height, radiusPx)
            }
        }
        view.clipToOutline = true
    }
}
