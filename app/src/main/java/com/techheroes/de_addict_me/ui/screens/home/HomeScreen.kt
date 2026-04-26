package com.techheroes.de_addict_me.ui.screens.home

import android.content.Intent
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techheroes.de_addict_me.R
import com.techheroes.de_addict_me.domain.model.BlockIntensity
import com.techheroes.de_addict_me.domain.model.FocusDuration
import com.techheroes.de_addict_me.domain.model.JammerState
import com.techheroes.de_addict_me.service.blocker.DeAddictVpnService

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    onOpenAppPicker: () -> Unit,
    onOpenSchedules: () -> Unit,
    onSessionActive: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // ... (rest of the code)

    // VPN consent: prepare() returns null if already authorized, otherwise an
    // Intent to launch. RESULT_OK means the user just granted consent.
    val vpnConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { result ->
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                startVpnSession(
                    context = context,
                    packages = state.selectedPackages,
                    durationMs = state.duration.duration.inWholeMilliseconds,
                    intensity = state.intensity,
                )
                onSessionActive()
            }
        }
    )

    // Bounce to ActiveSession if a session is already running.
    if (state.jammer is JammerState.Active) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onSessionActive() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Spacer(Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_logo_deaddict),
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                "DeAddictMe",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Text(
            "Start a focus session and the apps you've chosen will quietly start losing connection in short bursts. Your other apps stay normal.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // ---- App selection summary ----
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "Apps to interrupt",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (state.selectedPackages.isEmpty())
                        "None selected. Pick at least one to enable Start."
                    else
                        "${state.selectedPackages.size} app${if (state.selectedPackages.size == 1) "" else "s"} selected",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onOpenAppPicker) {
                    Text(if (state.selectedPackages.isEmpty()) "Choose apps" else "Change selection")
                }
            }
        }

        // ---- Duration ----
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Duration",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            androidx.compose.foundation.layout.Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FocusDuration.entries.forEach { d ->
                    FilterChip(
                        selected = state.duration == d,
                        onClick = { viewModel.setDuration(d) },
                        label = { Text(d.label) }
                    )
                }
            }
        }

        // ---- Intensity (read-only display in MVP — Strict only) ----
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Intensity",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            AssistChip(
                onClick = { /* Phase 2: open intensity picker */ },
                label = { Text("Strict (default)") }
            )
            Text(
                "60–90s outage every 30–60s. Other intensities arrive in a future update.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // ---- Scheduled Focus ----
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Schedules",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            TextButton(onClick = onOpenSchedules) {
                Text("Manage automatic schedules")
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canStart,
                onClick = {
                    val consent = VpnService.prepare(context)
                    if (consent == null) {
                        // Already authorized.
                        startVpnSession(
                            context = context,
                            packages = state.selectedPackages,
                            durationMs = state.duration.duration.inWholeMilliseconds,
                            intensity = state.intensity,
                        )
                        onSessionActive()
                    } else {
                        vpnConsentLauncher.launch(consent)
                    }
                }
            ) {
                Text("Start focus session")
            }
        }
    }
}

private fun startVpnSession(
    context: android.content.Context,
    packages: Set<String>,
    durationMs: Long,
    intensity: BlockIntensity,
) {
    val intent = Intent(context, DeAddictVpnService::class.java).apply {
        action = DeAddictVpnService.ACTION_START
        putExtra(DeAddictVpnService.EXTRA_PACKAGES, packages.toTypedArray())
        putExtra(DeAddictVpnService.EXTRA_DURATION_MS, durationMs)
        putExtra(DeAddictVpnService.EXTRA_INTENSITY, intensity.name)
    }
    androidx.core.content.ContextCompat.startForegroundService(context, intent)
}
