/*
 * SPDX-FileCopyrightText: 2026 Mutlu
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlin.math.abs
import kotlin.math.sign

/**
 * Live battery readings, taken once a second while someone collects [readings].
 */
class BatteryMonitor(
    private val context: Context,
    private val settings: Settings,
    private val charger: Charger,
) {
    data class Reading(
        /** 0..100 */
        val percent: Int,
        val plugged: Boolean,
        val full: Boolean,
        /** Into the battery when positive, out of it when negative */
        val currentMa: Int?,
        val voltageMv: Int?,
        val temperature: Float?,
        val cycles: Int?,
        /** Time to a full battery */
        val remainingMs: Long?,
        /** Xiaomi's charger class, 0 (standard) to 4, null when not known */
        val chargerClass: Int?,
        /** The level the kernel applies now */
        val level: Int?,
    ) {
        val charging get() = plugged && !full && (currentMa ?: 0) > 0

        /** Into the battery when positive, out of it when negative */
        val watts: Float?
            get() = if (currentMa == null || voltageMv == null) null
            else currentMa.toFloat() * voltageMv / 1_000_000f
    }

    private val manager = context.getSystemService(BatteryManager::class.java)
    private var unpluggedSamples = 0

    val readings: Flow<Reading> = flow {
        while (true) {
            read()?.let { emit(it) }
            delay(INTERVAL_MS)
        }
    }.flowOn(Dispatchers.IO)

    private fun read(): Reading? {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return null
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)

        return Reading(
            percent = (intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / scale)
                .coerceIn(0, 100),
            plugged = plugged,
            full = status == BatteryManager.BATTERY_STATUS_FULL,
            currentMa = current(plugged, status),
            // The broadcast only comes now and then: ask the kernel first
            voltageMv = (Charger.readInt(VOLTAGE_NODE)?.div(1000)
                ?: intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)).takeIf { it > 0 },
            temperature = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
                .takeIf { it != Int.MIN_VALUE }?.div(10f),
            // Android 13 doesn't have it in the broadcast: ask the kernel
            cycles = intent.getIntExtra(EXTRA_CYCLE_COUNT, 0).takeIf { it > 0 }
                ?: CYCLE_NODES.firstNotNullOfOrNull { node ->
                    Charger.readInt(node)?.takeIf { it > 0 }
                },
            remainingMs = if (!plugged) null
            else runCatching { manager.computeChargeTimeRemaining() }.getOrNull()
                ?.takeIf { it > 0 },
            chargerClass = if (plugged) Charger.readInt(CHARGER_CLASS_NODE) else null,
            level = charger.readLevel(),
        )
    }

    /**
     * Battery current in mA, positive into the battery. Drivers don't agree on the sign: with
     * the charger unplugged the battery can only discharge, so that tells which one this is.
     */
    private fun current(plugged: Boolean, status: Int): Int? {
        val raw = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        if (raw == Int.MIN_VALUE) return null
        val ma = raw / 1000

        if (plugged || abs(ma) < MIN_SIGN_MA) {
            unpluggedSamples = 0
        } else if (++unpluggedSamples >= SIGN_SAMPLES) {
            // Not right after unplugging, when the reading can still be the old one
            settings.learnDischargeSign(ma.sign)
        }

        val discharging = when (val sign = settings.dischargeSign) {
            0 -> !plugged || status == BatteryManager.BATTERY_STATUS_DISCHARGING
            else -> !plugged || ma.sign == sign
        }
        return if (discharging) -abs(ma) else abs(ma)
    }

    private companion object {
        const val INTERVAL_MS = 1000L
        const val MIN_SIGN_MA = 50
        const val SIGN_SAMPLES = 4
        const val VOLTAGE_NODE = "/sys/class/power_supply/battery/voltage_now"
        const val CHARGER_CLASS_NODE = "/sys/class/qcom-battery/quick_charge_type"
        val CYCLE_NODES = listOf(
            "/sys/class/power_supply/battery/cycle_count",
            "/sys/class/power_supply/bms/cycle_count",
        )

        // BatteryManager.EXTRA_CYCLE_COUNT, public since API 34
        const val EXTRA_CYCLE_COUNT = "android.os.extra.CYCLE_COUNT"
    }
}
