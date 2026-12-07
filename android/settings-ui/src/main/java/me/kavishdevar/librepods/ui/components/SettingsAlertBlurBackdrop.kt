package me.kavishdevar.librepods.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import java.util.function.Consumer

/** The SESL alert panel effect, scoped to a caller's attached window. */
class SettingsAlertBlurBackdrop(context: Context) : View(context) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val blurListener = Consumer<Boolean> { updateAttachedBackdrop() }
    private val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = updateAttachedBackdrop()
    }
    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = updateAttachedBackdrop()
    }
    private var dark = false
    private var corner = 0f
    private var opaqueColor = 0
    private var blurApplied = false

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun configure(dark: Boolean, corner: Float, opaqueColor: Int) {
        if (this.dark == dark && this.corner == corner && this.opaqueColor == opaqueColor) return
        this.dark = dark
        this.corner = corner
        this.opaqueColor = opaqueColor
        updateBackdrop(force = true)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (SettingsWindowBlur.isAlertAvailable) {
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(REDUCE_TRANSPARENCY), false, settingsObserver
            )
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(DISABLE_WINDOW_BLURS), false, settingsObserver
            )
            context.registerReceiver(
                powerReceiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                Context.RECEIVER_NOT_EXPORTED
            )
            windowManager.addCrossWindowBlurEnabledListener(context.mainExecutor, blurListener)
        }
        updateBackdrop(force = true)
    }

    override fun onDetachedFromWindow() {
        if (SettingsWindowBlur.isAlertAvailable) {
            windowManager.removeCrossWindowBlurEnabledListener(blurListener)
            context.contentResolver.unregisterContentObserver(settingsObserver)
            context.unregisterReceiver(powerReceiver)
        }
        super.onDetachedFromWindow()
    }

    private fun updateAttachedBackdrop() {
        if (isAttachedToWindow) updateBackdrop()
    }

    private fun updateBackdrop(force: Boolean = false) {
        val resolver = context.contentResolver
        // Samsung can expose its SESL blur even when the AOSP blur capability is absent.
        // Where AOSP blur is supported, also respect its runtime enable/disable state.
        val enable = isAttachedToWindow && SettingsWindowBlur.isAlertAvailable &&
            (!SettingsWindowBlur.hasPlatformBlurSupport || windowManager.isCrossWindowBlurEnabled) &&
            !powerManager.isPowerSaveMode &&
            Settings.Global.getInt(resolver, DISABLE_WINDOW_BLURS, 0) != 1 &&
            Settings.Global.getInt(resolver, REDUCE_TRANSPARENCY, 0) != 1
        if (!force && enable == blurApplied) return

        if (blurApplied) SettingsWindowBlur.clear(this)
        val fallback = settingsDialogBackground(opaqueColor, corner)
        background = fallback
        blurApplied = enable && SettingsWindowBlur.applyAlert(this, dark, corner) && background !== fallback
        foreground = if (blurApplied && dark) {
            settingsDialogBackground(0x1AFFFFFF, corner).apply { enableAlertSmoothCorners() }
        } else null
    }

    private companion object {
        const val REDUCE_TRANSPARENCY = "accessibility_reduce_transparency"
        const val DISABLE_WINDOW_BLURS = "disable_window_blurs"
    }
}
