package com.example.lutapply

import android.content.Context
import android.content.SharedPreferences

/**
 * User ki quality settings ko SharedPreferences mein save/load karta hai.
 *
 * Do modes hain:
 * 1. Simple Mode: 3 presets (Best/Balanced/Fast)
 * 2. Advanced Mode: user khud CRF aur FFmpeg preset set kare
 */
object SettingsManager {

    private const val PREFS_NAME = "lut_apply_prefs"

    private const val KEY_PRESET = "quality_preset"
    private const val KEY_ADVANCED_MODE = "advanced_mode"
    private const val KEY_CUSTOM_CRF = "custom_crf"
    private const val KEY_CUSTOM_PRESET = "custom_preset"

    // Valid FFmpeg presets (speed order: fastest → slowest)
    val FFMPEG_PRESETS = listOf(
        "ultrafast", "superfast", "veryfast", "faster", "fast",
        "medium", "slow", "slower", "veryslow"
    )

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ---------- Simple Mode ----------

    fun getPreset(context: Context): QualityPreset {
        val name = prefs(context).getString(KEY_PRESET, null)
        return QualityPreset.fromName(name)
    }

    fun setPreset(context: Context, preset: QualityPreset) {
        prefs(context).edit()
            .putString(KEY_PRESET, preset.name)
            .apply()
    }

    // ---------- Advanced Mode ----------

    fun isAdvancedMode(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ADVANCED_MODE, false)

    fun setAdvancedMode(context: Context, enabled: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_ADVANCED_MODE, enabled)
            .apply()
    }

    fun getCustomCrf(context: Context): Int =
        prefs(context).getInt(KEY_CUSTOM_CRF, 16)

    fun setCustomCrf(context: Context, crf: Int) {
        val safe = crf.coerceIn(0, 51)
        prefs(context).edit()
            .putInt(KEY_CUSTOM_CRF, safe)
            .apply()
    }

    fun getCustomPreset(context: Context): String {
        val saved = prefs(context).getString(KEY_CUSTOM_PRESET, "medium") ?: "medium"
        return if (saved in FFMPEG_PRESETS) saved else "medium"
    }

    fun setCustomPreset(context: Context, preset: String) {
        val safe = if (preset in FFMPEG_PRESETS) preset else "medium"
        prefs(context).edit()
            .putString(KEY_CUSTOM_PRESET, safe)
            .apply()
    }

    // ---------- Effective Settings (FFmpeg ke liye) ----------

    /**
     * Jo bhi mode active hai, uska final (CRF, preset) return karta hai.
     * VideoProcessor yahi use karega.
     */
    fun getEffectiveSettings(context: Context): Pair<Int, String> {
        return if (isAdvancedMode(context)) {
            Pair(getCustomCrf(context), getCustomPreset(context))
        } else {
            val p = getPreset(context)
            Pair(p.crf, p.preset)
        }
    }

    /**
     * User-friendly label — status text mein dikhane ke liye.
     */
    fun getCurrentLabel(context: Context): String {
        return if (isAdvancedMode(context)) {
            "Custom: CRF ${getCustomCrf(context)}, ${getCustomPreset(context)}"
        } else {
            getPreset(context).displayName
        }
    }

    fun resetToDefaults(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
