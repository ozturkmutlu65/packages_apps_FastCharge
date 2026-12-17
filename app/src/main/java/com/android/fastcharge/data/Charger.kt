/*
 * SPDX-FileCopyrightText: 2026 Mutlu
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * The kernel's charge limit node.
 */
class Charger(private val settings: Settings) {
    private val node = File(NODE)
    private val mutex = Mutex()

    suspend fun isSupported(): Boolean = withContext(Dispatchers.IO) { node.exists() }

    /** The level the kernel applies now; the thermal service changes it too */
    fun readLevel(): Int? = readInt(NODE)

    /**
     * Applies a mode and saves it. Nothing is saved when the kernel refuses it.
     */
    suspend fun setMode(mode: ChargeMode): Boolean = mutex.withLock {
        val written = withContext(Dispatchers.IO) { write(mode.level) }
        if (written) settings.setMode(mode)
        written
    }

    /**
     * Applies the saved mode again if the kernel allows more current than it does. A stricter
     * level comes from the thermal service and is left alone.
     */
    suspend fun restore(): Boolean = mutex.withLock {
        val mode = settings.current.mode
        withContext(Dispatchers.IO) {
            when {
                mode == ChargeMode.SUPER_FAST -> true
                (readLevel() ?: -1) >= mode.level -> true
                else -> write(mode.level)
            }
        }
    }

    private fun write(level: Int): Boolean = runCatching {
        // Not File.writeText: a missing node must not turn into an attempt to create it
        check(node.exists()) { "no $NODE" }
        FileOutputStream(node).use { it.write(level.toString().toByteArray()) }
    }.onFailure { Log.e(TAG, "Level $level could not be written", it) }.isSuccess

    companion object {
        private const val TAG = "FastCharge"
        private const val NODE = "/sys/class/power_supply/battery/charge_control_limit"

        fun readInt(path: String): Int? =
            runCatching { File(path).readText().trim().toInt() }.getOrNull()
    }
}
