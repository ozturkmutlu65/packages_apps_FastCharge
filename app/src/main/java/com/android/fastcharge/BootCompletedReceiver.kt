/*
 * SPDX-FileCopyrightText: 2026 Mutlu
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Puts the saved mode back after a restart.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pending = goAsync()
        FastCharge.scope.launch {
            try {
                // With the KernelSU module, its script may still be opening up the node
                repeat(ATTEMPTS) {
                    if (FastCharge.charger.restore()) return@launch
                    delay(RETRY_MS)
                }
                Log.e("FastCharge", "Saved mode could not be restored")
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val ATTEMPTS = 8
        const val RETRY_MS = 1000L
    }
}
