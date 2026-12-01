package me.kavishdevar.librepods.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.view.MotionEvent
import android.view.View
import android.widget.ScrollView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

class SettingsPlatformScrollState {
    var value by mutableIntStateOf(0)
        internal set
    var maxValue by mutableIntStateOf(0)
        internal set
}

/** Keep stretch, background and the post-child gradient on the platform ScrollView's RenderNode. */
@Composable
fun SettingsPlatformScrollBody(
    state: SettingsPlatformScrollState,
    background: Color,
    sideInset: Dp,
    bottomOverhang: Dp,
    content: @Composable () -> Unit,
) {
    val composition = rememberCompositionContext()
    val currentContent by rememberUpdatedState(content)
    val density = LocalDensity.current
    val overhang = with(density) { bottomOverhang.roundToPx() }
    val fadeLimit = with(density) { 120.dp.roundToPx() }
    val color = background.toArgb()
    AndroidView(
        modifier = Modifier.fillMaxSize().settingsViewScrollViewport(sideInset, bottomOverhang),
        factory = { context ->
            PlatformScrollBody(context, state, color).apply {
                addView(ComposeView(context).apply {
                    setParentCompositionContext(composition)
                    setContent { Column(Modifier.fillMaxWidth()) { currentContent() } }
                })
            }
        },
        update = { it.update(color, overhang, fadeLimit) },
    )
}

private class PlatformScrollBody(
    context: Context,
    private val state: SettingsPlatformScrollState,
    color: Int,
) : ScrollView(context) {
    private var fadePaint = settingsBottomFadePaint(color, .04f, .35f, .6f, useViewDrawPath = true)
    private var fill = color
    private val shaderMatrix = Matrix()
    private var overhang = 0
    private var fadeLimit = 0
    private var initialTouch: MotionEvent? = null
    private var handlingTouch = false

    init {
        setBackgroundColor(color)
        overScrollMode = View.OVER_SCROLL_ALWAYS
        isVerticalScrollBarEnabled = false
        isFocusable = false
    }

    fun update(color: Int, overhang: Int, fadeLimit: Int) {
        if (color != fill) {
            fill = color
            setBackgroundColor(color)
            fadePaint = settingsBottomFadePaint(color, .04f, .35f, .6f, useViewDrawPath = true)
        }
        if (this.overhang != overhang || this.fadeLimit != fadeLimit) {
            this.overhang = overhang
            this.fadeLimit = fadeLimit
            invalidate()
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            initialTouch?.recycle()
            initialTouch = MotionEvent.obtainNoHistory(event)
            handlingTouch = false
        }
        val handled = super.dispatchTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            initialTouch?.recycle()
            initialTouch = null
        }
        return handled
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        val intercepted = super.onInterceptTouchEvent(event)
        if (intercepted && !handlingTouch &&
            event.actionMasked == MotionEvent.ACTION_MOVE && event.pointerCount == 1
        ) {
            // ComposeView is a single touch target even over labels and separators.
            // Replay down through interception to reset the drag flag before ScrollView applies slop.
            val down = initialTouch ?: return intercepted
            if (event.getPointerId(0) != down.getPointerId(0)) return intercepted
            handlingTouch = true
            super.onInterceptTouchEvent(down)
            super.onTouchEvent(down)
            super.onTouchEvent(event)
        }
        return intercepted
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        handlingTouch = true
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        initialTouch?.recycle()
        initialTouch = null
        super.onDetachedFromWindow()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        state.maxValue = ((getChildAt(0)?.height ?: 0) - height).coerceAtLeast(0)
        state.value = scrollY.coerceIn(0, state.maxValue)
    }

    override fun onScrollChanged(x: Int, y: Int, oldX: Int, oldY: Int) {
        super.onScrollChanged(x, y, oldX, oldY)
        state.value = y.coerceIn(0, state.maxValue)
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val visibleHeight = height - overhang
        val band = minOf(fadeLimit, visibleHeight / 2)
        if (band <= 0) return
        val bottom = visibleHeight + scrollY
        shaderMatrix.setScale(1f, band.toFloat())
        shaderMatrix.postRotate(180f)
        shaderMatrix.postTranslate(0f, bottom.toFloat())
        fadePaint.shader?.setLocalMatrix(shaderMatrix)
        val save = canvas.save()
        canvas.clipRect(0, scrollY, width, bottom)
        canvas.drawRect(0f, (bottom - band).toFloat(), width.toFloat(), bottom.toFloat(), fadePaint)
        canvas.restoreToCount(save)
    }
}
