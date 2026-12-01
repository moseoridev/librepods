package me.kavishdevar.librepods.ui.components

import android.animation.AnimatorInflater
import android.content.Context
import android.graphics.ColorFilter
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import me.kavishdevar.librepods.ui.R

/** A View-owned thumbnail click and recoil, with property damage submitted to the window. */
@Composable
fun SettingsThumbnailRecoil(
    drawable: Drawable,
    modifier: Modifier = Modifier,
    colorFilter: ColorFilter? = null,
    onClick: () -> Unit,
) {
    val click by rememberUpdatedState(onClick)
    AndroidView(
        modifier = modifier,
        factory = { context -> RecoilCell(context).apply { setOnClickListener { click() } } },
        update = { cell ->
            if (cell.image.drawable !== drawable) cell.image.setImageDrawable(drawable)
            if (cell.image.colorFilter !== colorFilter) cell.image.colorFilter = colorFilter
        },
    )
}

private class RecoilCell(context: Context) : FrameLayout(context) {
    val image = RecoilImage(context).apply {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        stateListAnimator = AnimatorInflater.loadStateListAnimator(context, R.animator.settings_image_recoil)
    }

    init {
        addView(image, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    override fun onDescendantInvalidated(child: View, target: View) {
        if (target === image && image.isUpdatingScale && image.isPressed && isHardwareAccelerated) {
            // During a hold the recorded scene already references this image's RenderNode.
            // Send only the scale damage to the window. Release uses ordinary View invalidation.
            val decor = rootView
            val window = decor.parent
            if (window != null) {
                window.onDescendantInvalidated(decor, target)
                return
            }
        }
        super.onDescendantInvalidated(child, target)
    }
}

private class RecoilImage(context: Context) : ImageView(context) {
    var isUpdatingScale = false
        private set

    override fun setScaleX(scaleX: Float) = updateScale { super.setScaleX(scaleX) }

    override fun setScaleY(scaleY: Float) = updateScale { super.setScaleY(scaleY) }

    private inline fun updateScale(update: () -> Unit) {
        isUpdatingScale = true
        try {
            update()
        } finally {
            isUpdatingScale = false
        }
    }
}
