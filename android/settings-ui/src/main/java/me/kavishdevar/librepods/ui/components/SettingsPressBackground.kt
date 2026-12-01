package me.kavishdevar.librepods.ui.components

import android.graphics.drawable.Drawable
import android.view.View
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/** Draw a platform row background while the Compose row owns input and accessibility. */
@Composable
fun SettingsPressBackground(
    drawable: Drawable,
    interactionSource: InteractionSource,
    modifier: Modifier = Modifier,
) {
    var view by remember { mutableStateOf<View?>(null) }
    AndroidView(
        factory = { context ->
            View(context).apply {
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                view = this
            }
        },
        modifier = modifier,
        update = { if (it.background !== drawable) it.background = drawable },
    )
    ForwardSettingsPress(view, interactionSource)
}

@Composable
internal fun ForwardSettingsPress(view: View?, interactionSource: InteractionSource) {
    LaunchedEffect(view, interactionSource) {
        val background = view ?: return@LaunchedEffect
        var active: PressInteraction.Press? = null
        interactionSource.interactions.collect { interaction ->
            val previous = active
            when (interaction) {
                is PressInteraction.Press -> {
                    active = interaction
                    background.drawableHotspotChanged(interaction.pressPosition.x, interaction.pressPosition.y)
                    background.isPressed = true
                }
                is PressInteraction.Release -> if (interaction.press === previous) {
                    active = null
                    background.isPressed = false
                }
                is PressInteraction.Cancel -> if (interaction.press === previous) {
                    active = null
                    background.isPressed = false
                }
            }
        }
    }
}
