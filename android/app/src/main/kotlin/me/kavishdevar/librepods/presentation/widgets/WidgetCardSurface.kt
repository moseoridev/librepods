package me.kavishdevar.librepods.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import me.kavishdevar.librepods.ui.theme.SettingsStyle

/**
 * UI85 paints the square card and then lets View overlay the framework's four corner drawables.
 * Use the device's own drawable resources when present. Other platforms retain the settings shape.
 */
@Composable
internal fun Modifier.widgetCardSurface(card: Color, page: Color): Modifier {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val corners = remember(context, configuration, page) {
        listOf("sem_top_left_round", "sem_top_right_round", "sem_bottom_left_round",
            "sem_bottom_right_round").map { name ->
            val id = context.resources.getIdentifier(name, "drawable", "android")
            if (id == 0) null else context.getDrawable(id)?.mutate()?.apply { setTint(page.toArgb()) }
        }
    }
    val radiusId = remember(context, configuration) {
        context.resources.getIdentifier("sem_rounded_corner_radius", "dimen", "android")
    }
    if (radiusId == 0 || corners.any { it == null }) return background(card, SettingsStyle.GroupShape)

    val radius = context.resources.getDimensionPixelSize(radiusId)
    val (topLeft, topRight, bottomLeft, bottomRight) = corners.filterNotNull()
    return background(card).drawWithCache {
        val width = size.width.toInt()
        val height = size.height.toInt()
        topLeft.setBounds(0, 0, radius, radius)
        topRight.setBounds(width - radius, 0, width, radius)
        bottomLeft.setBounds(0, height - radius, radius, height)
        bottomRight.setBounds(width - radius, height - radius, width, height)
        onDrawWithContent {
            drawContent()
            drawIntoCanvas { canvas ->
                topLeft.draw(canvas.nativeCanvas)
                topRight.draw(canvas.nativeCanvas)
                bottomLeft.draw(canvas.nativeCanvas)
                bottomRight.draw(canvas.nativeCanvas)
            }
        }
    }
}
