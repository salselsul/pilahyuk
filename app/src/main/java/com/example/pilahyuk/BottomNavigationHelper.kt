package com.example.pilahyuk

import android.content.Intent
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.os.Build
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

enum class MainTab {
    HOME,
    MAP,
    SCAN,
    EDUCATION,
    PROFILE
}

object BottomNavigationHelper {

    private val ACTIVE_COLOR = Color.parseColor("#1F6F54")
    private val INACTIVE_COLOR = Color.parseColor("#94A3B8")

    fun applyStatusBarTopPadding(targetView: View) {
        val initialLeft = targetView.paddingLeft
        val initialTop = targetView.paddingTop
        val initialRight = targetView.paddingRight
        val initialBottom = targetView.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(targetView) { view, insets ->
            val topInset = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            ).top
            view.setPadding(initialLeft, initialTop + topInset, initialRight, initialBottom)
            insets
        }
        ViewCompat.requestApplyInsets(targetView)
    }

    fun setup(
        activity: AppCompatActivity,
        activeTab: MainTab,
        onReselect: (() -> Unit)? = null
    ) {
        val barContainer = activity.findViewById<View>(R.id.bottomNavigation) ?: return

        val root = activity.findViewById<View>(android.R.id.content) ?: barContainer
        val topHeader = activity.findViewById<View>(R.id.topHeader)
            ?: activity.findViewById<View>(R.id.profileHeader)
            ?: activity.findViewById<View>(R.id.logoPilahYuk)?.parent as? View
            ?: activity.findViewById<View>(R.id.tvMapTitle)?.parent as? View
            ?: activity.findViewById<View>(R.id.tvTitle)?.parent as? View

        val headerPadding = topHeader?.let {
            intArrayOf(it.paddingLeft, it.paddingTop, it.paddingRight, it.paddingBottom)
        }
        val headerBaseHeight = topHeader?.layoutParams?.height
        val barPadding = intArrayOf(
            barContainer.paddingLeft,
            barContainer.paddingTop,
            barContainer.paddingRight,
            barContainer.paddingBottom
        )
        val spacer = barContainer.findViewById<View>(R.id.navBarInsetSpacer)
        val spacerBaseHeight = spacer?.layoutParams?.height ?: 0

        // Apply system insets from the activity root so every shared screen gets the same
        // status-bar and navigation-bar behavior without accumulating padding on re-dispatch.
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val statusBarTop = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            ).top
            val navBarBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom

            if (topHeader != null && headerPadding != null) {
                if (headerBaseHeight != null && headerBaseHeight >= 0) {
                    val params = topHeader.layoutParams
                    val targetHeight = headerBaseHeight + statusBarTop
                    if (params.height != targetHeight) {
                        params.height = targetHeight
                        topHeader.layoutParams = params
                    }
                }
                topHeader.setPadding(
                    headerPadding[0],
                    headerPadding[1] + statusBarTop,
                    headerPadding[2],
                    headerPadding[3]
                )
            }

            if (spacer != null) {
                val params = spacer.layoutParams
                val targetHeight = spacerBaseHeight + navBarBottom
                if (params.height != targetHeight) {
                    params.height = targetHeight
                    spacer.layoutParams = params
                }
            } else {
                barContainer.setPadding(
                    barPadding[0],
                    barPadding[1],
                    barPadding[2],
                    barPadding[3] + navBarBottom
                )
            }

            insets
        }

        val insetsController = WindowCompat.getInsetsController(activity.window, root)
        // Keep the status bar appearance identical across all shared tabs.
        insetsController.isAppearanceLightStatusBars = false
        insetsController.isAppearanceLightNavigationBars = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activity.window.isNavigationBarContrastEnforced = false
        }

        if (root.isAttachedToWindow) {
            ViewCompat.requestApplyInsets(root)
        } else {
            root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    v.removeOnAttachStateChangeListener(this)
                    ViewCompat.requestApplyInsets(v)
                }

                override fun onViewDetachedFromWindow(v: View) = Unit
            })
        }

        // Ensure the raised center Scan icon stays cleanly clipped inside its circular border
        val scanIconClip = activity.findViewById<View>(R.id.navScanIconClip)
        scanIconClip?.apply {
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }
            clipToOutline = true
        }

        // Apply active/inactive styling while keeping all existing tab icons untouched
        styleTab(
            icon = activity.findViewById(R.id.navHomeIcon),
            label = activity.findViewById(R.id.navHomeLabel),
            isActive = activeTab == MainTab.HOME
        )
        styleTab(
            icon = activity.findViewById(R.id.navMapIcon),
            label = activity.findViewById(R.id.navMapLabel),
            isActive = activeTab == MainTab.MAP
        )
        styleScanTab(
            label = activity.findViewById(R.id.navScanLabel),
            fab = activity.findViewById(R.id.navScanFab),
            isActive = activeTab == MainTab.SCAN
        )
        styleTab(
            icon = activity.findViewById(R.id.navEducationIcon),
            label = activity.findViewById(R.id.navEducationLabel),
            isActive = activeTab == MainTab.EDUCATION
        )
        styleTab(
            icon = activity.findViewById(R.id.navProfileIcon),
            label = activity.findViewById(R.id.navProfileLabel),
            isActive = activeTab == MainTab.PROFILE
        )

        // Wire tab navigation with singleTop / clearTop to prevent duplicate screens on the back stack
        bindTabClick(activity, R.id.navHome, MainTab.HOME, activeTab, MainActivity::class.java, onReselect)
        bindTabClick(activity, R.id.navMap, MainTab.MAP, activeTab, BankMapActivity::class.java, onReselect)
        bindTabClick(activity, R.id.navScan, MainTab.SCAN, activeTab, ScanActivity::class.java, onReselect)
        bindTabClick(activity, R.id.navEducation, MainTab.EDUCATION, activeTab, EducationActivity::class.java, onReselect)
        bindTabClick(activity, R.id.navProfile, MainTab.PROFILE, activeTab, ProfileActivity::class.java, onReselect)
    }

    private fun styleTab(
        icon: ImageView?,
        label: TextView?,
        isActive: Boolean
    ) {
        icon?.alpha = if (isActive) 1.0f else 0.70f
        label?.setTextColor(if (isActive) ACTIVE_COLOR else INACTIVE_COLOR)
        label?.setTypeface(null, if (isActive) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun styleScanTab(
        label: TextView?,
        fab: View?,
        isActive: Boolean
    ) {
        fab?.alpha = 1.0f
        label?.setTextColor(if (isActive) ACTIVE_COLOR else INACTIVE_COLOR)
        label?.setTypeface(null, if (isActive) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun bindTabClick(
        activity: AppCompatActivity,
        viewId: Int,
        targetTab: MainTab,
        activeTab: MainTab,
        destination: Class<*>,
        onReselect: (() -> Unit)?
    ) {
        activity.findViewById<View>(viewId)?.setOnClickListener {
            if (targetTab == activeTab) {
                onReselect?.invoke()
                return@setOnClickListener
            }

            val intent = Intent(activity, destination).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            activity.startActivity(intent)
            @Suppress("DEPRECATION")
            activity.overridePendingTransition(0, 0)

            if (activeTab != MainTab.HOME) {
                activity.finish()
            }
        }
    }
}
