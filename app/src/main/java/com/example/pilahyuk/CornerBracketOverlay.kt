package com.example.pilahyuk

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class CornerBracketOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = context.resources.displayMetrics.density
    private val insetPx = 20f * density
    private val bracketLengthPx = 28f * density
    private val strokeWidthPx = 4f * density
    private val cornerRadiusPx = 12f * density

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#95D5B2")
        style = Paint.Style.STROKE
        strokeWidth = strokeWidthPx
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val path = Path()
    private val arcRect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val left = insetPx
        val top = insetPx
        val right = width - insetPx
        val bottom = height - insetPx
        if (right <= left || bottom <= top) return

        val r = cornerRadiusPx.coerceAtMost(bracketLengthPx)
        val d = r * 2f

        path.reset()

        // Top-Left rounded L bracket
        path.moveTo(left, top + bracketLengthPx)
        path.lineTo(left, top + r)
        arcRect.set(left, top, left + d, top + d)
        path.arcTo(arcRect, 180f, 90f, false)
        path.lineTo(left + bracketLengthPx, top)

        // Top-Right rounded L bracket
        path.moveTo(right - bracketLengthPx, top)
        path.lineTo(right - r, top)
        arcRect.set(right - d, top, right, top + d)
        path.arcTo(arcRect, 270f, 90f, false)
        path.lineTo(right, top + bracketLengthPx)

        // Bottom-Right rounded L bracket
        path.moveTo(right, bottom - bracketLengthPx)
        path.lineTo(right, bottom - r)
        arcRect.set(right - d, bottom - d, right, bottom)
        path.arcTo(arcRect, 0f, 90f, false)
        path.lineTo(right - bracketLengthPx, bottom)

        // Bottom-Left rounded L bracket
        path.moveTo(left + bracketLengthPx, bottom)
        path.lineTo(left + r, bottom)
        arcRect.set(left, bottom - d, left + d, bottom)
        path.arcTo(arcRect, 90f, 90f, false)
        path.lineTo(left, bottom - bracketLengthPx)

        canvas.drawPath(path, paint)
    }
}
