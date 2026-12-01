package me.kavishdevar.librepods.presentation.widgets

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.ui.components.SettingsDrawableImage

private const val BudsManagerPackage = "com.samsung.accessory.budsunitemgr"

@Composable
internal fun WidgetOpacityGlyph(modifier: Modifier) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val source = remember(context, configuration) { loadManagerWidgetDrawable(context, "sec_ic_opacity") }
    if (source != null) {
        SettingsDrawableImage(source, modifier)
    } else {
        LocalOpacityGlyph(modifier)
    }
}

internal fun loadManagerWidgetDrawable(context: Context, name: String, themed: Boolean = false): Drawable? {
    return try {
        val resources = context.packageManager.getResourcesForApplication(BudsManagerPackage)
        val id = resources.getIdentifier(name, "drawable", BudsManagerPackage)
        if (id == 0) return null
        val theme = if (themed) resources.newTheme().apply {
            applyStyle(resources.getIdentifier("WidgetSettingTheme", "style", BudsManagerPackage), true)
        } else null
        resources.getDrawable(id, theme)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    } catch (_: Resources.NotFoundException) {
        null
    }
}

/** Rasterize the local checkerboard at the source icon's resolution before filtering it to the row. */
@Composable
private fun LocalOpacityGlyph(modifier: Modifier) {
    val resources = LocalContext.current.resources
    val outline = colorResource(R.color.widget_settings_opacity_outline).toArgb()
    val light = colorResource(R.color.widget_settings_opacity_light).toArgb()
    val dark = colorResource(R.color.widget_settings_opacity_dark).toArgb()
    val drawable = remember(resources, outline, light, dark) {
        BitmapDrawable(resources, rasterOpacityGlyph(outline, light, dark)).apply {
            isFilterBitmap = true
        }
    }
    Spacer(modifier.drawWithCache {
        drawable.setBounds(0, 0, size.width.toInt(), size.height.toInt())
        onDrawBehind { drawIntoCanvas { drawable.draw(it.nativeCanvas) } }
    })
}

private fun rasterOpacityGlyph(outline: Int, light: Int, dark: Int): Bitmap {
    val sourceSize = 64
    val bitmap = Bitmap.createBitmap(sourceSize, sourceSize, Bitmap.Config.ARGB_8888).apply {
        density = Bitmap.DENSITY_NONE
    }
    val canvas = Canvas(bitmap)
    val unit = sourceSize / 32f
    val center = sourceSize / 2f
    val radius = 10.5f * unit
    val cell = 5.5f * unit
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val clip = Path().apply { addCircle(center, center, radius, Path.Direction.CW) }
    canvas.save()
    canvas.clipPath(clip)
    for (row in -2 until 2) {
        for (column in -2 until 2) {
            paint.color = if ((row + column) % 2 == 0) dark else light
            val x = center + column * cell
            val y = center + row * cell
            canvas.drawRect(x, y, x + cell, y + cell, paint)
        }
    }
    canvas.restore()
    paint.color = outline
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = unit
    canvas.drawCircle(center, center, radius, paint)
    return bitmap
}
