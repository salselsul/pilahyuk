package com.example.pilahyuk

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class CornerBracketOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 7f
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }

    private val bracketLength = 48f
    private val margin = 28f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val left = margin
        val top = margin
        val right = width - margin
        val bottom = height - margin

        // Top-Left
        canvas.drawLine(left, top, left + bracketLength, top, paint)
        canvas.drawLine(left, top, left, top + bracketLength, paint)

        // Top-Right
        canvas.drawLine(right, top, right - bracketLength, top, paint)
        canvas.drawLine(right, top, right, top + bracketLength, paint)

        // Bottom-Left
        canvas.drawLine(left, bottom, left + bracketLength, bottom, paint)
        canvas.drawLine(left, bottom, left, bottom - bracketLength, paint)

        // Bottom-Right
        canvas.drawLine(right, bottom, right - bracketLength, bottom, paint)
        canvas.drawLine(right, bottom, right, bottom - bracketLength, paint)
    }
}
