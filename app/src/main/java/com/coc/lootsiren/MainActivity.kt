package com.coc.lootsiren

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.lootsiren.data.PrefsManager
import com.coc.lootsiren.service.LootScannerService
import com.coc.lootsiren.ui.dashboard.MainDashboardScreen
import com.coc.lootsiren.ui.locks.ForceUpdateLockScreen
import com.coc.lootsiren.ui.locks.MaintenanceLockScreen
import com.coc.lootsiren.ui.locks.NoInternetLockScreen
import com.coc.lootsiren.ui.onboarding.OnboardingContainer
import com.coc.lootsiren.ui.theme.ClashGold
import com.coc.lootsiren.ui.theme.CoCLootSirenTheme
import com.coc.lootsiren.ui.theme.ObsidianBg
import com.coc.lootsiren.ui.theme.TextSecondary
import com.coc.lootsiren.utils.AppUtils
import com.coc.lootsiren.utils.RemoteControlManager
import com.coc.lootsiren.utils.RemoteServerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val prefs = PrefsManager(this)

        setContent {
            CoCLootSirenTheme {
                val isOnline by AppUtils.observeInternetFlow(this).collectAsState(initial = AppUtils.isOnlineNow(this))
                val config by prefs.configFlow.collectAsState(initial = null)
                val scope = rememberCoroutineScope()

                var serverState by remember { mutableStateOf<RemoteServerState?>(null) }
                var refreshTrigger by remember { mutableIntStateOf(0) }

                // Poll GitHub server status on launch, when internet reconnects, and every 30s
                LaunchedEffect(isOnline, refreshTrigger) {
                    if (isOnline) {
                        val state = RemoteControlManager.fetchServerState()
                        serverState = state
                        if (state.maintenanceActive || state.forceUpdateRequired) {
                            stopService(Intent(this@MainActivity, LootScannerService::class.java))
                        }
                        if (state.remoteCropOverride) {
                            prefs.updateCrop(state.cropX, state.cropY, state.cropW, state.cropH)
                        }
                        while (true) {
                            delay(30_000L)
                            val updated = RemoteControlManager.fetchServerState()
                            serverState = updated
                            if (updated.maintenanceActive || updated.forceUpdateRequired) {
                                stopService(Intent(this@MainActivity, LootScannerService::class.java))
                            }
                        }
                    } else {
                        stopService(Intent(this@MainActivity, LootScannerService::class.java))
                    }
                }

                when {
                    !isOnline -> {
                        NoInternetLockScreen(onRetry = { refreshTrigger++ })
                    }
                    serverState == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ObsidianBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = ClashGold)
                                Spacer(Modifier.height(14.dp))
                                Text("Connecting to LootSiren Servers...", color = TextSecondary, fontSize = 13.sp)
                            }
                        }
                    }
                    !serverState!!.isReachable -> {
                        NoInternetLockScreen(onRetry = {
                            serverState = null
                            refreshTrigger++
                        })
                    }
                    serverState!!.maintenanceActive -> {
                        MaintenanceLockScreen(
                            serverState = serverState!!,
                            onRefreshStatus = {
                                scope.launch {
                                    serverState = RemoteControlManager.fetchServerState()
                                }
                            }
                        )
                    }
                    serverState!!.forceUpdateRequired -> {
                        ForceUpdateLockScreen()
                    }
                    else -> {
                        config?.let { current ->
                            if (!current.onboardingDone) {
                                OnboardingContainer(
                                    onFinishOnboarding = {
                                        scope.launch { prefs.setOnboardingDone(true) }
                                    }
                                )
                            } else {
                                MainDashboardScreen(prefs = prefs)
                            }
                        }
                    }
                }
            }
        }
    }
}
