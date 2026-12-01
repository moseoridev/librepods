package me.kavishdevar.librepods.ui.components

import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/** Decorative settings image using the platform's ImageView scaling and bitmap filtering. */
@Composable
fun SettingsDrawableImage(drawable: Drawable, modifier: Modifier = Modifier) {
    AndroidView(
        factory = ::ImageView,
        modifier = modifier,
        update = { it.setImageDrawable(drawable) },
    )
}
