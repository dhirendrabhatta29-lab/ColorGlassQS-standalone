package dev.colorcc.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import dev.colorcc.GlassEffects
import dev.colorcc.settings.ControlSettings
import java.util.Arrays

data class GlassPreset(
    val name: String,
    val tag: String,
    val swatchArgb: Long,
    val look: Int,
    val tunes: FloatArray,
    val refraction: Float,
    val stroke: Float,
    val lift: Float,
    val outlineBorderAlpha: Float = 0.36f,
    val outlineFillAlpha: Float = 0.22f,
    val plainBorder: Boolean = false,
    val plainBorderAlpha: Float = 0.38f
)

val GLASS_PRESETS = listOf(
    GlassPreset("Clear Liquid", "Liquid", 0xFF38BDF8L, 0, floatArrayOf(0.50f, 1.15f, 1.00f, 1.10f, 0.25f, 1.05f, 1.00f), 1.25f, 1.00f, 0.90f),
    GlassPreset("Prism Glass", "Liquid", 0xFFA78BFAL, 0, floatArrayOf(0.42f, 1.55f, 1.45f, 1.65f, 0.35f, 1.45f, 1.55f), 1.65f, 1.40f, 1.25f),
    GlassPreset("Crystal Dew", "Liquid", 0xFF2DD4BFL, 0, floatArrayOf(0.32f, 1.35f, 1.10f, 1.25f, 0.18f, 1.20f, 1.15f), 1.45f, 1.15f, 1.05f),
    GlassPreset("Frosted Silk", "Liquid", 0xFFE2E8F0L, 0, floatArrayOf(0.92f, 0.85f, 1.05f, 0.70f, 1.35f, 0.90f, 0.75f), 0.70f, 0.95f, 0.85f),
    GlassPreset("Smoked Obsidian", "Liquid", 0xFF64748BL, 0, floatArrayOf(1.65f, 0.95f, 1.15f, 0.85f, 0.55f, 1.10f, 1.15f), 0.95f, 1.10f, 0.95f),
    GlassPreset("Aurora Lens", "Liquid", 0xFFEC4899L, 0, floatArrayOf(0.58f, 1.45f, 1.25f, 1.55f, 0.30f, 1.55f, 1.35f), 1.75f, 1.25f, 1.15f),
    GlassPreset("Hairline Outline", "Outline", 0xFF818CF8L, 4, floatArrayOf(1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f), 1.00f, 1.00f, 1.00f, outlineBorderAlpha = 0.36f, outlineFillAlpha = 0.20f),
    GlassPreset("Neon Rim", "Outline", 0xFF34D399L, 4, floatArrayOf(1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f), 1.00f, 1.00f, 1.00f, outlineBorderAlpha = 0.78f, outlineFillAlpha = 0.14f),
    GlassPreset("Minimal Matte", "Minimal", 0xFFF59E0BL, 3, floatArrayOf(1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f), 1.00f, 1.00f, 1.00f, plainBorder = false),
    GlassPreset("Minimal Framed", "Minimal", 0xFFF97316L, 3, floatArrayOf(1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f), 1.00f, 1.00f, 1.00f, plainBorder = true, plainBorderAlpha = 0.42f)
)

@Stable
class QsStoreBridge(context: Context) {
    private val appCtx = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    var version by mutableLongStateOf(1L)
        private set

    private val cc = CcStore(appCtx) {
        main.post { version++ }
    }
    private val onFrameworkBind = Runnable {
        main.post {
            cc.push()
            cc.mirrorLook()
            version++
        }
    }

    fun start() {
        Framework.listen(onFrameworkBind)
        cc.resume()
        cc.request()
        cc.push()
        version++
    }

    fun stop() {
        cc.pause()
        Framework.forget(onFrameworkBind)
    }

    fun isRunning(): Boolean {
        @Suppress("UNUSED_VARIABLE") val t = version
        return cc.running()
    }

    fun accentArgb(): Int {
        @Suppress("UNUSED_VARIABLE") val t = version
        return cc.accent()
    }

    fun flag(key: String): Boolean {
        @Suppress("UNUSED_VARIABLE") val t = version
        return cc.flag(key)
    }

    fun number(key: String): Int {
        @Suppress("UNUSED_VARIABLE") val t = version
        return cc.number(key)
    }

    fun decimal(key: String, def: Float): Float {
        @Suppress("UNUSED_VARIABLE") val t = version
        return cc.decimal(key, def)
    }

    fun text(key: String): String {
        @Suppress("UNUSED_VARIABLE") val t = version
        return cc.text(key)
    }

    fun putBool(key: String, value: Boolean) { cc.put(key, value); version++ }
    fun putInt(key: String, value: Int) { cc.put(key, value); version++ }
    fun putFloat(key: String, value: Float) { cc.put(key, value); version++ }
    fun putString(key: String, value: String) { cc.put(key, value); version++ }

