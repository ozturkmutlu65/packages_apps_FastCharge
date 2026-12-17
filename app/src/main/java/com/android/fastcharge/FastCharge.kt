/*
 * SPDX-FileCopyrightText: 2026 Mutlu
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge

import android.app.Application
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.service.quicksettings.TileService
import com.android.fastcharge.data.BatteryMonitor
import com.android.fastcharge.data.Charger
import com.android.fastcharge.data.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class FastChargeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FastCharge.init(this)
    }
}

/**
 * App-wide objects.
 */
object FastCharge {
    lateinit var settings: Settings
        private set
    lateinit var charger: Charger
        private set
    lateinit var battery: BatteryMonitor
        private set

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun init(app: Application) {
        settings = Settings(app)
        charger = Charger(settings)
        battery = BatteryMonitor(app, settings, charger)

        // The kernel can drop the level while the phone runs: put it back when the charger
        // is plugged in and when the screen turns on. These two can't be in the manifest.
        app.registerReceiver(
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    scope.launch { charger.restore() }
                }
            },
            IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_SCREEN_ON)
            },
        )

        // The quick settings tile follows the mode
        scope.launch {
            settings.values.drop(1).collect {
                runCatching {
                    TileService.requestListeningState(
                        app, ComponentName(app, FastChargeTileService::class.java),
                    )
                }
            }
        }
    }
}
