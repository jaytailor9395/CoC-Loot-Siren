package com.coc.lootsiren.ui.locks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.lootsiren.ui.theme.*
import com.coc.lootsiren.utils.AppUpdater
import com.coc.lootsiren.utils.RemoteServerState
import kotlinx.coroutines.delay

@Composable
fun NoInternetLockScreen(onRetry: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(AlertRed.copy(alpha = 0.16f))
                    .border(2.dp, AlertRed, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.WifiOff, contentDescription = null, tint = AlertRed, modifier = Modifier.size(48.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text("Internet Connection Required", color = TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(
                "LootSiren CoC requires an active internet connection to verify server status and run live radar. Please turn on Mobile Data or Wi-Fi.",
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ClashGold)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = ObsidianBg)
                Spacer(Modifier.width(8.dp))
                Text("Retry Connection", color = ObsidianBg, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun MaintenanceLockScreen(
    serverState: RemoteServerState,
    onRefreshStatus: () -> Unit
) {
    var remainingSec by remember(serverState) { mutableLongStateOf(serverState.remainingSeconds()) }

    // Monotonic elapsedRealtime ticker (Immune to user changing device date/time!)
    LaunchedEffect(serverState) {
        while (true) {
            remainingSec = serverState.remainingSeconds()
            delay(1000L)
        }
    }

    val hrs = remainingSec / 3600
    val mins = (remainingSec % 3600) / 60
    val secs = remainingSec % 60
    val countdownText = String.format("%02d : %02d : %02d", hrs, mins, secs)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(ClashGold.copy(alpha = 0.16f))
                    .border(2.dp, ClashGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Engineering, contentDescription = null, tint = ClashGold, modifier = Modifier.size(48.dp))
            }

            Spacer(Modifier.height(22.dp))
            Text("SERVER MAINTENANCE", color = ClashGold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(6.dp))
            Text(serverState.maintenanceTitle, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(
                serverState.maintenanceMessage,
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            Spacer(Modifier.height(24.dp))

            // IST Countdown Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ClashGold.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ESTIMATED TIME REMAINING (IST)", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (serverState.endTimeEpochMs > 0L) countdownText else "PAUSED BY ADMIN",
                        color = ClashGold,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (serverState.endTimeIstFormatted.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Ends at: ${serverState.endTimeIstFormatted}",
                            color = EmeraldGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Synced with Indian Standard Time (Asia/Kolkata)",
                        color = TextSecondary.copy(alpha = 0.7f),
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            OutlinedButton(
                onClick = onRefreshStatus,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Sync, contentDescription = null, tint = ClashGold)
                Spacer(Modifier.width(8.dp))
                Text("Check Server Status", color = ClashGold, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ForceUpdateLockScreen() {
    val context = LocalContext.current
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(20.dp))
            Text("Mandatory Update Required", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(
                "This version (v${AppUpdater.CURRENT_VERSION}) is no longer supported. Please update to the latest version to continue using LootSiren CoC.",
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { AppUpdater.openWebsite(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
            ) {
                Text("Download Latest Update", color = ObsidianBg, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
