/*
 * SPDX-FileCopyrightText: 2026 Mutlu
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge.ui

import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.fastcharge.FastCharge
import com.android.fastcharge.R
import com.android.fastcharge.data.BatteryMonitor.Reading
import com.android.fastcharge.data.ChargeMode
import com.android.fastcharge.ui.components.ChargeGauge
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChargeScreen(onBack: () -> Unit, onOpenSettings: () -> Unit) {
    val settings by FastCharge.settings.values.collectAsStateWithLifecycle()
    val reading by FastCharge.battery.readings.collectAsStateWithLifecycle(initialValue = null)
    var supported by remember { mutableStateOf(true) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        supported = FastCharge.charger.isSupported()
        if (supported) FastCharge.charger.restore()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.fast_charge_title), fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, stringResource(R.string.settings))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!supported) {
                item(key = "unsupported") {
                    Notice(
                        icon = Icons.Default.Warning,
                        text = stringResource(R.string.not_supported),
                        error = true,
                    )
                }
            }

            item(key = "gauge") { Gauge(reading) }

            item(key = "modes") {
                Modes(
                    selected = settings.mode,
                    enabled = supported,
                    onSelect = { mode ->
                        scope.launch {
                            if (!FastCharge.charger.setMode(mode)) {
                                snackbar.showSnackbar(context.getString(R.string.mode_failed))
                            }
                        }
                    },
                )
            }

            reading?.level?.takeIf { it > settings.mode.level }?.let { level ->
                item(key = "thermal") {
                    Notice(icon = Icons.Default.Info, text = thermalText(level), error = false)
                }
            }

            item(key = "details") { Details(reading) }
        }
    }
}

@Composable
private fun Gauge(reading: Reading?) {
    val percent = reading?.percent ?: 0
    val charging = reading?.charging == true
    val watts = reading?.watts

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        ChargeGauge(percent = percent, charging = charging) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = when (charging) {
                        true -> MaterialTheme.colorScheme.primary
                        false -> MaterialTheme.colorScheme.outline
                    },
                    modifier = Modifier.size(32.dp),
                )
                // Charging: the power is the news. Otherwise: the battery level.
                Text(
                    text = when {
                        reading == null -> "–"
                        charging && watts != null -> stringResource(R.string.value_watts, watts)
                        else -> stringResource(R.string.value_percent, percent)
                    },
                    style = MaterialTheme.typography.displayMedium,
                )
                Text(
                    text = when {
                        reading == null -> ""
                        charging && watts != null ->
                            stringResource(R.string.battery_level, percent)
                        watts != null && watts < 0 ->
                            stringResource(R.string.battery_usage, abs(watts))
                        else -> ""
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = reading?.let { statusText(it) }.orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun statusText(reading: Reading): String = when {
    reading.full -> stringResource(R.string.status_full)
    reading.charging -> when (val remaining = reading.remainingMs) {
        null -> stringResource(R.string.status_charging)
        else -> stringResource(R.string.status_charging_remaining, duration(remaining))
    }
    reading.plugged -> stringResource(R.string.status_plugged)
    else -> stringResource(R.string.status_unplugged)
}

@Composable
private fun duration(ms: Long): String {
    val minutes = ((ms + DateUtils.MINUTE_IN_MILLIS - 1) / DateUtils.MINUTE_IN_MILLIS).toInt()
    return when {
        minutes < 60 -> stringResource(R.string.duration_minutes, minutes)
        else -> stringResource(R.string.duration_hours, minutes / 60, minutes % 60)
    }
}

@Composable
private fun thermalText(level: Int): String = when (val limit = ChargeMode.limitOf(level)) {
    null -> stringResource(R.string.thermal_unknown)
    0 -> stringResource(R.string.thermal_stopped)
    else -> stringResource(R.string.thermal_limit, limit / 1000f)
}

@Composable
private fun Modes(selected: ChargeMode, enabled: Boolean, onSelect: (ChargeMode) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .padding(8.dp)
                .selectableGroup(),
        ) {
            ChargeMode.entries.forEach { mode ->
                ModeRow(
                    mode = mode,
                    selected = enabled && mode == selected,
                    enabled = enabled,
                    onClick = { onSelect(mode) },
                )
            }
        }
    }
}

@Composable
private fun ModeRow(mode: ChargeMode, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainer,
        label = "background",
    )
    val foreground = when {
        selected -> colors.onPrimaryContainer
        enabled -> colors.onSurface
        else -> colors.outline
    }
    Surface(
        color = background,
        contentColor = foreground,
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = onClick,
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            Surface(
                color = if (selected) colors.primary else colors.surfaceContainerHighest,
                contentColor = if (selected) colors.onPrimary else foreground,
                shape = CircleShape,
            ) {
                Icon(
                    imageVector = mode.icon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(mode.title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(mode.summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) foreground else colors.onSurfaceVariant,
                )
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.Check, null)
            }
        }
    }
}

private val ChargeMode.icon: ImageVector
    get() = when (this) {
        ChargeMode.SLOW -> Icons.Default.Eco
        ChargeMode.FAST -> Icons.Default.Bolt
        ChargeMode.SUPER_FAST -> Icons.Default.RocketLaunch
    }

@Composable
private fun Notice(icon: ImageVector, text: String, error: Boolean) {
    val colors = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (error) colors.errorContainer else colors.secondaryContainer,
            contentColor = if (error) colors.onErrorContainer else colors.onSecondaryContainer,
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null)
            Spacer(Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private class Detail(val icon: ImageVector, @param:StringRes val title: Int, val value: String)

@Composable
private fun Details(reading: Reading?) {
    val unknown = stringResource(R.string.unknown)
    val details = listOfNotNull(
        Detail(
            Icons.Default.Speed, R.string.detail_current,
            reading?.currentMa?.let { stringResource(R.string.value_milliamps, it) } ?: unknown,
        ),
        Detail(
            Icons.Default.Bolt, R.string.detail_voltage,
            reading?.voltageMv?.let { stringResource(R.string.value_volts, it / 1000f) }
                ?: unknown,
        ),
        Detail(
            Icons.Default.Thermostat, R.string.detail_temperature,
            reading?.temperature?.let { stringResource(R.string.value_celsius, it) } ?: unknown,
        ),
        Detail(
            Icons.Default.Power, R.string.detail_charger,
            when {
                reading?.plugged != true -> stringResource(R.string.charger_none)
                else -> chargerTitle(reading.chargerClass)?.let { stringResource(it) } ?: unknown
            },
        ),
        Detail(
            Icons.Default.Schedule, R.string.detail_remaining,
            reading?.remainingMs?.let { duration(it) } ?: unknown,
        ),
        // Left out on kernels that don't count them
        reading?.cycles?.let {
            Detail(Icons.Default.Autorenew, R.string.detail_cycles, it.toString())
        },
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        details.chunked(2).forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.height(IntrinsicSize.Min),
            ) {
                row.forEach { detail ->
                    DetailCard(
                        detail,
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@StringRes
private fun chargerTitle(chargerClass: Int?): Int? = when (chargerClass) {
    0 -> R.string.charger_standard
    1 -> R.string.charger_fast
    2 -> R.string.charger_flash
    3, 4 -> R.string.charger_turbo
    else -> null
}

@Composable
private fun DetailCard(detail: Detail, modifier: Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = detail.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(detail.title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(detail.value, style = MaterialTheme.typography.titleLarge)
        }
    }
}
