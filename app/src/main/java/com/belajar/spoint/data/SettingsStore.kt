package com.belajar.spoint.data

import android.content.Context
import com.belajar.spoint.model.AutoSwitchSensitivity
import com.belajar.spoint.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("spoint_settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _sensitivity = MutableStateFlow(loadSensitivity())
    val sensitivity: StateFlow<AutoSwitchSensitivity> = _sensitivity.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    fun setSensitivity(sensitivity: AutoSwitchSensitivity) {
        prefs.edit().putString(KEY_SENSITIVITY, sensitivity.name).apply()
        _sensitivity.value = sensitivity
    }

    private fun loadThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    private fun loadSensitivity(): AutoSwitchSensitivity {
        val raw = prefs.getString(KEY_SENSITIVITY, AutoSwitchSensitivity.NORMAL.name)
        return runCatching { AutoSwitchSensitivity.valueOf(raw ?: AutoSwitchSensitivity.NORMAL.name) }
            .getOrDefault(AutoSwitchSensitivity.NORMAL)
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_SENSITIVITY = "auto_switch_sensitivity"
    }
}
