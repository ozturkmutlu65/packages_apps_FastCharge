/*
 * SPDX-FileCopyrightText: 2026 Mutlu
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.fastcharge.ui.ChargeScreen
import com.android.fastcharge.ui.SettingsScreen
import com.android.fastcharge.ui.theme.FastChargeTheme
import com.android.fastcharge.ui.theme.isDark

class FastChargeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val settings by FastCharge.settings.values.collectAsStateWithLifecycle()
            val dark = settings.isDark()

            LaunchedEffect(dark) {
                val style = when (dark) {
                    true -> SystemBarStyle.dark(Color.TRANSPARENT)
                    false -> SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            FastChargeTheme(settings) {
                var inSettings by rememberSaveable { mutableStateOf(false) }
                BackHandler(enabled = inSettings) { inSettings = false }
                AnimatedContent(targetState = inSettings, label = "screen") { target ->
                    when (target) {
                        true -> SettingsScreen(onBack = { inSettings = false })
                        false -> ChargeScreen(
                            onBack = { finish() },
                            onOpenSettings = { inSettings = true },
                        )
                    }
                }
            }
        }
    }
}
