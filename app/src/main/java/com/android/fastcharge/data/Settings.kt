/*
 * SPDX-FileCopyrightText: 2026 Mutlu
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * App settings, kept in SharedPreferences and exposed as a flow.
 */
class Settings(context: Context) {
    enum class ThemeMode { SYSTEM, DARK, LIGHT }

    data class Values(
        val mode: ChargeMode,
        val themeMode: ThemeMode,
        val dynamicColor: Boolean,
        val pureBlack: Boolean,
    )

    // The default preferences file, where FastCharge 2 kept the mode
    private val preferences: SharedPreferences = context.getSharedPreferences(
        "${context.packageName}_preferences", Context.MODE_PRIVATE,
    )

    private val _values = MutableStateFlow(load())
    val values: StateFlow<Values> = _values.asStateFlow()

    val current get() = _values.value

    /** Sign of the battery current while discharging, 0 until it's known */
    @Volatile
    var dischargeSign: Int = preferences.getInt(KEY_DISCHARGE_SIGN, 0)
        private set

    fun setMode(mode: ChargeMode) = change { it.copy(mode = mode) }
    fun setThemeMode(mode: ThemeMode) = change { it.copy(themeMode = mode) }
    fun setDynamicColor(enabled: Boolean) = change { it.copy(dynamicColor = enabled) }
    fun setPureBlack(enabled: Boolean) = change { it.copy(pureBlack = enabled) }

    fun learnDischargeSign(sign: Int) {
        if (sign == dischargeSign) return
        dischargeSign = sign
        preferences.edit().putInt(KEY_DISCHARGE_SIGN, sign).apply()
    }

    private fun change(transform: (Values) -> Values) {
        _values.update(transform)
        save(_values.value)
    }

    private fun load() = Values(
        mode = ChargeMode.of(preferences.getString(KEY_MODE, null)),
        themeMode = preferences.getString(KEY_THEME, null).let { name ->
            ThemeMode.entries.firstOrNull { it.name == name } ?: ThemeMode.DARK
        },
        dynamicColor = preferences.getBoolean(KEY_DYNAMIC_COLOR, true),
        pureBlack = preferences.getBoolean(KEY_PURE_BLACK, false),
    )

    private fun save(values: Values) {
        preferences.edit()
            .putString(KEY_MODE, values.mode.level.toString())
            .putString(KEY_THEME, values.themeMode.name)
            .putBoolean(KEY_DYNAMIC_COLOR, values.dynamicColor)
            .putBoolean(KEY_PURE_BLACK, values.pureBlack)
            .apply()
    }

    private companion object {
        const val KEY_MODE = "wired_charging_mode"
        const val KEY_THEME = "theme_mode"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val KEY_PURE_BLACK = "pure_black"
        const val KEY_DISCHARGE_SIGN = "discharge_sign"
    }
}
