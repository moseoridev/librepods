package me.kavishdevar.librepods.ui.components

import android.graphics.Typeface
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.TextView
import androidx.annotation.DimenRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

/**
 * A native label for settings layouts sourced from TextView. Android resolves the dimension at
 * the active font scale and AndroidView supplies the current layout direction.
 */
@Composable
fun SettingsPlatformLabel(
    label: String,
    @DimenRes size: Int,
    color: Color,
    modifier: Modifier = Modifier,
    weight: Int = 400,
    singleLine: Boolean = false,
    heading: Boolean = false,
    onViewReady: ((View) -> Unit)? = null,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val sizePx = remember(context, configuration, size) { context.resources.getDimension(size) }
    val face = remember(weight) { Typeface.create(Typeface.create("sec", Typeface.NORMAL), weight, false) }
    AndroidView(
        factory = { TextView(it).apply { gravity = Gravity.CENTER_VERTICAL } },
        modifier = modifier,
        update = {
            it.text = label
            it.typeface = face
            it.maxLines = if (singleLine) 1 else Int.MAX_VALUE
            it.ellipsize = if (singleLine) TextUtils.TruncateAt.END else null
            it.isAccessibilityHeading = heading
            it.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx)
            it.setTextColor(color.toArgb())
            onViewReady?.invoke(it)
        },
    )
}
