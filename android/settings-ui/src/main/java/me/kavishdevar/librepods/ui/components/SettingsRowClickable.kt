package me.kavishdevar.librepods.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/** Lets a caller-owned row opt into the ordinary settings row's press feedback. */
@Composable
fun Modifier.settingsRowClickable(enabled: Boolean, onClick: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return clickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
    ).then(settingsRowFeedback(enabled, interactionSource))
}
