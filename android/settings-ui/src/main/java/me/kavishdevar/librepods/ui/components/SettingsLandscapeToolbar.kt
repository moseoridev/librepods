package me.kavishdevar.librepods.ui.components

import android.animation.AnimatorInflater
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.animation.PathInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import me.kavishdevar.librepods.ui.R
import kotlin.math.roundToInt

private val LocalLandscapeToolbarHost = staticCompositionLocalOf<FrameLayout> {
    error("Landscape toolbar requires a window content host")
}

/** Keep the canvas-blur view a platform sibling of the pane it samples. */
fun ComponentActivity.setSettingsLandscapeContent(content: @Composable () -> Unit) {
    val root = FrameLayout(this)
    root.addView(ComposeView(this).apply {
        setContent { CompositionLocalProvider(LocalLandscapeToolbarHost provides root, content = content) }
    }, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
    setContentView(root)
}

/**
 * The landscape action menu stays in place as its floating projection fades in.
 * The inline title leaves independently. Each action keeps the same input and accessibility node.
 */
@Composable
fun SettingsLandscapeToolbar(
    title: String,
    cancelLabel: String,
    saveLabel: String,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    appBar: SettingsSplitAppBarState,
    scroll: ScrollState,
    textColor: Color,
    dark: Boolean,
    height: Dp,
) {
    val host = LocalLandscapeToolbarHost.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val safe = WindowInsets.safeDrawing
    val left = safe.getLeft(density, direction)
    val right = safe.getRight(density, direction)
    val heightPx = with(density) { height.roundToPx() }
    val toolbar = remember(host) { LandscapeToolbarView(host.context) }
    DisposableEffect(host, toolbar, appBar) {
        host.addView(toolbar, FrameLayout.LayoutParams(MATCH_PARENT, heightPx, Gravity.TOP))
        appBar.invalidateFloatingSurface = toolbar::invalidateProjection
        onDispose {
            appBar.invalidateFloatingSurface = null
            host.removeView(toolbar)
        }
    }
    LaunchedEffect(toolbar, appBar, scroll) {
        snapshotFlow { appBar.bottom to scroll.value }.collect {
            toolbar.invalidateProjection()
        }
    }
    val barPosition = remember(appBar) {
        derivedStateOf {
            when (appBar.bottom) {
                appBar.height -> BarPosition.Inline
                0 -> BarPosition.Hidden
                else -> BarPosition.Travelling
            }
        }
    }.value
    SideEffect {
        toolbar.layoutDirection = if (direction == LayoutDirection.Rtl) View.LAYOUT_DIRECTION_RTL
            else View.LAYOUT_DIRECTION_LTR
        val params = toolbar.layoutParams as FrameLayout.LayoutParams
        if (params.height != heightPx || params.leftMargin != left || params.rightMargin != right) {
            params.height = heightPx
            params.leftMargin = left
            params.rightMargin = right
            toolbar.layoutParams = params
        }
        toolbar.bind(title, cancelLabel, saveLabel, onCancel, onSave,
            textColor.toArgb(), dark, configuration.screenHeightDp, configuration.fontScale, barPosition)
    }
}

private enum class BarPosition { Inline, Travelling, Hidden }

private class LandscapeToolbarView(context: Context) : FrameLayout(context) {
    private val projection = View(context).apply {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        elevation = pixels(4)
    }
    private val projectionLayer = FrameLayout(context).apply {
        clipChildren = false
        clipToPadding = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        addView(projection, LayoutParams(WRAP_CONTENT, dp(48)))
    }
    private val title = TextView(context).apply {
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        setSingleLine()
        ellipsize = TextUtils.TruncateAt.END
        typeface = secFace(700)
        isAccessibilityHeading = true
        setPaddingRelative(dp(28), 0, 0, 0)
    }
    private val cancel = ActionLabel(context, endPadding = 8)
    private val save = ActionLabel(context, endPadding = 12)
    private val menu = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        setPaddingRelative(dp(12), 0, dp(16), 0)
        addView(cancel, LinearLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT))
        addView(save, LinearLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT))
    }
    private var darkSurface: Boolean? = null
    private var canvasBlur = false
    private var hasPendingProjectionRefresh = false
    private val refreshProjection = Runnable {
        hasPendingProjectionRefresh = false
        projection.invalidate()
    }
    private var position: BarPosition? = null
    private var titleFade: ObjectAnimator? = null
    private var projectionFade: ObjectAnimator? = null

    init {
        addView(title, LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.START))
        addView(projectionLayer, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        addView(menu, LayoutParams(WRAP_CONTENT, MATCH_PARENT, Gravity.END))
    }

    fun bind(
        titleText: String,
        cancelText: String,
        saveText: String,
        onCancel: () -> Unit,
        onSave: () -> Unit,
        color: Int,
        dark: Boolean,
        screenHeightDp: Int,
        fontScale: Float,
        barPosition: BarPosition,
    ) {
        title.text = titleText
        title.setTextColor(color)
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (screenHeightDp >= 442) 20f else 19f)
        cancel.bind(cancelText, color, fontScale, onCancel)
        save.bind(saveText, color, fontScale, onSave)
        if (darkSurface != dark) {
            darkSurface = dark
            updateProjection(dark)
            cancel.setRecoil(dark, screenHeightDp)
            save.setRecoil(dark, screenHeightDp)
        }
        if (position != barPosition) updateVisibility(barPosition)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val projectionWidth = (menu.measuredWidth - dp(4) - dp(12)).coerceAtLeast(0)
        projection.measure(
            MeasureSpec.makeMeasureSpec(projectionWidth, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(dp(48), MeasureSpec.EXACTLY),
        )
        title.measure(
            MeasureSpec.makeMeasureSpec((measuredWidth - menu.measuredWidth).coerceAtLeast(0), MeasureSpec.EXACTLY),
            heightMeasureSpec,
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val projectionLeft = if (layoutDirection == LAYOUT_DIRECTION_RTL) menu.left + dp(12)
            else menu.left + dp(4)
        val projectionTop = (height - projection.measuredHeight) / 2
        projection.layout(projectionLeft, projectionTop,
            projectionLeft + projection.measuredWidth, projectionTop + projection.measuredHeight)
    }

    private fun updateProjection(dark: Boolean) {
        SettingsWindowBlur.clear(projection)
        projection.clipToOutline = false
        projection.backgroundTintList = null
        projection.background = GradientDrawable().apply {
            cornerRadius = pixels(999)
            setColor(if (dark) 0xE63A3A3D.toInt() else 0xE6FCFCFF.toInt())
        }
        canvasBlur = SettingsWindowBlur.applyToolbarProjection(projection, dark)
        if (canvasBlur) {
            projection.clipToOutline = true
            projection.backgroundTintList = android.content.res.ColorStateList.valueOf(0)
        }
    }

    private fun updateVisibility(next: BarPosition) {
        val previous = position
        position = next
        val inline = next == BarPosition.Inline
        title.importantForAccessibility =
            if (inline) IMPORTANT_FOR_ACCESSIBILITY_AUTO else IMPORTANT_FOR_ACCESSIBILITY_NO
        if (previous == null) {
            title.alpha = if (inline) 1f else 0f
            projectionLayer.alpha = if (inline) 0f else 1f
            return
        }

        if (inline != (previous == BarPosition.Inline)) {
            projectionFade?.cancel()
            projectionFade = ObjectAnimator.ofFloat(projectionLayer, View.ALPHA, if (inline) 0f else 1f).apply {
                duration = SettingsWindowBlur.toolbarProjectionDuration
                interpolator = PathInterpolator(0f, 0f, 1f, 1f)
                addUpdateListener { invalidateProjection() }
                start()
            }
        }

        // The offset callback cancels the toolbar's 150ms show animator at the inline height.
        // From that same callback the compact layout applies the full title alpha.
        if (inline) {
            titleFade?.cancel()
            title.alpha = 1f
        } else if (next == BarPosition.Hidden || previous == BarPosition.Inline) {
            titleFade?.cancel()
            titleFade = ObjectAnimator.ofFloat(title, View.ALPHA, 0f).apply {
                duration = if (next == BarPosition.Hidden) 0L else 100L
                start()
            }
        }
    }

    fun invalidateProjection() {
        if (canvasBlur && projectionLayer.alpha > 0f && !hasPendingProjectionRefresh) {
            hasPendingProjectionRefresh = true
            postDelayed(refreshProjection, 10L)
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(refreshProjection)
        hasPendingProjectionRefresh = false
        titleFade?.cancel()
        projectionFade?.cancel()
        super.onDetachedFromWindow()
    }

    private fun pixels(dp: Int): Float = dp * resources.displayMetrics.density
    private fun dp(value: Int): Int = pixels(value).roundToInt()

    private class ActionLabel(context: Context, endPadding: Int) : TextView(context) {
        init {
            val density = resources.displayMetrics.density
            gravity = Gravity.CENTER
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            typeface = secFace(600)
            minimumWidth = (34 * density).roundToInt()
            setPaddingRelative((8 * density).roundToInt(), 0, (endPadding * density).roundToInt(), 0)
            isFocusable = true
            isSaveEnabled = false
            stateListAnimator = AnimatorInflater.loadStateListAnimator(context, R.animator.settings_action_pill_recoil)
        }

        fun setRecoil(dark: Boolean, screenHeightDp: Int) {
            val density = resources.displayMetrics.density
            val inset = ((if (screenHeightDp >= 442) 6 else 4) * density).roundToInt()
            val pressColor = if (dark) 0x33FFFFFF else 0x1A000000
            background = InsetDrawable(SettingsActionRecoilDrawable(pressColor, 24 * density), 0, inset, 0, inset)
        }

        override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

        fun bind(label: String, color: Int, fontScale: Float, action: () -> Unit) {
            text = label
            setTextColor(color)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f * fontScale.coerceAtMost(1.2f))
            setOnClickListener { action() }
        }
    }
}

private fun secFace(weight: Int): Typeface =
    Typeface.create(Typeface.create("sec", Typeface.NORMAL), weight, false)
