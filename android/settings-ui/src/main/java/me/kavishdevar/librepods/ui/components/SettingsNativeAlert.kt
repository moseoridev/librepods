package me.kavishdevar.librepods.ui.components

import android.animation.AnimatorInflater
import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.BlendMode
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.RippleDrawable
import android.text.Layout
import android.text.TextUtils
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
import android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
import android.view.WindowManager
import android.view.WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM
import android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.lang.ref.WeakReference
import kotlin.math.roundToInt
import me.kavishdevar.librepods.ui.R
import me.kavishdevar.librepods.ui.theme.settingsIsDarkTheme

/** Bottom-aligned platform alert for screens using the SESL alert surface. */
@Composable
fun SettingsNativeAlert(
    message: String,
    actions: List<SettingsDialogAction>,
    onDismissRequest: () -> Unit,
    animateWindow: Boolean = false,
    actionRecoil: Boolean = false,
    bodyTopPadding: Dp = 24.dp,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val dark = settingsIsDarkTheme()
    val density = LocalDensity.current
    val layout = LocalLayoutDirection.current
    val dismiss by rememberUpdatedState(onDismissRequest)
    val currentActions by rememberUpdatedState(actions)
    val actionAppearance = actions.map { Triple(it.label, it.enabled, it.tint) }

    DisposableEffect(context, configuration, dark, density, layout, message, actionAppearance, animateWindow, actionRecoil, bodyTopPadding) {
        val inLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val themeMode = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        val theme = Configuration(configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or themeMode
        }
        val dialogContext = ContextThemeWrapper(context, R.style.SettingsNativeAlert).apply {
            applyOverrideConfiguration(theme)
        }
        val dialog = Dialog(dialogContext, R.style.SettingsNativeAlert)
        val viewsContext = dialog.context
        val resources = viewsContext.resources
        val corner = resources.getDimensionPixelSize(R.dimen.settings_alert_corner).toFloat()
        fun dp(value: Int) = with(density) { value.dp.roundToPx() }
        fun sp(value: Int) = with(density) { value.sp.toPx().roundToInt() } *
            (1.3f / density.fontScale).coerceAtMost(1f)
        val mainColor = if (dark) 0xFFFCFCFF.toInt() else 0xFF010102.toInt()
        val bodyColor = if (dark) 0xFFE9E9EC.toInt() else 0xFF252528.toInt()
        val dividerColor = if (dark) 0xFFA3A3A7.toInt() else 0xFF848487.toInt()
        val direction = if (layout == LayoutDirection.Rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        val panel = LinearLayout(viewsContext).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = direction
        }
        val body = LinearLayout(viewsContext).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, with(density) { bodyTopPadding.roundToPx() }, 0, 0)
        }
        val text = TextView(viewsContext).apply {
            this.text = message
            typeface = Typeface.create(Typeface.create("sec", Typeface.NORMAL), 400, false)
            letterSpacing = 0f
            breakStrategy = Layout.BREAK_STRATEGY_HIGH_QUALITY
            setElegantTextHeight(true)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(14))
            setTextColor(bodyColor)
            gravity = Gravity.START or Gravity.TOP
            setLineSpacing(with(density) { 4.sp.toPx() }, 1f)
        }
        val messageScroll = ScrollView(viewsContext).apply {
            setPaddingRelative(dp(24), 0, dp(24), resources.getDimensionPixelSize(R.dimen.settings_alert_body_bottom))
            addView(text, MATCH_PARENT, WRAP_CONTENT)
        }
        body.addView(messageScroll, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1f))
        val bar = LinearLayout(viewsContext).apply {
            orientation = LinearLayout.HORIZONTAL
            isBaselineAligned = false
            setPaddingRelative(dp(24), 0, dp(24), resources.getDimensionPixelSize(R.dimen.settings_alert_button_bar_bottom))
        }
        val actionScroll = ScrollView(viewsContext).apply {
            isFillViewport = true
            addView(bar, MATCH_PARENT, WRAP_CONTENT)
        }
        val buttons = actions.mapIndexed { index, action ->
            Button(viewsContext).apply {
                this.text = action.label
                typeface = Typeface.create(Typeface.create("sec", Typeface.NORMAL), 600, false)
                setAllCaps(false)
                setSingleLine()
                ellipsize = TextUtils.TruncateAt.END
                letterSpacing = 0f
                breakStrategy = Layout.BREAK_STRATEGY_SIMPLE
                setElegantTextHeight(true)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, sp(17))
                setTextColor(if (action.tint.isSpecified) action.tint.toArgb() else mainColor)
                gravity = Gravity.CENTER
                stateListAnimator = if (actionRecoil) {
                    AnimatorInflater.loadStateListAnimator(viewsContext, R.animator.settings_alert_action_recoil)
                } else null
                minWidth = dp(42)
                minHeight = dp(36)
                minimumWidth = minWidth
                minimumHeight = minHeight
                background = InsetDrawable(
                    if (actionRecoil) SettingsActionRecoilDrawable(if (dark) 0x33FFFFFF else 0x1A000000, corner)
                    else RippleDrawable(
                        ColorStateList.valueOf(if (dark) 0x33FFFFFF else 0x1A000000),
                        null,
                        GradientDrawable().apply {
                            setColor(Color.WHITE)
                            cornerRadius = corner
                        },
                    ), dp(4), 0, dp(4), 0,
                )
                // The inset recoil drawable supplies 4dp horizontal content padding.
                setPaddingRelative(dp(4), 0, dp(4), 0)
                isEnabled = action.enabled
                setOnClickListener {
                    if (actionRecoil) {
                        // AlertController queues the action before the dismiss message.
                        post { currentActions[index].onClick() }
                        post { dialog.dismiss() }
                    } else {
                        currentActions[index].onClick()
                    }
                }
            }
        }
        val screenWidth = dp(configuration.screenWidthDp)
        val available = if (inLandscape) screenWidth.coerceAtMost(
            resources.getDimensionPixelSize(R.dimen.settings_alert_landscape_width),
        ) else screenWidth
        val horizontalPadding = 2 * (dp(10) + dp(24))
        val dividerWidth = dp(1)
        val horizontal = buttons.sumOf {
            it.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
            it.measuredWidth
        } + dividerWidth * (buttons.size - 1).coerceAtLeast(0) <= available - horizontalPadding
        if (horizontal) {
            buttons.forEachIndexed { i, button ->
                if (i > 0) {
                    bar.addView(View(viewsContext).apply {
                        setBackgroundColor(dividerColor)
                        alpha = .23f
                    }, LinearLayout.LayoutParams(dividerWidth, dp(16)).apply { gravity = Gravity.CENTER_VERTICAL })
                }
                bar.addView(button, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, 1f))
            }
        } else {
            bar.orientation = LinearLayout.VERTICAL
            buttons.forEachIndexed { index, button ->
                bar.addView(button, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                    if (index < buttons.lastIndex) bottomMargin = dp(if (inLandscape) 8 else 16)
                })
            }
        }
        body.addView(actionScroll, MATCH_PARENT, WRAP_CONTENT)
        panel.addView(body, MATCH_PARENT, WRAP_CONTENT)
        dialog.setContentView(panel)
        dialog.setOnCancelListener { dismiss() }
        dialog.setCanceledOnTouchOutside(true)
        val window = checkNotNull(dialog.window)
        window.setGravity(Gravity.BOTTOM)
        window.setDimAmount(if (dark) .65f else .18f)
        if (animateWindow) {
            window.setWindowAnimations(R.style.SettingsNativeAlertAnimation)
            // The manager's floating WindowManager attributes use a 150 ms enter dim.
            runCatching {
                val attrs = window.attributes
                WindowManager.LayoutParams::class.java.getMethod("semSetEnterDimDuration", Long::class.javaPrimitiveType!!)
                    .invoke(attrs, 150L)
                window.attributes = attrs
            }
        }
        window.addFlags(FLAG_ALT_FOCUSABLE_IM or FLAG_SHOW_WALLPAPER)
        if (inLandscape) window.setLayout(available, WRAP_CONTENT)
        window.isNavigationBarContrastEnforced = true
        val bars = APPEARANCE_LIGHT_NAVIGATION_BARS or APPEARANCE_LIGHT_STATUS_BARS
        window.insetsController?.setSystemBarsAppearance(if (dark) 0 else bars, bars)
        if (SettingsWindowBlur.applyAlert(panel, dark, corner) && dark) {
            // The native dark middle panel supplies its own overlay above the blur.
            body.background = if (animateWindow) {
                loadAlertMiddlePanel(context)
            } else {
                GradientDrawable().apply {
                    setColor(0x1AFFFFFF)
                    cornerRadius = corner
                    enableAlertSmoothCorners()
                }
            }
        }
        dialog.show()
        onDispose {
            // WindowManager retains the exiting surface and its blur until the animation ends.
            if (!animateWindow) SettingsWindowBlur.clear(panel)
            dialog.dismiss()
        }
    }
}

