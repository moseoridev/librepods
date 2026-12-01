package me.kavishdevar.librepods.ui.components

import android.content.Context
import android.view.ViewConfiguration
import android.widget.OverScroller
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import kotlin.math.abs

/** Follow the ScrollView's integer OverScroller samples on the platform frame clock. */
@Composable
fun rememberSettingsViewFling(): FlingBehavior {
    val context = LocalContext.current
    return remember(context) { ViewFling(context) }
}

private class ViewFling(private val context: Context) : FlingBehavior {
    private val configuration = ViewConfiguration.get(context)

    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        val maximum = configuration.scaledMaximumFlingVelocity
        val velocity = initialVelocity.toInt().coerceIn(-maximum, maximum)
        if (abs(velocity) < configuration.scaledMinimumFlingVelocity) return 0f

        val scroller = OverScroller(context)
        scroller.fling(0, 0, 0, velocity, 0, 0, Int.MIN_VALUE, Int.MAX_VALUE, 0, 0)
        var last = 0
        while (!scroller.isFinished) {
            val current = withFrameNanos {
                scroller.computeScrollOffset()
                scroller.currY
            }
            val delta = (current - last).toFloat()
            if (delta != 0f && scrollBy(delta) != delta) {
                val remaining = scroller.currVelocity.toInt().toFloat()
                return if (velocity > 0) remaining else -remaining
            }
            last = current
        }
        return 0f
    }
}

/** Measure the View scroll canvas including its off-window tail, and keep the window clip fixed. */
fun Modifier.settingsViewScrollViewport(sideInset: Dp, bottomOverhang: Dp): Modifier =
    clipToBounds().layout { measurable, constraints ->
        val inset = sideInset.roundToPx()
        val contentWidth = (constraints.maxWidth - 2 * inset).coerceAtLeast(0)
        val contentHeight = constraints.maxHeight + bottomOverhang.roundToPx()
        val scroll = measurable.measure(Constraints.fixed(contentWidth, contentHeight))
        layout(constraints.maxWidth, constraints.maxHeight) {
            scroll.placeRelative(inset, 0)
        }
    }
