package cn.blbkr.homeworkscan

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.max

/**
 * 轻量柱状图控件：纯 Canvas 绘制，无需第三方图表库。
 * 每个柱子显示数值（顶部）与标签（底部）。
 */
class BarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    data class Bar(val label: String, val value: Double, val color: Int)

    var bars: List<Bar> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF666666.toInt()
        textSize = sp(12f)
        textAlign = Paint.Align.CENTER
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF333333.toInt()
        textSize = sp(13f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFDDDDDD.toInt()
        strokeWidth = dp(1f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (bars.isEmpty()) return

        val padL = dp(12f)
        val padR = dp(12f)
        val padT = dp(24f)
        val padB = dp(30f)
        val chartW = width - padL - padR
        val chartH = height - padT - padB
        if (chartW <= 0 || chartH <= 0) return

        val maxValue = max(1.0, bars.maxOf { it.value })

        // 底部轴线
        canvas.drawLine(padL, padT + chartH, width - padR, padT + chartH, axisPaint)

        val slotW = chartW / bars.size
        val barW = minOf(slotW * 0.6f, dp(56f))

        bars.forEachIndexed { i, bar ->
            val cx = padL + slotW * i + slotW / 2f
            val h = (chartH * (bar.value / maxValue)).toFloat()
            val top = padT + chartH - h

            barPaint.color = bar.color
            canvas.drawRoundRect(
                RectF(cx - barW / 2f, top, cx + barW / 2f, padT + chartH),
                dp(6f), dp(6f), barPaint
            )

            // 柱顶数值（整数显示）
            valuePaint.color = bar.color
            val valueText = trimNum(bar.value)
            canvas.drawText(valueText, cx, top - dp(6f), valuePaint)

            // 底部标签（过长时两行省略）
            labelPaint.color = 0xFF666666.toInt()
            val label = if (bar.label.length > 6) bar.label.take(5) + "…" else bar.label
            canvas.drawText(label, cx, padT + chartH + dp(18f), labelPaint)
        }
    }

    private fun trimNum(v: Double): String =
        if (v == v.toLong().toDouble()) v.toLong().toString()
        else String.format("%.1f", v)

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun sp(v: Float): Float = v * resources.displayMetrics.scaledDensity
}
