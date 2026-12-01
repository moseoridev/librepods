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

/** Focusable single-choice popup aligned to the settings row that opened it. */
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
) {
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val choose by rememberUpdatedState(onChoose)
    val dismiss by rememberUpdatedState(onDismiss)
    DisposableEffect(
        view, configuration, density, rtl, anchor, anchorInset, labels, selected,
        containerColor, textColor, accentColor, pressedColor,
    ) {
        val context = view.context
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
        val content = LinearLayout(context).apply {
            layoutDirection = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            orientation = LinearLayout.VERTICAL
            background = surface()
            setPadding(0, vertical, 0, vertical)
        }
        val popup = PopupWindow(content, width, WRAP_CONTENT, true).apply {
            // WidgetSettingActivityUI85 supplies 8 raw pixels to PopupWindow.setElevation.
            elevation = 8f
            isOutsideTouchable = true
            setIsLaidOutInScreen(true)
            setOnDismissListener { dismiss() }
        }
        val attributes = context.obtainStyledAttributes(intArrayOf(android.R.attr.colorControlHighlight))
        val ripple = try {
            attributes.getColorStateList(0) ?: ColorStateList.valueOf(pressedColor.toArgb())
        } finally {
            attributes.recycle()
        }
        labels.forEachIndexed { index, label ->
            val checked = index == selected
            val row = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                background = RippleDrawable(ripple, surface(), null)
                setPadding(horizontal, 0, horizontal, 0)
                setOnClickListener {
                    choose(index)
                    popup.dismiss()
                }
            }
            row.addView(TextView(context).apply {
                text = label
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                ellipsize = TextUtils.TruncateAt.END
                maxLines = 3
                setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize)
                setTextColor(if (checked) accentColor.toArgb() else textColor.toArgb())
                typeface = if (checked) Typeface.create("sec", Typeface.BOLD) else null
            }, LinearLayout.LayoutParams(0, rowHeight, 1f))
            if (checked) {
                row.addView(ImageView(context).apply {
                    setImageBitmap(rasterChoiceCheck(checkSize, accentColor.toArgb()))
                }, LinearLayout.LayoutParams(checkSize, checkSize))
            }
            content.addView(row, LinearLayout.LayoutParams(MATCH_PARENT, rowHeight))
        }
        val inset = with(density) { anchorInset.roundToPx() }
        val start = if (rtl) anchor.right.roundToInt() + inset - width else anchor.left.roundToInt() - inset
        val x = start.coerceIn(0, view.width - width)
        val y = (anchor.bottom.roundToInt() - height).coerceAtLeast(0)
        popup.showAtLocation(view, Gravity.TOP or Gravity.LEFT, x, y)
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
