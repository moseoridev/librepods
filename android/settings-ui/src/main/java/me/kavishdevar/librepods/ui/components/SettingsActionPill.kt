package me.kavishdevar.librepods.ui.components

import android.animation.AnimatorInflater
import android.content.Context
import android.graphics.Typeface
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import me.kavishdevar.librepods.ui.R
import me.kavishdevar.librepods.ui.theme.floatingToolbarBackground

/** Bottom-center placement with the pixel rounding of the source RelativeLayout. */
val SettingsActionPillBottomCenter = Alignment { size, space, _ ->
    IntOffset((space.width - size.width) / 2, space.height - size.height)
}

/** Two floating action slots with platform text, outline and elevation. */
@Composable
fun SettingsActionPill(
    startLabel: String,
    endLabel: String,
    onStart: () -> Unit,
    onEnd: () -> Unit,
    textColor: Color,
    modifier: Modifier = Modifier,
    recoil: Boolean = false,
) {
    val palette = MaterialTheme.colorScheme
    val fill = palette.floatingToolbarBackground.copy(alpha = .92f).toArgb()
    val divider = palette.onSurfaceVariant.copy(alpha = .23f).toArgb()
    val fontScale = LocalDensity.current.fontScale
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) View.LAYOUT_DIRECTION_RTL
        else View.LAYOUT_DIRECTION_LTR
    // View dimensions use getDimensionPixelSize, including its odd-pixel rounding.
    key(LocalConfiguration.current.densityDpi, recoil) {
        AndroidView(
            modifier = modifier,
            factory = { context -> ActionBar(context, fill, divider, recoil) },
            update = { bar ->
                bar.updatePalette(fill, divider)
                bar.layoutDirection = direction
                bar.start.bind(startLabel, textColor.toArgb(), fontScale, onStart)
                bar.end.bind(endLabel, textColor.toArgb(), fontScale, onEnd)
            },
        )
    }
}

private class ActionBar(context: Context, fill: Int, dividerColor: Int, recoil: Boolean) : LinearLayout(context) {
    val start = Action(context, recoil)
    val end = Action(context, recoil)
    private val divider = View(context)
    private var fill = fill
    private var dividerColor = dividerColor

    init {
        val padding = resources.getDimensionPixelSize(R.dimen.settings_action_pill_padding)
        val height = resources.getDimensionPixelSize(R.dimen.settings_action_pill_height)
        val contentHeight = height - 2 * padding
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        isClickable = true
        isFocusable = false
        background = SettingsActionPillDrawable(fill)
        elevation = resources.getDimension(R.dimen.settings_action_pill_elevation)
        minimumHeight = height
        setPadding(padding, padding, padding, padding)
        addView(start, LayoutParams(LayoutParams.WRAP_CONTENT, contentHeight))
        divider.setBackgroundColor(dividerColor)
        addView(divider, LayoutParams(
            resources.getDimensionPixelSize(R.dimen.settings_action_pill_divider_width),
            resources.getDimensionPixelSize(R.dimen.settings_action_pill_divider_height),
        ))
        addView(end, LayoutParams(LayoutParams.WRAP_CONTENT, contentHeight))
    }

    fun updatePalette(fill: Int, dividerColor: Int) {
        if (this.fill != fill) {
            this.fill = fill
            background = SettingsActionPillDrawable(fill)
        }
        if (this.dividerColor != dividerColor) {
            this.dividerColor = dividerColor
            divider.setBackgroundColor(dividerColor)
        }
    }

    class Action(context: Context, recoil: Boolean) : FrameLayout(context) {
        // DividerButton uses a pixel-rounded dp size and caps the user's font scale.
        private val baseTextSize = resources.getDimensionPixelSize(R.dimen.settings_action_pill_text)
        private val label = TextView(context).apply {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            typeface = Typeface.create(Typeface.create("sec", Typeface.NORMAL), 600, false)
            minimumHeight = resources.getDimensionPixelSize(R.dimen.settings_action_pill_label_min_height)
            val side = resources.getDimensionPixelSize(R.dimen.settings_action_pill_highlight_horizontal)
            setPadding(side, resources.getDimensionPixelSize(R.dimen.settings_action_pill_highlight_top),
                side, resources.getDimensionPixelSize(R.dimen.settings_action_pill_highlight_bottom))
        }

        init {
            isFocusable = true
            if (recoil) {
                // SESL DividerButton applies the press selector to the action slot.
                stateListAnimator = AnimatorInflater.loadStateListAnimator(context, R.animator.settings_action_pill_recoil)
            }
            val side = resources.getDimensionPixelSize(R.dimen.settings_action_pill_button_side_padding)
            minimumWidth = resources.getDimensionPixelSize(R.dimen.settings_action_pill_button_min_width)
            label.maxWidth = resources.getDimensionPixelSize(R.dimen.settings_action_pill_button_max_width) - 2 * side
            setPadding(side, 0, side, 0)
            addView(label, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        }

        override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

        fun bind(title: String, color: Int, fontScale: Float, onClick: () -> Unit) {
            contentDescription = title
            label.text = title
            label.setTextColor(color)
            val size = baseTextSize * fontScale.coerceAtMost(1.3f)
            if (label.textSize != size) label.setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
            setOnClickListener { onClick() }
        }
    }
}
