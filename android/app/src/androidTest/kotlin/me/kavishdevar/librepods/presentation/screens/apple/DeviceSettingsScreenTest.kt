package me.kavishdevar.librepods.presentation.screens.apple

import android.graphics.Bitmap
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.click as clickEditor
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.platform.app.InstrumentationRegistry
import me.kavishdevar.librepods.R
import me.kavishdevar.librepods.core.devices.AirPodsModel
import me.kavishdevar.librepods.core.devices.ConnectionState
import me.kavishdevar.librepods.core.bluetooth.aacp.types.Capability
import me.kavishdevar.librepods.core.bluetooth.aacp.types.CapabilityEntry
import me.kavishdevar.librepods.core.bluetooth.aacp.types.ControlCommandIdentifier as Command
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.After
import org.junit.Before
import java.io.File

class DeviceSettingsScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @Before fun keepTestWindowAwake() {
        compose.runOnUiThread { compose.activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int) = context.getString(id)
    @After fun dismissTestKeyboard() { closeSoftKeyboard() }

    @Test fun batteryArtworkStaysAboveAlignedMetersAcrossViewports() {
        data class Viewport(val width: Int?, val dark: Boolean, val font: Float)
        var viewport by mutableStateOf(Viewport(null, true, 1.5f))
        val fixture = SettingsFixture("charging")
        compose.setContent {
            key(viewport) {
                FixtureViewport(viewport.width, viewport.font) {
                    BudsDeviceSettings(fixture.ui, fixture, darkTheme = viewport.dark, mediaVolume = { FixtureMediaVolume() })
                }
            }
        }
        for (width in listOf(null, 320, 360, 412, 600)) for (dark in listOf(true, false)) {
            compose.runOnIdle { viewport = Viewport(width, dark, if (dark) 1.5f else 1f) }
            val primaryArt = compose.onNodeWithTag("battery-primary-art").fetchSemanticsNode().boundsInRoot
            val caseArt = compose.onNodeWithTag("battery-case-art").fetchSemanticsNode().boundsInRoot
            val left = compose.onNodeWithTag("battery-LEFT").fetchSemanticsNode().boundsInRoot
            val right = compose.onNodeWithTag("battery-RIGHT").fetchSemanticsNode().boundsInRoot
            val case = compose.onNodeWithTag("battery-CASE").fetchSemanticsNode().boundsInRoot
            assertTrue("art overlaps ring at $viewport", primaryArt.bottom < left.top && caseArt.bottom < case.top)
            assertEquals(primaryArt.center.x, (left.center.x + right.center.x) / 2, 1.5f)
            assertEquals(caseArt.center.x, case.center.x, 1.5f)
            assertEquals("artwork columns at $viewport", primaryArt.width, caseArt.width, primaryArt.width * .04f)
            assertTrue(left.right <= right.left && right.right <= case.left)
            capture("charging-${width}-${if (dark) "dark-font150" else "light"}")
        }
    }

    @Test fun zeroIsDistinctFromMissingAndHeadsetHasNoCase() {
        var fixture by mutableStateOf(SettingsFixture("zero_unknown"))
        compose.setContent {
            key(fixture) { BudsDeviceSettings(fixture.ui, fixture, mediaVolume = { FixtureMediaVolume() }) }
        }
        compose.onNodeWithTag("battery-LEFT").assertContentDescriptionEquals("${text(R.string.left)} 0%")
        compose.onNodeWithTag("battery-RIGHT").assertContentDescriptionEquals("${text(R.string.right)} —")
        compose.onNodeWithTag("battery-CASE").assertContentDescriptionEquals("${text(R.string.case_alt)} —")
        capture("zero-unknown")
        compose.runOnIdle { fixture = SettingsFixture("headset") }
        compose.onNodeWithTag("battery-HEADSET").assertIsDisplayed()
        compose.onNodeWithTag("battery-LEFT").assertDoesNotExist()
        compose.onNodeWithTag("battery-CASE").assertDoesNotExist()
        compose.onNodeWithTag("battery-case-art").assertDoesNotExist()
        capture("headset")
    }

