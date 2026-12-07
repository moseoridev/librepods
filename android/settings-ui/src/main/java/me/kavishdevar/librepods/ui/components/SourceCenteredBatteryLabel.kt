package me.kavishdevar.librepods.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import kotlin.math.roundToInt

/** Preserve the source label's position relative to the arc in a different meter slot. */
@Composable
internal fun SourceCenteredBatteryLabel(
    referenceSlotWidthPx: Int,
    maxLabelWidth: Dp,
    ringWidth: Dp,
    content: @Composable () -> Unit,
) {
    Layout(content) { measurables, constraints ->
        val row = measurables.single().measure(
            constraints.copy(minWidth = 0, maxWidth = maxLabelWidth.roundToPx())
        )
        val slot = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.constrainWidth(row.width)
        val ring = ringWidth.roundToPx()
        // Manager's Column centers the ring and label separately using
        // BiasAlignment.Horizontal. Preserve the two integer results.
        val referenceRing = ((referenceSlotWidthPx - ring).coerceAtLeast(0) / 2f).roundToInt()
        val referenceLabel = ((referenceSlotWidthPx - row.width) / 2f).roundToInt()
        val productRing = ((slot - ring).coerceAtLeast(0) / 2f).roundToInt()
        layout(slot, row.height) {
            row.place(productRing + referenceLabel - referenceRing, 0)
        }
    }
}
