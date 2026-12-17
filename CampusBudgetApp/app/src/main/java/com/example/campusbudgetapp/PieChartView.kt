package com.example.campusbudgetapp

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator

class PieChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class Slice(val label: String, val amount: Float, val color: Int)

    private var slices: List<Slice> = emptyList()
    private var sweepProgress = 0f

    private val slicePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.DKGRAY
        textSize = 36f
        textAlign = Paint.Align.CENTER
    }
    private val rectF = RectF()

    fun setData(data: List<Slice>) {
        slices = data
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1000L
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                sweepProgress = animator.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val total = slices.sumOf { it.amount.toDouble() }.toFloat()
        if (total <= 0f) return

        val size = minOf(width, height).toFloat()
        val padding = 24f
        val left = (width - size) / 2f + padding
        val top = (height - size) / 2f + padding
        rectF.set(left, top, left + size - padding * 2, top + size - padding * 2)

        var startAngle = -90f
        for (slice in slices) {
            val sweepAngle = (slice.amount / total) * 360f * sweepProgress
            slicePaint.color = slice.color
            canvas.drawArc(rectF, startAngle, sweepAngle, true, slicePaint)
            startAngle += sweepAngle
        }

        val centerX = width / 2f
        val centerY = height / 2f
        val holeRadius = (size - padding * 2) * 0.28f
        canvas.drawCircle(centerX, centerY, holeRadius, holePaint)

        canvas.drawText("總支出", centerX, centerY - 12f, textPaint.apply { textSize = 30f })
        canvas.drawText("$${total.toInt()}", centerX, centerY + 32f, textPaint.apply { textSize = 40f })
    }
}