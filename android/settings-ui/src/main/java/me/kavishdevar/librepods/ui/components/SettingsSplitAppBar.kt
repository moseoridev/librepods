package me.kavishdevar.librepods.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt

/** AppBarLayout consumes upward scroll first and expands with unconsumed downward scroll. */
class SettingsSplitAppBarState internal constructor(
    internal val height: Int,
    internal val bottomMargin: Int,
    internal val previewMinimumTop: Int,
) : NestedScrollConnection {
    private var offset by mutableFloatStateOf(0f)

    val bottom: Int get() = height - offset.roundToInt()

    internal var invalidateFloatingSurface: (() -> Unit)? = null

    /** The toolbar's canvas blur also samples pane overlays such as the fading scrollbar. */
    fun onPaneOverlayChanged() {
        invalidateFloatingSurface?.invoke()
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0f) moveBy(available.y) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0f) moveBy(available.y) else Offset.Zero

    private fun moveBy(delta: Float): Offset {
        val previous = offset
        offset = (previous - delta).coerceIn(0f, height.toFloat())
        return Offset(0f, previous - offset)
    }
}

@Composable
fun rememberSettingsSplitAppBar(
    height: Dp,
    bottomMargin: Dp,
    previewMinimumTop: Dp,
): SettingsSplitAppBarState = with(LocalDensity.current) {
    val bar = height.roundToPx()
    val bottom = bottomMargin.roundToPx()
    val previewTop = previewMinimumTop.roundToPx()
    remember(bar, bottom, previewTop) { SettingsSplitAppBarState(bar, bottom, previewTop) }
}

internal fun Modifier.settingsSplitPane(
    appBar: SettingsSplitAppBarState,
    preview: Boolean,
): Modifier = layout { measurable, constraints ->
    val viewportHeight = (constraints.maxHeight - appBar.bottomMargin).coerceAtLeast(0)
    val top = if (preview) maxOf(appBar.bottom, appBar.previewMinimumTop) else appBar.bottom
    // The scrolling viewport keeps its height while the coordinator moves it under the bar.
    // The preview bottom is fixed to the placeholder in the coordinator.
    val height = if (preview) {
        (viewportHeight - top).coerceAtLeast(0)
    } else {
        viewportHeight
    }
    val pane = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
    layout(constraints.maxWidth, constraints.maxHeight) { pane.placeRelative(0, top) }
}
