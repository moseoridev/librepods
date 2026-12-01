package me.kavishdevar.librepods.ui.components

import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/** Platform frame for settings previews whose content is supplied as Views. */
@Composable
fun SettingsPreviewFrame(modifier: Modifier = Modifier, update: (FrameLayout) -> Unit) {
    AndroidView(factory = ::FrameLayout, modifier = modifier, update = update)
}
