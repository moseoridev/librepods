package me.kavishdevar.librepods.ui.components

import android.graphics.Interpolator
import android.graphics.drawable.GradientDrawable
import android.view.animation.AnimationUtils
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import me.kavishdevar.librepods.ui.theme.settingsIsDarkTheme

/**
 * Draws the transient SESL thumb over a vertical scroll viewport. [heightOverhang] is the part
 * of the source viewport measured past the visible bottom, in pixels. [horizontalInset] locates
 * the scroll viewport within its parent, in pixels.
 */
@Composable
fun Modifier.settingsScrollbar(
    scrollState: ScrollState,
    horizontalInset: Int = 0,
    heightOverhang: Int = 0,
    useViewFadeClock: Boolean = false,
    onOpacityChange: (() -> Unit)? = null,
): Modifier {
    return settingsScrollbar(scrollState, { scrollState.value }, { scrollState.maxValue }, horizontalInset,
        heightOverhang, useViewFadeClock, onOpacityChange)
}

@Composable
fun Modifier.settingsScrollbar(
    scrollState: SettingsPlatformScrollState,
    horizontalInset: Int,
    heightOverhang: Int,
    useViewFadeClock: Boolean,
): Modifier = settingsScrollbar(scrollState, { scrollState.value }, { scrollState.maxValue }, horizontalInset,
    heightOverhang, useViewFadeClock)

@Composable
private fun Modifier.settingsScrollbar(
    scrollState: Any,
    scrollPosition: () -> Int,
    scrollRange: () -> Int,
    horizontalInset: Int,
    heightOverhang: Int,
    useViewFadeClock: Boolean,
    onOpacityChange: (() -> Unit)? = null,
): Modifier {
    val fill = if (settingsIsDarkTheme()) 0x3DFCFCFF else 0x3D010102
    var alpha by remember(scrollState) { mutableIntStateOf(0) }
    val interpolator = remember(scrollState) { Interpolator(1, 2) }
    val values = remember(scrollState) { FloatArray(1) }
    var viewFadeFrame by remember(scrollState) { mutableIntStateOf(0) }
    var viewFadeFinished by remember(scrollState) { mutableStateOf(false) }
    LaunchedEffect(scrollState, useViewFadeClock) {
        // View displays full drawable alpha immediately and restarts the timer on each scroll.
        val opaque = floatArrayOf(255f)
        val transparent = floatArrayOf(0f)
        snapshotFlow { scrollPosition() }.drop(1).collectLatest {
            viewFadeFrame = 0
            alpha = 255
            delay(1500L)
            val start = if (useViewFadeClock) AnimationUtils.currentAnimationTimeMillis().toInt()
                else withFrameMillis { it.toInt() }
            interpolator.setKeyFrame(0, start, opaque)
            interpolator.setKeyFrame(1, start + 250, transparent)
            if (useViewFadeClock) {
                // View installs the keyframes from its scheduled fade callback, then
                // samples uptime at draw rather than using Choreographer's frame time.
                viewFadeFinished = false
                viewFadeFrame = 1
                while (!viewFadeFinished) {
                    withFrameMillis { viewFadeFrame++ }
                }
                withFrameMillis {
                    alpha = 0
                    viewFadeFrame = 0
                }
            } else {
                do {
                    withFrameMillis { now ->
                        interpolator.timeToValues(now.toInt(), values)
                        alpha = values[0].roundToInt()
                    }
                } while (alpha > 0)
            }
        }
    }
    return drawWithCache {
        // Base.V35.Theme.AppCompat's sesl_scroll_thumb is a layer-list with a single shape.
        val width = 3.dp.roundToPx()
        val rightInset = 10.dp.roundToPx()
        val leftInset = 11.dp.roundToPx()
        val drawableWidth = leftInset + width + rightInset
        val topPadding = 10.dp.roundToPx()
        val extent = size.height.roundToInt() + heightOverhang
        val track = extent - 2 * topPadding
        val left = if (layoutDirection == LayoutDirection.Rtl) {
            horizontalInset + leftInset
        } else {
            size.width.roundToInt() - horizontalInset - rightInset - width
        }
        var previousOpacity = 0
        val thumb = GradientDrawable().apply {
            setColor(fill)
            cornerRadius = 3.dp.toPx()
        }
        onDrawWithContent {
            drawContent()
            val range = scrollRange()
            val opacity = if (viewFadeFrame != 0) {
                if (interpolator.timeToValues(values) == Interpolator.Result.FREEZE_END) {
                    // View draws the last drawable alpha on the frame that ends the fade.
                    viewFadeFinished = true
                    thumb.alpha
                } else values[0].roundToInt()
            } else alpha
            if (onOpacityChange != null && previousOpacity != opacity) {
                previousOpacity = opacity
                onOpacityChange()
            }
            if (opacity > 0 && range in 1 until Int.MAX_VALUE && track > 0) {
                // ScrollBarDrawable and ScrollBarUtils use the full View extent and range,
                // with the track shortened by the framework's vertical scrollbar padding.
                val length = maxOf(2 * drawableWidth, (track.toFloat() * extent / (extent + range)).roundToInt())
                val travel = track - length
                val offset = minOf(travel, (travel.toFloat() * scrollPosition() / range).roundToInt())
                val top = topPadding + offset
                thumb.alpha = opacity
                thumb.setBounds(left, top, left + width, top + length)
                drawIntoCanvas { thumb.draw(it.nativeCanvas) }
            }
        }
    }
}
