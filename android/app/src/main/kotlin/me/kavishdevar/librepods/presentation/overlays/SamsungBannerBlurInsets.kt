package me.kavishdevar.librepods.presentation.overlays

import android.graphics.Rect
import android.os.Build
import android.view.WindowManager
import kotlin.math.ceil
import kotlin.math.roundToInt

internal object SamsungBannerBlurInsets {
    private class Fields {
        val surface = WindowManager.LayoutParams::class.java.getField("surfaceInsets")
        val manual = WindowManager.LayoutParams::class.java.getField("hasManualSurfaceInsets")
        val preserve = WindowManager.LayoutParams::class.java.getField("preservePreviousSurfaceInsets")
    }

    private val fields by lazy { runCatching { Fields() }.getOrNull() }

    fun apply(params: WindowManager.LayoutParams, density: Float): Boolean {
        if (Build.VERSION.SDK_INT < 36 || !Build.MANUFACTURER.equals("samsung", ignoreCase = true)) return false
        val fields = fields ?: return false
        return runCatching {
            // PhoneWindow allocates three times the 8dp decor elevation around the window.
            // The Easy Setup drawable adds 16dp above and below its panel inside that surface.
            val shadow = ceil(3 * 8 * density).toInt()
            val vertical = shadow + (16 * density).roundToInt()
            val insets = fields.surface.get(params) as Rect
            fields.manual.setBoolean(params, true)
            fields.preserve.setBoolean(params, false)
            insets.set(shadow, vertical, shadow, vertical)
            true
        }.getOrDefault(false)
    }
}