private var alertMiddlePanelState = WeakReference<Drawable.ConstantState>(null)

private fun loadAlertMiddlePanel(context: Context): GradientDrawable {
    val drawable = context.applicationContext.getDrawable(R.drawable.settings_alert_middle_panel) as GradientDrawable
    val state = drawable.constantState
    // SESL sets smooth corners at inflation. Cached GradientState instances create
    // new drawables without the flag. Keep the framework's weak cache unpinned.
    if (alertMiddlePanelState.get() !== state) {
        drawable.enableAlertSmoothCorners()
        alertMiddlePanelState = WeakReference(state)
    }
    return drawable
}

internal fun GradientDrawable.enableAlertSmoothCorners() {
    runCatching {
        GradientDrawable::class.java.getDeclaredMethod("setSmoothCorner", Boolean::class.javaPrimitiveType!!)
            .apply { isAccessible = true }.invoke(this, true)
    }
}

internal class SettingsActionRecoilDrawable(private val recoilColor: Int, radius: Float) : GradientDrawable() {
    private val press = LinearInterpolator()
    private val release = PathInterpolator(.17f, .17f, .67f, 1f)
    private var target = 0f
    private val strength = ValueAnimator.ofFloat(0f).apply {
        addUpdateListener { animator ->
            val alpha = ((animator.animatedValue as Float) * Color.alpha(recoilColor)).toInt()
            setTint((recoilColor and 0x00FFFFFF) or (alpha shl 24))
        }
    }

    init {
        cornerRadius = radius
        setColor(Color.BLACK)
        enableAlertSmoothCorners()
        setTintBlendMode(BlendMode.SRC_IN)
        setTint(0)
    }

    override fun isStateful() = true

    override fun onStateChange(state: IntArray): Boolean {
        val next = when {
            android.R.attr.state_pressed in state -> 1f
            android.R.attr.state_hovered in state -> .6f
            android.R.attr.state_focused in state -> .8f
            else -> 0f
        }
        if (target == next) return super.onStateChange(state)
        val previous = strength.animatedValue as Float
        strength.cancel()
        strength.setFloatValues(if (target == 1f && next == 0f) 1f else previous, next)
        strength.interpolator = if (next == 0f) release else press
        strength.duration = if (next == 0f) 350L else 100L
        target = next
        strength.start()
        return true
    }

    override fun jumpToCurrentState() {
        super.jumpToCurrentState()
        if (strength.isStarted) strength.end()
    }
}
