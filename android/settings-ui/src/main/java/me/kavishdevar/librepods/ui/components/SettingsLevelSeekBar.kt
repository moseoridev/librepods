package me.kavishdevar.librepods.ui.components

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.MotionEvent
import android.view.View
import android.widget.SeekBar
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import me.kavishdevar.librepods.ui.theme.interactionFeedback
import me.kavishdevar.librepods.ui.theme.sliderThumbCore
import me.kavishdevar.librepods.ui.theme.sliderTrack
import kotlin.math.roundToInt

/**
 * The 21dp SESL mode-8 seek bar. Platform SeekBar supplies touch, keyboard and accessibility
 * behavior. Native drawables preserve the integer bounds of the ticks and stroked thumb.
 */
@Composable
fun SettingsLevelSeekBar(
    value: Int,
    maximum: Int,
    onValueChange: (Int) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    viewLevelTouch: Boolean = false,
) {
    require(maximum > 1)
    val onChange = rememberUpdatedState(onValueChange)
    val colors = MaterialTheme.colorScheme
    val track = colors.sliderTrack.toArgb()
    val fill = colors.sliderThumbCore.toArgb()
    val tick = colors.outline.toArgb()
    val ring = colors.primary.toArgb()
    val pressed = colors.interactionFeedback.toArgb()
    AndroidView(
        factory = { context ->
            LevelSeekBarView(context, viewLevelTouch).apply {
                onTouchProgress = { onChange.value(it) }
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(view: SeekBar, progress: Int, fromUser: Boolean) {
                        if (fromUser) onChange.value(progress)
                    }

                    override fun onStartTrackingTouch(view: SeekBar) = Unit
                    override fun onStopTrackingTouch(view: SeekBar) = Unit
                })
            }
        },
        modifier = modifier.height(21.dp),
        update = {
            it.contentDescription = contentDescription
            it.max = maximum
            it.progress = value
            it.setPalette(track, fill, tick, ring, pressed)
        },
    )
}

private class LevelSeekBarView(context: Context, private val viewLevelTouch: Boolean) : SeekBar(context) {
    var onTouchProgress: (Int) -> Unit = {}
    private var dragging = false
    private val density = context.resources.displayMetrics.density
    private val inset = 7 * density
    private val trackHeight = pixels(14)
    private val thumbDiameter = pixels(20)
    private val halfTick = pixels(8) / 2
    // The mode-8 layer holds a plain GradientDrawable at draw time.
    private val levelTrack = GradientDrawable().apply { cornerRadius = inset }
    private val levelThumb = GradientDrawable().apply { shape = GradientDrawable.OVAL }
    private val levelTick = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setBounds(-halfTick, -halfTick, halfTick, halfTick)
    }
    private val feedback = RippleDrawable(ColorStateList.valueOf(0), null, null).apply { radius = pixels(16) }

    init {
        val padding = pixels(16)
        setPaddingRelative(padding, 0, padding, 0)
        progressDrawable = null
        thumb = null
        tickMark = null
        splitTrack = false
        if (viewLevelTouch) {
            background = null
            feedback.callback = this
        } else {
            background = feedback
        }
    }

    fun setPalette(track: Int, fill: Int, tick: Int, ring: Int, pressed: Int) {
        levelTrack.setColor(track)
        levelThumb.setColor(fill)
        levelThumb.setStroke(pixels(2), ring)
        levelTick.setColor(tick)
        feedback.setColor(ColorStateList.valueOf(pressed))
        invalidate()
    }

    override fun onSizeChanged(width: Int, height: Int, previousWidth: Int, previousHeight: Int) {
        super.onSizeChanged(width, height, previousWidth, previousHeight)
        val top = (height - trackHeight) / 2
        levelTrack.setBounds(paddingLeft, top, width - paddingRight, top + trackHeight)
        if (viewLevelTouch) feedback.setBounds(0, 0, width, height)
    }

    override fun onDraw(canvas: Canvas) {
        val length = width - paddingLeft - paddingRight
        if (viewLevelTouch) feedback.draw(canvas)
        levelTrack.draw(canvas)

        val spacing = (length - 2 * inset) / max
        canvas.save()
        canvas.translate(paddingLeft + inset, height / 2f)
        repeat(max + 1) {
            levelTick.draw(canvas)
            canvas.translate(spacing, 0f)
        }
        canvas.restore()

        if (!viewLevelTouch) updateThumbBounds()
        levelThumb.draw(canvas)
    }

    override fun draw(canvas: Canvas) {
        if (viewLevelTouch) updateThumbBounds()
        super.draw(canvas)
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        if (viewLevelTouch && feedback.setState(drawableState)) invalidate()
    }

    override fun verifyDrawable(who: Drawable): Boolean = who === feedback || super.verifyDrawable(who)

    private fun updateThumbBounds() {
        val travel = width - paddingLeft - paddingRight - (2 * inset).toInt()
        val distance = (travel * progress.toFloat() / max).roundToInt()
        val position = if (layoutDirection == View.LAYOUT_DIRECTION_RTL) travel - distance else distance
        val left = paddingLeft + inset.toInt() + position - thumbDiameter / 2
        val top = (height - thumbDiameter) / 2
        levelThumb.setBounds(left, top, left + thumbDiameter, top + thumbDiameter)
        feedback.setHotspotBounds(left, top, left + thumbDiameter, top + thumbDiameter)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!viewLevelTouch) return super.onTouchEvent(event)
        if (!isEnabled) return false
        // In the widget layout SESL takes the direct-touch path, including on DOWN.
        // Mode 8 steps immediately and does not start the seamless release animator.
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragging = true
                isPressed = true
                trackPosition(event)
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> if (dragging) trackPosition(event)
            MotionEvent.ACTION_UP -> {
                trackPosition(event)
                finishTouch()
            }
            MotionEvent.ACTION_CANCEL -> finishTouch()
        }
        return true
    }

    private fun trackPosition(event: MotionEvent) {
        val x = event.x.roundToInt()
        val width = (width - paddingLeft - paddingRight).coerceAtLeast(1)
        val offset = (x - paddingLeft).coerceIn(0, width)
        val distance = if (layoutDirection == View.LAYOUT_DIRECTION_RTL) width - offset else offset
        val next = (distance.toFloat() / width * (max - min) + min).roundToInt()
        feedback.setHotspot(x.toFloat(), event.y.roundToInt().toFloat())
        if (next != progress) {
            progress = next
            updateThumbBounds()
            onTouchProgress(next)
        }
    }

    private fun finishTouch() {
        dragging = false
        isPressed = false
        invalidate()
    }

    private fun pixels(dp: Int): Int = (dp * density).roundToInt()
}
