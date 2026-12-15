package com.vaaniread.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

class AccuracyRingView(context: Context) : View(context) {
    private var percent: Int = 0
    private var accentColor: Int = 0xFF1D4ED8.toInt()
    private var inkColor: Int = 0xFF0F172A.toInt()

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 22f
        color = 0x3364748B
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 22f
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 48f
        isFakeBoldText = true
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 26f
    }

    fun bind(accuracy: Int, accent: Int, ink: Int) {
        percent = accuracy.coerceIn(0, 100)
        accentColor = accent
        inkColor = ink
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = minOf(width, height).toFloat()
        val pad = 28f
        val rect = RectF((width - size) / 2f + pad, pad, (width + size) / 2f - pad, size - pad)

        arcPaint.color = when {
            percent >= 90 -> 0xFF16A34A.toInt()
            percent >= 75 -> 0xFFD97706.toInt()
            else -> 0xFFDC2626.toInt()
        }
        textPaint.color = inkColor
        subPaint.color = inkColor

        canvas.drawOval(rect, trackPaint)
        canvas.drawArc(rect, -90f, 360f * (percent / 100f), false, arcPaint)
        canvas.drawText("$percent%", width / 2f, height / 2f + 10f, textPaint)
        canvas.drawText("Accuracy", width / 2f, height / 2f + 44f, subPaint)
    }
}

class TrendChartView(context: Context) : View(context) {
    private var values: List<Int> = emptyList()
    private var target: Int = 100
    private var accentColor: Int = 0xFF1D4ED8.toInt()
    private var inkColor: Int = 0xFF0F172A.toInt()

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val targetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
        color = 0x9916A34A.toInt()
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 26f
    }

    fun bind(wcpmPoints: List<Int>, targetWcpm: Int, accent: Int, ink: Int) {
        values = wcpmPoints.takeLast(10)
        target = targetWcpm
        accentColor = accent
        inkColor = ink
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val padL = 48f
        val padR = 32f
        val padT = 36f
        val padB = 40f
        val w = (width - padL - padR).coerceAtLeast(10f)
        val h = (height - padT - padB).coerceAtLeast(10f)

        labelPaint.color = inkColor
        if (values.isEmpty()) {
            canvas.drawText("Complete readings to see the WCPM trend line.", padL, height / 2f, labelPaint)
            return
        }

        val maxVal = maxOf(target + 15, (values.maxOrNull() ?: 60) + 15, 60).toFloat()
        fun yFor(v: Int): Float = padT + h - (v / maxVal) * h

        val targetY = yFor(target)
        canvas.drawLine(padL, targetY, width - padR, targetY, targetPaint)
        canvas.drawText("Target $target", padL, targetY - 8f, labelPaint)

        linePaint.color = accentColor
        dotPaint.color = accentColor

        val stepX = if (values.size == 1) 0f else w / (values.size - 1)
        var prevX = 0f
        var prevY = 0f

        values.forEachIndexed { idx, v ->
            val x = if (values.size == 1) padL + w / 2f else padL + idx * stepX
            val y = yFor(v)
            if (idx > 0) canvas.drawLine(prevX, prevY, x, y, linePaint)
            canvas.drawCircle(x, y, 9f, dotPaint)
            canvas.drawText(v.toString(), x - 14f, y - 16f, labelPaint)
            prevX = x
            prevY = y
        }
    }
}