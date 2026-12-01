package me.kavishdevar.librepods.ui.components

import android.graphics.drawable.Drawable
import android.animation.AnimatorInflater
import android.graphics.ColorFilter
import android.view.View
import android.widget.ImageView
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import me.kavishdevar.librepods.ui.R

/** Decorative settings image using the platform's ImageView scaling and bitmap filtering. */
@Composable
fun SettingsDrawableImage(
    drawable: Drawable,
    modifier: Modifier = Modifier,
    recoilInteractionSource: InteractionSource? = null,
    colorFilter: ColorFilter? = null,
) {
    var image by remember { mutableStateOf<ImageView?>(null) }
    AndroidView(
        factory = { context ->
            ImageView(context).apply {
                if (recoilInteractionSource != null) {
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    stateListAnimator = AnimatorInflater.loadStateListAnimator(context, R.animator.settings_image_recoil)
                    image = this
                }
            }
        },
        modifier = modifier,
        update = {
            it.setImageDrawable(drawable)
            if (colorFilter != null || it.colorFilter != null) it.colorFilter = colorFilter
        },
    )
    if (recoilInteractionSource != null) ForwardSettingsPress(image, recoilInteractionSource)
}
