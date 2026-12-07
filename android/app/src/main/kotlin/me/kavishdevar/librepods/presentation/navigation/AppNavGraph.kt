package me.kavishdevar.librepods.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import me.kavishdevar.librepods.LibrePodsApplication
import me.kavishdevar.librepods.core.bluetooth.MacAddress
import me.kavishdevar.librepods.core.devices.AppleDevice
import me.kavishdevar.librepods.core.devices.ConnectionState
import me.kavishdevar.librepods.core.devices.Device
import me.kavishdevar.librepods.data.app.DesignSystem
import me.kavishdevar.librepods.presentation.design.LocalDesign

@Composable
fun AppNavGraph(
    backStack: NavBackStack<Screen>,
    devicesState: State<Map<MacAddress, Device<*, *, *>>>,
    showReleaseNotes: Boolean = false,
    updatesShown: () -> Unit = {},
    onboardingComplete: () -> Unit = {},
) {
    val devices by devicesState
    val context = LocalContext.current
    val pageParallaxPx = rememberPageParallaxPx()
    val samsung = LocalDesign.current.system == DesignSystem.Samsung
    val backDispatcher = if (samsung) LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher else null
    val predictiveShiftPx = if (samsung) 0f else rememberPredictiveBackShiftPx()

    val appDataRepository by lazy { (context.applicationContext as LibrePodsApplication).appDataRepository }
    val recordingRepository by lazy { (context.applicationContext as LibrePodsApplication).recordingRepository }
    val heartRateRepository by lazy { (context.applicationContext as LibrePodsApplication).heartRateRepository }

    val currentDevice: Device<*, *, *>? = devices[backStack.lastOrNull()?.let { (it as? DeviceScreen)?.macAddress }]

    LaunchedEffect(currentDevice) {
        val device = currentDevice as? AppleDevice ?: return@LaunchedEffect

        var wasConnected = false

        device.connectionState.collect { state ->
            when (state) {
                ConnectionState.CONNECTED -> {
                    wasConnected = true
                }

                ConnectionState.DISCONNECTED -> {
                    if (!wasConnected) return@collect

                    while (
                        backStack.size > 1 &&
                        backStack.lastOrNull() is DeviceScreen
                    ) {
                        backStack.removeAt(backStack.lastIndex)
                    }
                }

                else -> Unit
            }
        }
    }

    val pop: () -> Unit = {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }
    NavDisplay(
        modifier = Modifier.pageTransitionBackground(),
        backStack = backStack,
        onBack = pop,
        entryProvider = { screen ->
            NavEntry(screen) {
                if (samsung) OpeningPageBackHandler(
                    isCurrent = { backStack.size > 1 && backStack.lastOrNull() == screen },
                    onBack = pop,
                )
                RenderScreenContent(
                    screen = screen,
                    backStack = backStack,
                    devices = devices,
                    appDataRepository = appDataRepository,
                    recordingRepository = recordingRepository,
                    heartRateRepository = heartRateRepository,
                    showReleaseNotes = showReleaseNotes,
                    updatesShown = updatesShown,
                    onboardingComplete = onboardingComplete
                )
            }
        },
        transitionSpec = { forwardPageTransition(pageParallaxPx, samsung = samsung) },
        popTransitionSpec = { popPageTransition(pageParallaxPx, samsung = samsung) },
        predictivePopTransitionSpec = { swipeEdge ->
            if (samsung) samsungPredictivePopPageTransition(backDispatcher, backStack)
            else predictivePopPageTransition(swipeEdge, predictiveShiftPx)
        },
    )
}
