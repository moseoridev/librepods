package me.kavishdevar.librepods.ui.components

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.animation.Animation
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import android.view.animation.Transformation
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.CompoundButton
import android.widget.Switch
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import me.kavishdevar.librepods.ui.theme.interactionFeedback
import kotlin.math.roundToInt

/** A standalone SwitchCompat-style control for settings built from View layouts. */
@Composable
fun SettingsViewSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    thumb: Drawable,
    modifier: Modifier = Modifier,
) {
    val onChange = rememberUpdatedState(onCheckedChange)
    val colors = MaterialTheme.colorScheme
    val feedback = colors.interactionFeedback.toArgb()
    AndroidView(
        factory = { ViewSwitch(it) },
        modifier = modifier.size(width = 32.dp, height = 20.dp),
        update = {
            it.contentDescription = contentDescription
            it.setAppearance(thumb, colors.outline.toArgb(), colors.primary.toArgb(),
                feedback)
            it.isChecked = checked
            it.onToggle = { onChange.value(it) }
        },
    )
}

private class ViewSwitch(context: Context) : CompoundButton(context, null, 0) {
    var onToggle: (Boolean) -> Unit = {}

    private val density = resources.displayMetrics.density
    private val endTrack = track()
    private val startTrack = track()
    private val paint = Paint()
    private val recoil = ValueAnimator.ofFloat(0f).apply {
        addUpdateListener { invalidate() }
    }
    private var thumb: Drawable? = null
    private var position = 0f
    private var trackOff = 0
    private var trackOn = 0
    private var recoilColor = 0
    private var recoilActive = false
    private var recoilPressed = false

    init {
        background = null
        buttonDrawable = null
        minimumWidth = 0
        minimumHeight = 0
        setPadding(0, 0, 0, 0)
        isClickable = true
        isFocusable = true
    }

    private fun track() = GradientDrawable().apply { cornerRadius = 10f * density }

    fun setAppearance(drawable: Drawable, off: Int, on: Int, feedback: Int) {
        if (this.thumb !== drawable) {
            this.thumb?.callback = null
            this.thumb = drawable
            drawable.callback = this
            drawable.state = drawableState
            drawable.jumpToCurrentState()
        }
        trackOff = off
        trackOn = on
        recoilColor = feedback
        invalidate()
    }

    override fun toggle() {
        super.toggle()
        onToggle(isChecked)
    }

    override fun setChecked(checked: Boolean) {
        if (checked == isChecked) return
        super.setChecked(checked)
        val target = if (checked) 1f else 0f
        if (!isAttachedToWindow || !isLaidOut) {
            position = target
            return
        }
        clearAnimation()
        val start = position
        startAnimation(object : Animation() {
            init {
                duration = 300
                interpolator = PathInterpolator(.22f, .25f, 0f, 1f)
            }

            override fun applyTransformation(interpolatedTime: Float, transformation: Transformation) {
                position = (target - start) * interpolatedTime + start
                invalidate()
            }
        })
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        // CompoundButton can dispatch state from its constructor.
        val icon = thumb ?: return
        if (icon.setState(drawableState)) invalidate()
        val active = isPressed || isFocused || isHovered
        val previous = recoil.animatedValue as Float
        if (active) {
            recoil.cancel()
            val target = if (isPressed) 1f else if (isHovered) .6f else .8f
            recoil.setFloatValues(previous, target)
            recoil.interpolator = LinearInterpolator()
            recoil.duration = 100
            recoil.start()
        } else if (recoilActive) {
            recoil.cancel()
            recoil.setFloatValues(if (recoilPressed) 1f else previous, 0f)
            recoil.interpolator = PathInterpolator(.17f, .17f, .67f, 1f)
            recoil.duration = 350
            recoil.start()
        }
        recoilActive = active
        recoilPressed = isPressed
    }

    override fun verifyDrawable(who: Drawable): Boolean = who === thumb || super.verifyDrawable(who)

    override fun getAccessibilityClassName(): CharSequence = Switch::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = accessibilityClassName
    }

    override fun onDraw(canvas: Canvas) {
        val iconSize = (20f * density).roundToInt()
        val top = (height - iconSize) / 2
        val relative = if (layoutDirection == View.LAYOUT_DIRECTION_RTL) 1f - position else position
        val left = (relative * (width - iconSize) + .5f).toInt()
        val strength = recoil.animatedValue as Float
        if (strength > 0f) {
            paint.color = recoilColor
            paint.alpha = (strength * (recoilColor ushr 24)).toInt()
            canvas.drawCircle((left + iconSize / 2).toFloat(), (height / 2).toFloat(),
                (13.5f * density).roundToInt().toFloat(), paint)
        }
        val onAlpha = (position * 255f).toInt().coerceIn(0, 255)
        endTrack.setBounds(0, 0, width, height)
        startTrack.setBounds(0, 0, width, height)
        endTrack.setColor(if (isChecked) trackOn else trackOff)
        startTrack.setColor(if (isChecked) trackOff else trackOn)
        endTrack.alpha = if (isChecked) onAlpha else 255 - onAlpha
        startTrack.alpha = 255 - endTrack.alpha
        endTrack.draw(canvas)
        startTrack.draw(canvas)
        thumb?.let {
            it.setBounds(left, top, left + iconSize, top + iconSize)
            it.draw(canvas)
        }
    }
}
