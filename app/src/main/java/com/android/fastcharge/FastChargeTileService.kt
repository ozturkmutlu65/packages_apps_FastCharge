/*
 * SPDX-FileCopyrightText: 2026 Mutlu
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.android.fastcharge.data.ChargeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Quick settings tile: each tap moves on to the next mode.
 */
class FastChargeTileService : TileService() {
    private var job: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        job?.cancel()
        job = FastCharge.scope.launch {
            val supported = FastCharge.charger.isSupported()
            FastCharge.settings.values.collect { refresh(it.mode, supported) }
        }
    }

    override fun onStopListening() {
        job?.cancel()
        job = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        FastCharge.scope.launch {
            FastCharge.charger.setMode(FastCharge.settings.current.mode.next())
        }
    }

    private fun refresh(mode: ChargeMode, supported: Boolean) {
        val tile = qsTile ?: return
        tile.state = when {
            !supported -> Tile.STATE_UNAVAILABLE
            mode == ChargeMode.SLOW -> Tile.STATE_INACTIVE
            else -> Tile.STATE_ACTIVE
        }
        tile.label = getString(R.string.fast_charge_title)
        tile.subtitle = getString(if (supported) mode.title else R.string.tile_unsupported)
        tile.updateTile()
    }
}
