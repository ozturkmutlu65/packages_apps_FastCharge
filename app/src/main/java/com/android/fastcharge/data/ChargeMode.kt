/*
 * SPDX-FileCopyrightText: 2026 Mutlu
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge.data

import androidx.annotation.StringRes
import com.android.fastcharge.R

/**
 * Wired charging modes. [level] is the index into the kernel's thermal mitigation table, which
 * caps the battery current; 0 removes the cap. The levels are also the saved values, so don't
 * change them without migrating the setting.
 */
enum class ChargeMode(
    val level: Int,
    @param:StringRes val title: Int,
    @param:StringRes val summary: Int,
) {
    SLOW(12, R.string.charging_mode_slow, R.string.charging_mode_slow_summary),
    FAST(9, R.string.charging_mode_fast, R.string.charging_mode_fast_summary),
    SUPER_FAST(0, R.string.charging_mode_super_fast, R.string.charging_mode_super_fast_summary);

    fun next(): ChargeMode = entries[(ordinal + 1) % entries.size]

    companion object {
        fun of(level: String?): ChargeMode =
            entries.firstOrNull { it.level.toString() == level } ?: SUPER_FAST

        /** Battery current caps of the sapphire device tree (thermal-mitigation), in mA */
        private val LIMITS = intArrayOf(
            5950, 5400, 5000, 4500, 4000, 3700, 3500, 3000, 2800,
            2500, 2000, 1500, 1000, 800, 500, 350, 800, 800,
        )

        /** Current cap at a kernel level: null for an unknown level, 0 when charging is stopped */
        fun limitOf(level: Int): Int? = when (level) {
            LIMITS.size -> 0
            else -> LIMITS.getOrNull(level)
        }
    }
}
