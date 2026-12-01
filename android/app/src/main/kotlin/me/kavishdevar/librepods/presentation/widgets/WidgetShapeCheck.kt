package me.kavishdevar.librepods.presentation.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path

/** Draw the check in its 25 by 26 viewport before compositing it over the thumbnail. */
internal fun rasterWidgetShapeCheck(width: Int, height: Int, color: Int): Bitmap {
    val xScale = width / 25f
    val yScale = height / 26f
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val mark = Path().apply {
        moveTo(20.75f, 6.791f)
        lineTo(10.282f, 19.099f)
        lineTo(3.25f, 10.832f)
        transform(Matrix().apply { setScale(xScale, yScale) })
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * minOf(xScale, yScale)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    Canvas(bitmap).drawPath(mark, paint)
    return bitmap
}
