package com.coc.lootsiren

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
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
import com.coc.lootsiren.ui.locks.MandatoryPostMaintenanceTourDialog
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private fun enableMax120HzRefreshRate() {
        try {
            window.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val currentDisplay = display ?: return
                val highestMode = currentDisplay.supportedModes.maxByOrNull { it.refreshRate }
                if (highestMode != null) {
                    val lp = window.attributes
                    lp.preferredDisplayModeId = highestMode.modeId
                    lp.preferredRefreshRate = highestMode.refreshRate
                    window.attributes = lp
                }
            } else {
                val lp = window.attributes
                lp.preferredRefreshRate = 120f
                window.attributes = lp
            }
        } catch (_: Exception) {}
    }

    override fun onResume() {
        super.onResume()
        enableMax120HzRefreshRate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        enableMax120HzRefreshRate()

        val prefs = PrefsManager(applicationContext)

        setContent {
            CoCLootSirenTheme {
                val isOnline by AppUtils.observeInternetFlow(applicationContext).collectAsState(initial = AppUtils.isOnlineNow(applicationContext))
                val config by prefs.configFlow.collectAsState(initial = null)
                val scope = rememberCoroutineScope()

                var serverState by remember { mutableStateOf<RemoteServerState?>(null) }
                var manualSync by remember { mutableIntStateOf(0) }
                var adminBypassed by remember { mutableStateOf(false) }

                // Continuous non-blocking sync loop (Never resets UI when returning from Clash of Clans)
                LaunchedEffect(isOnline, manualSync) {
                    if (isOnline) {
                        while (isActive) {
                            val state = RemoteControlManager.fetchServerState()
                            if (state.isReachable || serverState == null) {
                                serverState = state
                            }
                            if ((state.maintenanceActive && !adminBypassed) || state.forceUpdateRequired) {
                                stopService(Intent(this@MainActivity, LootScannerService::class.java))
                            }
                            if (state.remoteCropOverride) {
                                prefs.updateCrop(state.cropX, state.cropY, state.cropW, state.cropH)
                            }
                            delay(5_000L)
                        }
                    } else {
                        stopService(Intent(this@MainActivity, LootScannerService::class.java))
                    }
                }

                when {
                    !isOnline -> {
                        NoInternetLockScreen(onRetry = { manualSync++ })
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
                                Text("Syncing Real-Time Server...", color = TextSecondary, fontSize = 13.sp)
                            }
                        }
                    }
                    !serverState!!.isReachable -> {
                        NoInternetLockScreen(onRetry = {
                            serverState = null
                            manualSync++
                        })
                    }
                    serverState!!.maintenanceActive && !adminBypassed -> {
                        MaintenanceLockScreen(
                            serverState = serverState!!,
                            onRefreshStatus = {
                                scope.launch {
                                    serverState = RemoteControlManager.fetchServerState()
                                }
                            },
                            onAdminBypassUnlocked = { adminBypassed = true }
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

                                val newMaintId = serverState!!.postMaintenanceId
                                if (!serverState!!.maintenanceActive &&
                                    newMaintId.isNotBlank() &&
                                    current.lastSeenMaintenanceId != newMaintId
                                ) {
                                    MandatoryPostMaintenanceTourDialog(
                                        serverState = serverState!!,
                                        onCompleteTourAndNavigate = {
                                            scope.launch {
                                                prefs.setLastSeenMaintenanceId(newMaintId)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
