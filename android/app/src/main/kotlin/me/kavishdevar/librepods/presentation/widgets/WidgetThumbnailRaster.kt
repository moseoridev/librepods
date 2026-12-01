package me.kavishdevar.librepods.presentation.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import kotlin.math.round
import kotlin.math.sqrt

/**
 * Reconstruct the corner presets from radii and rasterize them in their logical viewport.
 * Apply the ImageView tint to the covered pixels, then blend into the card's solid fill.
 */
internal fun rasterWidgetThumbnail(
    thumbnail: WidgetShapeThumbnail,
    width: Int,
    height: Int,
    fill: Int,
    card: Int,
    selectedTint: Int?,
): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(width / ViewportWidth.toFloat(), height / ViewportHeight.toFloat())
    canvas.drawPath(thumbnailPath(thumbnail), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
    val tile = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val paint = Paint().apply {
        colorFilter = selectedTint?.let { PorterDuffColorFilter(it, PorterDuff.Mode.SRC_ATOP) }
    }
    Canvas(tile).apply {
        drawColor(card)
        drawBitmap(bitmap, 0f, 0f, paint)
    }
    bitmap.recycle()
    return tile
}

private const val ViewportWidth = 58
private const val ViewportHeight = 68
private val CircleControl = 4.0 / 3.0 * (sqrt(2.0) - 1.0)

private fun thumbnailPath(thumbnail: WidgetShapeThumbnail): Path = Path().apply {
    fillType = Path.FillType.EVEN_ODD
    moveTo(ViewportWidth / 2f, 0f)
    for (corner in 1..4) {
        val radius = thumbnail.corners[corner % 4].toDouble()
        val scale = radius / 100.0
        fun point(x: Double, y: Double): Pair<Float, Float> {
            val (u, v) = when (corner) {
                1 -> ViewportWidth - y to x
                2 -> ViewportWidth - x to ViewportHeight - y
                3 -> y to ViewportHeight - x
                else -> x to y
            }
            return viewportCoordinate(u) to viewportCoordinate(v)
        }

        fun curve(x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double) {
            val (ax, ay) = point(x1, y1)
            val (bx, by) = point(x2, y2)
            val (cx, cy) = point(x3, y3)
            cubicTo(ax, ay, bx, by, cx, cy)
        }

        if (thumbnail.smooth) {
            val reach = 128.19 * scale
            val (x, y) = point(0.0, reach)
            lineTo(x, y)
            curve(0.0, 83.62 * scale, 4.64 * scale, 67.45 * scale, 13.36 * scale, 51.16 * scale)
            curve(22.07 * scale, 34.86 * scale, 34.86 * scale, 22.07 * scale, 51.16 * scale, 13.36 * scale)
            curve(67.45 * scale, 4.64 * scale, 83.62 * scale, 0.0, reach, 0.0)
        } else {
            val control = radius * (1.0 - CircleControl)
            val (x, y) = point(0.0, radius)
            lineTo(x, y)
            curve(0.0, control, control, 0.0, radius, 0.0)
        }
    }
    close()
}

// The source outlines are serialized to thousandths of a viewport unit.
private fun viewportCoordinate(value: Double): Float = (round(value * 1000) / 1000).toFloat()