    @Test fun requestedModeIsNotShownAsAcknowledgedAndDisconnectedDoesNotSend() {
        var fixture by mutableStateOf(SettingsFixture("pending"))
        compose.setContent {
            key(fixture) { BudsDeviceSettings(fixture.ui, fixture, mediaVolume = { FixtureMediaVolume() }) }
        }
        val noise = compose.onNodeWithContentDescription(text(R.string.noise_cancellation))
        noise.assertIsNotSelected().performClick().assertIsNotSelected()
        compose.runOnIdle {
            assertArrayEquals(byteArrayOf(2), fixture.ui.state.controlStates[Command.LISTENING_MODE])
            assertFalse(fixture.ui.state.confirmedControlStates.containsKey(Command.LISTENING_MODE))
            fixture = SettingsFixture("disconnected")
        }
        noise.performClick()
        compose.runOnIdle { assertTrue(fixture.events.isEmpty()) }
    }

    @Test fun adaptiveSegmentBecomesASliderForConfirmedMode() {
        val fixture = SettingsFixture()
        compose.setContent { BudsDeviceSettings(fixture.ui, fixture, mediaVolume = { FixtureMediaVolume() }) }
        val slider = compose.onNodeWithContentDescription(text(R.string.customize_adaptive_audio))
        val off = compose.onNodeWithContentDescription(text(R.string.off))
        slider.assertIsEnabled()
        off.assertDoesNotExist()
        compose.onNodeWithContentDescription(text(R.string.adaptive)).assertDoesNotExist()
        compose.runOnIdle { assertTrue(fixture.events.isEmpty()) }
        slider.performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(75f) }
        compose.waitUntil(5_000) { fixture.events.contains("AUTO_ANC_STRENGTH: 75") }
        compose.onNodeWithContentDescription(text(R.string.transparency)).performScrollTo().performClick()
        slider.assertDoesNotExist()
        off.assertIsNotSelected()
        val transparency = compose.onNodeWithContentDescription(text(R.string.transparency))
        val collapsedCenter = transparency.fetchSemanticsNode().boundsInRoot.center.x
        var movingCenter = collapsedCenter
        compose.mainClock.autoAdvance = false
        try {
            compose.onNodeWithContentDescription(text(R.string.adaptive)).assertIsNotSelected().performClick()
            compose.mainClock.advanceTimeBy(96)
            movingCenter = transparency.fetchSemanticsNode().boundsInRoot.center.x
            capture("adaptive-opening")
            compose.mainClock.advanceTimeBy(1000)
        } finally {
            compose.mainClock.autoAdvance = true
        }
        val expandedCenter = transparency.fetchSemanticsNode().boundsInRoot.center.x
        assertTrue("Transparency must move continuously", movingCenter > minOf(collapsedCenter, expandedCenter) &&
            movingCenter < maxOf(collapsedCenter, expandedCenter))
        slider.assertIsEnabled()
        off.assertDoesNotExist()
        capture("adaptive-expanded")

