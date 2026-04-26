package com.techheroes.de_addict_me.ui.screens.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

private data class OnboardingPage(
    val title: String,
    val body: String,
    val primaryCta: String,
)

private val pages = listOf(
    OnboardingPage(
        title = "Hi. I'm DeAddictMe.",
        body = "I help you put the phone down — not by locking you out, but by quietly making the apps that hijack your attention feel a little broken when you don't want to use them.",
        primaryCta = "How does it work?",
    ),
    OnboardingPage(
        title = "I make their internet flaky.",
        body = "When you start a focus session, I drop the network connection for the apps you choose, in short random bursts. Videos buffer, feeds fail to refresh — and you naturally lose interest. Other apps (banking, maps, messaging) keep working normally.",
        primaryCta = "Sounds good. Let's set it up.",
    ),
    OnboardingPage(
        title = "Two quick permissions.",
        body = "I'll need to install a local VPN on your device — that's how I selectively interrupt the apps you choose. It does NOT send your traffic anywhere. And I'll need permission to show you a notification while a session is running.",
        primaryCta = "Grant & continue",
    ),
)

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = hiltViewModel(),
    onFinished: () -> Unit,
) {
    var pageIndex by remember { mutableIntStateOf(0) }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* result ignored — user can re-grant later from settings */ }
    )

    val page = pages[pageIndex]

    Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(48.dp))

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "Step ${pageIndex + 1} of ${pages.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    page.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (pageIndex < pages.lastIndex) {
                            pageIndex++
                        } else {
                            // Last page: ask for notification permission, then finish.
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.finishOnboarding()
                            onFinished()
                        }
                    }
                ) {
                    Text(page.primaryCta)
                }
                if (pageIndex < pages.lastIndex) {
                    TextButton(onClick = {
                        viewModel.finishOnboarding()
                        onFinished()
                    }) {
                        Text("Skip")
                    }
                } else {
                    Spacer(Modifier.height(48.dp))
                }
            }
        }
    }
}
