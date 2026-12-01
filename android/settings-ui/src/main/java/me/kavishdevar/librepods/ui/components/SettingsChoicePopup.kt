package me.kavishdevar.librepods.ui.components

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import me.kavishdevar.librepods.ui.R

/** Retains the platform popup and its last layout for subsequent openings. */
class SettingsChoicePopupState internal constructor() {
    internal var window: PopupWindow? = null
    internal var inputs: List<Any?>? = null
}

@Composable
fun rememberSettingsChoicePopupState(): SettingsChoicePopupState =
    remember { SettingsChoicePopupState() }

/**
 * Focusable single-choice popup aligned to the settings row that opened it.
 * A [dropDownAnchor] opts into the framework's anchored window animation.
 */
@Composable
fun SettingsChoicePopup(
    anchor: Rect,
    anchorInset: Dp,
    labels: List<String>,
    selected: Int,
    containerColor: Color,
    textColor: Color,
    accentColor: Color,
    pressedColor: Color,
    onChoose: (Int) -> Unit,
    onDismiss: () -> Unit,
    dropDownAnchor: View? = null,
    state: SettingsChoicePopupState? = null,
    selectBeforeDismiss: Boolean = false,
) {
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val choose by rememberUpdatedState(onChoose)
    val dismiss by rememberUpdatedState(onDismiss)
    DisposableEffect(
        view, configuration, density, rtl, anchor, anchorInset, labels, selected,
        containerColor, textColor, accentColor, pressedColor, dropDownAnchor, state, selectBeforeDismiss,
    ) {
        val context = view.context
        val attachedAnchor = dropDownAnchor?.takeIf { it.isAttachedToWindow }
        val res = context.resources
        val width = res.getDimensionPixelSize(R.dimen.settings_choice_popup_width).coerceAtMost(view.width)
        val vertical = res.getDimensionPixelSize(R.dimen.settings_choice_popup_vertical_padding)
        val horizontal = res.getDimensionPixelSize(R.dimen.settings_choice_popup_horizontal_padding)
        val rowHeight = res.getDimensionPixelSize(R.dimen.settings_choice_popup_row_height)
        val checkSize = res.getDimensionPixelSize(R.dimen.settings_choice_popup_check_size)
        val radius = res.getDimension(R.dimen.settings_choice_popup_radius)
        val height = 2 * vertical + rowHeight * labels.size
        val textSize = with(density) { 17.sp.toPx() }
        fun surface() = GradientDrawable().apply {
            cornerRadius = radius
            setColor(containerColor.toArgb())
        }
        val inputs = listOf(view, configuration, density, rtl, labels, containerColor, accentColor, pressedColor)
        val popup = state?.window?.takeIf { state.inputs == inputs } ?: run {
            val content = LinearLayout(context).apply {
                layoutDirection = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                orientation = LinearLayout.VERTICAL
                background = surface()
                setPadding(0, vertical, 0, vertical)
            }
            val attributes = context.obtainStyledAttributes(intArrayOf(android.R.attr.colorControlHighlight))
            val ripple = try {
                attributes.getColorStateList(0) ?: ColorStateList.valueOf(pressedColor.toArgb())
            } finally {
                attributes.recycle()
            }
            val check = rasterChoiceCheck(checkSize, accentColor.toArgb())
            labels.forEach { label ->
                val row = LinearLayout(context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    background = RippleDrawable(ripple, surface(), null)
                    setPadding(horizontal, 0, horizontal, 0)
                }
                row.addView(TextView(context).apply {
                    text = label
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    ellipsize = TextUtils.TruncateAt.END
                    maxLines = 3
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize)
                }, LinearLayout.LayoutParams(0, rowHeight, 1f))
                row.addView(ImageView(context).apply {
                    setImageBitmap(check)
                }, LinearLayout.LayoutParams(checkSize, checkSize))
                content.addView(row, LinearLayout.LayoutParams(MATCH_PARENT, rowHeight))
            }
            PopupWindow(content, width, WRAP_CONTENT, true).apply {
                // WidgetSettingActivityUI85 sets 8 raw pixels of elevation.
                elevation = 8f
                isOutsideTouchable = true
                state?.window = this
                state?.inputs = inputs
            }
        }
        popup.width = width
        popup.setIsLaidOutInScreen(attachedAnchor == null)
        popup.setOnDismissListener { dismiss() }
        val content = popup.contentView as LinearLayout
        fun bindChoice(index: Int, checked: Boolean) {
            val row = content.getChildAt(index) as LinearLayout
            (row.getChildAt(0) as TextView).apply {
                setTextColor(if (checked) accentColor.toArgb() else textColor.toArgb())
                typeface = if (checked) Typeface.create("sec", Typeface.BOLD) else null
            }
            row.getChildAt(1).visibility = if (checked) View.VISIBLE else View.GONE
        }
        labels.indices.forEach { index ->
            bindChoice(index, index == selected)
            content.getChildAt(index).setOnClickListener {
                choose(index)
                if (selectBeforeDismiss) labels.indices.forEach { bindChoice(it, it == index) }
                popup.dismiss()
            }
        }
        val inset = with(density) { anchorInset.roundToPx() }
        val start = if (rtl) anchor.right.roundToInt() + inset - width else anchor.left.roundToInt() - inset
        val x = start.coerceIn(0, view.width - width)
        if (attachedAnchor != null) {
            val unspecified = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            content.measure(unspecified, unspecified)
            val y = (anchor.bottom.roundToInt() - content.measuredHeight).coerceAtLeast(0)
            // PopupWindow chooses DropDownUp or DropDownDown from the final
            // position relative to the anchor. Keep the row's measured placement.
            val location = IntArray(2).also(attachedAnchor::getLocationInWindow)
            popup.showAsDropDown(
                attachedAnchor, x - location[0], y - location[1] - attachedAnchor.height, Gravity.LEFT,
            )
        } else {
            val y = (anchor.bottom.roundToInt() - height).coerceAtLeast(0)
            popup.showAtLocation(view, Gravity.TOP or Gravity.LEFT, x, y)
        }
        onDispose {
            popup.setOnDismissListener(null)
            popup.dismiss()
        }
    }
}

private fun rasterChoiceCheck(size: Int, color: Int): Bitmap {
    val scale = size / 24f
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val mark = Path().apply {
        moveTo(20.75f * scale, 6.791f * scale)
        rLineTo(-10.468f * scale, 12.308f * scale)
        rLineTo(-7.032f * scale, -8.267f * scale)
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * scale
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    Canvas(bitmap).drawPath(mark, paint)
    return bitmap
}