        compose.mainClock.autoAdvance = false
        try {
            transparency.performClick()
            compose.mainClock.advanceTimeBy(96)
            val closingCenter = transparency.fetchSemanticsNode().boundsInRoot.center.x
            assertTrue("Transparency must also move continuously while collapsing",
                closingCenter > minOf(collapsedCenter, expandedCenter) && closingCenter < maxOf(collapsedCenter, expandedCenter))
            off.assertDoesNotExist()
            capture("adaptive-closing")
            compose.onNodeWithContentDescription(text(R.string.adaptive)).performClick()
            compose.mainClock.advanceTimeBy(1000)
        } finally {
            compose.mainClock.autoAdvance = true
        }
        assertEquals("Reopening mid-transition must return to the same anchor", expandedCenter,
            transparency.fetchSemanticsNode().boundsInRoot.center.x, 1.5f)
        slider.assertIsEnabled()
        off.assertDoesNotExist()
        slider.performTouchInput {
            swipe(Offset(width * .68f, centerY), Offset(width - 2f, centerY), durationMillis = 240)
        }
        compose.waitUntil(5_000) {
            fixture.events.any { it.startsWith("AUTO_ANC_STRENGTH: ") &&
                (it.substringAfter(": ").toIntOrNull() ?: 0) >= 90 }
        }
    }

    @Test fun connectedControlsWithMissingReportsUseFallbacksAndStillWrite() {
        val fixture = SettingsFixture()
        val missing = setOf(Command.MIC_MODE, Command.SMART_ROUTING_MODE, Command.EAR_DETECTION_CONFIG)
        var page by mutableStateOf(DevicePage.Audio)
        compose.setContent {
            key(page) {
                val ui = fixture.ui
                BudsDeviceSettings(
                    ui.copy(state = ui.state.copy(controlStates = ui.state.controlStates - missing)),
                    fixture, initialPage = page, mediaVolume = { FixtureMediaVolume() },
                )
            }
        }

        compose.onNodeWithText(text(R.string.ear_detection)).performScrollTo()
            .assertIsOn().performClick().assertIsOff()
        compose.runOnIdle {
            assertTrue(fixture.events.contains("EAR_DETECTION_CONFIG: 2"))
            page = DevicePage.Microphone
        }
        compose.onNodeWithText(text(R.string.microphone_automatic)).assertIsSelected()
        compose.onNodeWithText(text(R.string.microphone_always_left)).performClick()
        compose.runOnIdle {
            assertTrue(fixture.events.contains("MIC_MODE: 2"))
            page = DevicePage.Routing
        }
        compose.onNode(hasText(text(R.string.off)) and isSelectable()).assertIsSelected()
        compose.onNode(hasText(text(R.string.on)) and isSelectable()).performClick()
        compose.runOnIdle { assertTrue(fixture.events.contains("SMART_ROUTING_MODE: 1")) }
        compose.runOnIdle { fixture.disconnect() }
        compose.onNode(hasText(text(R.string.on)) and isSelectable()).assertIsNotEnabled()
    }

    @Test fun connectionRuleSwitchesLeaveTheirSiblingsAlone() {
        val fixture = SettingsFixture()
        compose.setContent {
            BudsDeviceSettings(fixture.ui, fixture, initialPage = DevicePage.Routing, mediaVolume = { FixtureMediaVolume() })
        }
        val idleRules = compose.onAllNodes(hasText(text(R.string.prox_idle_label)) and isToggleable())
        idleRules[0].performScrollTo().assertIsOn().performClick().assertIsOff()
        idleRules[1].performScrollTo().assertIsOn()
        compose.runOnIdle {
            assertFalse(fixture.ui.settings.connectOnPhoneWhenAccessoryIdle)
            assertTrue(fixture.ui.settings.connectOnMediaWhenAccessoryIdle)
            assertTrue(fixture.events.isEmpty())
        }
    }

    @Test fun volumeSwipeIntervalZeroHasADefaultAndReportedChangesSelectAnOption() {
        val fixture = SettingsFixture().apply { setControlCommand(Command.VOLUME_SWIPE_INTERVAL, 0); events.clear() }
        compose.setContent {
            BudsDeviceSettings(fixture.ui, fixture, initialPage = DevicePage.Accessibility, mediaVolume = { FixtureMediaVolume() })
        }
        // The other accessibility choice lists also use the word “Default”.
        compose.onAllNodes(hasText(text(R.string.default_option)) and isSelectable()).onLast()
            .performScrollTo().assertIsSelected()
        compose.onNode(hasText(text(R.string.longest)) and isSelectable()).performScrollTo()
            .performClick().assertIsSelected()
        compose.runOnIdle { assertEquals(listOf("VOLUME_SWIPE_INTERVAL: 3"), fixture.events.toList()) }
    }

    @Test fun optimizedChargeLimitRequiresSupportEvidenceAndAValueToWrite() {
        val fixture = SettingsFixture()
        var advertisesCapability by mutableStateOf(false)
        var reportsValue by mutableStateOf(false)
        compose.setContent {
            val ui = fixture.ui
            val state = ui.state
            val capabilities = if (advertisesCapability) {
                setOf(CapabilityEntry(Capability.DYNAMIC_END_OF_CHARGE, byteArrayOf(1)))
            } else emptySet()
            val controls = if (reportsValue) state.controlStates else state.controlStates - Command.DYNAMIC_END_OF_CHARGE
            BudsDeviceSettings(ui.copy(state = state.copy(capabilities = capabilities, controlStates = controls)),
                fixture, initialPage = DevicePage.Battery, mediaVolume = { FixtureMediaVolume() })
        }
        val chargeLimit = compose.onNodeWithText(text(R.string.optimized_charging))
        chargeLimit.assertDoesNotExist()
        compose.runOnIdle { advertisesCapability = true }
        chargeLimit.assertIsNotEnabled()
        compose.runOnIdle {
            advertisesCapability = false
            reportsValue = true
        }
        chargeLimit.assertIsOn().performClick().assertIsOff()
        compose.runOnIdle { assertEquals(listOf("DYNAMIC_END_OF_CHARGE: 2"), fixture.events.toList()) }
    }

    @Test fun batteryHomeRowOpensBeforeChargeLimitSupportIsReported() {
        val fixture = SettingsFixture()
        var supportsChargeLimit by mutableStateOf(false)
        compose.setContent {
            val ui = fixture.ui
            val controls = if (supportsChargeLimit) ui.state.controlStates else ui.state.controlStates - Command.DYNAMIC_END_OF_CHARGE
            BudsDeviceSettings(ui.copy(state = ui.state.copy(controlStates = controls)),
                fixture, mediaVolume = { FixtureMediaVolume() })
        }
        val battery = compose.onNodeWithText(text(R.string.battery))
        battery.performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.airpods_battery_lifespan)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.optimized_charging)).assertDoesNotExist()
        compose.runOnIdle { supportsChargeLimit = true }
        compose.onNodeWithText(text(R.string.optimized_charging)).assertIsDisplayed()
    }

    @Test fun callChoicesRemainCoupledAcrossBothPages() {
        val fixture = SettingsFixture()
        var page by mutableStateOf(DevicePage.Mute)
        compose.setContent {
            key(page) { BudsDeviceSettings(fixture.ui, fixture, initialPage = page, mediaVolume = { FixtureMediaVolume() }) }
        }
        compose.onNodeWithText(text(R.string.press_twice)).performClick()
        compose.runOnIdle {
            assertArrayEquals(byteArrayOf(0, 2), fixture.ui.state.controlStates[Command.CALL_MANAGEMENT_CONFIG])
            page = DevicePage.EndCall
        }
        compose.onNodeWithText(text(R.string.press_once)).assertIsSelected()
        compose.onNodeWithText(text(R.string.press_twice)).performClick()
        compose.runOnIdle { page = DevicePage.Mute }
        compose.onNodeWithText(text(R.string.press_once)).assertIsSelected()
    }

    @Test fun screenshotNavigationRowsReachTheirRealDestinations() {
        var start by mutableStateOf(DevicePage.Home)
        var iteration by mutableIntStateOf(0)
        val fixture = SettingsFixture()
        compose.setContent {
            key(iteration) { BudsDeviceSettings(fixture.ui, fixture, initialPage = start, mediaVolume = { FixtureMediaVolume() }) }
        }
        val routes = listOf(
            Triple(DevicePage.Home, R.string.audio_routing, DevicePage.Audio),
            Triple(DevicePage.Home, R.string.controls_gestures, DevicePage.Controls),
            Triple(DevicePage.Home, R.string.accessibility, DevicePage.Accessibility),
            Triple(DevicePage.Home, R.string.battery, DevicePage.Battery),
            Triple(DevicePage.Home, R.string.version, DevicePage.Version),
            Triple(DevicePage.Home, R.string.name, DevicePage.Name),
            Triple(DevicePage.Audio, R.string.equalizer, DevicePage.Equalizer),
            Triple(DevicePage.Audio, R.string.microphone_mode, DevicePage.Microphone),
            Triple(DevicePage.Audio, R.string.automatic_connection, DevicePage.Routing),
            Triple(DevicePage.Controls, R.string.left, DevicePage.Left),
            Triple(DevicePage.Controls, R.string.right, DevicePage.Right),
            Triple(DevicePage.Controls, R.string.mute_unmute, DevicePage.Mute),
            Triple(DevicePage.Controls, R.string.hang_up, DevicePage.EndCall),
            Triple(DevicePage.Controls, R.string.head_gestures, DevicePage.Head),
        )
        for ((source, label, destination) in routes) {
            compose.runOnIdle { start = source; iteration++ }
            compose.onNodeWithText(text(label)).performScrollTo().performClick()
            if (destination == DevicePage.Name) {
                // The editor is a dialog over Home: Home stays exactly where it was, no second
                // copy slides in behind it, and cancelling restores the same Home surface.
                compose.onNodeWithTag("device-page-Name").assertIsDisplayed()
                compose.onNodeWithTag("device-page-Home").assertIsDisplayed()
                compose.onNodeWithText(text(R.string.cancel)).performClick()
                compose.onNodeWithTag("device-page-Name").assertDoesNotExist()
            } else {
                compose.onNodeWithTag("device-page-${destination.name}").assertIsDisplayed()
                compose.onNodeWithContentDescription(text(R.string.back)).performClick()
            }
            compose.onNodeWithTag("device-page-${source.name}").assertIsDisplayed()
        }
    }

    @Test fun equalizerUsesExclusiveChoicesAndCannotResetWhileDisconnected() {
        val fixture = SettingsFixture()
        compose.setContent { BudsDeviceSettings(fixture.ui, fixture, initialPage = DevicePage.Equalizer, mediaVolume = { FixtureMediaVolume() }) }
        compose.onNodeWithText(text(R.string.recommended)).assertIsSelected()
        compose.onNodeWithText(text(R.string.custom)).performClick().assertIsSelected()
        compose.onNodeWithText(text(R.string.recommended)).assertIsNotSelected()
        compose.runOnIdle { fixture.setCustomEq(10, 20, 30); fixture.disconnect(); fixture.events.clear() }
        compose.onNodeWithText(text(R.string.reset)).performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText(text(R.string.custom)).performScrollTo().assertIsNotEnabled()
        compose.runOnIdle {
            assertEquals(listOf(10, 20, 30), fixture.ui.state.customEq.let { listOf(it.low, it.mid, it.high) })
            assertTrue(fixture.events.isEmpty())
        }
    }

    @Test fun longPressChoicesStayIndependentAndPreserveOtherBits() {
        val fixture = SettingsFixture().apply { setControlCommand(Command.LISTENING_MODE_CONFIGS, 0xa5); events.clear() }
        compose.setContent { BudsDeviceSettings(fixture.ui, fixture, initialPage = DevicePage.Left, mediaVolume = { FixtureMediaVolume() }) }
        compose.onNodeWithText(text(R.string.off)).performScrollTo().assertIsOn().performClick().assertIsOff()
        compose.onNodeWithText(text(R.string.transparency)).performScrollTo().assertIsOn().performClick().assertIsOff()
        compose.onNodeWithText(text(R.string.adaptive)).performScrollTo().performClick().assertIsOn()
        compose.runOnIdle {
            assertEquals(0xa8, fixture.ui.state.controlStates[Command.LISTENING_MODE_CONFIGS]!!.first().toInt() and 255)
            assertEquals(3, fixture.events.size)
        }
    }

    @Test fun renameValidatesBlankInputAndSavesKoreanWithKeyboardOpen() {
        val fixture = SettingsFixture()
        lateinit var host: View
        compose.setContent {
            host = LocalView.current
            FixtureViewport(320, 1.5f) {
                BudsDeviceSettings(fixture.ui, fixture, initialPage = DevicePage.Name, mediaVolume = { FixtureMediaVolume() })
            }
        }
        fun keyboardVisible(): Boolean {
            var visible = false
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                visible = host.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) == true
            }
            return visible
        }
        val editor = onView(isAssignableFrom(EditText::class.java))
        // The native entry dialog owns a separate window and its IME insets.
        editor.check { view, error -> host = view ?: throw error }
        editor.perform(clickEditor(), replaceText("   "))
        compose.onNodeWithText(text(R.string.widget_save)).assertIsNotEnabled()
        val name = "검증용 AirPods " + "긴 이름 ".repeat(12).trim()
        editor.perform(replaceText("  $name  "))
        compose.waitUntil(5000) { keyboardVisible() }
        capture("interaction-name-keyboard")
        compose.onNodeWithText(text(R.string.widget_save)).assertIsEnabled().performClick()
        compose.onNodeWithTag("device-page-Home").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(name, fixture.ui.metadata.name)
            assertEquals(listOf("rename: $name"), fixture.events.toList())
            host = compose.activity.window.decorView
        }
        compose.waitUntil(5000) { !keyboardVisible() }
    }

    @Test fun keyboardBackDismissesBeforeLeavingAndUnsavedNameIsDiscarded() {
        val fixture = SettingsFixture()
        lateinit var host: View
        compose.setContent {
            host = LocalView.current
            BudsDeviceSettings(fixture.ui, fixture, initialPage = DevicePage.Name, mediaVolume = { FixtureMediaVolume() })
        }
        var keyboard = false
        fun refreshKeyboard(): Boolean {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                keyboard = host.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) == true
            }
            return keyboard
        }
        onView(isAssignableFrom(EditText::class.java)).check { view, error ->
            val editor = view as? EditText ?: throw error
            host = editor
            assertEquals(0, editor.selectionStart)
            assertEquals(fixture.ui.metadata.name.length, editor.selectionEnd)
        }
            .perform(clickEditor(), replaceText("저장하지 않은 이름"))
        compose.waitUntil(5000) { refreshKeyboard() }
        pressBack()
        compose.waitUntil(5000) { !refreshKeyboard() }
        compose.onNodeWithTag("device-page-Name").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.cancel)).performClick()
        compose.onNodeWithTag("device-page-Home").assertIsDisplayed()
        compose.runOnIdle { assertEquals("AirPods UI Fixture", fixture.ui.metadata.name); assertTrue(fixture.events.isEmpty()) }
    }

    @Test fun horizontalSlidersDragWithoutMixingMediaAndToneCommands() {
        val fixture = SettingsFixture()
        compose.setContent { BudsDeviceSettings(fixture.ui, fixture, mediaVolume = { FixtureMediaVolume() }) }
        val media = compose.onNodeWithContentDescription(text(R.string.media_volume_label))
        media.performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        media.performTouchInput { swipe(center, centerRight, 300) }
        capture("interaction-media-after-drag")
        val mediaProgress = media.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current
        compose.runOnIdle {
            assertTrue("Media progress after drag: $mediaProgress", mediaProgress >= 14f)
            assertTrue(fixture.events.isEmpty())
            assertEquals(50, fixture.ui.state.controlStates[Command.CHIME_VOLUME]!!.first().toInt())
        }
        compose.onNodeWithText(text(R.string.accessibility)).performScrollTo().performClick()
        val tone = compose.onNodeWithContentDescription(text(R.string.tone_volume))
        tone.performScrollTo().performTouchInput { swipe(center, centerRight, 300) }
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.waitUntil(3000) { fixture.ui.state.controlStates[Command.CHIME_VOLUME]!!.first().toInt() >= 95 }
        compose.runOnIdle { assertTrue(fixture.events.all { it.startsWith("CHIME_VOLUME:") }) }
    }

    @Test fun equalizerTouchAndResetKeepThreeBandStateAcrossNavigation() {
        val fixture = SettingsFixture()
        compose.setContent { BudsDeviceSettings(fixture.ui, fixture, initialPage = DevicePage.Equalizer, mediaVolume = { FixtureMediaVolume() }) }
        compose.onNodeWithText(text(R.string.custom)).performClick()
        val low = compose.onNodeWithContentDescription(text(R.string.eq_low))
        low.performScrollTo().performTouchInput { swipe(center, topCenter, 300) }
        compose.waitUntil(3000) { fixture.ui.state.customEq.low > 80 }
        compose.onNodeWithContentDescription(text(R.string.eq_mid)).performSemanticsAction(SemanticsActions.SetProgress) { it(20f) }
        compose.onNodeWithContentDescription(text(R.string.eq_high)).performSemanticsAction(SemanticsActions.SetProgress) { it(80f) }
        compose.waitUntil(3000) { fixture.ui.state.customEq.mid == 20 && fixture.ui.state.customEq.high == 80 }
        capture("interaction-eq-custom")
        compose.onNodeWithText(text(R.string.reset)).performScrollTo().performClick()
        compose.onNodeWithContentDescription(text(R.string.back)).performClick()
        compose.waitUntil(3000) { fixture.ui.state.customEq.let { it.low == 50 && it.mid == 50 && it.high == 50 } }
        compose.onNodeWithTag("device-page-Audio").assertIsDisplayed()
        compose.runOnIdle { assertEquals("EQ: 50 50 50", fixture.events.last()) }
    }

    @Test fun scrollingDoesNotActivateRowsAndTouchOpensTheIntendedChoice() {
        val fixture = SettingsFixture()
        compose.setContent { BudsDeviceSettings(fixture.ui, fixture, mediaVolume = { FixtureMediaVolume() }) }
        compose.onAllNodes(hasScrollAction()).onFirst().performTouchInput {
            // Keep the menu under the touch viewport after the scroll, below the floating toolbar.
            swipeUp(startY = height * .76f, endY = height * .52f, durationMillis = 450)
        }
        compose.onNodeWithTag("device-page-Home").assertIsDisplayed()
        compose.runOnIdle { assertTrue(fixture.events.isEmpty()) }
        compose.onNodeWithText(text(R.string.audio_routing)).performScrollTo().performTouchInput { click() }
        compose.onNodeWithTag("device-page-Audio").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.microphone_mode)).performScrollTo().performTouchInput { click() }
        compose.onNodeWithText(text(R.string.microphone_always_right)).performTouchInput { click() }
        compose.runOnIdle {
            assertArrayEquals(byteArrayOf(1), fixture.ui.state.controlStates[Command.MIC_MODE])
            assertEquals(listOf("MIC_MODE: 1"), fixture.events.toList())
        }
    }

    @Test fun groupedEarDetectionUpdatesDeviceCommandAndLocalPreference() {
        val fixture = SettingsFixture()
        compose.setContent { BudsDeviceSettings(fixture.ui, fixture, initialPage = DevicePage.Audio, mediaVolume = { FixtureMediaVolume() }) }
        compose.onNodeWithText(text(R.string.ear_detection)).performScrollTo().assertIsOn().performClick().assertIsOff()
        compose.runOnIdle {
            assertArrayEquals(byteArrayOf(2), fixture.ui.state.controlStates[Command.EAR_DETECTION_CONFIG])
            assertFalse(fixture.ui.settings.earDetectionEnabled)
            assertEquals(listOf("EAR_DETECTION_CONFIG: 2"), fixture.events.toList())
            fixture.disconnect()
            fixture.events.clear()
        }
        compose.onNodeWithText(text(R.string.ear_detection)).assertIsNotEnabled()
        compose.runOnIdle { assertTrue(fixture.events.isEmpty()) }
    }

    @Test fun headMasterShowsCurrentStateAndKeepsCallGestureMapping() {
        val fixture = SettingsFixture()
        val initial = fixture.ui.settings.headGesturesEnabled
        compose.setContent { BudsDeviceSettings(fixture.ui, fixture, initialPage = DevicePage.Head, mediaVolume = { FixtureMediaVolume() }) }
        capture("interaction-head-${if (initial) "on" else "off"}")
        compose.onNodeWithText(text(if (initial) R.string.settings_in_use else R.string.settings_not_in_use)).performClick()
        compose.onNodeWithText(text(if (initial) R.string.settings_not_in_use else R.string.settings_in_use)).assertIsDisplayed()
        capture("interaction-head-${if (initial) "off" else "on"}")
        compose.runOnIdle { assertEquals(!initial, fixture.ui.settings.headGesturesEnabled); assertTrue(fixture.events.isEmpty()) }
        compose.onNodeWithText(text(R.string.nod_head)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.shake_head)).assertIsDisplayed()
    }

    @Test fun disconnectWhenNotWearingSitsWithEarDetectionAndExtrasKeepsOnlyModelOptions() {
        val fixture = SettingsFixture()
        var page by mutableStateOf(DevicePage.Audio)
        compose.setContent {
            key(page) { BudsDeviceSettings(fixture.ui, fixture, initialPage = page, mediaVolume = { FixtureMediaVolume() }) }
        }
        compose.onNodeWithText(text(R.string.disconnect_when_not_wearing)).performScrollTo()
            .assertIsOn().performClick().assertIsOff()
        compose.runOnIdle { assertFalse(fixture.ui.settings.disconnectWhenNotWearing) }

        // Extras keeps the model-specific pages only; app-owned entries moved out.
        compose.runOnIdle { page = DevicePage.Extras }
        compose.onNodeWithText(text(R.string.overlay_settings)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.automatic_connection)).assertDoesNotExist()
        compose.onNodeWithText("Debug").assertDoesNotExist()
        compose.onNodeWithText(text(R.string.disconnect_when_not_wearing)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.customize_transparency_mode)).assertDoesNotExist()

        // Transparency tuning now sits on Accessibility, at the iOS Audio & Visual position.
        compose.runOnIdle { page = DevicePage.Accessibility }
        compose.onNodeWithText(text(R.string.noise_cancellation_single_airpod)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(text(R.string.iphone_audio_visual_settings)).performScrollTo().assertIsDisplayed()
    }

    @Test fun transparencyRowFollowsItsVendorHookAndHearingAidGate() {
        val fixture = SettingsFixture()
        var ui by mutableStateOf(fixture.ui)
        var transparencyOpened = 0
        compose.setContent {
            key(ui) {
                BudsDeviceSettings(ui, fixture, initialPage = DevicePage.Accessibility,
                    navigateToTransparencyCustomization = { transparencyOpened++ }, mediaVolume = { FixtureMediaVolume() })
            }
        }
        compose.onNodeWithText(text(R.string.iphone_audio_visual_settings)).performScrollTo()
            .assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, transparencyOpened) }
        // The row is a navigation entry, not a toggle: it changes no setting or command.
        compose.runOnIdle { assertTrue(fixture.events.isEmpty()) }

        compose.runOnIdle { ui = ui.copy(vendorIdHook = false) }
        compose.onNodeWithText(text(R.string.iphone_audio_visual_settings)).assertDoesNotExist()

        // Transparency tuning shares the hearing-aid ATT handle, so it hides while that is on.
        compose.runOnIdle {
            ui = ui.copy(vendorIdHook = true, state = ui.state.copy(
                controlStates = ui.state.controlStates + (Command.HEARING_AID to byteArrayOf(1, 1))))
        }
        compose.onNodeWithText(text(R.string.iphone_audio_visual_settings)).assertDoesNotExist()
    }

    @Test fun rejectedBluetoothDisconnectOpensSettingsWithoutClosingTheControlSession() {
        val fixture = SettingsFixture()
        val actions = object : DeviceSettingsActions by fixture {
            override fun requestBluetoothDisconnect(): Boolean {
                fixture.events += "Bluetooth disconnect rejected"
                return false
            }
        }
        compose.setContent { BudsDeviceSettings(fixture.ui, actions, mediaVolume = { FixtureMediaVolume() }) }
        compose.onNodeWithText(text(R.string.disconnect)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.open_bluetooth_settings)).performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(listOf("Bluetooth disconnect rejected", "bluetooth settings", "bluetooth settings"),
                fixture.events.toList())
            assertEquals(ConnectionState.CONNECTED, fixture.ui.connectionState)
        }
    }

    @Test fun extrasDisappearsFromHomeWhenNoModelOptionApplies() {
        val fixture = SettingsFixture()
        val bare = fixture.ui.copy(vendorIdHook = false,
            metadata = fixture.ui.metadata.copy(model = AirPodsModel.AIRPODS_3, version3 = "4442784"))
        compose.setContent { BudsDeviceSettings(bare, fixture, mediaVolume = { FixtureMediaVolume() }) }
        compose.onNodeWithText(text(R.string.librepods_options)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.disconnect)).performScrollTo().assertIsDisplayed()
    }

    @Test fun hearingHealthAndHeartRateSitOnHomeAndExtrasKeepsTheRecorder() {
        val fixture = SettingsFixture(model = AirPodsModel.AIRPODS_PRO_3)
        var protectionOpened = 0
        var aidOpened = 0
        var heartOpened = 0
        compose.setContent {
            BudsDeviceSettings(fixture.ui, fixture,
                navigateToHearingProtection = { protectionOpened++ },
                navigateToHearingAid = { aidOpened++ },
                navigateToHeartRate = { heartOpened++ },
                mediaVolume = { FixtureMediaVolume() })
        }
        // iOS puts both under Settings > AirPods > Hearing Health and heart rate at the root.
        compose.onNodeWithText(text(R.string.hearing_protection)).performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText(text(R.string.hearing_aid)).performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText(text(R.string.heart_rate)).performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(1, protectionOpened)
            assertEquals(1, aidOpened)
            assertEquals(1, heartOpened)
            // Navigation entries, not toggles: no setting or command changes.
            assertTrue(fixture.events.isEmpty())
        }

        // Apple documents recording as a Camera and Voice Memos capability, so the recorder
        // is the only remaining model option and the page still opens for it.
        compose.onNodeWithText(text(R.string.librepods_options)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.recorder)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.hearing_protection)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.hearing_aid)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.heart_rate)).assertDoesNotExist()
    }

    private fun capture(name: String) {
        val directory = File(context.getExternalFilesDir(null), "settings-fixtures").apply { mkdirs() }
        File(directory, "$name.png").outputStream().use {
            compose.waitForIdle()
            assertTrue(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

}
