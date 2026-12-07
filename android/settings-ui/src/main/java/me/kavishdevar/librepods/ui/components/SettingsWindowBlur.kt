package me.kavishdevar.librepods.ui.components

import android.os.Build
import android.view.View
import java.lang.reflect.Method

/** Optional OEM window effect. Missing or restricted APIs retain the solid surface. */
internal object SettingsWindowBlur {
    private class Api {
        val info = Class.forName("android.view.SemBlurInfo")
        val builder = Class.forName("android.view.SemBlurInfo\$Builder")
        val constructor = builder.getDeclaredConstructor(Int::class.javaPrimitiveType)
        fun method(name: String, vararg parameters: Class<*>): Method =
            builder.getDeclaredMethod(name, *parameters).apply { isAccessible = true }
        val preset = method("setColorCurvePreset", Int::class.javaPrimitiveType!!)
        val color = method("hidden_setBackgroundColor", Int::class.javaPrimitiveType!!)
        val corner = method("hidden_setBackgroundCornerRadius", Float::class.javaPrimitiveType!!)
        val build = method("hidden_build")
        val apply = View::class.java.getDeclaredMethod("hidden_semSetBlurInfo", info)
            .apply { isAccessible = true }
    }

    private val api by lazy {
        if (Build.VERSION.SDK_INT < 35 || !Build.MANUFACTURER.equals("samsung", ignoreCase = true)) null
        else optional { Api() }
    }

    val isAlertAvailable: Boolean
        get() = Build.VERSION.SDK_INT >= 36 && api != null

    val hasPlatformBlurSupport: Boolean by lazy {
        optional {
            val systemProperties = Class.forName("android.os.SystemProperties")
            systemProperties.getMethod("getBoolean", String::class.java, Boolean::class.javaPrimitiveType)
                .invoke(null, "ro.surface_flinger.supports_background_blur", false) as Boolean
        } ?: false
    }

    // kw.t.a / wm.k1.r: native mode 0, dark/light curve 130/115 and 26dp corners.
    fun apply(view: View, dark: Boolean, cornerPx: Float, radiusPixels: Int? = null): Boolean {
        val effect = api ?: return false
        return optional {
            val builder = effect.constructor.newInstance(0)
            if (radiusPixels != null) effect.method("setRadius", Int::class.javaPrimitiveType!!)
                .invoke(builder, radiusPixels)
            effect.preset.invoke(builder, if (dark) 130 else 115)
            effect.color.invoke(builder, if (dark) 0x1AFFFFFF else 0)
            effect.corner.invoke(builder, cornerPx)
            effect.apply.invoke(view, effect.build.invoke(builder))
            true
        } ?: false
    }

    /** SESL alert parentPanel: mode 0 with an explicit color curve and radius. */
    fun applyAlert(view: View, dark: Boolean, cornerPx: Float): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        if (!android.provider.Settings.System.getString(view.context.contentResolver,
                "current_sec_active_themepackage").isNullOrEmpty()) return false
        val effect = api ?: return false
        return optional {
            val builder = effect.constructor.newInstance(0)
            effect.method("hidden_setRadius", Int::class.javaPrimitiveType!!).invoke(builder, 300)
            val curve = effect.method("setColorCurve", *Array(6) { Float::class.javaPrimitiveType!! })
            if (dark) curve.invoke(builder, .7f, -15f, 0f, 235f, 36.7f, 87.7f)
            else curve.invoke(builder, .75f, 25f, 15f, 235f, 214.6f, 252.8f)
            effect.color.invoke(builder, 0x0D000000)
            effect.corner.invoke(builder, cornerPx)
            effect.apply.invoke(view, effect.build.invoke(builder))
            true
        } ?: false
    }

    /** Canvas blur used by the top action projection on One UI 8.5 and later. */
    fun applyToolbarProjection(view: View, dark: Boolean): Boolean {
        val effect = api ?: return false
        val resolver = view.context.contentResolver
        if (!toolbarTransitionFlag.toBoolean() ||
            android.provider.Settings.System.getString(resolver, "current_sec_active_themepackage") != null ||
            android.provider.Settings.System.getInt(resolver, "accessibility_reduce_transparency", 0) == 1
        ) return false
        return optional {
            val samsungVersion = Build.VERSION::class.java.getField("SEM_PLATFORM_INT").getInt(null)
            if (samsungVersion < 170500) return@optional false
            val builder = effect.constructor.newInstance(2)
            effect.method("hidden_setRadius", Int::class.javaPrimitiveType!!).invoke(builder, 240)
            val curve = effect.method("setColorCurve", *Array(6) { Float::class.javaPrimitiveType!! })
            if (dark) curve.invoke(builder, .4f, -15f, 0f, 235f, 31.2f, 112.8f)
            else curve.invoke(builder, .4f, 20f, 15f, 235f, 173.1f, 249.6f)
            val info = effect.build.invoke(builder) ?: return@optional false
            effect.apply.invoke(view, info)
            true
        } ?: false
    }

    private val toolbarTransitionFlag by lazy {
        if (api == null) null else optional {
            Class.forName("com.samsung.sesl.feature.SemFloatingFeature")
                .getDeclaredMethod("hidden_getString", String::class.java, String::class.java)
                .apply { isAccessible = true }
                .invoke(null, "SEC_FLOATING_FEATURE_GRAPHICS_SUPPORT_3D_SURFACE_TRANSITION_FLAG", null) as? String
        }
    }

    val toolbarProjectionDuration: Long get() =
        if ((toolbarTransitionFlag ?: "false") == "false") 80L else 150L

    fun clear(view: View) {
        val effect = api ?: return
        optional { effect.apply.invoke(view, null) }
    }

    private inline fun <T> optional(block: () -> T): T? = try {
        block()
    } catch (_: ReflectiveOperationException) {
        null
    } catch (_: SecurityException) {
        null
    } catch (_: LinkageError) {
        null
    }
}
