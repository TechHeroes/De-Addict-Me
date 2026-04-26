package com.techheroes.de_addict_me.ui.screens.active

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techheroes.de_addict_me.domain.model.JammerState
import com.techheroes.de_addict_me.service.blocker.DeAddictVpnService
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

private const val STOP_CONFIRM_SECONDS = 10

@Composable
fun ActiveSessionScreen(
    viewModel: ActiveSessionViewModel = hiltViewModel(),
    onSessionEnded: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // If the service marks itself idle, return Home.
    LaunchedEffect(state) {
        if (state is JammerState.Idle) onSessionEnded()
    }

    when (val s = state) {
        is JammerState.Idle -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No active session", style = MaterialTheme.typography.bodyLarge)
            }
        }
        is JammerState.Active -> ActiveBody(active = s) {
            context.startService(
                Intent(context, DeAddictVpnService::class.java).apply {
                    action = DeAddictVpnService.ACTION_STOP
                }
            )
        }
    }
}

@Composable
private fun ActiveBody(
    active: JammerState.Active,
    onStop: () -> Unit,
) {
    // 1Hz tick to keep the countdown live.
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val remaining = Duration.between(Instant.now(), active.endsAt).coerceAtLeast(Duration.ZERO)

    var stopRequestedAt by remember { mutableStateOf<Long?>(null) }
    val secondsLeftBeforeStop = stopRequestedAt?.let {
        STOP_CONFIRM_SECONDS - ((nowMs - it) / 1000).toInt()
    }
    LaunchedEffect(stopRequestedAt) {
        val started = stopRequestedAt ?: return@LaunchedEffect
        delay(STOP_CONFIRM_SECONDS * 1000L)
        if (stopRequestedAt == started) onStop()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(Modifier.height(24.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Focus session",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                formatRemaining(remaining),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Light,
            )
            Spacer(Modifier.height(24.dp))
            TunnelIndicator(tunnelUp = active.tunnelUp)
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "${active.blockedPackages.size} app${if (active.blockedPackages.size == 1) "" else "s"} being interrupted",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (stopRequestedAt == null) {
                TextButton(onClick = { stopRequestedAt = System.currentTimeMillis() }) {
                    Text("Stop early")
                }
            } else {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    onClick = { stopRequestedAt = null }
                ) {
                    Text("Cancel — stopping in ${secondsLeftBeforeStop ?: STOP_CONFIRM_SECONDS}s")
                }
            }
        }
    }
}

@Composable
private fun TunnelIndicator(tunnelUp: Boolean) {
    val color by animateColorAsState(
        targetValue = if (tunnelUp) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant,
        label = "tunnelColor",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (tunnelUp) "Interrupting selected apps" else "Pausing — apps temporarily online",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatRemaining(d: Duration): String {
    val s = d.seconds
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}
