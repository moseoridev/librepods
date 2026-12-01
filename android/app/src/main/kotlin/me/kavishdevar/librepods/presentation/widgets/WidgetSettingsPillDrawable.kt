package me.kavishdevar.librepods.presentation.widgets

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable

/** The DividerButtonLayout's solid smooth rectangle supplies both fill and elevation outline. */
internal class WidgetSettingsPillDrawable(color: Int) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private val fillAlpha = Color.alpha(color)
    private val path = Path()

    override fun onBoundsChange(bounds: Rect) {
        path.reset()
        if (bounds.isEmpty) return
        val left = bounds.left.toFloat()
        val top = bounds.top.toFloat()
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()
        val right = left + width
        val bottom = top + height
        val halfWidth = width / 2f
        val halfHeight = height / 2f

        // The 999dp token is clamped to the smaller half-axis by GradientDrawable. At
        // that radius SemViewUtils reaches its final vertex and control-point factors.
        val scale = minOf(halfWidth, halfHeight) / 100f
        val reach = 128.19f * scale * (1f - .13877845f)
        val control = 83.62f * scale * (1f + .042454004f)
        val a = 67.45f * scale
        val b = 4.64f * scale
        val c = 51.16f * scale
        val d = 13.36f * scale
        val e = 34.86f * scale
        val f = 22.07f * scale
        val rightStart = left + maxOf(halfWidth, width - reach)
        val leftEnd = left + minOf(halfWidth, reach)
        val lowerStart = top + maxOf(halfHeight, height - reach)
        val upperEnd = top + minOf(halfHeight, reach)
        path.apply {
            moveTo(left + halfWidth, top)
            lineTo(rightStart, top)
            cubicTo(right - control, top, right - a, top + b, right - c, top + d)
            cubicTo(right - e, top + f, right - f, top + e, right - d, top + c)
            cubicTo(right - b, top + a, right, top + control, right, upperEnd)
            lineTo(right, lowerStart)
            cubicTo(right, bottom - control, right - b, bottom - a, right - d, bottom - c)
            cubicTo(right - f, bottom - e, right - e, bottom - f, right - c, bottom - d)
            cubicTo(right - a, bottom - b, right - control, bottom, rightStart, bottom)
            lineTo(leftEnd, bottom)
            cubicTo(left + control, bottom, left + a, bottom - b, left + c, bottom - d)
            cubicTo(left + e, bottom - f, left + f, bottom - e, left + d, bottom - c)
            cubicTo(left + b, bottom - a, left, bottom - control, left, lowerStart)
            lineTo(left, upperEnd)
            cubicTo(left, top + control, left + b, top + a, left + d, top + c)
            cubicTo(left + f, top + e, left + e, top + f, left + c, top + d)
            cubicTo(left + a, top + b, left + control, top, leftEnd, top)
            close()
        }
    }

    override fun draw(canvas: Canvas) = canvas.drawPath(path, paint)

    override fun getOutline(outline: Outline) {
        if (path.isEmpty) return
        outline.setPath(path)
        outline.alpha = paint.alpha / 255f
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = fillAlpha * (alpha + (alpha shr 7)) shr 8
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Drawable opacity is no longer used by Android")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
