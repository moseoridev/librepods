package me.kavishdevar.librepods.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.kavishdevar.librepods.ui.theme.SettingsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsHostedControlsConfigurationTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun actionPillUpdatesThemeDirectionAndFontWithoutRecreatingItsView() {
        val dark = mutableStateOf(false)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val scale = mutableStateOf(1f)
        val compact = mutableStateOf(true)
        var clicks = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, scale.value),
                LocalLayoutDirection provides direction.value,
            ) {
                SettingsTheme(darkTheme = dark.value) {
                    Box(Modifier.size(if (compact.value) 230.dp else 270.dp, 70.dp)) {
                        SettingsActionPill("Cancel", "Save", { clicks++ }, {},
                            textColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.align(SettingsActionPillBottomCenter))
                    }
                }
            }
        }

        lateinit var oldStart: ViewGroup
        var oldSize = 0f
        var oldCenter = 0f
        compose.runOnIdle {
            oldStart = findAction(compose.activity.window.decorView, "Cancel") as ViewGroup
            val end = findAction(compose.activity.window.decorView, "Save")
            assertTrue(screenX(oldStart) < screenX(end))
            assertEquals(0xEBFCFCFF.toInt(), sampleFill((oldStart.parent as View).background))
            oldSize = (oldStart.getChildAt(0) as TextView).textSize
            oldCenter = screenX(oldStart.parent as View) + (oldStart.parent as View).width / 2f
            dark.value = true
            direction.value = LayoutDirection.Rtl
            scale.value = 1.6f
            compact.value = false
        }
        compose.runOnIdle {
            val start = findAction(compose.activity.window.decorView, "Cancel") as ViewGroup
            val end = findAction(compose.activity.window.decorView, "Save")
            val bar = start.parent as View
            assertTrue(start === oldStart)
            assertTrue(screenX(start) > screenX(end))
            assertTrue(screenX(bar) + bar.width / 2f > oldCenter)
            assertEquals(0xEB252528.toInt(), sampleFill(bar.background))
            assertEquals(oldSize * 1.3f, (start.getChildAt(0) as TextView).textSize, .01f)
            start.performClick()
            assertEquals(1, clicks)
        }
    }

    @Test fun scrollbarMirrorsAndUpdatesForThemeAndViewportResize() {
        val dark = mutableStateOf(false)
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val compact = mutableStateOf(true)
        lateinit var scroll: ScrollState
        lateinit var scope: CoroutineScope
        val host = Color(0xFF646464)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, if (compact.value) 1f else 1.6f),
                LocalLayoutDirection provides direction.value,
            ) {
                SettingsTheme(darkTheme = dark.value) {
                    scroll = rememberScrollState()
                    scope = rememberCoroutineScope()
                    val width = if (compact.value) 150.dp else 210.dp
                    val height = if (compact.value) 110.dp else 85.dp
                    Box(Modifier.size(width, height).background(host).settingsScrollbar(scroll)
                        .testTag("viewport").verticalScroll(scroll)) {
                        Box(Modifier.height(350.dp))
                    }
                }
            }
        }

        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { scope.launch { scroll.scrollTo(scroll.maxValue) } }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val light = compose.onNodeWithTag("viewport").captureToImage().toPixelMap()
        val (lightX, _) = thumbInk(light, host)
        assertTrue(lightX.all { it > light.width / 2 })

        compose.runOnIdle {
            dark.value = true
            direction.value = LayoutDirection.Rtl
            compact.value = false
        }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { scope.launch { scroll.scrollTo(scroll.maxValue) } }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val awakened = compose.onNodeWithTag("viewport").captureToImage().toPixelMap()
        val (darkX, darkColor) = thumbInk(awakened, host)
        assertTrue(awakened.width > light.width && awakened.height < light.height)
        assertTrue(darkX.all { it < awakened.width / 2 })
        assertTrue(darkColor.red > host.red)
    }

    private fun findAction(root: View, label: String): View =
        findActionOrNull(root, label) ?: error("Missing action $label")

    private fun findActionOrNull(root: View, label: String): View? {
        if (root.contentDescription == label) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findActionOrNull(root.getChildAt(index), label)?.let { return it }
            }
        }
        return null
    }

    private fun screenX(view: View): Int = IntArray(2).also(view::getLocationOnScreen)[0]

    private fun sampleFill(drawable: Drawable): Int {
        val bitmap = Bitmap.createBitmap(drawable.bounds.width(), drawable.bounds.height(), Bitmap.Config.ARGB_8888)
        drawable.draw(Canvas(bitmap))
        return bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)
    }

    private fun thumbInk(pixels: androidx.compose.ui.graphics.PixelMap, background: Color): Pair<List<Int>, Color> {
        val y = pixels.height * 2 / 3
        val columns = (0 until pixels.width).filter { pixels[it, y] != background }
        assertTrue("Expected a visible thumb", columns.isNotEmpty())
        return columns to pixels[columns[columns.size / 2], y]
    }
}
