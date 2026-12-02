package me.kavishdevar.librepods.presentation.widgets

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.os.Handler
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import me.kavishdevar.librepods.LibrePodsApplication
import me.kavishdevar.librepods.core.bluetooth.MacAddress
import me.kavishdevar.librepods.database.apple.AppleEntity
import me.kavishdevar.librepods.database.widget.WidgetConfigEntity
import me.kavishdevar.librepods.ui.components.setSettingsLandscapeContent
import me.kavishdevar.librepods.ui.theme.SettingsTheme

/**
 * Buds Manager 9.0.10.1724's WidgetSettingActivityUI85 for one controls widget. Changes are a
 * draft previewed locally; only Save persists them. The content itself is composed from settings-ui.
 */
class WidgetSettingsActivity : ComponentActivity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var draft by mutableStateOf(WidgetPreferences())
    private var deviceAddress: MacAddress? = null
    private var initialPreferences: WidgetPreferences = WidgetPreferences()
    private var initialAddress: MacAddress? = null
    private var discardRequested by mutableStateOf(false)
    private var knownDevices: List<AppleEntity> = emptyList()

    private val dark get() = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)
        if (info?.provider?.packageName != packageName || info.provider.className != NoiseControlWidget::class.java.name) {
            finish(); return
        }
        initialPreferences = WidgetPreferences.read(this, widgetId)
        initialAddress = WidgetDataSource.address(this, widgetId)
        draft = initialPreferences
        deviceAddress = initialAddress
        knownDevices = (application as LibrePodsApplication).appleRepository.devices.value.values.toList()
        savedInstanceState?.let { state ->
            discardRequested = state.getBoolean("discard_requested")
            state.getString("device_address")?.let { deviceAddress = runCatching { MacAddress(it) }.getOrNull() }
            draft = draft.copy(background = state.getBoolean("background"), color = state.getInt("color"),
                opacity = state.getInt("opacity"), shape = state.getInt("shape"))
        }
        enableEdgeToEdge()
        val configuration = resources.configuration
        if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
            configuration.smallestScreenWidthDp < 420
        ) {
            // The full-window phone layout uses the Manager's BaseActivity status-bar policy.
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }
        val editor: @Composable () -> Unit = {
            SettingsTheme(darkTheme = dark) {
                WidgetSettingsScreen(
                    widgetId = widgetId,
                    draft = draft,
                    deviceAddress = deviceAddress,
                    devices = knownDevices,
                    onDraft = { draft = it },
                    onDevice = { deviceAddress = it },
                    onCancel = { finish() },
                    onSave = { save() },
                    discardRequested = discardRequested,
                    onDiscardDecision = { save, discard ->
                        when {
                            save -> save()
                            discard -> finish()
                            else -> discardRequested = false
                        }
                    },
                )
            }
        }
        if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            setSettingsLandscapeContent(editor)
        } else {
            setContent(content = editor)
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (draft == initialPreferences && deviceAddress == initialAddress) finish()
                else discardRequested = true
            }
        })
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putBoolean("discard_requested", discardRequested)
        deviceAddress?.let { out.putString("device_address", it.value) }
        out.putBoolean("background", draft.background); out.putInt("color", draft.color)
        out.putInt("opacity", draft.opacity); out.putInt("shape", draft.shape)
    }

    private fun save() {
        deviceAddress?.let { address ->
            (application as LibrePodsApplication).widgetConfigRepository.setWidgetConfig(WidgetConfigEntity(widgetId, address))
        }
        WidgetPreferences.write(this, widgetId, draft)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        val appContext = applicationContext
        val savedWidget = widgetId
        // Manager schedules the provider refresh with a 600 ms delay.
        Handler(mainLooper).postDelayed({ WidgetPublisher.update(appContext, forceIds = setOf(savedWidget)) }, 600L)
        finish()
    }
}