    fun tunesMatrix(): Array<FloatArray> {
        @Suppress("UNUSED_VARIABLE") val t = version
        val mat = Array(3) { FloatArray(7) { 1.0f } }
        val parts = cc.text(ControlSettings.KEY_TUNE).split(",")
        if (parts.size == 21) {
            for (i in 0 until 21) {
                val v = parts[i].toFloatOrNull()
                if (v != null && v.isFinite()) mat[i / 7][i % 7] = v
            }
        } else {
            val steps = floatArrayOf(0.5f, 1.0f, 1.6f)
            val tint = steps[cc.number("glassTint").coerceIn(0, 2)]
            val shine = steps[cc.number("edgeShine").coerceIn(0, 2)]
            for (row in mat) { row[0] = tint; row[1] = shine }
        }
        return mat
    }

    fun setTune(look: Int, index: Int, value: Float) {
        val safe = look.coerceIn(0, 2)
        val mat = tunesMatrix()
        mat[safe][index] = value
        cc.put(ControlSettings.KEY_TUNE, encodeTunes(mat))
        version++
    }

    fun resetTunesForLook(look: Int) {
        if (look == 4) {
            cc.put(ControlSettings.OUTLINE_BORDER_ALPHA, 0.36f)
            cc.put(ControlSettings.OUTLINE_FILL_ALPHA, 0.22f)
            version++
            return
        }
        val safe = look.coerceIn(0, 2)
        val mat = tunesMatrix()
        Arrays.fill(mat[safe], 1.0f)
        cc.put(ControlSettings.KEY_TUNE, encodeTunes(mat))
        cc.put(ControlSettings.GLASS_REFRACTION, 1.0f)
        cc.put(ControlSettings.GLASS_STROKE, 1.0f)
        cc.put(ControlSettings.GLASS_LIFT, 1.0f)
        version++
    }

    fun resetOrientationLayout(landscape: Boolean) {
        if (landscape) {
            cc.put("land_layout", "")
            cc.put("land_places", "")
            cc.put("land_pins", "")
            cc.put("land_pager_sizes", "")
        } else {
            cc.put("layout", "")
            cc.put("places", "")
            cc.put("pins", "")
            cc.put("pager_sizes", "")
        }
        version++
    }

    fun applyPreset(preset: GlassPreset) {
        cc.put("look", preset.look)
        if (preset.look in 0..2) {
            val mat = tunesMatrix()
            for (i in 0 until 7) mat[preset.look][i] = preset.tunes[i]
            cc.put(ControlSettings.KEY_TUNE, encodeTunes(mat))
        }
        cc.put(ControlSettings.GLASS_REFRACTION, preset.refraction)
        cc.put(ControlSettings.GLASS_STROKE, preset.stroke)
        cc.put(ControlSettings.GLASS_LIFT, preset.lift)
        if (preset.look == 3) {
            cc.put(ControlSettings.PLAIN_BORDER, preset.plainBorder)
            if (preset.plainBorder) {
                cc.put(ControlSettings.PLAIN_BORDER_ALPHA, preset.plainBorderAlpha)
            }
        }
        if (preset.look == 4) {
            cc.put(ControlSettings.OUTLINE_BORDER_ALPHA, preset.outlineBorderAlpha)
            cc.put(ControlSettings.OUTLINE_FILL_ALPHA, preset.outlineFillAlpha)
            cc.put("footerGlass", true)
            if (cc.flag(ControlSettings.NOTIF_GLASS_SEPARATE)) {
                cc.put(ControlSettings.NOTIF_GLASS_LOOK, 4)
            }
        }
        version++
    }

    fun resetAllToDefaults() {
        cc.put("look", 0)
        cc.put("blur", 1)
        cc.put("blurCustom", 1.0f)
        cc.put("notifRadius", 34)
        cc.put(ControlSettings.NOTIF_CLOCK_GAP, 6)
        cc.put(ControlSettings.GLASS_REFRACTION, 1.0f)
        cc.put(ControlSettings.GLASS_STROKE, 1.0f)
        cc.put(ControlSettings.GLASS_LIFT, 1.0f)
        cc.put(ControlSettings.PLAIN_BORDER, false)
        cc.put(ControlSettings.NOTIF_GLASS_SEPARATE, false)
        cc.put(ControlSettings.EARBUDS_APP_PKG, "")
        resetTunesForLook(0)
        resetOrientationLayout(false)
        resetOrientationLayout(true)
        version++
    }

    fun playSwipeHapticSample(style: Int = number(ControlSettings.SWIPE_HAPTIC_STYLE), strength: Int = number(ControlSettings.SWIPE_HAPTIC_STRENGTH)) {
        GlassEffects.playHaptic(appCtx, style, strength)
    }

    fun openLiveQs(onFail: () -> Unit) {
        Thread {
            var ok = false
            try {
                val proc = Runtime.getRuntime().exec(arrayOf("su", "-c", "cmd statusbar expand-settings"))
                ok = proc.waitFor() == 0
            } catch (_: Throwable) {
            }
            if (!ok) {
                main.post(onFail)
            }
        }.start()
    }

    fun restartSystemUi(onResult: (Boolean) -> Unit) {
        Thread {
            val ok = Framework.restartSystemUi()
            main.post { onResult(ok) }
            for (delayMs in longArrayOf(400L, 900L, 1600L, 2600L)) {
                main.postDelayed({ cc.push(); cc.request() }, delayMs)
            }
        }.start()
    }

    private fun encodeTunes(mat: Array<FloatArray>): String = buildString {
        for (row in mat) for (v in row) {
            if (isNotEmpty()) append(',')
            append(v)
        }
    }
}
