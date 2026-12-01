package me.kavishdevar.librepods.presentation.widgets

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.viewinterop.AndroidView
import me.kavishdevar.librepods.R

// RelativeLayout's center-horizontal rule divides the odd remainder with integer arithmetic.
internal val WidgetActionsAlignment = Alignment { size, space, _ ->
    IntOffset((space.width - size.width) / 2, space.height - size.height)
}

@Composable
internal fun WidgetSettingsActions(
    onCancel: () -> Unit,
    onSave: () -> Unit,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    val cancel = stringResource(R.string.widget_cancel)
    val save = stringResource(R.string.widget_save)
    AndroidView(
        modifier = modifier,
        factory = { context -> WidgetActionBar(context) },
        update = { bar ->
            bar.cancel.bind(cancel, textColor.toArgb(), onCancel)
            bar.save.bind(save, textColor.toArgb(), onSave)
        },
    )
}

private class WidgetActionBar(context: Context) : LinearLayout(context) {
    val cancel = Action(context)
    val save = Action(context)

    init {
        val padding = resources.getDimensionPixelSize(R.dimen.widget_settings_floating_padding)
        val height = resources.getDimensionPixelSize(R.dimen.widget_settings_floating_height)
        val contentHeight = height - 2 * padding
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        isClickable = true
        isFocusable = false
        background = WidgetSettingsPillDrawable(context.getColor(R.color.widget_settings_floating))
        elevation = resources.getDimension(R.dimen.widget_settings_floating_elevation)
        minimumHeight = height
        setPadding(padding, padding, padding, padding)
        addView(cancel, LayoutParams(LayoutParams.WRAP_CONTENT, contentHeight))
        addView(View(context).apply {
            setBackgroundColor(context.getColor(R.color.widget_settings_floating_divider))
        }, LayoutParams(
            resources.getDimensionPixelSize(R.dimen.widget_settings_floating_divider_width),
            resources.getDimensionPixelSize(R.dimen.widget_settings_floating_divider_height),
        ))
        addView(save, LayoutParams(LayoutParams.WRAP_CONTENT, contentHeight))
    }

    class Action(context: Context) : FrameLayout(context) {
        private val label = TextView(context).apply {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            typeface = Typeface.create(Typeface.create("sec", Typeface.NORMAL), 600, false)
            minimumHeight = resources.getDimensionPixelSize(R.dimen.widget_settings_floating_label_min_height)
            // DividerButton applies a pixel-rounded dp size with SESL's large font-scale cap.
            val baseSize = resources.getDimensionPixelSize(R.dimen.widget_settings_floating_text)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, baseSize * resources.configuration.fontScale.coerceAtMost(1.3f))
            val side = resources.getDimensionPixelSize(R.dimen.widget_settings_floating_highlight_horizontal)
            setPadding(side, resources.getDimensionPixelSize(R.dimen.widget_settings_floating_highlight_top),
                side, resources.getDimensionPixelSize(R.dimen.widget_settings_floating_highlight_bottom))
        }

        init {
            isFocusable = true
            val side = resources.getDimensionPixelSize(R.dimen.widget_settings_floating_button_side_padding)
            minimumWidth = resources.getDimensionPixelSize(R.dimen.widget_settings_floating_button_min_width)
            label.maxWidth = resources.getDimensionPixelSize(R.dimen.widget_settings_floating_button_max_width) - 2 * side
            setPadding(side, 0, side, 0)
            addView(label, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        }

        override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

        fun bind(title: String, color: Int, onClick: () -> Unit) {
            contentDescription = title
            label.text = title
            label.setTextColor(color)
            setOnClickListener { onClick() }
        }
    }
}
